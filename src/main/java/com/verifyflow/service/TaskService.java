package com.verifyflow.service;

import com.verifyflow.dto.TaskDto;
import com.verifyflow.entity.Task;
import org.springframework.data.jpa.repository.EntityGraph;

import java.util.List;

public interface TaskService {
    Task create(TaskDto dto, Long authorId);
    Task update(Long id, TaskDto dto);
    void delete(Long id);
    Task getById(Long id);
    List<Task> findByAuthor(Long authorId);
    List<Task> findAvailableForStudent(Long studentId);
    List<Task> findAll();
}
