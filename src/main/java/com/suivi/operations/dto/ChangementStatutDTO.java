package com.suivi.operations.dto;

import com.suivi.operations.model.StatutOperation;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record ChangementStatutDTO(
        @NotNull StatutOperation nouveauStatut,
        @Size(max = 1000) String commentaire
) {
}
