package com.enterprise.knowledge_assistant.service;

import com.enterprise.knowledge_assistant.domain.Employee;
import com.enterprise.knowledge_assistant.domain.Project;
import com.enterprise.knowledge_assistant.dto.EmployeeRequest;
import com.enterprise.knowledge_assistant.dto.ProjectRequest;
import com.enterprise.knowledge_assistant.repository.EmployeeRepository;
import com.enterprise.knowledge_assistant.repository.ProjectRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Locale;
import java.util.NoSuchElementException;

@Service
@RequiredArgsConstructor
public class DirectoryAdminService {

    private final EmployeeRepository employeeRepository;
    private final ProjectRepository projectRepository;

    // ---------- People ----------

    @Transactional
    public Employee createEmployee(EmployeeRequest req) {
        String email = req.email().trim().toLowerCase(Locale.ROOT);
        if (employeeRepository.findByEmailIgnoreCase(email).isPresent()) {
            throw new IllegalArgumentException("An employee with that email already exists");
        }
        Employee e = new Employee();
        applyEmployee(e, req, email);
        return employeeRepository.save(e);
    }

    @Transactional
    public Employee updateEmployee(Long id, EmployeeRequest req) {
        Employee e = employeeRepository.findById(id)
                .orElseThrow(() -> new NoSuchElementException("Employee not found"));
        String email = req.email().trim().toLowerCase(Locale.ROOT);
        employeeRepository.findByEmailIgnoreCase(email)
                .filter(other -> !other.getId().equals(id))
                .ifPresent(other -> {
                    throw new IllegalArgumentException("Another employee already uses that email");
                });
        applyEmployee(e, req, email);
        return employeeRepository.save(e);
    }

    @Transactional
    public void deleteEmployee(Long id) {
        if (!employeeRepository.existsById(id)) {
            throw new NoSuchElementException("Employee not found");
        }
        employeeRepository.deleteById(id);
    }

    // ---------- Projects ----------

    @Transactional
    public Project createProject(ProjectRequest req) {
        String code = req.code().trim().toUpperCase(Locale.ROOT);
        if (projectRepository.findByCodeIgnoreCase(code).isPresent()) {
            throw new IllegalArgumentException("A project with that code already exists");
        }
        Project p = new Project();
        applyProject(p, req, code);
        return projectRepository.save(p);
    }

    @Transactional
    public Project updateProject(Long id, ProjectRequest req) {
        Project p = projectRepository.findById(id)
                .orElseThrow(() -> new NoSuchElementException("Project not found"));
        String code = req.code().trim().toUpperCase(Locale.ROOT);
        projectRepository.findByCodeIgnoreCase(code)
                .filter(other -> !other.getId().equals(id))
                .ifPresent(other -> {
                    throw new IllegalArgumentException("Another project already uses that code");
                });
        applyProject(p, req, code);
        return projectRepository.save(p);
    }

    @Transactional
    public void deleteProject(Long id) {
        if (!projectRepository.existsById(id)) {
            throw new NoSuchElementException("Project not found");
        }
        projectRepository.deleteById(id);
    }

    // ---------- helpers ----------

    private void applyEmployee(Employee e, EmployeeRequest req, String email) {
        e.setFullName(req.fullName().trim());
        e.setEmail(email);
        e.setJobTitle(blankToNull(req.jobTitle()));
        e.setDepartment(blankToNull(req.department()));
        e.setLocation(blankToNull(req.location()));
        e.setPhone(blankToNull(req.phone()));
    }

    private void applyProject(Project p, ProjectRequest req, String code) {
        p.setCode(code);
        p.setName(req.name().trim());
        p.setDescription(blankToNull(req.description()));
        p.setStatus(blankToNull(req.status()));
        p.setOwnerName(blankToNull(req.ownerName()));
        p.setDomain(req.domain());
    }

    private String blankToNull(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }
}