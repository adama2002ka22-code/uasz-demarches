package sn.uasz.demarches.model;

import jakarta.persistence.*;

import java.util.Arrays;
import java.util.List;

/** Procedure administrative configurable par l'administrateur (catalogue multi-services UASZ). */
@Entity
public class Procedure {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(unique = true, nullable = false)
    private String code;

    @Column(nullable = false)
    private String libelle;

    @Column(nullable = false)
    private String serviceCompetent;

    @Column(length = 1000)
    private String description;

    @Column(length = 1000)
    private String etapes;

    /** Codes de pieces obligatoires separes par des virgules (ex: CNI,CERTIFICAT_SCOLARITE). */
    @Column(length = 500)
    private String piecesRequises;

    /** Delai cible de traitement en jours ouvres (SLA). */
    private int delaiJours = 3;

    private boolean active = true;

    public List<String> listePiecesRequises() {
        if (piecesRequises == null || piecesRequises.isBlank()) {
            return List.of();
        }
        return Arrays.stream(piecesRequises.split(","))
                .map(String::trim)
                .filter(s -> !s.isEmpty())
                .toList();
    }

    public List<String> listeEtapes() {
        if (etapes == null || etapes.isBlank()) {
            return List.of();
        }
        return Arrays.stream(etapes.split("\\|"))
                .map(String::trim)
                .filter(s -> !s.isEmpty())
                .toList();
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public String getCode() { return code; }
    public void setCode(String code) { this.code = code; }

    public String getLibelle() { return libelle; }
    public void setLibelle(String libelle) { this.libelle = libelle; }

    public String getServiceCompetent() { return serviceCompetent; }
    public void setServiceCompetent(String serviceCompetent) { this.serviceCompetent = serviceCompetent; }

    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }

    public String getEtapes() { return etapes; }
    public void setEtapes(String etapes) { this.etapes = etapes; }

    public String getPiecesRequises() { return piecesRequises; }
    public void setPiecesRequises(String piecesRequises) { this.piecesRequises = piecesRequises; }

    public int getDelaiJours() { return delaiJours; }
    public void setDelaiJours(int delaiJours) { this.delaiJours = delaiJours; }

    public boolean isActive() { return active; }
    public void setActive(boolean active) { this.active = active; }
}
