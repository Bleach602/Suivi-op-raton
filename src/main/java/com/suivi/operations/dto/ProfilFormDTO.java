package com.suivi.operations.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record ProfilFormDTO(
        @NotBlank(message = "Le nom est obligatoire.")
        @Size(max = 100, message = "Le nom ne peut pas dépasser 100 caractères.")
        String nom,

        @NotBlank(message = "L'adresse e-mail est obligatoire.")
        @Email(message = "Saisissez une adresse e-mail valide.")
        @Size(max = 180, message = "L'adresse e-mail est trop longue.")
        String email,

        @NotBlank(message = "Le numéro de téléphone international est obligatoire.")
        @Pattern(
                regexp = "^\\+[1-9][0-9]{7,14}$",
                message = "Utilisez le format international, par exemple +237690000000."
        )
        String telephone,

        String motDePasseActuel,

        @Size(min = 8, max = 72, message = "Le nouveau mot de passe doit contenir entre 8 et 72 caractères.")
        String nouveauMotDePasse,

        String confirmationMotDePasse
) {
}
