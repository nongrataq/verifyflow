package com.verifyflow.entity;

import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * Сданная студентом работа.
 * Связи:
 *   M2O → Task
 *   M2O → User (student)
 *   O2O → CheckResult
 *   O2M → Attachment
 *   O2M → Comment
 */
@Entity
@Table(name = "submissions", indexes = {
        @Index(name = "idx_submissions_task", columnList = "task_id"),
        @Index(name = "idx_submissions_student", columnList = "student_id")
})
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
@ToString(exclude = {"attachments", "comments", "checkResult"})
@EqualsAndHashCode(of = "id")
public class Submission {

    public enum Status {
        DRAFT,       // черновик
        SUBMITTED,   // сдан
        CHECKING,    // проверяется
        REVIEWED,    // проверен
        RETURNED     // возвращён на доработку
    }

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "task_id", nullable = false)
    private Task task;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "student_id", nullable = false)
    private User student;

    @Column(name = "submitted_at", nullable = false)
    private LocalDateTime submittedAt;

    @Column(name = "reviewed_at")
    private LocalDateTime reviewedAt;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    @Builder.Default
    private Status status = Status.SUBMITTED;

    @Column(name = "score")
    private Integer score;

    @Column(columnDefinition = "TEXT")
    private String notes;

    @OneToOne(mappedBy = "submission", cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.LAZY)
    private CheckResult checkResult;

    @OneToMany(mappedBy = "submission", cascade = CascadeType.ALL, orphanRemoval = true)
    @Builder.Default
    private List<Attachment> attachments = new ArrayList<>();

    @OneToMany(mappedBy = "submission", cascade = CascadeType.ALL, orphanRemoval = true)
    @Builder.Default
    private List<Comment> comments = new ArrayList<>();

    @PrePersist
    void prePersist() {
        if (submittedAt == null) submittedAt = LocalDateTime.now();
    }

    public void addAttachment(Attachment a) {
        attachments.add(a);
        a.setSubmission(this);
    }

    public void addComment(Comment c) {
        comments.add(c);
        c.setSubmission(this);
    }
}
