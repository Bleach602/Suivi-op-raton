package com.suivi.operations.model;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.LocalDateTime;

@Entity
@Table(name = "operation", uniqueConstraints = {
        @UniqueConstraint(name = "uk_operation_code_suivi", columnNames = "code_suivi")
})
public class Operation {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "code_suivi", nullable = false, unique = true, length = 60)
    private String codeSuivi;

    @Column(name = "expediteur_nom", nullable = false, length = 150)
    private String expediteurNom;

    @Column(name = "expediteur_contact", length = 100)
    private String expediteurContact;

    @Column(name = "destinataire_nom", nullable = false, length = 150)
    private String destinataireNom;

    @Column(name = "destinataire_contact", length = 100)
    private String destinataireContact;

    @Column(name = "banque_beneficiaire", length = 150)
    private String banqueBeneficiaire;

    @Column(name = "iban_beneficiaire", length = 34)
    private String ibanBeneficiaire;

    @Column(name = "bic_beneficiaire", length = 11)
    private String bicBeneficiaire;

    @Column(name = "numero_compte_beneficiaire", length = 40)
    private String numeroCompteBeneficiaire;

    @Column(length = 1000)
    private String description;

    @Column(nullable = false, precision = 19, scale = 2)
    private BigDecimal montant;

    @Column(nullable = false, length = 3)
    private String devise;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private StatutOperation statut = StatutOperation.CREEE;

    @Column(name = "date_creation", nullable = false, updatable = false)
    private LocalDateTime dateCreation;

    @Column(name = "date_maj", nullable = false)
    private LocalDateTime dateMaj;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "cree_par_id", nullable = false)
    private Utilisateur creePar;

    public Operation() {
    }

    @PrePersist
    protected void onCreate() {
        LocalDateTime now = LocalDateTime.now();
        if (dateCreation == null) {
            dateCreation = now;
        }
        dateMaj = now;
        if (statut == null) {
            statut = StatutOperation.CREEE;
        }
    }

    @PreUpdate
    protected void onUpdate() {
        dateMaj = LocalDateTime.now();
    }

    public Long getId() { return id; }
    public String getCodeSuivi() { return codeSuivi; }
    public String getExpediteurNom() { return expediteurNom; }
    public String getExpediteurContact() { return expediteurContact; }
    public String getDestinataireNom() { return destinataireNom; }
    public String getDestinataireContact() { return destinataireContact; }
    public String getBanqueBeneficiaire() { return banqueBeneficiaire; }
    public String getIbanBeneficiaire() { return ibanBeneficiaire; }
    public String getBicBeneficiaire() { return bicBeneficiaire; }
    public String getNumeroCompteBeneficiaire() { return numeroCompteBeneficiaire; }
    public String getDescription() { return description; }
    public BigDecimal getMontant() { return montant; }
    public String getDevise() { return devise; }
    public StatutOperation getStatut() { return statut; }
    public LocalDateTime getDateCreation() { return dateCreation; }
    public LocalDateTime getDateMaj() { return dateMaj; }
    public Utilisateur getCreePar() { return creePar; }

    public void setCodeSuivi(String codeSuivi) { this.codeSuivi = codeSuivi; }
    public void setExpediteurNom(String expediteurNom) { this.expediteurNom = expediteurNom; }
    public void setExpediteurContact(String expediteurContact) { this.expediteurContact = expediteurContact; }
    public void setDestinataireNom(String destinataireNom) { this.destinataireNom = destinataireNom; }
    public void setDestinataireContact(String destinataireContact) { this.destinataireContact = destinataireContact; }
    public void setBanqueBeneficiaire(String banqueBeneficiaire) { this.banqueBeneficiaire = banqueBeneficiaire; }
    public void setIbanBeneficiaire(String ibanBeneficiaire) { this.ibanBeneficiaire = ibanBeneficiaire; }
    public void setBicBeneficiaire(String bicBeneficiaire) { this.bicBeneficiaire = bicBeneficiaire; }
    public void setNumeroCompteBeneficiaire(String numeroCompteBeneficiaire) { this.numeroCompteBeneficiaire = numeroCompteBeneficiaire; }
    public void setDescription(String description) { this.description = description; }
    public void setMontant(BigDecimal montant) { this.montant = montant; }
    public void setDevise(String devise) { this.devise = devise; }
    public void setStatut(StatutOperation statut) { this.statut = statut; }
    public void setCreePar(Utilisateur creePar) { this.creePar = creePar; }
}
