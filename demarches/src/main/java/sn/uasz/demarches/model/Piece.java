package sn.uasz.demarches.model;

import jakarta.persistence.*;

@Entity
public class Piece {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private String typePiece; // "CNI", "CERTIFICAT_SCOLARITE", ...

    private String nomFichier;

    @ManyToOne(optional = false)
    private Dossier dossier;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public String getTypePiece() { return typePiece; }
    public void setTypePiece(String typePiece) { this.typePiece = typePiece; }

    public String getNomFichier() { return nomFichier; }
    public void setNomFichier(String nomFichier) { this.nomFichier = nomFichier; }

    public Dossier getDossier() { return dossier; }
    public void setDossier(Dossier dossier) { this.dossier = dossier; }
}
