package com.enterprise.knowledge_assistant.domain;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.util.EnumSet;
import java.util.HashSet;
import java.util.Set;

@Entity
@Table(name = "users")
@Getter
@Setter
@NoArgsConstructor
public class AppUser {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(unique = true, nullable = false)
    private String username;

    @Column(nullable = false)
    private String passwordHash;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private Role role;

    @ElementCollection(fetch = FetchType.EAGER)
    @Enumerated(EnumType.STRING)
    @CollectionTable(name = "user_domain_access", joinColumns = @JoinColumn(name = "user_id"))
    @Column(name = "domain")
    private Set<KnowledgeDomain> allowedDomains = new HashSet<>();

    /** The domains this user can actually search: their own, plus the company-wide GENERAL one. */
    public Set<KnowledgeDomain> effectiveDomains() {
        Set<KnowledgeDomain> all = EnumSet.noneOf(KnowledgeDomain.class);
        all.addAll(allowedDomains);
        all.add(KnowledgeDomain.GENERAL);
        return all;
    }
}