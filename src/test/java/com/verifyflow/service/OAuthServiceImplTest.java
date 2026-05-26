package com.verifyflow.service;

import com.verifyflow.entity.Role;
import com.verifyflow.entity.User;
import com.verifyflow.exception.BusinessException;
import com.verifyflow.repository.RoleRepository;
import com.verifyflow.repository.UserRepository;
import com.verifyflow.service.impl.OAuthServiceImpl;
import com.verifyflow.util.oauth.GitHubProfile;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.Optional;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class OAuthServiceImplTest {

    @Mock UserRepository userRepository;
    @Mock RoleRepository roleRepository;
    @Mock PasswordEncoder passwordEncoder;
    @Mock AuditService auditService;

    @InjectMocks OAuthServiceImpl service;

    private GitHubProfile profile;

    @BeforeEach
    void setUp() {
        profile = GitHubProfile.builder()
                .id("99001")
                .login("said")
                .name("Said Ivanov")
                .email("said@example.com")
                .build();
        when(passwordEncoder.encode(anyString())).thenReturn("hashed");
        when(roleRepository.findByName("ROLE_STUDENT"))
                .thenReturn(Optional.of(Role.builder().id(1L).name("ROLE_STUDENT").build()));
        when(userRepository.save(any(User.class))).thenAnswer(i -> i.getArgument(0));
    }

    @Test
    void nullProfile_throws() {
        assertThatThrownBy(() -> service.findOrCreateFromGitHub(null))
                .isInstanceOf(BusinessException.class);
    }

    @Test
    void profileWithoutId_throws() {
        assertThatThrownBy(() -> service.findOrCreateFromGitHub(GitHubProfile.builder().login("x").build()))
                .isInstanceOf(BusinessException.class);
    }

    @Test
    void existingByProviderId_returnsSameUser() {
        User existing = User.builder().id(7L).username("said").build();
        when(userRepository.findByAuthProviderAndProviderId("github", "99001"))
                .thenReturn(Optional.of(existing));

        User result = service.findOrCreateFromGitHub(profile);

        assertThat(result).isSameAs(existing);
        verify(userRepository, never()).save(any());
    }

    @Test
    void existingByEmail_linksGitHubAndReturns() {
        when(userRepository.findByAuthProviderAndProviderId("github", "99001")).thenReturn(Optional.empty());
        User byEmail = User.builder().id(3L).username("said").email("said@example.com").build();
        when(userRepository.findByUsernameOrEmail("said@example.com", "said@example.com"))
                .thenReturn(Optional.of(byEmail));

        User result = service.findOrCreateFromGitHub(profile);

        assertThat(result).isSameAs(byEmail);
        assertThat(result.getAuthProvider()).isEqualTo("github");
        assertThat(result.getProviderId()).isEqualTo("99001");
    }

    @Test
    void newUser_createdWithStudentRoleAndParsedName() {
        when(userRepository.findByAuthProviderAndProviderId("github", "99001")).thenReturn(Optional.empty());
        when(userRepository.findByUsernameOrEmail(anyString(), anyString())).thenReturn(Optional.empty());
        when(userRepository.findByUsername("said")).thenReturn(Optional.empty());

        User result = service.findOrCreateFromGitHub(profile);

        assertThat(result.getUsername()).isEqualTo("said");
        assertThat(result.getEmail()).isEqualTo("said@example.com");
        assertThat(result.getFirstName()).isEqualTo("Said");
        assertThat(result.getLastName()).isEqualTo("Ivanov");
        assertThat(result.getAuthProvider()).isEqualTo("github");
        assertThat(result.getRoles()).extracting(Role::getName).containsExactly("ROLE_STUDENT");
        verify(auditService).record(eq("OAUTH_SIGNUP"), any(), eq("said"), anyString());
    }

    @Test
    void newUser_withoutEmail_generatesLocalEmail() {
        profile.setEmail(null);
        when(userRepository.findByAuthProviderAndProviderId("github", "99001")).thenReturn(Optional.empty());
        when(userRepository.findByUsername("said")).thenReturn(Optional.empty());

        User result = service.findOrCreateFromGitHub(profile);

        assertThat(result.getEmail()).isEqualTo("said@github.local");
    }

    @Test
    void newUser_whenUsernameTaken_appendsSuffix() {
        when(userRepository.findByAuthProviderAndProviderId("github", "99001")).thenReturn(Optional.empty());
        when(userRepository.findByUsernameOrEmail(anyString(), anyString())).thenReturn(Optional.empty());
        when(userRepository.findByUsername("said")).thenReturn(Optional.of(new User()));
        when(userRepository.findByUsername("said_1")).thenReturn(Optional.empty());

        User result = service.findOrCreateFromGitHub(profile);

        assertThat(result.getUsername()).isEqualTo("said_1");
    }

    @Test
    void roleMissing_throws() {
        when(userRepository.findByAuthProviderAndProviderId("github", "99001")).thenReturn(Optional.empty());
        when(userRepository.findByUsernameOrEmail(anyString(), anyString())).thenReturn(Optional.empty());
        when(userRepository.findByUsername(anyString())).thenReturn(Optional.empty());
        when(roleRepository.findByName("ROLE_STUDENT")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.findOrCreateFromGitHub(profile))
                .isInstanceOf(BusinessException.class);
    }
}
