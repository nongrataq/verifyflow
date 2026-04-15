package com.verifyflow.controller;

import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;

@Controller
@RequestMapping("/error")
public class ErrorPagesController {

    @GetMapping("/403")
    public String forbidden() { return "error/403"; }

    @GetMapping("/404")
    public String notFound() { return "error/404"; }

    @GetMapping("/500")
    public String server() { return "error/500"; }
}
