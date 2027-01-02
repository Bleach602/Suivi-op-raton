package com.suivi.operations.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;

public record OperationFormDTO(
        @NotBlank(message = "Le nom de l'expéditeur est obligatoire.")
        @Size(max = 150) String expediteurNom,
        @Size(max = 100) String expediteurContact,
        @NotBlank(message = "Le nom du destinataire est obligatoire.")
        @Size(max = 150) String destinataireNom,
        @Size(max = 100) String destinataireContact,
        @Size(max = 150) String banqueBeneficiaire,
        @Size(max = 34) String ibanBeneficiaire,
        @Size(max = 11) String bicBeneficiaire,
        @Size(max = 40) String numeroCompteBeneficiaire,
        @NotBlank(message = "La description de l'opération est obligatoire.")
        @Size(max = 1000) String description,
        @NotNull(message = "Le montant est obligatoire.")
        @DecimalMin(value = "0.01", message = "Le montant doit être supérieur à zéro.")
        @Digits(integer = 17, fraction = 2, message = "Le montant ne peut dépasser deux décimales.")
        BigDecimal montant,
        @NotBlank(message = "La devise est obligatoire.")
        @Pattern(regexp = "[A-Z]{3}", message = "La devise doit être un code de trois lettres majuscules.")
        String devise
) {
}
