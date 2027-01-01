package com.suivi.operations.controller;

import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;

@Controller
@RequestMapping("/admin")
public class AdminController {

    @GetMapping
    public String home() {
        return "admin/home";
    }

    @GetMapping("/operations/new")
    public String newOperation() {
        return "admin/new-operation";
    }

    @GetMapping("/operations")
    public String operations() {
        return "admin/operations";
    }

    @GetMapping("/history")
    public String history() {
        return "admin/history";
    }
}
