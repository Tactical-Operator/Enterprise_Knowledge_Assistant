package com.enterprise.knowledge_assistant.controller;

import com.enterprise.knowledge_assistant.dto.EmployeeRequest;
import com.enterprise.knowledge_assistant.dto.EmployeeView;
import com.enterprise.knowledge_assistant.dto.ProjectRequest;
import com.enterprise.knowledge_assistant.dto.ProjectView;
import com.enterprise.knowledge_assistant.service.DirectoryAdminService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.*;

import java.util.Map;
import java.util.NoSuchElementException;

@RestController
@RequestMapping("/api/admin/directory")
@RequiredArgsConstructor
public class DirectoryAdminController {

    private final DirectoryAdminService service;

    // ---------- People ----------

    @PostMapping("/employees")
    public EmployeeView createEmployee(@Valid @RequestBody EmployeeRequest request) {
        return EmployeeView.from(service.createEmployee(request), true);
    }

    @PutMapping("/employees/{id}")
    public EmployeeView updateEmployee(@PathVariable Long id, @Valid @RequestBody EmployeeRequest request) {
        return EmployeeView.from(service.updateEmployee(id, request), true);
    }

    @DeleteMapping("/employees/{id}")
    public ResponseEntity<Void> deleteEmployee(@PathVariable Long id) {
        service.deleteEmployee(id);
        return ResponseEntity.noContent().build();
    }

    // ---------- Projects ----------

    @PostMapping("/projects")
    public ProjectView createProject(@Valid @RequestBody ProjectRequest request) {
        return ProjectView.from(service.createProject(request));
    }

    @PutMapping("/projects/{id}")
    public ProjectView updateProject(@PathVariable Long id, @Valid @RequestBody ProjectRequest request) {
        return ProjectView.from(service.updateProject(id, request));
    }

    @DeleteMapping("/projects/{id}")
    public ResponseEntity<Void> deleteProject(@PathVariable Long id) {
        service.deleteProject(id);
        return ResponseEntity.noContent().build();
    }

    // ---------- Errors (clear messages, no internals) ----------

    @ExceptionHandler(IllegalArgumentException.class)
    public ResponseEntity<Map<String, String>> badRequest(IllegalArgumentException e) {
        return ResponseEntity.badRequest().body(Map.of("error", e.getMessage()));
    }

    @ExceptionHandler(NoSuchElementException.class)
    public ResponseEntity<Map<String, String>> notFound(NoSuchElementException e) {
        return ResponseEntity.status(404).body(Map.of("error", e.getMessage()));
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<Map<String, String>> invalid(MethodArgumentNotValidException e) {
        String message = e.getBindingResult().getFieldErrors().stream()
                .findFirst()
                .map(f -> f.getField() + " " + f.getDefaultMessage())
                .orElse("Invalid request");
        return ResponseEntity.badRequest().body(Map.of("error", message));
    }

    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<Map<String, String>> unreadable(HttpMessageNotReadableException e) {
        return ResponseEntity.badRequest().body(Map.of("error", "Invalid request"));
    }

    @ExceptionHandler(DataIntegrityViolationException.class)
    public ResponseEntity<Map<String, String>> conflict(DataIntegrityViolationException e) {
        return ResponseEntity.badRequest().body(Map.of("error", "That record conflicts with an existing one"));
    }
}