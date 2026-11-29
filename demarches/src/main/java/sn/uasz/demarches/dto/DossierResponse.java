package sn.uasz.demarches.dto;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

public record DossierResponse(
        Long id,
        String typeDemande,
        String libelleDemande,
        String serviceCompetent,
        int delaiJours,
        int delaiEstimeJours,
        boolean enRetard,
        boolean anomalieDetectee,
        int scoreAnomalie,
        String motifAnomalie,
        String statut,
        LocalDateTime dateDepot,
        LocalDate dateLimite,
        String commentaireEtudiant,
        String motifDecision,
        LocalDateTime dateDecision,
        String agentDecisionNom,
        String codeVerification,
        String recoursMotif,
        LocalDateTime recoursDate,
        String etudiantNom,
        String etudiantMatricule,
        String etudiantUfr,
        String etudiantDepartement,
        String etudiantFiliere,
        List<PieceDto> pieces,
        List<String> piecesManquantes,
        List<HistoriqueDto> historique
) {
    public record PieceDto(Long id, String typePiece, String nomFichier) {}

    public record HistoriqueDto(String ancienStatut, String nouveauStatut, LocalDateTime date, String auteur) {}
}
