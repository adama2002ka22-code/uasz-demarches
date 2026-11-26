package sn.uasz.demarches.model;

import jakarta.persistence.*;
import java.time.LocalDateTime;

/** Ticket numerique de file d'attente pour le guichet de la Scolarite. */
@Entity
public class TicketGuichet {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String numero; // Ex: A-001

    private String service;

    private String etudiantNom;

    private String etudiantMatricule;

    /** EN_ATTENTE, APPELE, TERMINE */
    private String statut = "EN_ATTENTE";

    private int guichet = 1;

    private LocalDateTime dateCreation = LocalDateTime.now();

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public String getNumero() { return numero; }
    public void setNumero(String numero) { this.numero = numero; }

    public String getService() { return service; }
    public void setService(String service) { this.service = service; }

    public String getEtudiantNom() { return etudiantNom; }
    public void setEtudiantNom(String etudiantNom) { this.etudiantNom = etudiantNom; }

    public String getEtudiantMatricule() { return etudiantMatricule; }
    public void setEtudiantMatricule(String etudiantMatricule) { this.etudiantMatricule = etudiantMatricule; }

    public String getStatut() { return statut; }
    public void setStatut(String statut) { this.statut = statut; }

    public int getGuichet() { return guichet; }
    public void setGuichet(int guichet) { this.guichet = guichet; }

    public LocalDateTime getDateCreation() { return dateCreation; }
    public void setDateCreation(LocalDateTime dateCreation) { this.dateCreation = dateCreation; }
}
