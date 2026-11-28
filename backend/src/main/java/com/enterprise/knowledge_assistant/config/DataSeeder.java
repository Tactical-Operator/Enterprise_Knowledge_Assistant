package com.enterprise.knowledge_assistant.config;

import com.enterprise.knowledge_assistant.domain.AppUser;
import com.enterprise.knowledge_assistant.domain.KnowledgeDomain;
import com.enterprise.knowledge_assistant.domain.Role;
import com.enterprise.knowledge_assistant.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

import java.util.Set;

@Component
@RequiredArgsConstructor
public class DataSeeder implements CommandLineRunner {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    @Value("${app.admin.username}")
    private String adminUsername;

    @Value("${app.admin.password}")
    private String adminPassword;

    @Override
    public void run(String... args) {
        if (userRepository.count() > 0) {
            return;
        }

        AppUser admin = new AppUser();
        admin.setUsername(adminUsername);
        admin.setPasswordHash(passwordEncoder.encode(adminPassword));
        admin.setRole(Role.ADMIN);
        admin.setAllowedDomains(Set.of(KnowledgeDomain.values()));
        userRepository.save(admin);

        // Demo employee with HR access only, used to test access control later
        AppUser employee = new AppUser();
        employee.setUsername("employee1");
        employee.setPasswordHash(passwordEncoder.encode("Employee@123"));
        employee.setRole(Role.EMPLOYEE);
        employee.setAllowedDomains(Set.of(KnowledgeDomain.HR));
        userRepository.save(employee);

        System.out.println(">>> Seeded users: " + adminUsername + " (ADMIN) and employee1 (EMPLOYEE, HR only)");
    }
}