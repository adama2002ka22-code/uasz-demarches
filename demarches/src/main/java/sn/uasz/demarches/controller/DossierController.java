package sn.uasz.demarches.controller;

import jakarta.validation.Valid;
import org.springframework.core.io.Resource;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.MediaTypeFactory;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;
import sn.uasz.demarches.dto.CreerDossierRequest;
import sn.uasz.demarches.dto.DossierResponse;
import sn.uasz.demarches.dto.RecoursRequest;
import sn.uasz.demarches.model.Dossier;
import sn.uasz.demarches.model.Piece;
import sn.uasz.demarches.model.Utilisateur;
import sn.uasz.demarches.service.DossierMapper;
import sn.uasz.demarches.service.DossierService;
import sn.uasz.demarches.service.PdfDocumentService;
import sn.uasz.demarches.service.ReglesVerification;
import sn.uasz.demarches.service.StockageService;

import java.util.List;
import java.util.Map;

/** Espace ETUDIANT : creer un dossier, joindre les pieces, soumettre, suivre, recours et telecharger PDF officiel. */
@RestController
@RequestMapping("/api/dossiers")
public class DossierController {

    private final DossierService service;
    private final DossierMapper mapper;
    private final ReglesVerification regles;
    private final StockageService stockage;
    private final PdfDocumentService pdfService;

    public DossierController(DossierService service,
                             DossierMapper mapper,
                             ReglesVerification regles,
                             StockageService stockage,
                             PdfDocumentService pdfService) {
        this.service = service;
        this.mapper = mapper;
        this.regles = regles;
        this.stockage = stockage;
        this.pdfService = pdfService;
    }

    @GetMapping("/types")
    public Map<String, List<String>> types() {
        return regles.typesDemande();
    }

    @PostMapping
    public ResponseEntity<DossierResponse> creer(@Valid @RequestBody CreerDossierRequest req, Authentication auth) {
        Utilisateur etudiant = service.utilisateur(auth.getName());
        Dossier d = service.creer(etudiant, req.typeDemande(), req.dateLimite(),
                req.commentaireEtudiant(), req.consentementCdp());
        return ResponseEntity.status(HttpStatus.CREATED).body(mapper.versReponse(d));
    }

    @GetMapping
    public List<DossierResponse> mesDossiers(Authentication auth) {
        Utilisateur etudiant = service.utilisateur(auth.getName());
        return service.dossiersDeEtudiant(etudiant).stream().map(mapper::versReponse).toList();
    }

    @GetMapping("/{id}")
    public DossierResponse detail(@PathVariable Long id, Authentication auth) {
        Utilisateur etudiant = service.utilisateur(auth.getName());
        return mapper.versReponse(service.trouverPourEtudiant(id, etudiant));
    }

    @PostMapping("/{id}/pieces")
    public DossierResponse ajouterPiece(@PathVariable Long id,
                                        @RequestParam String typePiece,
                                        @RequestParam("fichier") MultipartFile fichier,
                                        Authentication auth) {
        Utilisateur etudiant = service.utilisateur(auth.getName());
        Dossier d = service.trouverPourEtudiant(id, etudiant);
        return mapper.versReponse(service.ajouterPiece(d, typePiece, fichier));
    }

    @GetMapping("/{id}/pieces/{pieceId}/fichier")
    public ResponseEntity<Resource> fichierPiece(@PathVariable Long id,
                                                 @PathVariable Long pieceId,
                                                 Authentication auth) {
        Utilisateur etudiant = service.utilisateur(auth.getName());
        Dossier d = service.trouverPourEtudiant(id, etudiant);
        Piece piece = d.getPieces().stream()
                .filter(p -> p.getId().equals(pieceId))
                .findFirst()
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Piece introuvable"));
        Resource ressource = stockage.charger(id, piece.getNomFichier());
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "inline; filename=\"" + piece.getNomFichier() + "\"")
                .contentType(MediaTypeFactory.getMediaType(ressource).orElse(MediaType.APPLICATION_OCTET_STREAM))
                .body(ressource);
    }

    @PostMapping("/{id}/verifier")
    public DossierResponse verifier(@PathVariable Long id, Authentication auth) {
        Utilisateur etudiant = service.utilisateur(auth.getName());
        Dossier d = service.trouverPourEtudiant(id, etudiant);
        return mapper.versReponse(service.verifier(d, etudiant));
    }

    @PostMapping("/{id}/recours")
    public DossierResponse recours(@PathVariable Long id,
                                   @Valid @RequestBody RecoursRequest req,
                                   Authentication auth) {
        Utilisateur etudiant = service.utilisateur(auth.getName());
        Dossier d = service.trouverPourEtudiant(id, etudiant);
        return mapper.versReponse(service.deposerRecours(d, etudiant, req.motif()));
    }

    @GetMapping(value = "/{id}/document-pdf", produces = MediaType.APPLICATION_PDF_VALUE)
    public ResponseEntity<byte[]> documentPdf(@PathVariable Long id, Authentication auth) {
        Utilisateur etudiant = service.utilisateur(auth.getName());
        Dossier d = service.trouverPourEtudiant(id, etudiant);
        byte[] pdf = pdfService.genererPdf(d);
        String nom = "UASZ_Dossier_" + d.getId() + ".pdf";
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"" + nom + "\"")
                .contentType(MediaType.APPLICATION_PDF)
                .body(pdf);
    }
}
