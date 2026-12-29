package com.enterprise.knowledge_assistant.controller;

import com.enterprise.knowledge_assistant.domain.AppUser;
import com.enterprise.knowledge_assistant.domain.KnowledgeDomain;
import com.enterprise.knowledge_assistant.dto.EmployeeView;
import com.enterprise.knowledge_assistant.dto.ProjectView;
import com.enterprise.knowledge_assistant.repository.EmployeeRepository;
import com.enterprise.knowledge_assistant.repository.ProjectRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/directory")
@RequiredArgsConstructor
public class DirectoryController {

    private static final int LIMIT = 25;

    private final EmployeeRepository employeeRepository;
    private final ProjectRepository projectRepository;

    @GetMapping("/employees")
    public List<EmployeeView> employees(@RequestParam(defaultValue = "") String q,
                                        @AuthenticationPrincipal AppUser user) {
        // Phone numbers are personal data: only HR (and admins, who have every domain) see them
        boolean canSeePhone = user.effectiveDomains().contains(KnowledgeDomain.HR);

        return employeeRepository.search(clean(q), PageRequest.of(0, LIMIT)).stream()
                .map(e -> EmployeeView.from(e, canSeePhone))
                .toList();
    }

    @GetMapping("/projects")
    public List<ProjectView> projects(@RequestParam(defaultValue = "") String q,
                                      @AuthenticationPrincipal AppUser user) {
        return projectRepository
                .search(clean(q), user.effectiveDomains(), PageRequest.of(0, LIMIT)).stream()
                .map(ProjectView::from)
                .toList();
    }

    /** Remove characters that act as wildcards in a LIKE search. */
    private String clean(String q) {
        return q == null ? "" : q.replaceAll("[%_\\\\]", "").trim();
    }
}