package com.verifyflow.repository.custom;

import com.verifyflow.entity.Submission;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import java.time.LocalDateTime;

public interface SubmissionRepositoryCustom {

    /**
     * Динамический поиск работ с опциональной фильтрацией по Criteria API.
     */
    Page<Submission> searchSubmissions(
            Long taskId,
            Long studentId,
            Long teacherId,
            Submission.Status status,
            LocalDateTime from,
            LocalDateTime to,
            Pageable pageable
    );
}
