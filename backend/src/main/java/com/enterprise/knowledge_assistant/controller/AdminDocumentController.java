package com.enterprise.knowledge_assistant.controller;

import com.enterprise.knowledge_assistant.domain.AppUser;
import com.enterprise.knowledge_assistant.domain.DocumentRecord;
import com.enterprise.knowledge_assistant.domain.KnowledgeDomain;
import com.enterprise.knowledge_assistant.repository.DocumentRepository;
import com.enterprise.knowledge_assistant.service.DocumentService;
import com.enterprise.knowledge_assistant.service.IngestionService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/admin/documents")
@RequiredArgsConstructor
public class AdminDocumentController {

    private final IngestionService ingestionService;
    private final DocumentService documentService;
    private final DocumentRepository documentRepository;

    @PostMapping(consumes = "multipart/form-data")
    public ResponseEntity<?> upload(@RequestParam("file") MultipartFile file,
                                    @RequestParam("domain") KnowledgeDomain domain,
                                    @AuthenticationPrincipal AppUser admin) throws IOException {
        try {
            DocumentRecord saved = ingestionService.ingest(file, domain, admin.getUsername());
            return ResponseEntity.ok(saved);
        } catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest().body(Map.of("error", e.getMessage()));
        }
    }

    @GetMapping
    public List<DocumentRecord> list() {
        return documentRepository.findAll();
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<?> delete(@PathVariable Long id) {
        if (!documentService.delete(id)) {
            return ResponseEntity.status(404).body(Map.of("error", "Document not found"));
        }
        return ResponseEntity.noContent().build();
    }
}