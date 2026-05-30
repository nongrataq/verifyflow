package com.verifyflow.service;

import com.verifyflow.dto.RegistrationDto;
import com.verifyflow.dto.StudentErrorStatsDto;
import com.verifyflow.entity.User;

import java.util.List;

public interface UserService {
    User register(RegistrationDto dto, String roleName);
    User getById(Long id);
    User getByUsername(String username);
    List<User> findAll();
    List<User> findAllWithGroup();
    List<User> findStudents();
    List<User> findTeachers();
    List<StudentErrorStatsDto> findStudentsWithHighErrorRate(double threshold);
    void assignGroup(Long userId, Long groupId);
}
