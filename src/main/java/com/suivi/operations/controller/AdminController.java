package com.suivi.operations.controller;

import com.suivi.operations.dto.ChangementStatutDTO;
import com.suivi.operations.dto.OperationFormDTO;
import com.suivi.operations.model.Operation;
import com.suivi.operations.model.StatutOperation;
import com.suivi.operations.service.OperationService;
import com.suivi.operations.service.QrCodeService;
import jakarta.validation.Valid;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;
import org.springframework.web.util.UriComponentsBuilder;

@Controller
@RequestMapping("/admin")
public class AdminController {

    private static final int PAGE_SIZE = 30;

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
                redirectAttributes.addFlashAttribute("qrCodeDataUri", qrCodeService.genererDataUri(urlSuivi));
            } catch (RuntimeException exception) {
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
    public String operations(
            @RequestParam(required = false) String code,
            @RequestParam(defaultValue = "0") int page,
            Model model
    ) {
        String reference = code == null ? "" : code.trim();
        if (!reference.isEmpty()) {
            model.addAttribute("codeRecherche", reference);
            model.addAttribute("operation", operationService.rechercherParReference(reference));
            model.addAttribute("statuts", StatutOperation.values());
            model.addAttribute("changementStatut", new ChangementStatutDTO(null, ""));
            return "admin/operations";
        }

        Page<Operation> operations = operationService.listerOperations(
                PageRequest.of(Math.max(page, 0), PAGE_SIZE, Sort.by(Sort.Direction.DESC, "dateCreation"))
        );
        model.addAttribute("operationsPage", operations);
        model.addAttribute("currentPage", operations.getNumber());
        model.addAttribute("totalPages", operations.getTotalPages());
        return "admin/operations";
    }

    @PostMapping("/operations/{code}/status")
    public String changeStatus(
            @PathVariable String code,
            @Valid @ModelAttribute("changementStatut") ChangementStatutDTO changement,
            BindingResult bindingResult,
            @AuthenticationPrincipal UserDetails administrateur,
            Model model,
            RedirectAttributes redirectAttributes
    ) {
        if (bindingResult.hasErrors()) {
            model.addAttribute("codeRecherche", code);
            model.addAttribute("operation", operationService.rechercherParReference(code));
            model.addAttribute("statuts", StatutOperation.values());
            return "admin/operations";
        }

        try {
            operationService.changerStatut(code, changement, administrateur.getUsername());
            redirectAttributes.addFlashAttribute("flashSuccess", "Le statut de l'opération a été mis à jour.");
        } catch (IllegalStateException exception) {
            redirectAttributes.addFlashAttribute("flashError", exception.getMessage());
        } catch (RuntimeException exception) {
            redirectAttributes.addFlashAttribute(
                    "flashError", "Une erreur est survenue. Le statut n'a pas pu être modifié."
            );
        }
        return "redirect:/admin/operations?code=" + code;
    }

    @GetMapping("/history")
    public String history(@RequestParam(defaultValue = "0") int page, Model model) {
        var historiquePage = operationService.historiqueGlobal(
                PageRequest.of(Math.max(page, 0), PAGE_SIZE, Sort.by(Sort.Direction.DESC, "dateChangement"))
        );
        model.addAttribute("historiquePage", historiquePage);
        return "admin/history";
    }

    private OperationFormDTO formulaireVide() {
        return new OperationFormDTO("", "", "", "", "", "", "", "", "", null, "USD");
    }
}
