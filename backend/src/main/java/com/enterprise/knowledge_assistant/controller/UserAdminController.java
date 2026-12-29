package com.enterprise.knowledge_assistant.controller;

import com.enterprise.knowledge_assistant.domain.AppUser;
import com.enterprise.knowledge_assistant.dto.CreateUserRequest;
import com.enterprise.knowledge_assistant.dto.UpdateUserRequest;
import com.enterprise.knowledge_assistant.dto.UserSummary;
import com.enterprise.knowledge_assistant.service.UserAdminService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;
import java.util.NoSuchElementException;

@RestController
@RequestMapping("/api/admin/users")
@RequiredArgsConstructor
public class UserAdminController {

    private final UserAdminService userAdminService;

    @GetMapping
    public List<UserSummary> list() {
        return userAdminService.list().stream().map(UserSummary::from).toList();
    }

    @PostMapping
    public UserSummary create(@Valid @RequestBody CreateUserRequest request) {
        return UserSummary.from(userAdminService.create(request));
    }

    @PutMapping("/{id}")
    public UserSummary update(@PathVariable Long id,
                              @Valid @RequestBody UpdateUserRequest request,
                              @AuthenticationPrincipal AppUser me) {
        return UserSummary.from(userAdminService.update(id, request, me.getId()));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable Long id, @AuthenticationPrincipal AppUser me) {
        userAdminService.delete(id, me.getId());
        return ResponseEntity.noContent().build();
    }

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
}