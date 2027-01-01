package com.suivi.operations.controller;

import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;

@Controller
public class HomeController {

    @GetMapping("/")
    public String home() {
        return "redirect:/tracking";
    }

    @GetMapping("/tracking")
    public String tracking() {
        return "tracking";
    }

    @GetMapping("/tracking/result")
    public String trackingResult() {
        return "public/resultat";
    }

    @GetMapping("/tracking/result/swift")
    public String swiftPreview() {
        return "public/swift-mt103";
    }
}
