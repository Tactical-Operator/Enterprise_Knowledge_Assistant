package com.enterprise.knowledge_assistant.config;

import com.enterprise.knowledge_assistant.domain.AppUser;
import com.enterprise.knowledge_assistant.domain.KnowledgeDomain;
import com.enterprise.knowledge_assistant.domain.Role;
import com.enterprise.knowledge_assistant.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

import java.security.SecureRandom;
import java.util.Set;

@Slf4j
@Component
@RequiredArgsConstructor
public class DataSeeder implements CommandLineRunner {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    @Value("${app.admin.username}")
    private String adminUsername;

    @Value("${app.admin.password:}")
    private String adminPassword;

    @Value("${app.seed.demo-user:false}")
    private boolean seedDemoUser;

    @Override
    public void run(String... args) {
        if (userRepository.count() > 0) {
            return;
        }

        String password = adminPassword;
        boolean generated = false;
        if (password == null || password.isBlank()) {
            password = randomPassword();
            generated = true;
        }

        AppUser admin = new AppUser();
        admin.setUsername(adminUsername);
        admin.setPasswordHash(passwordEncoder.encode(password));
        admin.setRole(Role.ADMIN);
        admin.setAllowedDomains(Set.of(KnowledgeDomain.values()));
        userRepository.save(admin);

        if (generated) {
            log.warn(">>> No ADMIN_PASSWORD set. Generated password for '{}' (shown once): {}", adminUsername, password);
        } else {
            log.info(">>> Seeded admin user '{}'", adminUsername);
        }

        if (seedDemoUser) {
            AppUser employee = new AppUser();
            employee.setUsername("employee1");
            employee.setPasswordHash(passwordEncoder.encode("Employee@123"));
            employee.setRole(Role.EMPLOYEE);
            employee.setAllowedDomains(Set.of(KnowledgeDomain.HR));
            userRepository.save(employee);
            log.info(">>> Seeded demo user 'employee1' (HR). Demo only: do not enable this in production.");
        }
    }

    private static String randomPassword() {
        String chars = "ABCDEFGHJKLMNPQRSTUVWXYZabcdefghijkmnpqrstuvwxyz23456789";
        SecureRandom random = new SecureRandom();
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < 16; i++) {
            sb.append(chars.charAt(random.nextInt(chars.length())));
        }
        return sb.toString();
    }
}