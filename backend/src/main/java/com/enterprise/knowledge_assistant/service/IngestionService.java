package com.enterprise.knowledge_assistant.service;

import com.enterprise.knowledge_assistant.domain.DocumentRecord;
import com.enterprise.knowledge_assistant.domain.KnowledgeDomain;
import com.enterprise.knowledge_assistant.repository.DocumentRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.ai.document.Document;
import org.springframework.ai.reader.pdf.PagePdfDocumentReader;
import org.springframework.ai.reader.tika.TikaDocumentReader;
import org.springframework.ai.vectorstore.VectorStore;
import org.springframework.ai.vectorstore.filter.Filter;
import org.springframework.ai.vectorstore.filter.FilterExpressionBuilder;
import org.springframework.core.io.FileSystemResource;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Set;

@Slf4j
@Service
@RequiredArgsConstructor
public class IngestionService {

    private static final Set<String> ALLOWED_EXTENSIONS = Set.of("pdf", "docx", "txt");

    private static final int CHUNK_SIZE = 900;    // characters per chunk
    private static final int OVERLAP = 150;       // characters repeated between neighbouring chunks
    private static final int BATCH_SIZE = 25;     // chunks embedded per request
    private static final long PAUSE_MS = 300;     // short pause between batches (rate limits)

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

        Path temp = Files.createTempFile("upload-", "." + extension);
        try {
            file.transferTo(temp);
            FileSystemResource resource = new FileSystemResource(temp);

            // 1. Extract text (PDF page by page, others through Tika)
            List<Document> pages = extension.equals("pdf")
                    ? new PagePdfDocumentReader(resource).get()
                    : new TikaDocumentReader(resource).get();

            if (pages.isEmpty() || pages.stream().allMatch(d -> d.getText() == null || d.getText().isBlank())) {
                throw new IllegalArgumentException("No readable text found in the file");
            }

            // 2. Save the document record first so we have an id for the chunk metadata
            DocumentRecord record = new DocumentRecord();
            record.setFileName(fileName);
            record.setContentType(file.getContentType());
            record.setDomain(domain);
            record.setUploadedBy(uploadedBy);
            record = documentRepository.save(record);

            try {
                // 3. Attach citation metadata to every page
                for (Document page : pages) {
                    page.getMetadata().put("document_id", record.getId());
                    page.getMetadata().put("document_name", fileName);
                    page.getMetadata().put("domain", domain.name());
                }

                // 4. Split into small chunks (page_number is copied to each chunk)
                List<Document> chunks = chunk(pages);
                if (chunks.isEmpty()) {
                    throw new IllegalArgumentException("No readable text found in the file");
                }
                for (int i = 0; i < chunks.size(); i++) {
                    chunks.get(i).getMetadata().put("chunk_index", i + 1);
                }
                log.info("Ingesting '{}': {} pages, {} chunks", fileName, pages.size(), chunks.size());

                // 5. Embed and store in batches
                for (int start = 0; start < chunks.size(); start += BATCH_SIZE) {
                    int end = Math.min(start + BATCH_SIZE, chunks.size());
                    vectorStore.add(new ArrayList<>(chunks.subList(start, end)));
                    log.info("'{}': stored {}/{} chunks", fileName, end, chunks.size());
                    if (end < chunks.size()) {
                        pause();
                    }
                }

                record.setChunkCount(chunks.size());
                return documentRepository.save(record);
            } catch (RuntimeException e) {
                log.error("Ingestion failed for file '{}'", fileName, e);
                removePartialChunks(record.getId());
                documentRepository.delete(record);
                throw e;
            }
        } finally {
            Files.deleteIfExists(temp);
        }
    }

    /** Splits each page into overlapping chunks, preferring to cut at the end of a sentence. */
    private List<Document> chunk(List<Document> pages) {
        List<Document> out = new ArrayList<>();

        for (Document page : pages) {
            String text = page.getText() == null ? "" : page.getText().replaceAll("\\s+", " ").trim();
            int start = 0;

            while (start < text.length()) {
                int end = Math.min(start + CHUNK_SIZE, text.length());

                if (end < text.length()) {
                    int cut = lastBreak(text, start, end);
                    if (cut > start + CHUNK_SIZE / 2) {
                        end = cut;
                    }
                }

                String piece = text.substring(start, end).trim();
                if (piece.length() > 20) {
                    out.add(new Document(piece, new HashMap<>(page.getMetadata())));
                }

                if (end >= text.length()) {
                    break;
                }
                start = end - OVERLAP;
            }
        }
        return out;
    }

    /** Index just after the last sentence end (". ") in the window, otherwise after the last space. */
    private int lastBreak(String text, int start, int end) {
        int sentence = text.lastIndexOf(". ", end);
        if (sentence > start) {
            return sentence + 1;
        }
        int space = text.lastIndexOf(' ', end);
        return space > start ? space : end;
    }

    private void removePartialChunks(Long documentId) {
        try {
            Filter.Expression filter = new FilterExpressionBuilder().eq("document_id", documentId).build();
            vectorStore.delete(filter);
        } catch (Exception ex) {
            log.warn("Could not remove partial chunks for document {}", documentId, ex);
        }
    }

    private void pause() {
        try {
            Thread.sleep(PAUSE_MS);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }
}