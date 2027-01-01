package com.suivi.operations.controller;

import com.suivi.operations.dto.ProfilDTO;
import com.suivi.operations.dto.ProfilFormDTO;
import com.suivi.operations.service.ProfilService;
import com.suivi.operations.service.UtilisateurDetailsService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.web.context.HttpSessionSecurityContextRepository;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@RequestMapping("/admin/profile")
public class ProfilController {

    private final ProfilService profilService;
    private final UtilisateurDetailsService utilisateurDetailsService;
    private final HttpSessionSecurityContextRepository securityContextRepository =
            new HttpSessionSecurityContextRepository();

    public ProfilController(
            ProfilService profilService,
            UtilisateurDetailsService utilisateurDetailsService
    ) {
        this.profilService = profilService;
        this.utilisateurDetailsService = utilisateurDetailsService;
    }

    @GetMapping
    public String afficherProfil(Authentication authentication, Model model) {
        ProfilDTO profil = profilService.obtenirProfil(authentication.getName());
        model.addAttribute("profil", profil);
        model.addAttribute("profilForm", formulaireDepuis(profil));
        return "admin/profile";
    }

    @PostMapping
    public String mettreAJourProfil(
            @Valid @ModelAttribute("profilForm") ProfilFormDTO formulaire,
            BindingResult bindingResult,
            Authentication authentication,
            Model model,
            RedirectAttributes redirectAttributes,
            HttpServletRequest request,
            HttpServletResponse response
    ) {
        ProfilDTO profilActuel = profilService.obtenirProfil(authentication.getName());

        if (bindingResult.hasErrors()) {
            model.addAttribute("profil", profilActuel);
            return "admin/profile";
        }

        try {
            ProfilDTO profilMisAJour = profilService.mettreAJourProfil(authentication.getName(), formulaire);
            actualiserAuthentification(profilMisAJour.email(), request, response);
            redirectAttributes.addFlashAttribute(
                    "flashSuccess",
                    "Votre profil a été mis à jour avec succès."
            );
            return "redirect:/admin/profile";
        } catch (IllegalArgumentException exception) {
            model.addAttribute("profil", profilActuel);
            model.addAttribute("flashError", exception.getMessage());
            return "admin/profile";
        }
    }

    private void actualiserAuthentification(
            String nouvelEmail,
            HttpServletRequest request,
            HttpServletResponse response
    ) {
        UserDetails userDetails = utilisateurDetailsService.loadUserByUsername(nouvelEmail);
        Authentication nouvelleAuthentification = new UsernamePasswordAuthenticationToken(
                userDetails,
                null,
                userDetails.getAuthorities()
        );

        SecurityContext contexte = SecurityContextHolder.createEmptyContext();
        contexte.setAuthentication(nouvelleAuthentification);
        SecurityContextHolder.setContext(contexte);
        securityContextRepository.saveContext(contexte, request, response);
    }

    private ProfilFormDTO formulaireDepuis(ProfilDTO profil) {
        return new ProfilFormDTO(
                profil.nom(),
                profil.email(),
                profil.telephone(),
                "",
                "",
                ""
        );
    }
}
