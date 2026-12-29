package com.enterprise.knowledge_assistant.dto;

import com.enterprise.knowledge_assistant.domain.KnowledgeDomain;
import com.enterprise.knowledge_assistant.domain.Role;
import jakarta.validation.constraints.Size;

import java.util.Set;

/** Every field is optional: only what is sent gets changed. */
public record UpdateUserRequest(
        Role role,
        Set<KnowledgeDomain> domains,
        @Size(min = 8, max = 100) String password) {
}