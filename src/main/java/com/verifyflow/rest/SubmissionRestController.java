package com.verifyflow.rest;

import com.verifyflow.dto.SubmissionResponseDto;
import com.verifyflow.entity.Submission;
import com.verifyflow.service.SubmissionService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.util.Map;

@Tag(name = "Submissions", description = "Работы студентов")
@RestController
@RequestMapping("/api/v1/submissions")
@RequiredArgsConstructor
public class SubmissionRestController {

    private final SubmissionService submissionService;

    @Operation(summary = "Получить работу по ID")
    @GetMapping("/{id}")
    public ResponseEntity<SubmissionResponseDto> get(@PathVariable Long id) {
        return ResponseEntity.ok(submissionService.toDto(submissionService.getById(id)));
    }

    @Operation(summary = "Получить статус проверки работы",
               description = "Возвращает статус и сводку ошибок LanguageTool")
    @GetMapping("/{id}/status")
    public ResponseEntity<Map<String, Object>> status(@PathVariable Long id) {
        Submission s = submissionService.getById(id);
        return ResponseEntity.ok(Map.of(
                "id", s.getId(),
                "status", s.getStatus(),
                "totalErrors", s.getCheckResult() != null ? s.getCheckResult().getTotalErrors() : 0,
                "spellingErrors", s.getCheckResult() != null ? s.getCheckResult().getSpellingErrors() : 0,
                "grammarErrors", s.getCheckResult() != null ? s.getCheckResult().getGrammarErrors() : 0
        ));
    }

    @Operation(summary = "Поиск работ с фильтрацией (Criteria API)")
    @GetMapping("/search")
    public Page<SubmissionResponseDto> search(
            @Parameter(description = "ID задания") @RequestParam(required = false) Long taskId,
            @Parameter(description = "ID студента") @RequestParam(required = false) Long studentId,
            @Parameter(description = "ID преподавателя") @RequestParam(required = false) Long teacherId,
            @Parameter(description = "Статус") @RequestParam(required = false) Submission.Status status,
            @RequestParam(required = false) LocalDateTime from,
            @RequestParam(required = false) LocalDateTime to,
            Pageable pageable) {
        return submissionService.search(taskId, studentId, teacherId, status, from, to, pageable)
                .map(submissionService::toDto);
    }
}
