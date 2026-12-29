package com.enterprise.knowledge_assistant.domain;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(name = "projects")
@Getter
@Setter
@NoArgsConstructor
public class Project {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(unique = true, nullable = false)
    private String code;

    @Column(nullable = false)
    private String name;

    @Column(length = 1000)
    private String description;

    private String status;
    private String ownerName;

    /** Who may see this project: only users who have access to this domain. */
    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private KnowledgeDomain domain;
}