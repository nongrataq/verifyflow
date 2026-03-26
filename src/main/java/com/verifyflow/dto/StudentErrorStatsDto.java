package com.verifyflow.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class StudentErrorStatsDto {
    private Long studentId;
    private String username;
    private String fullName;
    private String groupName;
    private Long submissionCount;
    private Double avgSpellingErrors;
    private Double avgTotalErrors;
}
