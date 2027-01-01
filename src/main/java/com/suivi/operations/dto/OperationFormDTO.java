package com.suivi.operations.dto;

import jakarta.validation.constraints.*;
import java.math.BigDecimal;

public record OperationFormDTO(
        @NotBlank @Size(max = 150) String expediteurNom,
        @Size(max = 100) String expediteurContact,
        @NotBlank @Size(max = 150) String destinataireNom,
        @Size(max = 100) String destinataireContact,
        @Size(max = 1000) String description,
        @NotNull @DecimalMin(value = "0.01") @Digits(integer = 17, fraction = 2) BigDecimal montant,
        @NotBlank @Pattern(regexp = "[A-Z]{3}") String devise
) {
}
