package com.verifyflow.dto;

import com.verifyflow.entity.Submission;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;
import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class SubmissionResponseDto {
    private Long id;
    private Long taskId;
    private String taskTitle;
    private Long studentId;
    private String studentName;
    private LocalDateTime submittedAt;
    private LocalDateTime reviewedAt;
    private Submission.Status status;
    private Integer score;
    private String notes;
    private Integer totalErrors;
    private Integer spellingErrors;
    private List<AttachmentDto> attachments;

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class AttachmentDto {
        private Long id;
        private String originalFilename;
        private String contentType;
        private Long sizeBytes;
    }
}
