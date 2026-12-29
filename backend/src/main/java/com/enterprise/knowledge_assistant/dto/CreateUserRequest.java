package com.enterprise.knowledge_assistant.dto;

import com.enterprise.knowledge_assistant.domain.KnowledgeDomain;
import com.enterprise.knowledge_assistant.domain.Role;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.util.Set;

public record CreateUserRequest(
        @NotBlank @Size(min = 3, max = 50)
        @Pattern(regexp = "^[A-Za-z0-9._-]+$", message = "may only contain letters, numbers, dot, dash and underscore")
        String username,
        @NotBlank @Size(min = 8, max = 100) String password,
        @NotNull Role role,
        Set<KnowledgeDomain> domains) {
}