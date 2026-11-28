package com.enterprise.knowledge_assistant.dto;

import com.enterprise.knowledge_assistant.domain.KnowledgeDomain;

import java.util.Set;

public record LoginResponse(String token, String username, String role, Set<KnowledgeDomain> domains) {
}