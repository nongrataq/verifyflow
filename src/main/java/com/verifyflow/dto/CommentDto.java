package com.verifyflow.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CommentDto {
    private Long id;

    @NotNull(message = "Не указана работа")
    private Long submissionId;

    private String authorName;

    @NotBlank(message = "Текст комментария обязателен")
    @Size(max = 5000)
    private String content;

    private LocalDateTime createdAt;
}
