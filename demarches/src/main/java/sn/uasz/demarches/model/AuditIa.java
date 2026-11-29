package sn.uasz.demarches.model;

import jakarta.persistence.*;

import java.time.LocalDateTime;

/**
 * Trace anonymisee des decisions de l'assistant IA (audit, transparence, recours).
 * Aucun nom ni matricule n'est enregistre ; le texte est tronque a 60 caracteres.
 */
@Entity
public class AuditIa {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private LocalDateTime horodatage = LocalDateTime.now();

    private String source; // ORIENTATION, PRE_CONTROLE, AUTO_VALIDATION

    @Column(length = 80)
    private String texteTronque;

    private String categoriePredite;

    private String serviceCompetent;

    private double confiance;

    private String decision; // automatique | agent | hors-vocabulaire

    private Integer delaiEstimeJours;

    private String ufr; // statistique d'equite anonymisee (sans PII)

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public LocalDateTime getHorodatage() { return horodatage; }
    public void setHorodatage(LocalDateTime horodatage) { this.horodatage = horodatage; }

    public String getSource() { return source; }
    public void setSource(String source) { this.source = source; }

    public String getTexteTronque() { return texteTronque; }
    public void setTexteTronque(String texteTronque) { this.texteTronque = texteTronque; }

    public String getCategoriePredite() { return categoriePredite; }
    public void setCategoriePredite(String categoriePredite) { this.categoriePredite = categoriePredite; }

    public String getServiceCompetent() { return serviceCompetent; }
    public void setServiceCompetent(String serviceCompetent) { this.serviceCompetent = serviceCompetent; }

    public double getConfiance() { return confiance; }
    public void setConfiance(double confiance) { this.confiance = confiance; }

    public String getDecision() { return decision; }
    public void setDecision(String decision) { this.decision = decision; }

    public Integer getDelaiEstimeJours() { return delaiEstimeJours; }
    public void setDelaiEstimeJours(Integer delaiEstimeJours) { this.delaiEstimeJours = delaiEstimeJours; }

    public String getUfr() { return ufr; }
    public void setUfr(String ufr) { this.ufr = ufr; }
}
