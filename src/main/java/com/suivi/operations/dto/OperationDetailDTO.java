package com.suivi.operations.dto;

import com.suivi.operations.model.StatutOperation;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

public record OperationDetailDTO(
        Long id,
        String codeSuivi,
        String expediteurNom,
        String expediteurContact,
        String destinataireNom,
        String destinataireContact,
        String banqueBeneficiaire,
        String ibanBeneficiaire,
        String bicBeneficiaire,
        String numeroCompteBeneficiaire,
        String description,
        BigDecimal montant,
        String devise,
        StatutOperation statut,
        LocalDateTime dateCreation,
        LocalDateTime dateMaj,
        List<HistoriqueDTO> historique
) {
    public OperationDetailDTO {
        historique = historique == null ? List.of() : List.copyOf(historique);
    }
}
