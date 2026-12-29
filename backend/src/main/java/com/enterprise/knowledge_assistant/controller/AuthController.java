package com.enterprise.knowledge_assistant.controller;

import com.enterprise.knowledge_assistant.domain.AppUser;
import com.enterprise.knowledge_assistant.dto.LoginRequest;
import com.enterprise.knowledge_assistant.dto.LoginResponse;
import com.enterprise.knowledge_assistant.repository.UserRepository;
import com.enterprise.knowledge_assistant.security.JwtService;
import com.enterprise.knowledge_assistant.service.LoginAttemptService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.bind.annotation.*;

import java.util.Locale;
import java.util.Map;
import java.util.Optional;

@RestController
@RequestMapping("/api/auth")
@RequiredArgsConstructor
public class AuthController {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;
    private final LoginAttemptService loginAttempts;

    @PostMapping("/login")
    public ResponseEntity<?> login(@Valid @RequestBody LoginRequest request, HttpServletRequest http) {
        String username = request.username().trim();
        // Throttle per client address + username (the address is not taken from forwarded headers)
        String key = http.getRemoteAddr() + "|" + username.toLowerCase(Locale.ROOT);

        long wait = loginAttempts.retryAfterSeconds(key);
        if (wait > 0) {
            long minutes = (wait + 59) / 60;
            return ResponseEntity.status(429)
                    .header("Retry-After", String.valueOf(wait))
                    .body(Map.of("error", "Too many failed attempts. Try again in " + minutes + " minute(s)."));
        }

        Optional<AppUser> match = userRepository.findByUsername(username)
                .filter(u -> passwordEncoder.matches(request.password(), u.getPasswordHash()));

        if (match.isEmpty()) {
            loginAttempts.recordFailure(key);
            return ResponseEntity.status(401).body(Map.of("error", "Invalid username or password"));
        }

        loginAttempts.recordSuccess(key);
        AppUser u = match.get();
        return ResponseEntity.ok(new LoginResponse(
                jwtService.generateToken(u),
                u.getUsername(),
                u.getRole().name(),
                u.effectiveDomains()));
    }

    @GetMapping("/me")
    public Map<String, Object> me(@AuthenticationPrincipal AppUser user) {
        return Map.of(
                "username", user.getUsername(),
                "role", user.getRole().name(),
                "domains", user.effectiveDomains());
    }
}