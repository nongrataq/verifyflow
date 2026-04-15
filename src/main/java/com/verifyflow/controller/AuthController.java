package com.verifyflow.controller;

import com.verifyflow.dto.RegistrationDto;
import com.verifyflow.entity.Role;
import com.verifyflow.service.ReferenceDataService;
import com.verifyflow.service.UserService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;

@Controller
@RequiredArgsConstructor
public class AuthController {

    private final UserService userService;
    private final ReferenceDataService referenceDataService;

    @GetMapping("/login")
    public String login() { return "auth/login"; }

    @GetMapping("/register")
    public String registerForm(Model model) {
        model.addAttribute("form", new RegistrationDto());
        model.addAttribute("groups", referenceDataService.allGroups());
        return "auth/register";
    }

    @PostMapping("/register")
    public String register(@Valid @ModelAttribute("form") RegistrationDto form,
                           BindingResult binding, Model model) {
        if (binding.hasErrors()) {
            model.addAttribute("groups", referenceDataService.allGroups());
            return "auth/register";
        }
        try {
            userService.register(form, Role.ROLE_STUDENT);
        } catch (RuntimeException ex) {
            binding.reject("register", ex.getMessage());
            model.addAttribute("groups", referenceDataService.allGroups());
            return "auth/register";
        }
        return "redirect:/login?registered";
    }
}
