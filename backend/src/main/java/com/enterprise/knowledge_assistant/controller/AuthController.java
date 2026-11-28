package com.enterprise.knowledge_assistant.controller;

import com.enterprise.knowledge_assistant.domain.AppUser;
import com.enterprise.knowledge_assistant.dto.LoginRequest;
import com.enterprise.knowledge_assistant.dto.LoginResponse;
import com.enterprise.knowledge_assistant.repository.UserRepository;
import com.enterprise.knowledge_assistant.security.JwtService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/auth")
@RequiredArgsConstructor
public class AuthController {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;

    @PostMapping("/login")
    public ResponseEntity<?> login(@Valid @RequestBody LoginRequest request) {
        return userRepository.findByUsername(request.username())
                .filter(u -> passwordEncoder.matches(request.password(), u.getPasswordHash()))
                .<ResponseEntity<?>>map(u -> ResponseEntity.ok(new LoginResponse(
                        jwtService.generateToken(u),
                        u.getUsername(),
                        u.getRole().name(),
                        u.getAllowedDomains())))
                .orElseGet(() -> ResponseEntity.status(401)
                        .body(Map.of("error", "Invalid username or password")));
    }

    @GetMapping("/me")
    public Map<String, Object> me(@AuthenticationPrincipal AppUser user) {
        return Map.of(
                "username", user.getUsername(),
                "role", user.getRole().name(),
                "domains", user.getAllowedDomains());
    }
}