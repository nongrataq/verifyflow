package com.verifyflow.service;

import com.verifyflow.entity.Submission;
import com.verifyflow.entity.Task;
import com.verifyflow.entity.User;
import com.verifyflow.exception.BusinessException;
import com.verifyflow.exception.ResourceNotFoundException;
import com.verifyflow.repository.SubmissionRepository;
import com.verifyflow.repository.TaskRepository;
import com.verifyflow.repository.UserRepository;
import com.verifyflow.service.impl.SubmissionServiceImpl;
import com.verifyflow.util.api.CheckSummary;
import com.verifyflow.util.api.LanguageToolClient;
import com.verifyflow.util.extractor.TextExtractorRegistry;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.web.multipart.MultipartFile;

import java.io.InputStream;
import java.util.Optional;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class SubmissionServiceImplTest {

    @Mock SubmissionRepository submissionRepository;
    @Mock TaskRepository taskRepository;
    @Mock UserRepository userRepository;
    @Mock FileStorageService fileStorage;
    @Mock TextExtractorRegistry extractorRegistry;
    @Mock LanguageToolClient languageToolClient;
    @Mock com.verifyflow.service.AuditService auditService;

    @InjectMocks SubmissionServiceImpl service;

    private Task task;
    private User student;

    @BeforeEach
    void setUp() {
        task = Task.builder().id(1L).title("Лаба 1").maxScore(100).build();
        student = User.builder().id(2L).username("student").build();
        when(submissionRepository.save(any(Submission.class))).thenAnswer(i -> i.getArgument(0));
    }

    private MockMultipartFile txt(String name, String content) {
        return new MockMultipartFile("files", name, "text/plain", content.getBytes());
    }

    @Test
    void upload_noFiles_throws() {
        assertThatThrownBy(() -> service.upload(1L, 2L, "note", new MultipartFile[0]))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("Не приложен");

        assertThatThrownBy(() -> service.upload(1L, 2L, "note", null))
                .isInstanceOf(BusinessException.class);

        verify(submissionRepository, never()).save(any());
    }

    @Test
    void upload_taskNotFound_throws() {
        when(taskRepository.findById(1L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.upload(1L, 2L, "note", new MultipartFile[]{txt("a.txt", "hi")}))
                .isInstanceOf(ResourceNotFoundException.class);
    }

    @Test
    void upload_studentNotFound_throws() {
        when(taskRepository.findById(1L)).thenReturn(Optional.of(task));
        when(userRepository.findById(2L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.upload(1L, 2L, "note", new MultipartFile[]{txt("a.txt", "hi")}))
                .isInstanceOf(ResourceNotFoundException.class);
    }

    @Test
    void upload_withText_runsLanguageToolAndSavesCheckResult() {
        when(taskRepository.findById(1L)).thenReturn(Optional.of(task));
        when(userRepository.findById(2L)).thenReturn(Optional.of(student));
        when(fileStorage.store(any())).thenReturn("stored.txt");
        when(extractorRegistry.extract(any(), any(), any(InputStream.class)))
                .thenReturn("текст с ашипками");
        when(languageToolClient.check(anyString())).thenReturn(CheckSummary.builder()
                .totalErrors(3).spellingErrors(2).grammarErrors(1).styleErrors(0)
                .textLength(15).language("ru").detailsJson("[]").build());

        Submission result = service.upload(1L, 2L, "note", new MultipartFile[]{txt("a.txt", "текст")});

        assertThat(result.getStatus()).isEqualTo(Submission.Status.SUBMITTED);
        assertThat(result.getAttachments()).hasSize(1);
        assertThat(result.getCheckResult()).isNotNull();
        assertThat(result.getCheckResult().getTotalErrors()).isEqualTo(3);
        assertThat(result.getCheckResult().getSpellingErrors()).isEqualTo(2);
        verify(languageToolClient).check(anyString());
        verify(fileStorage).store(any());
    }

    @Test
    void upload_emptyText_skipsLanguageTool() {
        when(taskRepository.findById(1L)).thenReturn(Optional.of(task));
        when(userRepository.findById(2L)).thenReturn(Optional.of(student));
        when(fileStorage.store(any())).thenReturn("stored.txt");
        when(extractorRegistry.extract(any(), any(), any(InputStream.class))).thenReturn("   ");

        Submission result = service.upload(1L, 2L, "note", new MultipartFile[]{txt("a.txt", "x")});

        assertThat(result.getCheckResult()).isNull();
        assertThat(result.getAttachments()).hasSize(1);
        verify(languageToolClient, never()).check(anyString());
    }

    @Test
    void upload_skipsEmptyFilesInArray() {
        when(taskRepository.findById(1L)).thenReturn(Optional.of(task));
        when(userRepository.findById(2L)).thenReturn(Optional.of(student));
        when(fileStorage.store(any())).thenReturn("stored.txt");
        when(extractorRegistry.extract(any(), any(), any(InputStream.class))).thenReturn("ok");
        when(languageToolClient.check(anyString())).thenReturn(CheckSummary.builder().build());

        MockMultipartFile empty = new MockMultipartFile("files", "empty.txt", "text/plain", new byte[0]);
        Submission result = service.upload(1L, 2L, "note", new MultipartFile[]{empty, txt("a.txt", "ok")});

        assertThat(result.getAttachments()).hasSize(1);
        verify(fileStorage, times(1)).store(any());
    }

    @Test
    void review_scoreBelowZero_throws() {
        Submission s = Submission.builder().id(5L).task(task).build();
        when(submissionRepository.findByIdWithDetails(5L)).thenReturn(Optional.of(s));

        assertThatThrownBy(() -> service.review(5L, -1, Submission.Status.REVIEWED))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("Оценка должна быть");
    }

    @Test
    void review_scoreAboveMax_throws() {
        Submission s = Submission.builder().id(5L).task(task).build();
        when(submissionRepository.findByIdWithDetails(5L)).thenReturn(Optional.of(s));

        assertThatThrownBy(() -> service.review(5L, 101, Submission.Status.REVIEWED))
                .isInstanceOf(BusinessException.class);
    }

    @Test
    void review_validScore_setsFields() {
        Submission s = Submission.builder().id(5L).task(task).student(student).build();
        when(submissionRepository.findByIdWithDetails(5L)).thenReturn(Optional.of(s));

        Submission result = service.review(5L, 85, Submission.Status.REVIEWED);

        assertThat(result.getScore()).isEqualTo(85);
        assertThat(result.getStatus()).isEqualTo(Submission.Status.REVIEWED);
        assertThat(result.getReviewedAt()).isNotNull();
    }

    @Test
    void review_nullScore_doesNotChangeScore() {
        Submission s = Submission.builder().id(5L).task(task).student(student).score(40).build();
        when(submissionRepository.findByIdWithDetails(5L)).thenReturn(Optional.of(s));

        Submission result = service.review(5L, null, Submission.Status.RETURNED);

        assertThat(result.getScore()).isEqualTo(40);
        assertThat(result.getStatus()).isEqualTo(Submission.Status.RETURNED);
    }

    @Test
    void review_notFound_throws() {
        when(submissionRepository.findByIdWithDetails(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.review(99L, 50, Submission.Status.REVIEWED))
                .isInstanceOf(ResourceNotFoundException.class);
    }

    @Test
    void delete_removesFilesFromStorageAndDeletesSubmission() {
        Submission s = Submission.builder().id(7L).task(task).build();
        s.addAttachment(com.verifyflow.entity.Attachment.builder().storedFilename("f1.txt").build());
        s.addAttachment(com.verifyflow.entity.Attachment.builder().storedFilename("f2.pdf").build());
        when(submissionRepository.findByIdWithDetails(7L)).thenReturn(Optional.of(s));

        service.delete(7L);

        ArgumentCaptor<String> captor = ArgumentCaptor.forClass(String.class);
        verify(fileStorage, times(2)).delete(captor.capture());
        assertThat(captor.getAllValues()).containsExactlyInAnyOrder("f1.txt", "f2.pdf");
        verify(submissionRepository).delete(s);
    }
}
