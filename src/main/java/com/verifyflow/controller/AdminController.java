package com.verifyflow.controller;

import com.verifyflow.security.CustomUserDetails;
import com.verifyflow.service.AuditService;
import com.verifyflow.service.ReferenceDataService;
import com.verifyflow.service.UserService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;

@Controller
@RequestMapping("/admin")
@PreAuthorize("hasRole('ADMIN')")
@RequiredArgsConstructor
public class AdminController {

    private final UserService userService;
    private final ReferenceDataService referenceDataService;
    private final AuditService auditService;

    @GetMapping
    public String home(@AuthenticationPrincipal CustomUserDetails principal, Model model) {
        model.addAttribute("user", principal.getUser());
        model.addAttribute("users", userService.findAllWithGroup());
        model.addAttribute("subjects", referenceDataService.allSubjects());
        model.addAttribute("groups", referenceDataService.allGroups());
        model.addAttribute("auditEvents", auditService.recent(30));
        return "admin/home";
    }

    @PostMapping("/subjects")
    public String createSubject(@RequestParam String name,
                                @RequestParam String code,
                                @RequestParam(required = false) String description) {
        referenceDataService.createSubject(name, code, description);
        return "redirect:/admin";
    }

    @PostMapping("/groups")
    public String createGroup(@RequestParam String name,
                              @RequestParam(required = false) String description,
                              @RequestParam(required = false) Integer year) {
        referenceDataService.createGroup(name, description, year);
        return "redirect:/admin";
    }

    /** Назначить студенту учебную группу (пустое значение — снять группу). */
    @PostMapping("/users/{id}/group")
    public String assignGroup(@PathVariable Long id,
                              @RequestParam(required = false) Long groupId) {
        userService.assignGroup(id, groupId);
        return "redirect:/admin";
    }
}
