package com.suivi.operations.controller;

import com.suivi.operations.dto.OperationFormDTO;
import com.suivi.operations.model.Operation;
import com.suivi.operations.service.OperationService;
import com.suivi.operations.service.QrCodeService;
import jakarta.validation.Valid;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;
import org.springframework.web.util.UriComponentsBuilder;

@Controller
@RequestMapping("/admin")
public class AdminController {

    private final OperationService operationService;
    private final QrCodeService qrCodeService;

    public AdminController(OperationService operationService, QrCodeService qrCodeService) {
        this.operationService = operationService;
        this.qrCodeService = qrCodeService;
    }

    @GetMapping
    public String home() {
        return "admin/home";
    }

    @GetMapping("/operations/new")
    public String newOperation(Model model) {
        model.addAttribute("operationForm", formulaireVide());
        return "admin/new-operation";
    }

    @PostMapping("/operations/new")
    public String createOperation(
            @Valid @ModelAttribute("operationForm") OperationFormDTO formulaire,
            BindingResult bindingResult,
            @AuthenticationPrincipal UserDetails administrateur,
            RedirectAttributes redirectAttributes
    ) {
        if (bindingResult.hasErrors()) {
            return "admin/new-operation";
        }

        try {
            Operation operation = operationService.creerOperation(formulaire, administrateur.getUsername());

            redirectAttributes.addFlashAttribute("operationCreee", operation);
            redirectAttributes.addFlashAttribute(
                    "flashSuccess",
                    "L'opération a été créée avec succès. Référence : " + operation.getCodeSuivi()
            );

            try {
                String urlSuivi = UriComponentsBuilder
                        .fromUriString(ServletUriComponentsBuilder.fromCurrentContextPath().build().toUriString())
                        .path("/tracking")
                        .queryParam("code", operation.getCodeSuivi())
                        .build()
                        .toUriString();

                redirectAttributes.addFlashAttribute(
                        "qrCodeDataUri",
                        qrCodeService.genererDataUri(urlSuivi)
                );
            } catch (IllegalStateException exception) {
                redirectAttributes.addFlashAttribute(
                        "flashWarning",
                        "L'opération a été enregistrée, mais le QR code n'a pas pu être généré."
                );
            }
        } catch (IllegalStateException exception) {
            redirectAttributes.addFlashAttribute("flashError", exception.getMessage());
        } catch (RuntimeException exception) {
            redirectAttributes.addFlashAttribute(
                    "flashError",
                    "Une erreur inattendue est survenue. L'opération n'a pas pu être créée."
            );
        }

        return "redirect:/admin/operations/new";
    }

    @GetMapping("/operations")
    public String operations() {
        return "admin/operations";
    }

    @GetMapping("/history")
    public String history() {
        return "admin/history";
    }

    private OperationFormDTO formulaireVide() {
        return new OperationFormDTO("", "", "", "", "", null, "USD");
    }
}
