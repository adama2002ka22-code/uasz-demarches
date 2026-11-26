package sn.uasz.demarches.model;

import jakarta.persistence.*;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Entity
public class Dossier {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private String typeDemande; // ATTESTATION, BOURSE, RELEVE_NOTES, ...

    private String serviceCompetent;

    @Enumerated(EnumType.STRING)
    private StatutDossier statut = StatutDossier.RECU;

    private LocalDateTime dateDepot = LocalDateTime.now();

    private LocalDate dateLimite;

    @Column(length = 1000)
    private String commentaireEtudiant;

    @Column(length = 1000)
    private String motifDecision;

    private LocalDateTime dateDecision;

    private String agentDecisionNom;

    @Column(unique = true)
    private String codeVerification;

    @Column(length = 1000)
    private String recoursMotif;

    private LocalDateTime recoursDate;

    /** Consentement explicite au traitement des donnees (Loi n° 2008-12 / CDP Senegal). */
    private boolean consentementCdp = true;

    @ManyToOne(optional = false)
    private Utilisateur etudiant;

    @OneToMany(mappedBy = "dossier", cascade = CascadeType.ALL)
    private List<Piece> pieces = new ArrayList<>();

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public String getTypeDemande() { return typeDemande; }
    public void setTypeDemande(String typeDemande) { this.typeDemande = typeDemande; }

    public String getServiceCompetent() { return serviceCompetent; }
    public void setServiceCompetent(String serviceCompetent) { this.serviceCompetent = serviceCompetent; }

    public StatutDossier getStatut() { return statut; }
    public void setStatut(StatutDossier statut) { this.statut = statut; }

    public LocalDateTime getDateDepot() { return dateDepot; }
    public void setDateDepot(LocalDateTime dateDepot) { this.dateDepot = dateDepot; }

    public LocalDate getDateLimite() { return dateLimite; }
    public void setDateLimite(LocalDate dateLimite) { this.dateLimite = dateLimite; }

    public String getCommentaireEtudiant() { return commentaireEtudiant; }
    public void setCommentaireEtudiant(String commentaireEtudiant) { this.commentaireEtudiant = commentaireEtudiant; }

    public String getMotifDecision() { return motifDecision; }
    public void setMotifDecision(String motifDecision) { this.motifDecision = motifDecision; }

    public LocalDateTime getDateDecision() { return dateDecision; }
    public void setDateDecision(LocalDateTime dateDecision) { this.dateDecision = dateDecision; }

    public String getAgentDecisionNom() { return agentDecisionNom; }
    public void setAgentDecisionNom(String agentDecisionNom) { this.agentDecisionNom = agentDecisionNom; }

    public String getCodeVerification() { return codeVerification; }
    public void setCodeVerification(String codeVerification) { this.codeVerification = codeVerification; }

    public String getRecoursMotif() { return recoursMotif; }
    public void setRecoursMotif(String recoursMotif) { this.recoursMotif = recoursMotif; }

    public LocalDateTime getRecoursDate() { return recoursDate; }
    public void setRecoursDate(LocalDateTime recoursDate) { this.recoursDate = recoursDate; }

    public boolean isConsentementCdp() { return consentementCdp; }
    public void setConsentementCdp(boolean consentementCdp) { this.consentementCdp = consentementCdp; }

    public Utilisateur getEtudiant() { return etudiant; }
    public void setEtudiant(Utilisateur etudiant) { this.etudiant = etudiant; }

    public List<Piece> getPieces() { return pieces; }
    public void setPieces(List<Piece> pieces) { this.pieces = pieces; }
}
