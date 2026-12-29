package com.enterprise.knowledge_assistant.dto;

import com.enterprise.knowledge_assistant.domain.Project;

public record ProjectView(Long id, String code, String name, String description,
                          String status, String ownerName, String domain) {

    public static ProjectView from(Project p) {
        return new ProjectView(p.getId(), p.getCode(), p.getName(), p.getDescription(),
                p.getStatus(), p.getOwnerName(), p.getDomain().name());
    }
}