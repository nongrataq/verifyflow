package com.verifyflow.controller;

import com.verifyflow.dto.CommentDto;
import com.verifyflow.dto.StudentErrorStatsDto;
import com.verifyflow.dto.TaskDto;
import com.verifyflow.entity.Submission;
import com.verifyflow.security.CustomUserDetails;
import com.verifyflow.service.*;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@Controller
@RequestMapping("/teacher")
@PreAuthorize("hasAnyRole('TEACHER','ADMIN')")
@RequiredArgsConstructor
public class TeacherController {

    private final TaskService taskService;
    private final SubmissionService submissionService;
    private final CommentService commentService;
    private final UserService userService;
    private final ReferenceDataService referenceDataService;

    @GetMapping
    public String home(@AuthenticationPrincipal CustomUserDetails principal, Model model) {
        Long id = principal.getId();
        var tasks = taskService.findByAuthor(id);
        int totalSubmissions = tasks.stream().mapToInt(t -> t.getSubmissions().size()).sum();
        model.addAttribute("user", principal.getUser());
        model.addAttribute("tasks", tasks);
        model.addAttribute("totalSubmissions", totalSubmissions);
        return "teacher/home";
    }

    @GetMapping("/tasks/new")
    public String createTaskForm(@AuthenticationPrincipal CustomUserDetails principal, Model model) {
        model.addAttribute("user", principal.getUser());
        model.addAttribute("form", new TaskDto());
        model.addAttribute("subjects", referenceDataService.allSubjects());
        return "teacher/task-form";
    }

    @PostMapping("/tasks")
    public String createTask(@Valid @ModelAttribute("form") TaskDto form,
                             @AuthenticationPrincipal CustomUserDetails principal,
                             Model model) {
        model.addAttribute("user", principal.getUser());
        try {
            taskService.create(form, principal.getId());
        } catch (RuntimeException ex) {
            model.addAttribute("subjects", referenceDataService.allSubjects());
            model.addAttribute("errorMessage", ex.getMessage());
            return "teacher/task-form";
        }
        return "redirect:/teacher";
    }

    @GetMapping("/tasks/{taskId}/submissions")
    public String taskSubmissions(@PathVariable Long taskId,
                                  @AuthenticationPrincipal CustomUserDetails principal, Model model) {
        model.addAttribute("user", principal.getUser());
        model.addAttribute("task", taskService.getById(taskId));
        model.addAttribute("submissions", submissionService.findByTask(taskId));
        return "teacher/task-submissions";
    }

    @GetMapping("/submissions/{id}")
    public String viewSubmission(@PathVariable Long id,
                                 @AuthenticationPrincipal CustomUserDetails principal, Model model) {
        Submission s = submissionService.getById(id);
        model.addAttribute("user", principal.getUser());
        model.addAttribute("submission", s);
        model.addAttribute("comments", commentService.findBySubmission(id)
                .stream().map(commentService::toDto).toList());
        return "teacher/submission-review";
    }

    @PostMapping("/submissions/{id}/review")
    @ResponseBody
    public ResponseEntity<?> review(@PathVariable Long id,
                                    @RequestParam(required = false) Integer score,
                                    @RequestParam(required = false) Submission.Status status) {
        Submission s = submissionService.review(id, score, status);
        return ResponseEntity.ok(submissionService.toDto(s));
    }

    @PostMapping("/submissions/{id}/comments")
    @ResponseBody
    public ResponseEntity<CommentDto> addComment(@PathVariable Long id,
                                                  @RequestBody CommentDto dto,
                                                  @AuthenticationPrincipal CustomUserDetails principal) {
        return ResponseEntity.ok(commentService.toDto(
                commentService.add(id, principal.getId(), dto.getContent())));
    }

    /** Киллер-фича: статистика орфографии по всем студентам */
    @GetMapping("/stats")
    public String stats(@AuthenticationPrincipal CustomUserDetails principal, Model model,
                        @RequestParam(defaultValue = "0") double threshold) {
        List<StudentErrorStatsDto> stats = userService.findStudentsWithHighErrorRate(threshold);
        model.addAttribute("user", principal.getUser());
        model.addAttribute("threshold", threshold);
        model.addAttribute("stats", stats);
        return "teacher/stats";
    }

    @GetMapping("/api/stats")
    @ResponseBody
    public List<StudentErrorStatsDto> statsJson(@RequestParam(defaultValue = "0") double threshold) {
        return userService.findStudentsWithHighErrorRate(threshold);
    }
}
