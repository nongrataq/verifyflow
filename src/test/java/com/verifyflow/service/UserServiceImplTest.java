package com.verifyflow.service;

import com.verifyflow.dto.RegistrationDto;
import com.verifyflow.entity.Role;
import com.verifyflow.entity.User;
import com.verifyflow.exception.BusinessException;
import com.verifyflow.repository.GroupRepository;
import com.verifyflow.repository.RoleRepository;
import com.verifyflow.repository.UserRepository;
import com.verifyflow.service.impl.UserServiceImpl;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.Optional;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class UserServiceImplTest {

    @Mock UserRepository userRepository;
    @Mock RoleRepository roleRepository;
    @Mock GroupRepository groupRepository;
    @Mock PasswordEncoder passwordEncoder;

    @InjectMocks UserServiceImpl userService;

    private RegistrationDto dto;

    @BeforeEach
    void setUp() {
        dto = new RegistrationDto();
        dto.setUsername("newuser");
        dto.setEmail("new@test.local");
        dto.setPassword("password");
        dto.setFirstName("Иван");
        dto.setLastName("Иванов");
    }

    @Test
    void register_success() {
        when(userRepository.existsByUsername("newuser")).thenReturn(false);
        when(userRepository.existsByEmail("new@test.local")).thenReturn(false);
        when(roleRepository.findByName(Role.ROLE_STUDENT))
                .thenReturn(Optional.of(Role.builder().id(1L).name(Role.ROLE_STUDENT).build()));
        when(passwordEncoder.encode("password")).thenReturn("encoded");
        when(userRepository.save(any(User.class))).thenAnswer(i -> i.getArgument(0));

        User result = userService.register(dto, Role.ROLE_STUDENT);

        assertThat(result.getUsername()).isEqualTo("newuser");
        assertThat(result.getEmail()).isEqualTo("new@test.local");
        assertThat(result.getPasswordHash()).isEqualTo("encoded");
        assertThat(result.getRoles()).hasSize(1);
        verify(userRepository).save(any(User.class));
    }

    @Test
    void register_usernameTaken_throws() {
        when(userRepository.existsByUsername("newuser")).thenReturn(true);

        assertThatThrownBy(() -> userService.register(dto, Role.ROLE_STUDENT))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("уже занят");

        verify(userRepository, never()).save(any());
    }

    @Test
    void register_emailTaken_throws() {
        when(userRepository.existsByUsername("newuser")).thenReturn(false);
        when(userRepository.existsByEmail("new@test.local")).thenReturn(true);

        assertThatThrownBy(() -> userService.register(dto, Role.ROLE_STUDENT))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("зарегистрирован");
    }

    @Test
    void register_roleNotFound_throws() {
        when(userRepository.existsByUsername(any())).thenReturn(false);
        when(userRepository.existsByEmail(any())).thenReturn(false);
        when(roleRepository.findByName(any())).thenReturn(Optional.empty());

        assertThatThrownBy(() -> userService.register(dto, "ROLE_UNKNOWN"))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("Роль не найдена");
    }
}
