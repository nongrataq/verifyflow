package com.verifyflow.util.api;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.ArrayList;
import java.util.List;

/**
 * DTO для разбора ответа LanguageTool API (/v2/check).
 * Маппинг вручную через Jackson, без сторонних SDK (требование ТЗ).
 */
@Data
@NoArgsConstructor
@JsonIgnoreProperties(ignoreUnknown = true)
public class LanguageToolResponse {

    private Software software;
    private DetectedLanguage language;
    private List<Match> matches = new ArrayList<>();

    @Data
    @NoArgsConstructor
    @JsonIgnoreProperties(ignoreUnknown = true)
    public static class Software {
        private String name;
        private String version;
    }

    @Data
    @NoArgsConstructor
    @JsonIgnoreProperties(ignoreUnknown = true)
    public static class DetectedLanguage {
        private String name;
        private String code;
    }

    @Data
    @NoArgsConstructor
    @JsonIgnoreProperties(ignoreUnknown = true)
    public static class Match {
        private String message;
        private String shortMessage;
        private int offset;
        private int length;
        private List<Replacement> replacements = new ArrayList<>();
        private Rule rule;
        private Context context;

        @JsonProperty("sentence")
        private String sentence;
    }

    @Data
    @NoArgsConstructor
    @JsonIgnoreProperties(ignoreUnknown = true)
    public static class Replacement {
        private String value;
    }

    @Data
    @NoArgsConstructor
    @JsonIgnoreProperties(ignoreUnknown = true)
    public static class Rule {
        private String id;
        private String description;
        @JsonProperty("issueType")
        private String issueType;
        private Category category;
    }

    @Data
    @NoArgsConstructor
    @JsonIgnoreProperties(ignoreUnknown = true)
    public static class Category {
        private String id;
        private String name;
    }

    @Data
    @NoArgsConstructor
    @JsonIgnoreProperties(ignoreUnknown = true)
    public static class Context {
        private String text;
        private int offset;
        private int length;
    }
}
