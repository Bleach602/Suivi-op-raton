package com.suivi.operations.dto;

import com.suivi.operations.model.StatutOperation;

import java.time.LocalDateTime;

public record HistoriqueDTO(
        Long id,
        String codeSuivi,
        StatutOperation ancienStatut,
        StatutOperation nouveauStatut,
        String commentaire,
        LocalDateTime dateChangement,
        String modifiePar
) {
}
