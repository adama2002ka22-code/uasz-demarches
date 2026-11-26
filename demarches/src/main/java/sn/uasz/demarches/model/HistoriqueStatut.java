package sn.uasz.demarches.model;

import jakarta.persistence.*;

import java.time.LocalDateTime;

/** Journal d'audit : chaque changement de statut d'un dossier est trace ici. */
@Entity
public class HistoriqueStatut {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(optional = false)
    private Dossier dossier;

    @Enumerated(EnumType.STRING)
    private StatutDossier ancienStatut;

    @Enumerated(EnumType.STRING)
    private StatutDossier nouveauStatut;

    private LocalDateTime date = LocalDateTime.now();

    @ManyToOne
    private Utilisateur auteur;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public Dossier getDossier() { return dossier; }
    public void setDossier(Dossier dossier) { this.dossier = dossier; }

    public StatutDossier getAncienStatut() { return ancienStatut; }
    public void setAncienStatut(StatutDossier ancienStatut) { this.ancienStatut = ancienStatut; }

    public StatutDossier getNouveauStatut() { return nouveauStatut; }
    public void setNouveauStatut(StatutDossier nouveauStatut) { this.nouveauStatut = nouveauStatut; }

    public LocalDateTime getDate() { return date; }
    public void setDate(LocalDateTime date) { this.date = date; }

    public Utilisateur getAuteur() { return auteur; }
    public void setAuteur(Utilisateur auteur) { this.auteur = auteur; }
}
