package com.enterprise.knowledge_assistant.service;

import com.enterprise.knowledge_assistant.domain.AppUser;
import com.enterprise.knowledge_assistant.domain.KnowledgeDomain;
import com.enterprise.knowledge_assistant.domain.Role;
import com.enterprise.knowledge_assistant.dto.CreateUserRequest;
import com.enterprise.knowledge_assistant.dto.UpdateUserRequest;
import com.enterprise.knowledge_assistant.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Sort;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.EnumSet;
import java.util.HashSet;
import java.util.List;
import java.util.NoSuchElementException;
import java.util.Set;

@Service
@RequiredArgsConstructor
public class UserAdminService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    public List<AppUser> list() {
        return userRepository.findAll(Sort.by("username"));
    }

    @Transactional
    public AppUser create(CreateUserRequest req) {
        String username = req.username().trim();
        if (userRepository.findByUsername(username).isPresent()) {
            throw new IllegalArgumentException("That username is already taken");
        }

        AppUser user = new AppUser();
        user.setUsername(username);
        user.setPasswordHash(passwordEncoder.encode(req.password()));
        user.setRole(req.role());
        user.setAllowedDomains(normalize(req.role(), req.domains()));
        return userRepository.save(user);
    }

    @Transactional
    public AppUser update(Long id, UpdateUserRequest req, Long currentUserId) {
        AppUser user = userRepository.findById(id)
                .orElseThrow(() -> new NoSuchElementException("User not found"));

        if (req.role() != null && req.role() != user.getRole()) {
            if (user.getId().equals(currentUserId)) {
                throw new IllegalArgumentException("You cannot change your own role");
            }
            user.setRole(req.role());
        }

        if (req.domains() != null || user.getRole() == Role.ADMIN) {
            Set<KnowledgeDomain> requested =
                    req.domains() != null ? req.domains() : user.getAllowedDomains();
            user.setAllowedDomains(normalize(user.getRole(), requested));
        }

        if (req.password() != null && !req.password().isBlank()) {
            user.setPasswordHash(passwordEncoder.encode(req.password()));
        }
        return userRepository.save(user);
    }

    @Transactional
    public void delete(Long id, Long currentUserId) {
        if (id.equals(currentUserId)) {
            throw new IllegalArgumentException("You cannot delete your own account");
        }
        if (!userRepository.existsById(id)) {
            throw new NoSuchElementException("User not found");
        }
        userRepository.deleteById(id);
    }

    /** Admins get every department. GENERAL is never stored, because everyone has it automatically. */
    private Set<KnowledgeDomain> normalize(Role role, Set<KnowledgeDomain> requested) {
        Set<KnowledgeDomain> result = new HashSet<>();
        if (role == Role.ADMIN) {
            result.addAll(EnumSet.allOf(KnowledgeDomain.class));
        } else if (requested != null) {
            result.addAll(requested);
        }
        result.remove(KnowledgeDomain.GENERAL);
        return result;
    }
}