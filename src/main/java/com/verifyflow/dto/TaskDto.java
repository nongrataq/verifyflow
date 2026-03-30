package com.verifyflow.dto;

import jakarta.validation.constraints.*;
import lombok.Data;

import java.time.LocalDateTime;

@Data
public class TaskDto {

    private Long id;

    @NotBlank(message = "Название обязательно")
    @Size(max = 255)
    private String title;

    @Size(max = 10000)
    private String description;

    @Future(message = "Дедлайн должен быть в будущем")
    private LocalDateTime deadline;

    @Min(1) @Max(1000)
    private Integer maxScore = 100;

    @NotNull(message = "Предмет обязателен")
    private Long subjectId;
}
