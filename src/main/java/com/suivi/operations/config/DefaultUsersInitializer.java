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

    private static final String PHONE_PATTERN = "^\\+[1-9][0-9]{7,14}$";

    private final UtilisateurRepository utilisateurRepository;
    private final PasswordEncoder passwordEncoder;

    @Value("${PITB_ADMIN_NAME:}")
    private String adminName;

    @Value("${PITB_ADMIN_EMAIL:}")
    private String adminEmail;

    @Value("${PITB_ADMIN_PASSWORD:}")
    private String adminPassword;

    @Value("${PITB_ADMIN_PHONE:}")
    private String adminPhone;

    @Value("${PITB_SYSTEM_NAME:}")
    private String systemName;

    @Value("${PITB_SYSTEM_EMAIL:}")
    private String systemEmail;

    @Value("${PITB_SYSTEM_PASSWORD:}")
    private String systemPassword;

    @Value("${PITB_SYSTEM_PHONE:}")
    private String systemPhone;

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

        createOrCompleteAccount(adminName, adminEmail, adminPassword, adminPhone, Role.ADMIN);
        createOrCompleteAccount(systemName, systemEmail, systemPassword, systemPhone, Role.ADMIN_SYSTEME);
    }

    private void createOrCompleteAccount(
            String name,
            String email,
            String rawPassword,
            String phone,
            Role role
    ) {
        var existing = utilisateurRepository.findByEmailIgnoreCase(email.trim());

        if (existing.isPresent()) {
            Utilisateur utilisateur = existing.get();
            if (utilisateur.getTelephone() == null || utilisateur.getTelephone().isBlank()) {
                utilisateur.setTelephone(phone.trim());
                utilisateurRepository.save(utilisateur);
            }
            return;
        }

        Utilisateur utilisateur = new Utilisateur(
                name.trim(),
                email.trim().toLowerCase(),
                passwordEncoder.encode(rawPassword),
                phone.trim(),
                role
        );

        utilisateurRepository.save(utilisateur);
    }

    private void validateCredentials() {
        requireValue(adminName, "PITB_ADMIN_NAME");
        requireValue(adminEmail, "PITB_ADMIN_EMAIL");
        requireValue(adminPassword, "PITB_ADMIN_PASSWORD");
        requireValue(adminPhone, "PITB_ADMIN_PHONE");
        requireValue(systemName, "PITB_SYSTEM_NAME");
        requireValue(systemEmail, "PITB_SYSTEM_EMAIL");
        requireValue(systemPassword, "PITB_SYSTEM_PASSWORD");
        requireValue(systemPhone, "PITB_SYSTEM_PHONE");

        if (adminEmail.trim().equalsIgnoreCase(systemEmail.trim())) {
            throw new IllegalStateException("Les adresses email des deux comptes initiaux doivent être différentes.");
        }

        if (adminPassword.length() < 8 || systemPassword.length() < 8) {
            throw new IllegalStateException("Les mots de passe initiaux doivent contenir au moins 8 caractères.");
        }

        validatePhone(adminPhone, "PITB_ADMIN_PHONE");
        validatePhone(systemPhone, "PITB_SYSTEM_PHONE");
    }

    private void validatePhone(String phone, String propertyName) {
        if (!phone.trim().matches(PHONE_PATTERN)) {
            throw new IllegalStateException(
                    "La variable " + propertyName + " doit respecter le format international, par exemple +237690000000."
            );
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
