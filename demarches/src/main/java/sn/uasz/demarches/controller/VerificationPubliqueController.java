package sn.uasz.demarches.controller;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import sn.uasz.demarches.model.Dossier;
import sn.uasz.demarches.model.Procedure;
import sn.uasz.demarches.model.StatutDossier;
import sn.uasz.demarches.service.DossierService;
import sn.uasz.demarches.service.QrCodeGenerator;
import sn.uasz.demarches.service.ReglesVerification;

import java.time.LocalDateTime;

/** Verification publique anti-fraude par code unique ou scan QR Code (aucune connexion requise). */
@RestController
@RequestMapping("/api/public")
public class VerificationPubliqueController {

    private final DossierService dossierService;
    private final ReglesVerification regles;
    private final QrCodeGenerator qr;

    @Value("${app.frontend.public-url:http://localhost:4200}")
    private String frontendPublicUrl;

    public VerificationPubliqueController(DossierService dossierService,
                                          ReglesVerification regles,
                                          QrCodeGenerator qr) {
        this.dossierService = dossierService;
        this.regles = regles;
        this.qr = qr;
    }

    public record VerificationResponse(
            boolean authentique,
            boolean valide,
            String codeVerification,
            Long dossierId,
            String typeDemande,
            String libelleDemande,
            String serviceCompetent,
            String beneficiaire,
            String matricule,
            String filiere,
            String statut,
            LocalDateTime dateDepot,
            LocalDateTime dateDecision,
            String agentSignataire,
            String qrSvg
    ) {}

    @GetMapping("/verifier/{code}")
    public VerificationResponse verifier(@PathVariable String code) {
        Dossier d = dossierService.trouverParCodeVerification(code);
        Procedure proc = regles.trouverProcedure(d.getTypeDemande()).orElse(null);
        String libelle = proc != null ? proc.getLibelle() : d.getTypeDemande();
        String service = d.getServiceCompetent() != null
                ? d.getServiceCompetent()
                : (proc != null ? proc.getServiceCompetent() : "Scolarité Centrale");
        String url = frontendPublicUrl + "/verifier/" + d.getCodeVerification();
        String svg = qr.genererSvg(url, 180);

        String filiere = d.getEtudiant().getFiliere();
        if (d.getEtudiant().getNiveau() != null && !d.getEtudiant().getNiveau().isBlank()) {
            filiere = (filiere != null && !filiere.isBlank())
                    ? d.getEtudiant().getNiveau() + " " + filiere
                    : d.getEtudiant().getNiveau();
        }

        return new VerificationResponse(
                true,
                d.getStatut() == StatutDossier.ACCEPTE,
                d.getCodeVerification(),
                d.getId(),
                d.getTypeDemande(),
                libelle,
                service,
                d.getEtudiant().getNom(),
                d.getEtudiant().getMatricule(),
                filiere,
                d.getStatut().name(),
                d.getDateDepot(),
                d.getDateDecision(),
                d.getAgentDecisionNom(),
                svg
        );
    }

    @GetMapping(value = "/qr/{code}", produces = "image/svg+xml")
    public ResponseEntity<String> qrCode(@PathVariable String code) {
        Dossier d = dossierService.trouverParCodeVerification(code);
        String url = frontendPublicUrl + "/verifier/" + d.getCodeVerification();
        return ResponseEntity.ok()
                .contentType(MediaType.valueOf("image/svg+xml"))
                .body(qr.genererSvg(url, 200));
    }
}
