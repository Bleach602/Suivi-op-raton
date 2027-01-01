package com.suivi.operations.service;

import com.suivi.operations.dto.OperationFormDTO;
import com.suivi.operations.model.HistoriqueStatut;
import com.suivi.operations.model.Operation;
import com.suivi.operations.model.StatutOperation;
import com.suivi.operations.model.Utilisateur;
import com.suivi.operations.repository.HistoriqueStatutRepository;
import com.suivi.operations.repository.OperationRepository;
import com.suivi.operations.repository.UtilisateurRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.security.SecureRandom;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

@Service
public class OperationService {

    private static final DateTimeFormatter REFERENCE_DATE_FORMAT =
            DateTimeFormatter.ofPattern("yyyyMMddHHmmss");
    private static final SecureRandom RANDOM = new SecureRandom();

    private final OperationRepository operationRepository;
    private final HistoriqueStatutRepository historiqueStatutRepository;
    private final UtilisateurRepository utilisateurRepository;

    public OperationService(OperationRepository operationRepository,
                            HistoriqueStatutRepository historiqueStatutRepository,
                            UtilisateurRepository utilisateurRepository) {
        this.operationRepository = operationRepository;
        this.historiqueStatutRepository = historiqueStatutRepository;
        this.utilisateurRepository = utilisateurRepository;
    }

    @Transactional
    public Operation creerOperation(OperationFormDTO formulaire, String emailAdministrateur) {
        Utilisateur administrateur = utilisateurRepository.findByEmailIgnoreCase(emailAdministrateur)
                .orElseThrow(() -> new IllegalStateException("Le compte administrateur connecté est introuvable."));

        Operation operation = new Operation();
        operation.setCodeSuivi(genererReferenceUnique());
        operation.setExpediteurNom(formulaire.expediteurNom().trim());
        operation.setExpediteurContact(normaliser(formulaire.expediteurContact()));
        operation.setDestinataireNom(formulaire.destinataireNom().trim());
        operation.setDestinataireContact(normaliser(formulaire.destinataireContact()));
        operation.setDescription(normaliser(formulaire.description()));
        operation.setMontant(formulaire.montant());
        operation.setDevise(formulaire.devise());
        operation.setStatut(StatutOperation.CREEE);
        operation.setCreePar(administrateur);

        Operation operationEnregistree = operationRepository.save(operation);

        HistoriqueStatut historiqueInitial = new HistoriqueStatut(
                operationEnregistree,
                null,
                StatutOperation.CREEE,
                "Création de l'opération.",
                administrateur
        );
        historiqueStatutRepository.save(historiqueInitial);

        return operationEnregistree;
    }

    private String genererReferenceUnique() {
        for (int tentative = 0; tentative < 10; tentative++) {
            String horodatage = LocalDateTime.now().format(REFERENCE_DATE_FORMAT);
            String suffixe = String.format("%06d", RANDOM.nextInt(1_000_000));
            String reference = "TRN-" + horodatage + "-" + suffixe;

            if (!operationRepository.existsByCodeSuivi(reference)) {
                return reference;
            }
        }

        throw new IllegalStateException("Impossible de générer une référence de suivi unique. Réessayez.");
    }

    private String normaliser(String valeur) {
        return valeur == null || valeur.isBlank() ? null : valeur.trim();
    }
}
