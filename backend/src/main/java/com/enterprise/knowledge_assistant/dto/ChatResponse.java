package com.enterprise.knowledge_assistant.dto;

import java.util.List;

public record ChatResponse(String answer, List<Source> sources) {

    public record Source(String documentName, Integer page, Integer chunk, String domain) {
    }
}