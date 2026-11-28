package com.enterprise.knowledge_assistant.repository;

import com.enterprise.knowledge_assistant.domain.DocumentRecord;
import org.springframework.data.jpa.repository.JpaRepository;

public interface DocumentRepository extends JpaRepository<DocumentRecord, Long> {
}