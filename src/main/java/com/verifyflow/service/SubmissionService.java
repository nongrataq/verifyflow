package com.verifyflow.service;

import com.verifyflow.dto.SubmissionResponseDto;
import com.verifyflow.entity.Submission;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.web.multipart.MultipartFile;

import java.time.LocalDateTime;
import java.util.List;

public interface SubmissionService {
    Submission upload(Long taskId, Long studentId, String notes, MultipartFile[] files);
    Submission getById(Long id);
    SubmissionResponseDto toDto(Submission s);
    List<Submission> findByStudent(Long studentId);
    List<Submission> findByTask(Long taskId);
    Page<Submission> search(Long taskId, Long studentId, Long teacherId,
                            Submission.Status status,
                            LocalDateTime from, LocalDateTime to,
                            Pageable pageable);
    Page<SubmissionResponseDto> searchDto(Long taskId, Long studentId, Long teacherId,
                                          Submission.Status status,
                                          LocalDateTime from, LocalDateTime to,
                                          Pageable pageable);
    Submission review(Long id, Integer score, Submission.Status status);
    void delete(Long id);
}
