package com.verifyflow.util.api;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CheckSummary {
    private int totalErrors;
    private int spellingErrors;
    private int grammarErrors;
    private int styleErrors;
    private int textLength;
    private String language;
    /** Сжатый JSON с деталями (первые N ошибок), для сохранения в CheckResult.details */
    private String detailsJson;
}
