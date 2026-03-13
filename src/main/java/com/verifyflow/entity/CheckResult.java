package com.verifyflow.entity;

import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDateTime;

/**
 * Результат автоматической проверки работы через LanguageTool. O2O → Submission.
 */
@Entity
@Table(name = "check_results")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
@ToString(exclude = "submission")
@EqualsAndHashCode(of = "id")
public class CheckResult {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "submission_id", nullable = false, unique = true)
    private Submission submission;

    @Column(name = "total_errors", nullable = false)
    @Builder.Default
    private Integer totalErrors = 0;

    @Column(name = "spelling_errors", nullable = false)
    @Builder.Default
    private Integer spellingErrors = 0;

    @Column(name = "grammar_errors", nullable = false)
    @Builder.Default
    private Integer grammarErrors = 0;

    @Column(name = "style_errors", nullable = false)
    @Builder.Default
    private Integer styleErrors = 0;

    @Column(name = "text_length")
    private Integer textLength;

    @Column(name = "language", length = 10)
    private String language;

    @Lob
    @Column(name = "details", columnDefinition = "TEXT")
    private String details;

    @Column(name = "checked_at", nullable = false)
    private LocalDateTime checkedAt;

    @PrePersist
    void prePersist() {
        if (checkedAt == null) checkedAt = LocalDateTime.now();
    }
}
