package com.verifyflow.service;

import com.verifyflow.dto.TaskDto;
import com.verifyflow.entity.Subject;
import com.verifyflow.entity.Task;
import com.verifyflow.entity.User;
import com.verifyflow.exception.ResourceNotFoundException;
import com.verifyflow.repository.SubjectRepository;
import com.verifyflow.repository.TaskRepository;
import com.verifyflow.repository.UserRepository;
import com.verifyflow.service.impl.TaskServiceImpl;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDateTime;
import java.util.Optional;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class TaskServiceImplTest {

    @Mock TaskRepository taskRepository;
    @Mock UserRepository userRepository;
    @Mock SubjectRepository subjectRepository;

    @InjectMocks TaskServiceImpl service;

    private TaskDto dto;
    private User author;
    private Subject subject;

    @BeforeEach
    void setUp() {
        dto = new TaskDto();
        dto.setTitle("Задание 1");
        dto.setDescription("Описание");
        dto.setDeadline(LocalDateTime.now().plusDays(7));
        dto.setSubjectId(10L);
        author = User.builder().id(1L).username("teacher").build();
        subject = Subject.builder().id(10L).name("Базы данных").build();
    }

    @Test
    void create_authorNotFound_throws() {
        when(userRepository.findById(1L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.create(dto, 1L))
                .isInstanceOf(ResourceNotFoundException.class);

        verify(taskRepository, never()).save(any());
    }

    @Test
    void create_subjectNotFound_throws() {
        when(userRepository.findById(1L)).thenReturn(Optional.of(author));
        when(subjectRepository.findById(10L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.create(dto, 1L))
                .isInstanceOf(ResourceNotFoundException.class);
    }

    @Test
    void create_success_withGivenMaxScore() {
        dto.setMaxScore(50);
        when(userRepository.findById(1L)).thenReturn(Optional.of(author));
        when(subjectRepository.findById(10L)).thenReturn(Optional.of(subject));
        when(taskRepository.save(any(Task.class))).thenAnswer(i -> i.getArgument(0));

        Task task = service.create(dto, 1L);

        assertThat(task.getTitle()).isEqualTo("Задание 1");
        assertThat(task.getMaxScore()).isEqualTo(50);
        assertThat(task.getAuthor()).isSameAs(author);
        assertThat(task.getSubject()).isSameAs(subject);
    }

    @Test
    void create_nullMaxScore_defaultsTo100() {
        dto.setMaxScore(null);
        when(userRepository.findById(1L)).thenReturn(Optional.of(author));
        when(subjectRepository.findById(10L)).thenReturn(Optional.of(subject));
        when(taskRepository.save(any(Task.class))).thenAnswer(i -> i.getArgument(0));

        Task task = service.create(dto, 1L);

        assertThat(task.getMaxScore()).isEqualTo(100);
    }

    @Test
    void update_changesFields() {
        Task existing = Task.builder().id(5L).title("старое").maxScore(100).subject(subject).build();
        when(taskRepository.findByIdWithSubject(5L)).thenReturn(Optional.of(existing));
        when(subjectRepository.findById(10L)).thenReturn(Optional.of(subject));

        dto.setTitle("новое название");
        dto.setMaxScore(80);
        Task result = service.update(5L, dto);

        assertThat(result.getTitle()).isEqualTo("новое название");
        assertThat(result.getMaxScore()).isEqualTo(80);
    }

    @Test
    void update_notFound_throws() {
        when(taskRepository.findByIdWithSubject(5L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.update(5L, dto))
                .isInstanceOf(ResourceNotFoundException.class);
    }

    @Test
    void update_subjectNotFound_throws() {
        Task existing = Task.builder().id(5L).title("старое").build();
        when(taskRepository.findByIdWithSubject(5L)).thenReturn(Optional.of(existing));
        when(subjectRepository.findById(10L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.update(5L, dto))
                .isInstanceOf(ResourceNotFoundException.class);
    }

    @Test
    void delete_existing_deletes() {
        Task existing = Task.builder().id(5L).build();
        when(taskRepository.findByIdWithSubject(5L)).thenReturn(Optional.of(existing));

        service.delete(5L);

        verify(taskRepository).delete(existing);
    }

    @Test
    void delete_notFound_throws() {
        when(taskRepository.findByIdWithSubject(5L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.delete(5L))
                .isInstanceOf(ResourceNotFoundException.class);
    }

    @Test
    void getById_notFound_throws() {
        when(taskRepository.findByIdWithSubject(5L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.getById(5L))
                .isInstanceOf(ResourceNotFoundException.class);
    }
}
