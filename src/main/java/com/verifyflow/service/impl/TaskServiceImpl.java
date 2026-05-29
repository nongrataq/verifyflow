package com.verifyflow.service.impl;

import com.verifyflow.dto.TaskDto;
import com.verifyflow.entity.Subject;
import com.verifyflow.entity.Task;
import com.verifyflow.entity.User;
import com.verifyflow.exception.ResourceNotFoundException;
import com.verifyflow.repository.SubjectRepository;
import com.verifyflow.repository.TaskRepository;
import com.verifyflow.repository.UserRepository;
import com.verifyflow.service.TaskService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Slf4j
@Service
@RequiredArgsConstructor
@Transactional
public class TaskServiceImpl implements TaskService {

    private final TaskRepository taskRepository;
    private final UserRepository userRepository;
    private final SubjectRepository subjectRepository;

    @Override
    public Task create(TaskDto dto, Long authorId) {
        User author = userRepository.findById(authorId)
                .orElseThrow(() -> ResourceNotFoundException.of("User", authorId));
        Subject subject = subjectRepository.findById(dto.getSubjectId())
                .orElseThrow(() -> ResourceNotFoundException.of("Subject", dto.getSubjectId()));

        Task task = Task.builder()
                .title(dto.getTitle())
                .description(dto.getDescription())
                .deadline(dto.getDeadline())
                .maxScore(dto.getMaxScore() == null ? 100 : dto.getMaxScore())
                .author(author)
                .subject(subject)
                .build();

        Task saved = taskRepository.save(task);
        log.info("Создано задание id={} author={}", saved.getId(), author.getUsername());
        return saved;
    }

    @Override
    public Task update(Long id, TaskDto dto) {
        Task task = getById(id);
        task.setTitle(dto.getTitle());
        task.setDescription(dto.getDescription());
        task.setDeadline(dto.getDeadline());
        if (dto.getMaxScore() != null) task.setMaxScore(dto.getMaxScore());
        if (dto.getSubjectId() != null) {
            Subject s = subjectRepository.findById(dto.getSubjectId())
                    .orElseThrow(() -> ResourceNotFoundException.of("Subject", dto.getSubjectId()));
            task.setSubject(s);
        }
        return task;
    }

    @Override
    public void delete(Long id) {
        Task task = getById(id);
        taskRepository.delete(task);
    }

    @Override
    @Transactional(readOnly = true)
    public Task getById(Long id) {
        return taskRepository.findByIdWithSubject(id)
                .orElseThrow(() -> ResourceNotFoundException.of("Task", id));
    }

    @Override
    @Transactional(readOnly = true)
    public List<Task> findByAuthor(Long authorId) {
        return taskRepository.findByAuthorId(authorId);
    }

    @Override
    @Transactional(readOnly = true)
    public List<Task> findAvailableForStudent(Long studentId) {
        return taskRepository.findTasksAvailableToUser(studentId);
    }

    @Override
    @Transactional(readOnly = true)
    public List<Task> findAll() {
        return taskRepository.findAll();
    }
}
