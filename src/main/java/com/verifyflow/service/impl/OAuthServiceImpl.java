package com.verifyflow.service.impl;

import com.verifyflow.entity.Role;
import com.verifyflow.entity.User;
import com.verifyflow.exception.BusinessException;
import com.verifyflow.repository.RoleRepository;
import com.verifyflow.repository.UserRepository;
import com.verifyflow.service.AuditService;
import com.verifyflow.service.OAuthService;
import com.verifyflow.util.oauth.GitHubProfile;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
@Transactional
public class OAuthServiceImpl implements OAuthService {

    private static final String PROVIDER = "github";

    private final UserRepository userRepository;
    private final RoleRepository roleRepository;
    private final PasswordEncoder passwordEncoder;
    private final AuditService auditService;

    @Override
    public User findOrCreateFromGitHub(GitHubProfile profile) {
        if (profile == null || profile.getId() == null) {
            throw new BusinessException("GitHub не вернул данные профиля");
        }

        var existing = userRepository.findByAuthProviderAndProviderId(PROVIDER, profile.getId());
        if (existing.isPresent()) {
            return existing.get();
        }

        if (profile.getEmail() != null) {
            var byEmail = userRepository.findByUsernameOrEmail(profile.getEmail(), profile.getEmail());
            if (byEmail.isPresent()) {
                User user = byEmail.get();
                user.setAuthProvider(PROVIDER);
                user.setProviderId(profile.getId());
                log.info("Привязали GitHub к существующему пользователю id={}", user.getId());
                return user;
            }
        }

        Role studentRole = roleRepository.findByName("ROLE_STUDENT")
                .orElseThrow(() -> new BusinessException("Роль ROLE_STUDENT не найдена"));
        Set<Role> roles = new HashSet<>();
        roles.add(studentRole);

        String username = uniqueUsername(profile.getLogin());
        String email = profile.getEmail() != null
                ? profile.getEmail().toLowerCase()
                : username + "@github.local";

        String firstName = null;
        String lastName = null;
        if (profile.getName() != null && !profile.getName().isBlank()) {
            String[] parts = profile.getName().trim().split("\\s+", 2);
            firstName = parts[0];
            if (parts.length > 1) lastName = parts[1];
        }

        User user = User.builder()
                .username(username)
                .email(email)
                .passwordHash(passwordEncoder.encode(UUID.randomUUID().toString()))
                .firstName(firstName)
                .lastName(lastName)
                .enabled(true)
                .roles(roles)
                .authProvider(PROVIDER)
                .providerId(profile.getId())
                .build();

        User saved = userRepository.save(user);
        log.info("Создан пользователь через GitHub: id={} username={}", saved.getId(), saved.getUsername());
        auditService.record("OAUTH_SIGNUP", saved.getId(), saved.getUsername(), "Регистрация через GitHub");
        return saved;
    }

    private String uniqueUsername(String login) {
        String base = (login == null || login.isBlank()) ? "gh_user" : login.trim();
        String candidate = base;
        int i = 1;
        while (userRepository.findByUsername(candidate).isPresent()) {
            candidate = base + "_" + i++;
        }
        return candidate;
    }
}
