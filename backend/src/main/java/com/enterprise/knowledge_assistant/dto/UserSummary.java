package com.enterprise.knowledge_assistant.dto;

import com.enterprise.knowledge_assistant.domain.AppUser;
import com.enterprise.knowledge_assistant.domain.KnowledgeDomain;

import java.util.Set;
import java.util.TreeSet;

public record UserSummary(Long id, String username, String role, Set<KnowledgeDomain> domains) {

    public static UserSummary from(AppUser u) {
        return new UserSummary(u.getId(), u.getUsername(), u.getRole().name(),
                new TreeSet<>(u.getAllowedDomains()));
    }
}