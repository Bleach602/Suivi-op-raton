package com.suivi.operations.service;

import com.suivi.operations.dto.ProfilDTO;
import com.suivi.operations.dto.ProfilFormDTO;
import com.suivi.operations.model.Utilisateur;
import com.suivi.operations.repository.UtilisateurRepository;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Locale;

@Service
public class ProfilService {

    private final UtilisateurRepository utilisateurRepository;
    private final PasswordEncoder passwordEncoder;

    public ProfilService(
            UtilisateurRepository utilisateurRepository,
            PasswordEncoder passwordEncoder
    ) {
        this.utilisateurRepository = utilisateurRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Transactional(readOnly = true)
    public ProfilDTO obtenirProfil(String emailAuthentifie) {
        Utilisateur utilisateur = trouverUtilisateur(emailAuthentifie);
        return convertirEnDTO(utilisateur);
    }

    @Transactional
    public ProfilDTO mettreAJourProfil(String emailAuthentifie, ProfilFormDTO formulaire) {
        Utilisateur utilisateur = trouverUtilisateur(emailAuthentifie);

        String nom = formulaire.nom().trim();
        String email = formulaire.email().trim().toLowerCase(Locale.ROOT);
        String telephone = formulaire.telephone().trim();

        if (!utilisateur.getEmail().equalsIgnoreCase(email)
                && utilisateurRepository.existsByEmailIgnoreCase(email)) {
            throw new IllegalArgumentException("Cette adresse e-mail est déjà utilisée par un autre compte.");
        }

        verifierChangementMotDePasse(utilisateur, formulaire);

        utilisateur.setNom(nom);
        utilisateur.setEmail(email);
        utilisateur.setTelephone(telephone);

        if (formulaire.nouveauMotDePasse() != null && !formulaire.nouveauMotDePasse().isBlank()) {
            utilisateur.setMotDePasse(passwordEncoder.encode(formulaire.nouveauMotDePasse()));
        }

        Utilisateur utilisateurEnregistre = utilisateurRepository.save(utilisateur);
        return convertirEnDTO(utilisateurEnregistre);
    }

    private void verifierChangementMotDePasse(Utilisateur utilisateur, ProfilFormDTO formulaire) {
        String nouveauMotDePasse = formulaire.nouveauMotDePasse();
        String confirmation = formulaire.confirmationMotDePasse();
        String motDePasseActuel = formulaire.motDePasseActuel();

        boolean demandeChangement = nouveauMotDePasse != null && !nouveauMotDePasse.isBlank()
                || confirmation != null && !confirmation.isBlank()
                || motDePasseActuel != null && !motDePasseActuel.isBlank();

        if (!demandeChangement) {
            return;
        }

        if (motDePasseActuel == null || motDePasseActuel.isBlank()
                || !passwordEncoder.matches(motDePasseActuel, utilisateur.getMotDePasse())) {
            throw new IllegalArgumentException("Le mot de passe actuel est incorrect.");
        }

        if (nouveauMotDePasse == null || nouveauMotDePasse.isBlank()) {
            throw new IllegalArgumentException("Saisissez le nouveau mot de passe.");
        }

        if (nouveauMotDePasse.length() < 8 || nouveauMotDePasse.length() > 72) {
            throw new IllegalArgumentException("Le nouveau mot de passe doit contenir entre 8 et 72 caractères.");
        }

        if (!nouveauMotDePasse.equals(confirmation)) {
            throw new IllegalArgumentException("La confirmation du nouveau mot de passe ne correspond pas.");
        }

        if (passwordEncoder.matches(nouveauMotDePasse, utilisateur.getMotDePasse())) {
            throw new IllegalArgumentException("Le nouveau mot de passe doit être différent de l'ancien.");
        }
    }

    private Utilisateur trouverUtilisateur(String email) {
        return utilisateurRepository.findByEmailIgnoreCase(email.trim())
                .orElseThrow(() -> new IllegalStateException("Le compte administrateur connecté est introuvable."));
    }

    private ProfilDTO convertirEnDTO(Utilisateur utilisateur) {
        return new ProfilDTO(
                utilisateur.getNom(),
                utilisateur.getEmail(),
                utilisateur.getTelephone()
        );
    }
}
