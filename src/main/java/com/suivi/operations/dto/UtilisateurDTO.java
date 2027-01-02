package com.suivi.operations.dto;

import com.suivi.operations.model.Role;
import java.time.LocalDateTime;

public record UtilisateurDTO(
        Long id,
        String nom,
        String email,
        String telephone,
        Role role,
        boolean actif,
        LocalDateTime dateCreation
) {
}
