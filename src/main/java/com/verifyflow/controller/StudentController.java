package com.verifyflow.controller;

import com.verifyflow.dto.SubmissionResponseDto;
import com.verifyflow.entity.Submission;
import com.verifyflow.entity.Task;
import com.verifyflow.security.CustomUserDetails;
import com.verifyflow.service.SubmissionService;
import com.verifyflow.service.TaskService;
import jakarta.validation.constraints.NotNull;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

@Controller
@RequestMapping("/student")
@PreAuthorize("hasRole('STUDENT')")
@RequiredArgsConstructor
public class StudentController {

    private final TaskService taskService;
    private final SubmissionService submissionService;

    @GetMapping
    public String home(@AuthenticationPrincipal CustomUserDetails principal, Model model) {
        Long id = principal.getId();
        List<Task> tasks = taskService.findAvailableForStudent(id);
        List<Submission> submissions = submissionService.findByStudent(id);

        Set<Long> submittedTaskIds = submissions.stream()
                .map(s -> s.getTask().getId())
                .collect(Collectors.toSet());
        long reviewedCount = submissions.stream()
                .filter(s -> s.getStatus() == Submission.Status.REVIEWED)
                .count();
        long returnedCount = submissions.stream()
                .filter(s -> s.getStatus() == Submission.Status.RETURNED)
                .count();
        long pendingCount = tasks.stream()
                .filter(t -> !submittedTaskIds.contains(t.getId()))
                .count();

        model.addAttribute("user", principal.getUser());
        model.addAttribute("tasks", tasks);
        model.addAttribute("submissions", submissions);
        model.addAttribute("submittedTaskIds", submittedTaskIds);
        model.addAttribute("pendingCount", pendingCount);
        model.addAttribute("reviewedCount", reviewedCount);
        model.addAttribute("returnedCount", returnedCount);
        return "student/home";
    }

    @GetMapping("/task/{id}")
    public String taskDetail(@PathVariable Long id,
                             @AuthenticationPrincipal CustomUserDetails principal, Model model) {
        model.addAttribute("user", principal.getUser());
        model.addAttribute("task", taskService.getById(id));
        return "student/task";
    }

    /** AJAX загрузка работы. Возвращает JSON с данными созданной Submission. */
    @PostMapping(value = "/submissions")
    @ResponseBody
    public ResponseEntity<SubmissionResponseDto> upload(
            @RequestParam("taskId") @NotNull Long taskId,
            @RequestParam(value = "notes", required = false) String notes,
            @RequestParam("files") MultipartFile[] files,
            @AuthenticationPrincipal CustomUserDetails principal) {
        Submission s = submissionService.upload(taskId, principal.getId(), notes, files);
        return ResponseEntity.ok(submissionService.toDto(s));
    }

    @GetMapping("/submissions/{id}")
    public String viewSubmission(@PathVariable Long id,
                                 @AuthenticationPrincipal CustomUserDetails principal, Model model) {
        Submission s = submissionService.getById(id);
        if (!s.getStudent().getId().equals(principal.getId())) {
            return "redirect:/error/403";
        }
        model.addAttribute("user", principal.getUser());
        model.addAttribute("submission", s);
        return "student/submission";
    }

    /** Список своих работ — JSON. */
    @GetMapping("/api/my-submissions")
    @ResponseBody
    public List<SubmissionResponseDto> mySubmissions(@AuthenticationPrincipal CustomUserDetails principal) {
        return submissionService.findByStudent(principal.getId()).stream()
                .map(submissionService::toDto)
                .toList();
    }

    @ExceptionHandler(Exception.class)
    @ResponseBody
    public ResponseEntity<Map<String, Object>> handleAjaxError(Exception ex) {
        return ResponseEntity.badRequest().body(Map.of(
                "status", 400,
                "error", ex.getMessage() == null ? "Ошибка" : ex.getMessage()
        ));
    }
}
