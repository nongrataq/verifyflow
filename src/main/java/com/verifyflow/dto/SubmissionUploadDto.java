package com.verifyflow.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;

@Data
public class SubmissionUploadDto {

    @NotNull(message = "Не указано задание")
    private Long taskId;

    @Size(max = 2000)
    private String notes;
}
