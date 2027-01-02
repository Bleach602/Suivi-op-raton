package com.suivi.operations.controller;

import com.suivi.operations.config.TrackingAttemptFilter;
import com.suivi.operations.dto.HistoriqueDTO;
import com.suivi.operations.dto.OperationDetailDTO;
import com.suivi.operations.model.StatutOperation;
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
import java.time.format.DateTimeFormatter;
import java.util.regex.Pattern;

@Controller
public class HomeController {

    private static final Pattern TRACKING_REFERENCE =
            Pattern.compile("^TRN-\\d{14}-\\d{6}$");
    private static final DateTimeFormatter DISPLAY_DATE =
            DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");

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

    @GetMapping("/login")
    public String login() {
        return "login";
    }

    @GetMapping("/tracking")
    public String tracking(
            @RequestParam(name = "notFound", required = false) boolean notFound,
            Model model
    ) {
        model.addAttribute("trackingNotFound", notFound);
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
    public String trackingResult(
            @RequestParam(name = "code", required = false) String code,
            Model model
    ) {
        String normalized = code == null ? "" : code.trim().toUpperCase();
        if (!TRACKING_REFERENCE.matcher(normalized).matches()) {
            return "redirect:/tracking?notFound";
        }

        OperationDetailDTO operation = operationService.rechercherParReference(normalized);
        if (operation == null) {
            return "redirect:/tracking?notFound";
        }

        model.addAttribute("operation", operation);
        model.addAttribute("trackingCode", operation.codeSuivi());
        model.addAttribute("statusLabel", libelleStatut(operation.statut()));
        model.addAttribute("statusClass", operation.statut().name().toLowerCase());
        model.addAttribute("creationDate", DISPLAY_DATE.format(operation.dateCreation()));
        model.addAttribute("updateDate", DISPLAY_DATE.format(operation.dateMaj()));
        model.addAttribute("history", operation.historique().stream()
                .map(this::formaterHistorique)
                .toList());

        return "public/resultat";
    }

    @GetMapping("/tracking/result/swift")
    public String swiftPreview(
            @RequestParam(name = "code", required = false) String code,
            Model model
    ) {
        String normalized = code == null ? "" : code.trim().toUpperCase();
        if (!TRACKING_REFERENCE.matcher(normalized).matches()) {
            return "redirect:/tracking?notFound";
        }
        OperationDetailDTO operation = operationService.rechercherParReference(normalized);
        if (operation == null) {
            return "redirect:/tracking?notFound";
        }
        model.addAttribute("operation", operation);
        model.addAttribute("displayDate", DISPLAY_DATE.format(operation.dateCreation()));
        model.addAttribute("maskedAccount", masquer(operation.numeroCompteBeneficiaire(), 4));
        return "public/swift-mt103";
    }

    private String masquer(String value, int visibleCharacters) {
        if (value == null || value.isBlank()) return "NOT PROVIDED";
        String normalized = value.trim();
        return normalized.length() <= visibleCharacters
                ? "••••"
                : "••••••" + normalized.substring(normalized.length() - visibleCharacters);
    }

    private HistoriqueAffichage formaterHistorique(HistoriqueDTO historique) {
        String ancienStatut = historique.ancienStatut() == null
                ? "—"
                : libelleStatut(historique.ancienStatut());

        return new HistoriqueAffichage(
                ancienStatut,
                libelleStatut(historique.nouveauStatut()),
                DISPLAY_DATE.format(historique.dateChangement())
        );
    }

    private String libelleStatut(StatutOperation statut) {
        return switch (statut) {
            case CREEE -> "Pending";
            case EN_COURS -> "In progress";
            case EN_LIVRAISON -> "In delivery";
            case BLOQUEE -> "Blocked";
            case TERMINEE -> "Completed";
        };
    }

    public record HistoriqueAffichage(
            String ancienStatut,
            String nouveauStatut,
            String dateChangement
    ) {
    }
}
