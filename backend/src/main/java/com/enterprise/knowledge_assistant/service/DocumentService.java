package com.enterprise.knowledge_assistant.service;

import com.enterprise.knowledge_assistant.repository.DocumentRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.ai.vectorstore.VectorStore;
import org.springframework.ai.vectorstore.filter.Filter;
import org.springframework.ai.vectorstore.filter.FilterExpressionBuilder;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class DocumentService {

    private final VectorStore vectorStore;
    private final DocumentRepository documentRepository;

    /** Returns false if the document does not exist. */
    public boolean delete(Long id) {
        if (!documentRepository.existsById(id)) {
            return false;
        }

        // Remove every chunk that belongs to this document from the vector store
        Filter.Expression filter = new FilterExpressionBuilder().eq("document_id", id).build();
        vectorStore.delete(filter);

        documentRepository.deleteById(id);
        return true;
    }
}