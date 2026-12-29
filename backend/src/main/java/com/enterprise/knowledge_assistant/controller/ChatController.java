package com.enterprise.knowledge_assistant.controller;

import com.enterprise.knowledge_assistant.domain.AppUser;
import com.enterprise.knowledge_assistant.domain.KnowledgeDomain;
import com.enterprise.knowledge_assistant.dto.ChatRequest;
import com.enterprise.knowledge_assistant.service.RagService;
import jakarta.annotation.PreDestroy;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.util.Set;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

@RestController
@RequestMapping("/api/chat")
@RequiredArgsConstructor
public class ChatController {

    private final RagService ragService;
    private final ExecutorService executor = Executors.newVirtualThreadPerTaskExecutor();

    @PostMapping
    public ResponseEntity<?> ask(@Valid @RequestBody ChatRequest request,
                                 @AuthenticationPrincipal AppUser user) {
        Set<KnowledgeDomain> domains = searchDomains(request, user);
        return ResponseEntity.ok(ragService.answer(request.question(), domains));
    }

    @PostMapping("/stream")
    public SseEmitter stream(@Valid @RequestBody ChatRequest request,
                             @AuthenticationPrincipal AppUser user) {
        // Access is checked here, before streaming starts, so a refusal is a normal 403
        Set<KnowledgeDomain> domains = searchDomains(request, user);

        SseEmitter emitter = new SseEmitter(120_000L);
        executor.execute(() -> ragService.streamAnswer(request.question(), domains, emitter));
        return emitter;
    }

    private Set<KnowledgeDomain> searchDomains(ChatRequest request, AppUser user) {
        Set<KnowledgeDomain> accessible = user.effectiveDomains();
        if (request.domain() == null) {
            return accessible;
        }
        if (!accessible.contains(request.domain())) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN,
                    "You do not have access to the " + request.domain() + " domain");
        }
        return Set.of(request.domain());
    }

    @PreDestroy
    void shutdown() {
        executor.shutdownNow();
    }
}