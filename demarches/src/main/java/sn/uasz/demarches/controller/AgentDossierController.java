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
import org.springframework.web.server.ResponseStatusException;
import sn.uasz.demarches.dto.DecisionRequest;
import sn.uasz.demarches.dto.DossierResponse;
import sn.uasz.demarches.model.Dossier;
import sn.uasz.demarches.model.Piece;
import sn.uasz.demarches.model.StatutDossier;
import sn.uasz.demarches.model.Utilisateur;
import sn.uasz.demarches.service.DossierMapper;
import sn.uasz.demarches.service.DossierService;
import sn.uasz.demarches.service.PdfDocumentService;
import sn.uasz.demarches.service.StockageService;

import java.util.List;

/** Espace AGENT (et ADMIN) : examiner les dossiers, consulter les pieces, generer PDF et prendre une decision. */
@RestController
@RequestMapping("/api/agent/dossiers")
public class AgentDossierController {

    private final DossierService service;
    private final DossierMapper mapper;
    private final StockageService stockage;
    private final PdfDocumentService pdfService;

    public AgentDossierController(DossierService service,
                                  DossierMapper mapper,
                                  StockageService stockage,
                                  PdfDocumentService pdfService) {
        this.service = service;
        this.mapper = mapper;
        this.stockage = stockage;
        this.pdfService = pdfService;
    }

    @GetMapping
    public List<DossierResponse> lister(@RequestParam(defaultValue = "EN_EXAMEN") StatutDossier statut) {
        return service.dossiersParStatut(statut).stream().map(mapper::versReponse).toList();
    }

    @GetMapping("/{id}")
    public DossierResponse detail(@PathVariable Long id) {
        return mapper.versReponse(service.trouver(id));
    }

    @GetMapping("/{id}/pieces/{pieceId}/fichier")
    public ResponseEntity<Resource> fichier(@PathVariable Long id, @PathVariable Long pieceId) {
        Dossier d = service.trouver(id);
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

    @GetMapping(value = "/{id}/document-pdf", produces = MediaType.APPLICATION_PDF_VALUE)
    public ResponseEntity<byte[]> documentPdf(@PathVariable Long id) {
        Dossier d = service.trouver(id);
        byte[] pdf = pdfService.genererPdf(d);
        String nom = "UASZ_Dossier_" + d.getId() + ".pdf";
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"" + nom + "\"")
                .contentType(MediaType.APPLICATION_PDF)
                .body(pdf);
    }

    @PostMapping("/{id}/decision")
    public DossierResponse decider(@PathVariable Long id,
                                   @Valid @RequestBody DecisionRequest req,
                                   Authentication auth) {
        Utilisateur agent = service.utilisateur(auth.getName());
        Dossier d = service.trouver(id);
        return mapper.versReponse(service.decider(d, agent, req.decision(), req.motif()));
    }
}
