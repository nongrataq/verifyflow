package com.verifyflow.service.impl;

import com.verifyflow.dto.SubmissionResponseDto;
import com.verifyflow.entity.*;
import com.verifyflow.exception.BusinessException;
import com.verifyflow.exception.ResourceNotFoundException;
import com.verifyflow.repository.SubmissionRepository;
import com.verifyflow.repository.TaskRepository;
import com.verifyflow.repository.UserRepository;
import com.verifyflow.service.FileStorageService;
import com.verifyflow.service.SubmissionService;
import com.verifyflow.service.AuditService;
import com.verifyflow.util.api.CheckSummary;
import com.verifyflow.util.api.LanguageToolClient;
import com.verifyflow.util.extractor.TextExtractorRegistry;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.time.LocalDateTime;
import java.util.List;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
@Transactional
public class SubmissionServiceImpl implements SubmissionService {

    private final SubmissionRepository submissionRepository;
    private final TaskRepository taskRepository;
    private final UserRepository userRepository;
    private final FileStorageService fileStorage;
    private final TextExtractorRegistry extractorRegistry;
    private final LanguageToolClient languageToolClient;
    private final AuditService auditService;

    @Override
    public Submission upload(Long taskId, Long studentId, String notes, MultipartFile[] files) {
        if (files == null || files.length == 0) {
            throw new BusinessException("Не приложен ни один файл");
        }
        Task task = taskRepository.findById(taskId)
                .orElseThrow(() -> ResourceNotFoundException.of("Task", taskId));
        User student = userRepository.findById(studentId)
                .orElseThrow(() -> ResourceNotFoundException.of("User", studentId));

        // При желании можно запретить повторную отправку, но ТЗ не требует

        Submission submission = Submission.builder()
                .task(task)
                .student(student)
                .status(Submission.Status.SUBMITTED)
                .notes(notes)
                .submittedAt(LocalDateTime.now())
                .build();

        StringBuilder combinedText = new StringBuilder();

        for (MultipartFile mf : files) {
            if (mf == null || mf.isEmpty()) continue;
            byte[] bytes;
            try {
                bytes = mf.getBytes();
            } catch (IOException e) {
                throw new BusinessException("Не удалось прочитать файл: " + mf.getOriginalFilename(), e);
            }
            String stored = fileStorage.store(mf);

            Attachment att = Attachment.builder()
                    .originalFilename(mf.getOriginalFilename())
                    .storedFilename(stored)
                    .contentType(mf.getContentType())
                    .sizeBytes(mf.getSize())
                    .build();
            submission.addAttachment(att);

            // извлекаем текст для последующей проверки
            try (ByteArrayInputStream bis = new ByteArrayInputStream(bytes)) {
                String text = extractorRegistry.extract(mf.getContentType(), mf.getOriginalFilename(), bis);
                if (text != null && !text.isBlank()) {
                    combinedText.append(text).append("\n\n");
                }
            } catch (IOException e) {
                log.warn("Не удалось извлечь текст из {}", mf.getOriginalFilename());
            }
        }

        // запускаем проверку LanguageTool, если есть текст
        if (!combinedText.isEmpty()) {
            CheckSummary summary = languageToolClient.check(combinedText.toString());
            CheckResult checkResult = CheckResult.builder()
                    .submission(submission)
                    .totalErrors(summary.getTotalErrors())
                    .spellingErrors(summary.getSpellingErrors())
                    .grammarErrors(summary.getGrammarErrors())
                    .styleErrors(summary.getStyleErrors())
                    .textLength(summary.getTextLength())
                    .language(summary.getLanguage())
                    .details(summary.getDetailsJson())
                    .build();
            submission.setCheckResult(checkResult);
            log.info("Работа taskId={} studentId={} проверена: {} ошибок (орфо: {})",
                    taskId, studentId, summary.getTotalErrors(), summary.getSpellingErrors());
        }

        Submission saved = submissionRepository.save(submission);
        log.info("Сохранена работа id={} с {} файлами", saved.getId(), saved.getAttachments().size());
        auditService.record("SUBMISSION_UPLOADED", studentId, student.getUsername(),
                "Сдана работа по заданию \"" + task.getTitle() + "\", файлов: " + saved.getAttachments().size());
        return saved;
    }

    @Override
    @Transactional(readOnly = true)
    public Submission getById(Long id) {
        return submissionRepository.findByIdWithDetails(id)
                .orElseThrow(() -> ResourceNotFoundException.of("Submission", id));
    }

    @Override
    @Transactional(readOnly = true)
    public SubmissionResponseDto toDto(Submission s) {
        List<SubmissionResponseDto.AttachmentDto> atts = s.getAttachments().stream()
                .map(a -> SubmissionResponseDto.AttachmentDto.builder()
                        .id(a.getId())
                        .originalFilename(a.getOriginalFilename())
                        .contentType(a.getContentType())
                        .sizeBytes(a.getSizeBytes())
                        .build())
                .collect(Collectors.toList());

        return SubmissionResponseDto.builder()
                .id(s.getId())
                .taskId(s.getTask().getId())
                .taskTitle(s.getTask().getTitle())
                .studentId(s.getStudent().getId())
                .studentName(s.getStudent().getFullName())
                .submittedAt(s.getSubmittedAt())
                .reviewedAt(s.getReviewedAt())
                .status(s.getStatus())
                .score(s.getScore())
                .notes(s.getNotes())
                .totalErrors(s.getCheckResult() != null ? s.getCheckResult().getTotalErrors() : null)
                .spellingErrors(s.getCheckResult() != null ? s.getCheckResult().getSpellingErrors() : null)
                .attachments(atts)
                .build();
    }

    @Override
    @Transactional(readOnly = true)
    public List<Submission> findByStudent(Long studentId) {
        return submissionRepository.findByStudentId(studentId);
    }

    @Override
    @Transactional(readOnly = true)
    public List<Submission> findByTask(Long taskId) {
        return submissionRepository.findByTaskId(taskId);
    }

    @Override
    @Transactional(readOnly = true)
    public Page<Submission> search(Long taskId, Long studentId, Long teacherId,
                                   Submission.Status status,
                                   LocalDateTime from, LocalDateTime to,
                                   Pageable pageable) {
        return submissionRepository.searchSubmissions(taskId, studentId, teacherId, status, from, to, pageable);
    }

    @Override
    @Transactional(readOnly = true)
    public Page<SubmissionResponseDto> searchDto(Long taskId, Long studentId, Long teacherId,
                                                 Submission.Status status,
                                                 LocalDateTime from, LocalDateTime to,
                                                 Pageable pageable) {
        return search(taskId, studentId, teacherId, status, from, to, pageable).map(this::toDto);
    }

    @Override
    public Submission review(Long id, Integer score, Submission.Status status) {
        Submission s = getById(id);
        if (score != null) {
            if (score < 0 || score > s.getTask().getMaxScore()) {
                throw new BusinessException("Оценка должна быть от 0 до " + s.getTask().getMaxScore());
            }
            s.setScore(score);
        }
        if (status != null) s.setStatus(status);
        s.setReviewedAt(LocalDateTime.now());
        auditService.record("SUBMISSION_REVIEWED", s.getStudent().getId(), s.getStudent().getUsername(),
                "Работа по \"" + s.getTask().getTitle() + "\" оценена: " + s.getScore() + ", статус " + s.getStatus());
        return s;
    }

    @Override
    public void delete(Long id) {
        Submission s = getById(id);
        s.getAttachments().forEach(a -> fileStorage.delete(a.getStoredFilename()));
        submissionRepository.delete(s);
    }
}
