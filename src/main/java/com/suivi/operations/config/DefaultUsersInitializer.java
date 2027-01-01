package com.suivi.operations.config;

import com.suivi.operations.model.Role;
import com.suivi.operations.model.Utilisateur;
import com.suivi.operations.repository.UtilisateurRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
public class DefaultUsersInitializer implements ApplicationRunner {

    private final UtilisateurRepository utilisateurRepository;
    private final PasswordEncoder passwordEncoder;

    @Value("${PITB_ADMIN_NAME:}")
    private String adminName;

    @Value("${PITB_ADMIN_EMAIL:}")
    private String adminEmail;

    @Value("${PITB_ADMIN_PASSWORD:}")
    private String adminPassword;

    @Value("${PITB_SYSTEM_NAME:}")
    private String systemName;

    @Value("${PITB_SYSTEM_EMAIL:}")
    private String systemEmail;

    @Value("${PITB_SYSTEM_PASSWORD:}")
    private String systemPassword;

    public DefaultUsersInitializer(
            UtilisateurRepository utilisateurRepository,
            PasswordEncoder passwordEncoder
    ) {
        this.utilisateurRepository = utilisateurRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        validateCredentials();

        createIfMissing(adminName, adminEmail, adminPassword, Role.ADMIN);
        createIfMissing(systemName, systemEmail, systemPassword, Role.ADMIN_SYSTEME);
    }

    private void createIfMissing(String name, String email, String rawPassword, Role role) {
        if (utilisateurRepository.existsByEmailIgnoreCase(email)) {
            return;
        }

        Utilisateur utilisateur = new Utilisateur(
                name.trim(),
                email.trim().toLowerCase(),
                passwordEncoder.encode(rawPassword),
                role
        );

        utilisateurRepository.save(utilisateur);
    }

    private void validateCredentials() {
        requireValue(adminName, "PITB_ADMIN_NAME");
        requireValue(adminEmail, "PITB_ADMIN_EMAIL");
        requireValue(adminPassword, "PITB_ADMIN_PASSWORD");
        requireValue(systemName, "PITB_SYSTEM_NAME");
        requireValue(systemEmail, "PITB_SYSTEM_EMAIL");
        requireValue(systemPassword, "PITB_SYSTEM_PASSWORD");

        if (adminEmail.trim().equalsIgnoreCase(systemEmail.trim())) {
            throw new IllegalStateException("Les adresses email des deux comptes initiaux doivent être différentes.");
        }

        if (adminPassword.length() < 12 || systemPassword.length() < 12) {
            throw new IllegalStateException("Les mots de passe initiaux doivent contenir au moins 12 caractères.");
        }
    }

    private void requireValue(String value, String propertyName) {
        if (value == null || value.isBlank()) {
            throw new IllegalStateException(
                    "La variable " + propertyName + " doit être définie dans l'environnement ou le fichier .env."
            );
        }
    }
}
