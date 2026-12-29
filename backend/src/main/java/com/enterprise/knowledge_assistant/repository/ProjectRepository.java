package com.enterprise.knowledge_assistant.repository;

import com.enterprise.knowledge_assistant.domain.KnowledgeDomain;
import com.enterprise.knowledge_assistant.domain.Project;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface ProjectRepository extends JpaRepository<Project, Long> {

    Optional<Project> findByCodeIgnoreCase(String code);

    // The domain check is part of the query, so hidden projects are never loaded at all
    @Query("""
            select p from Project p
            where p.domain in :domains
              and (   lower(p.code)      like lower(concat('%', :q, '%'))
                   or lower(p.name)      like lower(concat('%', :q, '%'))
                   or lower(p.ownerName) like lower(concat('%', :q, '%'))
                   or lower(p.status)    like lower(concat('%', :q, '%')))
            order by p.code
            """)
    List<Project> search(@Param("q") String q,
                         @Param("domains") Collection<KnowledgeDomain> domains,
                         Pageable pageable);
}