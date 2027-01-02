package com.suivi.operations.service;

import com.suivi.operations.dto.ChangementStatutDTO;
import com.suivi.operations.dto.HistoriqueDTO;
import com.suivi.operations.dto.OperationDetailDTO;
import com.suivi.operations.dto.OperationFormDTO;
import com.suivi.operations.model.HistoriqueStatut;
import com.suivi.operations.model.Operation;
import com.suivi.operations.model.Role;
import com.suivi.operations.model.StatutOperation;
import com.suivi.operations.model.Utilisateur;
import com.suivi.operations.repository.HistoriqueStatutRepository;
import com.suivi.operations.repository.OperationRepository;
import com.suivi.operations.repository.UtilisateurRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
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
        Utilisateur administrateur = trouverAdministrateur(emailAdministrateur);

        Operation operation = new Operation();
        operation.setCodeSuivi(genererReferenceUnique());
        operation.setExpediteurNom(formulaire.expediteurNom().trim());
        operation.setExpediteurContact(normaliser(formulaire.expediteurContact()));
        operation.setDestinataireNom(formulaire.destinataireNom().trim());
        operation.setDestinataireContact(normaliser(formulaire.destinataireContact()));
        operation.setBanqueBeneficiaire(normaliser(formulaire.banqueBeneficiaire()));
        operation.setIbanBeneficiaire(normaliser(formulaire.ibanBeneficiaire()));
        operation.setBicBeneficiaire(normaliser(formulaire.bicBeneficiaire()));
        operation.setNumeroCompteBeneficiaire(normaliser(formulaire.numeroCompteBeneficiaire()));
        operation.setDescription(normaliser(formulaire.description()));
        operation.setMontant(formulaire.montant());
        operation.setDevise(formulaire.devise());
        operation.setStatut(StatutOperation.CREEE);
        operation.setCreePar(administrateur);

        Operation operationEnregistree = operationRepository.save(operation);
        historiqueStatutRepository.save(new HistoriqueStatut(
                operationEnregistree, null, StatutOperation.CREEE,
                "Création de l'opération.", administrateur
        ));
        return operationEnregistree;
    }

    @Transactional(readOnly = true)
    public Page<Operation> listerOperations(Pageable pageable) {
        return operationRepository.findAllByOrderByDateCreationDesc(pageable);
    }

    @Transactional(readOnly = true)
    public boolean existeParReference(String reference) {
        return reference != null && !reference.isBlank()
                && operationRepository.existsByCodeSuivi(reference.trim());
    }

    @Transactional(readOnly = true)
    public OperationDetailDTO rechercherParReference(String reference) {
        if (reference == null || reference.isBlank()) {
            return null;
        }
        return operationRepository.findByCodeSuivi(reference.trim())
                .map(this::convertirEnDetail)
                .orElse(null);
    }

    @Transactional
    public void changerStatut(String reference, ChangementStatutDTO changement,
                              String emailAdministrateur) {
        Operation operation = operationRepository.findByCodeSuivi(reference)
                .orElseThrow(() -> new IllegalStateException("Aucune opération ne correspond à cette référence."));
        Utilisateur administrateur = trouverAdministrateur(emailAdministrateur);

        StatutOperation ancienStatut = operation.getStatut();
        if (ancienStatut == changement.nouveauStatut()) {
            throw new IllegalStateException("Cette opération possède déjà ce statut.");
        }

        operation.setStatut(changement.nouveauStatut());
        operationRepository.save(operation);
        historiqueStatutRepository.save(new HistoriqueStatut(
                operation,
                ancienStatut,
                changement.nouveauStatut(),
                normaliser(changement.commentaire()),
                administrateur
        ));
    }

    @Transactional(readOnly = true)
    public Page<HistoriqueDTO> historiqueGlobal(Pageable pageable) {
        return historiqueStatutRepository.findAllByOrderByDateChangementDesc(pageable)
                .map(this::convertirHistorique);
    }

    private OperationDetailDTO convertirEnDetail(Operation operation) {
        var historique = historiqueStatutRepository
                .findByOperationIdOrderByDateChangementDesc(operation.getId())
                .stream()
                .map(this::convertirHistorique)
                .toList();

        return new OperationDetailDTO(
                operation.getId(),
                operation.getCodeSuivi(),
                operation.getExpediteurNom(),
                operation.getExpediteurContact(),
                operation.getDestinataireNom(),
                operation.getDestinataireContact(),
                operation.getBanqueBeneficiaire(),
                operation.getIbanBeneficiaire(),
                operation.getBicBeneficiaire(),
                operation.getNumeroCompteBeneficiaire(),
                operation.getDescription(),
                operation.getMontant(),
                operation.getDevise(),
                operation.getStatut(),
                operation.getDateCreation(),
                operation.getDateMaj(),
                historique
        );
    }

    private HistoriqueDTO convertirHistorique(HistoriqueStatut historique) {
        return new HistoriqueDTO(
                historique.getId(),
                historique.getOperation().getCodeSuivi(),
                historique.getAncienStatut(),
                historique.getNouveauStatut(),
                historique.getCommentaire(),
                historique.getDateChangement(),
                historique.getModifiePar().getNom()
        );
    }

    private Utilisateur trouverAdministrateur(String email) {
        Utilisateur administrateur = utilisateurRepository.findByEmailIgnoreCase(email)
                .orElseThrow(() -> new IllegalStateException("Le compte administrateur connecté est introuvable."));
        if (!administrateur.isActif() || administrateur.getRole() != Role.ADMIN) {
            throw new IllegalStateException("Ce compte n'est pas autorisé à gérer les opérations.");
        }
        return administrateur;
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
