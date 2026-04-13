package com.verifyflow.controller;

import com.verifyflow.security.CustomUserDetails;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

@Controller
public class HomeController {

    @GetMapping("/")
    public String index(@AuthenticationPrincipal CustomUserDetails user) {
        if (user == null) return "redirect:/login";
        return "redirect:/dashboard";
    }

    @GetMapping("/dashboard")
    public String dashboard(@AuthenticationPrincipal CustomUserDetails principal, Model model) {
        if (principal == null) return "redirect:/login";
        model.addAttribute("user", principal.getUser());
        if (principal.getUser().hasRole("ROLE_ADMIN"))   return "redirect:/admin";
        if (principal.getUser().hasRole("ROLE_TEACHER")) return "redirect:/teacher";
        if (principal.getUser().hasRole("ROLE_STUDENT")) return "redirect:/student";
        return "redirect:/login";
    }
}
