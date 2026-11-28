package com.enterprise.knowledge_assistant.dto;

import com.enterprise.knowledge_assistant.domain.KnowledgeDomain;
import jakarta.validation.constraints.NotBlank;

public record ChatRequest(@NotBlank String question, KnowledgeDomain domain) {
}