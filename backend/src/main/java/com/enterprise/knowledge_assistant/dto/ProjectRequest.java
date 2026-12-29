package com.enterprise.knowledge_assistant.dto;

import com.enterprise.knowledge_assistant.domain.KnowledgeDomain;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record ProjectRequest(
        @NotBlank @Size(max = 40)
        @Pattern(regexp = "^[A-Za-z0-9._-]+$", message = "may only contain letters, numbers, dot, dash and underscore")
        String code,
        @NotBlank @Size(max = 150) String name,
        @Size(max = 1000) String description,
        @Size(max = 40) String status,
        @Size(max = 120) String ownerName,
        @NotNull KnowledgeDomain domain) {
}