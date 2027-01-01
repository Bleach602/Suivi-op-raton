package com.suivi.operations.controller;

import com.suivi.operations.config.TrackingAttemptFilter;
import com.suivi.operations.service.AttemptLimitService;
import com.suivi.operations.service.OperationService;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseBody;

import java.time.Duration;
import java.util.regex.Pattern;

@Controller
public class HomeController {

    private static final Pattern TRACKING_REFERENCE =
            Pattern.compile("^TRN-\\d{14}-\\d{6}$");

    private final OperationService operationService;
    private final AttemptLimitService attemptLimitService;

    public HomeController(OperationService operationService,
                          AttemptLimitService attemptLimitService) {
        this.operationService = operationService;
        this.attemptLimitService = attemptLimitService;
    }

    @GetMapping("/")
    public String home() {
        return "redirect:/tracking";
    }

    @GetMapping("/tracking")
    public String tracking() {
        return "tracking";
    }

    @GetMapping("/tracking/verify")
    @ResponseBody
    public ResponseEntity<Void> verifyTrackingReference(
            @RequestParam(name = "code", required = false) String submittedCode,
            HttpServletRequest request) {

        String identity = request.getRemoteAddr();
        Duration remaining = attemptLimitService.remaining("tracking", identity);
        if (!remaining.isZero()) {
            return ResponseEntity.status(429)
                    .header(HttpHeaders.RETRY_AFTER, Long.toString(Math.max(1, remaining.toSeconds())))
                    .build();
        }

        String code = submittedCode == null ? "" : submittedCode.trim().toUpperCase();
        if (!TRACKING_REFERENCE.matcher(code).matches()
                || !operationService.existeParReference(code)) {
            Duration delay = attemptLimitService.registerFailure(
                    "tracking", identity, TrackingAttemptFilter.TRACKING_DELAYS);
            if (!delay.isZero()) {
                return ResponseEntity.status(429)
                        .header(HttpHeaders.RETRY_AFTER, Long.toString(delay.toSeconds()))
                        .build();
            }
            return ResponseEntity.notFound().build();
        }

        attemptLimitService.registerSuccess("tracking", identity);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/tracking/result")
    public String trackingResult(@RequestParam(name = "code", required = false) String code,
                                 Model model) {
        String normalized = code == null ? "" : code.trim().toUpperCase();
        model.addAttribute("trackingCode",
                TRACKING_REFERENCE.matcher(normalized).matches()
                        ? normalized : "TRN-20261231170548-870874");
        return "public/resultat";
    }

    @GetMapping("/tracking/result/swift")
    public String swiftPreview() {
        return "public/swift-mt103";
    }
}
