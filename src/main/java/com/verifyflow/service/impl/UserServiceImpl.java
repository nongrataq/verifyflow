package com.verifyflow.service.impl;

import com.verifyflow.dto.RegistrationDto;
import com.verifyflow.dto.StudentErrorStatsDto;
import com.verifyflow.entity.Group;
import com.verifyflow.entity.Role;
import com.verifyflow.entity.User;
import com.verifyflow.exception.BusinessException;
import com.verifyflow.exception.ResourceNotFoundException;
import com.verifyflow.repository.GroupRepository;
import com.verifyflow.repository.RoleRepository;
import com.verifyflow.repository.UserRepository;
import com.verifyflow.service.AuditService;
import com.verifyflow.service.UserService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

@Slf4j
@Service
@RequiredArgsConstructor
@Transactional
public class UserServiceImpl implements UserService {

    private final UserRepository userRepository;
    private final RoleRepository roleRepository;
    private final GroupRepository groupRepository;
    private final PasswordEncoder passwordEncoder;
    private final AuditService auditService;

    @Override
    public User register(RegistrationDto dto, String roleName) {
        if (userRepository.existsByUsername(dto.getUsername())) {
            throw new BusinessException("Логин '" + dto.getUsername() + "' уже занят");
        }
        if (userRepository.existsByEmail(dto.getEmail())) {
            throw new BusinessException("Email '" + dto.getEmail() + "' уже зарегистрирован");
        }
        Role role = roleRepository.findByName(roleName)
                .orElseThrow(() -> new BusinessException("Роль не найдена: " + roleName));

        Set<Role> roles = new HashSet<>();
        roles.add(role);

        Group group = null;
        if (dto.getGroupId() != null) {
            group = groupRepository.findById(dto.getGroupId())
                    .orElseThrow(() -> ResourceNotFoundException.of("Group", dto.getGroupId()));
        }

        User user = User.builder()
                .username(dto.getUsername().trim())
                .email(dto.getEmail().trim().toLowerCase())
                .passwordHash(passwordEncoder.encode(dto.getPassword()))
                .firstName(dto.getFirstName())
                .lastName(dto.getLastName())
                .enabled(true)
                .roles(roles)
                .group(group)
                .build();

        User saved = userRepository.save(user);
        log.info("Зарегистрирован пользователь id={} username={} role={}", saved.getId(), saved.getUsername(), roleName);
        return saved;
    }

    @Override
    @Transactional(readOnly = true)
    public User getById(Long id) {
        return userRepository.findByIdWithDetails(id)
                .orElseThrow(() -> ResourceNotFoundException.of("User", id));
    }

    @Override
    @Transactional(readOnly = true)
    public User getByUsername(String username) {
        return userRepository.findByUsername(username)
                .orElseThrow(() -> new ResourceNotFoundException("Пользователь не найден: " + username));
    }

    @Override
    @Transactional(readOnly = true)
    public List<User> findAll() {
        return userRepository.findAll();
    }

    @Override
    @Transactional(readOnly = true)
    public List<User> findAllWithGroup() {
        return userRepository.findAllWithGroup();
    }

    @Override
    @Transactional(readOnly = true)
    public List<User> findStudents() {
        return userRepository.findAllByRoleName(Role.ROLE_STUDENT);
    }

    @Override
    @Transactional(readOnly = true)
    public List<User> findTeachers() {
        return userRepository.findAllByRoleName(Role.ROLE_TEACHER);
    }

    @Override
    @Transactional(readOnly = true)
    public List<StudentErrorStatsDto> findStudentsWithHighErrorRate(double threshold) {
        return userRepository.findStudentsWithAvgSpellingErrorsAbove(threshold);
    }

    @Override
    public void assignGroup(Long userId, Long groupId) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> ResourceNotFoundException.of("User", userId));

        Group group = null;
        if (groupId != null) {
            group = groupRepository.findById(groupId)
                    .orElseThrow(() -> ResourceNotFoundException.of("Group", groupId));
        }

        user.setGroup(group);
        userRepository.save(user);

        auditService.record("GROUP_ASSIGNED", user.getId(), user.getUsername(),
                group != null ? "Назначена группа " + group.getName() : "Группа снята");
        log.info("Пользователю id={} назначена группа id={}", userId, groupId);
    }
}
