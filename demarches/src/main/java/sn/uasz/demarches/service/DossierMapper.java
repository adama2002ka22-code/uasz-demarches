package sn.uasz.demarches.service;

import org.springframework.stereotype.Component;
import sn.uasz.demarches.dto.DossierResponse;
import sn.uasz.demarches.dto.DossierResponse.HistoriqueDto;
import sn.uasz.demarches.dto.DossierResponse.PieceDto;
import sn.uasz.demarches.model.Dossier;
import sn.uasz.demarches.model.Procedure;
import sn.uasz.demarches.model.StatutDossier;
import sn.uasz.demarches.repository.HistoriqueStatutRepository;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

/** Transforme l'entite Dossier en reponse JSON propre (sans mot de passe ni boucles). */
@Component
public class DossierMapper {

    private final ReglesVerification regles;
    private final HistoriqueStatutRepository historiqueRepo;
    private final IaAnalyseAvanceeService analyseAvancee;

    public DossierMapper(ReglesVerification regles,
                         HistoriqueStatutRepository historiqueRepo,
                         IaAnalyseAvanceeService analyseAvancee) {
        this.regles = regles;
        this.historiqueRepo = historiqueRepo;
        this.analyseAvancee = analyseAvancee;
    }

    public DossierResponse versReponse(Dossier d) {
        Procedure proc = regles.trouverProcedure(d.getTypeDemande()).orElse(null);
        String libelle = proc != null ? proc.getLibelle() : d.getTypeDemande();
        String service = d.getServiceCompetent() != null
                ? d.getServiceCompetent()
                : (proc != null ? proc.getServiceCompetent() : "Scolarité Centrale");
        int delai = proc != null ? proc.getDelaiJours() : 3;

        boolean ouvert = d.getStatut() != StatutDossier.ACCEPTE && d.getStatut() != StatutDossier.REFUSE;
        boolean depasseLimite = d.getDateLimite() != null && LocalDate.now().isAfter(d.getDateLimite());
        boolean depasseSla = d.getDateDepot() != null
                && LocalDateTime.now().isAfter(d.getDateDepot().plusDays(delai));
        boolean enRetard = ouvert && (depasseLimite || depasseSla);

        String filiere = d.getEtudiant().getFiliere();
        if (d.getEtudiant().getNiveau() != null && !d.getEtudiant().getNiveau().isBlank()) {
            filiere = (filiere != null && !filiere.isBlank())
                    ? d.getEtudiant().getNiveau() + " " + filiere
                    : d.getEtudiant().getNiveau();
        }

        List<PieceDto> pieces = d.getPieces().stream()
                .map(p -> new PieceDto(p.getId(), p.getTypePiece(), p.getNomFichier()))
                .toList();
        List<HistoriqueDto> historique = historiqueRepo.findByDossierIdOrderByDateAsc(d.getId()).stream()
                .map(h -> new HistoriqueDto(
                        h.getAncienStatut() == null ? null : h.getAncienStatut().name(),
                        h.getNouveauStatut().name(),
                        h.getDate(),
                        h.getAuteur() == null ? null : h.getAuteur().getNom()))
                .toList();
        List<String> manquantes = regles.manquantes(d);
        long chargeService = analyseAvancee.compterOuvertsParService(service);
        int delaiEstime = analyseAvancee.estimerDelaiDossier(d, proc, manquantes.size(), chargeService);
        IaAnalyseAvanceeService.AnomalieResult anom = analyseAvancee.evaluerAnomalie(d, manquantes.size());

        return new DossierResponse(
                d.getId(),
                d.getTypeDemande(),
                libelle,
                service,
                delai,
                delaiEstime,
                enRetard,
                anom.detectee(),
                anom.score(),
                anom.motif(),
                d.getStatut().name(),
                d.getDateDepot(),
                d.getDateLimite(),
                d.getCommentaireEtudiant(),
                d.getMotifDecision(),
                d.getDateDecision(),
                d.getAgentDecisionNom(),
                d.getCodeVerification(),
                d.getRecoursMotif(),
                d.getRecoursDate(),
                d.getEtudiant().getNom(),
                d.getEtudiant().getMatricule(),
                d.getEtudiant().getUfr(),
                d.getEtudiant().getDepartement(),
                filiere,
                pieces,
                manquantes,
                historique);
    }
}
