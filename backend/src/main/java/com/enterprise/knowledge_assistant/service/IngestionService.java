package com.enterprise.knowledge_assistant.service;

import com.enterprise.knowledge_assistant.domain.DocumentRecord;
import com.enterprise.knowledge_assistant.domain.KnowledgeDomain;
import com.enterprise.knowledge_assistant.repository.DocumentRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.ai.document.Document;
import org.springframework.ai.reader.pdf.PagePdfDocumentReader;
import org.springframework.ai.reader.tika.TikaDocumentReader;
import org.springframework.ai.transformer.splitter.TokenTextSplitter;
import org.springframework.ai.vectorstore.VectorStore;
import org.springframework.core.io.FileSystemResource;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Set;

@Slf4j
@Service
@RequiredArgsConstructor
public class IngestionService {

    private static final Set<String> ALLOWED_EXTENSIONS = Set.of("pdf", "docx", "txt");

    private final VectorStore vectorStore;
    private final DocumentRepository documentRepository;

    public DocumentRecord ingest(MultipartFile file, KnowledgeDomain domain, String uploadedBy) throws IOException {
        String fileName = file.getOriginalFilename();
        if (fileName == null || !fileName.contains(".")) {
            throw new IllegalArgumentException("File must have an extension (pdf, docx or txt)");
        }
        String extension = fileName.substring(fileName.lastIndexOf('.') + 1).toLowerCase();
        if (!ALLOWED_EXTENSIONS.contains(extension)) {
            throw new IllegalArgumentException("Only PDF, DOCX and TXT files are supported");
        }

        // 1. Save the upload to a temporary file so the readers can open it
        Path temp = Files.createTempFile("upload-", "." + extension);
        try {
            file.transferTo(temp);
            FileSystemResource resource = new FileSystemResource(temp);

            // 2. Extract text (PDF page by page, others through Tika)
            List<Document> pages = extension.equals("pdf")
                    ? new PagePdfDocumentReader(resource).get()
                    : new TikaDocumentReader(resource).get();

            if (pages.isEmpty() || pages.stream().allMatch(d -> d.getText() == null || d.getText().isBlank())) {
                throw new IllegalArgumentException("No readable text found in the file");
            }

            // 3. Save the document record first so we have an id for the chunk metadata
            DocumentRecord record = new DocumentRecord();
            record.setFileName(fileName);
            record.setContentType(file.getContentType());
            record.setDomain(domain);
            record.setUploadedBy(uploadedBy);
            record = documentRepository.save(record);

            try {
                // 4. Attach metadata to every page (the splitter copies it to each chunk)
                for (Document page : pages) {
                    page.getMetadata().put("document_id", record.getId());
                    page.getMetadata().put("document_name", fileName);
                    page.getMetadata().put("domain", domain.name());
                }

                // 5. Split into chunks
                List<Document> chunks = new TokenTextSplitter().apply(pages);

                // 6. Number the chunks (page_number already exists for PDFs)
                for (int i = 0; i < chunks.size(); i++) {
                    chunks.get(i).getMetadata().put("chunk_index", i + 1);
                }

                // 7. Embed and store in pgvector
                vectorStore.add(chunks);

                record.setChunkCount(chunks.size());
                return documentRepository.save(record);
            } catch (RuntimeException e) {
                // Do not leave a half-finished record behind
                log.error("Ingestion failed for file '{}'", fileName, e);
                documentRepository.delete(record);
                throw e;
            }
        } finally {
            Files.deleteIfExists(temp);
        }
    }
}