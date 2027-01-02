package com.suivi.operations.model;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "historique_statut")
public class HistoriqueStatut {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "operation_id", nullable = false)
    private Operation operation;

    @Enumerated(EnumType.STRING)
    @Column(name = "ancien_statut", length = 30)
    private StatutOperation ancienStatut;

    @Enumerated(EnumType.STRING)
    @Column(name = "nouveau_statut", nullable = false, length = 30)
    private StatutOperation nouveauStatut;

    @Column(length = 1000)
    private String commentaire;

    @Column(name = "date_changement", nullable = false, updatable = false)
    private LocalDateTime dateChangement;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "modifie_par_id", nullable = false)
    private Utilisateur modifiePar;

    protected HistoriqueStatut() {
    }

    public HistoriqueStatut(Operation operation, StatutOperation ancienStatut,
                            StatutOperation nouveauStatut, String commentaire,
                            Utilisateur modifiePar) {
        this.operation = operation;
        this.ancienStatut = ancienStatut;
        this.nouveauStatut = nouveauStatut;
        this.commentaire = commentaire;
        this.modifiePar = modifiePar;
    }

    @PrePersist
    protected void onCreate() {
        if (dateChangement == null) {
            dateChangement = LocalDateTime.now();
        }
    }

    public Long getId() { return id; }
    public Operation getOperation() { return operation; }
    public StatutOperation getAncienStatut() { return ancienStatut; }
    public StatutOperation getNouveauStatut() { return nouveauStatut; }
    public String getCommentaire() { return commentaire; }
    public LocalDateTime getDateChangement() { return dateChangement; }
    public Utilisateur getModifiePar() { return modifiePar; }
}
