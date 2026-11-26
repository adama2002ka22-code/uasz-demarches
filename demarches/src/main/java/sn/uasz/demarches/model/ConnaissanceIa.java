package sn.uasz.demarches.model;

import jakarta.persistence.*;
import java.time.LocalDateTime;

/** Règle de connaissance Q&R ajoutée directement par l'administrateur pour enrichir le chatbot sans redémarrer. */
@Entity
public class ConnaissanceIa {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 300)
    private String motsCles;

    @Column(nullable = false, length = 1500)
    private String reponse;

    @Column(length = 120)
    private String categorie;

    private LocalDateTime dateCreation = LocalDateTime.now();

    public Long getId() { return id; }
    public String getMotsCles() { return motsCles; }
    public void setMotsCles(String motsCles) { this.motsCles = motsCles; }
    public String getReponse() { return reponse; }
    public void setReponse(String reponse) { this.reponse = reponse; }
    public String getCategorie() { return categorie; }
    public void setCategorie(String categorie) { this.categorie = categorie; }
    public LocalDateTime getDateCreation() { return dateCreation; }
    public void setDateCreation(LocalDateTime dateCreation) { this.dateCreation = dateCreation; }
}
