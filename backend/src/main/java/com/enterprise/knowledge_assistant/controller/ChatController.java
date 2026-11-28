package com.enterprise.knowledge_assistant.controller;

import com.enterprise.knowledge_assistant.domain.AppUser;
import com.enterprise.knowledge_assistant.domain.KnowledgeDomain;
import com.enterprise.knowledge_assistant.dto.ChatRequest;
import com.enterprise.knowledge_assistant.service.RagService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;
import java.util.Set;

@RestController
@RequestMapping("/api/chat")
@RequiredArgsConstructor
public class ChatController {

    private final RagService ragService;

    @PostMapping
    public ResponseEntity<?> ask(@Valid @RequestBody ChatRequest request,
                                 @AuthenticationPrincipal AppUser user) {
        Set<KnowledgeDomain> searchDomains = user.getAllowedDomains();

        if (request.domain() != null) {
            if (!user.getAllowedDomains().contains(request.domain())) {
                return ResponseEntity.status(403)
                        .body(Map.of("error", "You do not have access to the " + request.domain() + " domain"));
            }
            searchDomains = Set.of(request.domain());
        }

        return ResponseEntity.ok(ragService.answer(request.question(), searchDomains));
    }
}