package sn.uasz.demarches.controller;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;
import sn.uasz.demarches.dto.DossierResponse;
import sn.uasz.demarches.dto.ProcedureDto;
import sn.uasz.demarches.dto.ProcedureRequest;
import sn.uasz.demarches.model.*;
import sn.uasz.demarches.repository.ProcedureRepository;
import sn.uasz.demarches.repository.UtilisateurRepository;
import sn.uasz.demarches.service.DossierMapper;
import sn.uasz.demarches.service.DossierService;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.*;

/** Espace ADMIN : statistiques, catalogue, gestion des comptes, import CSV des etudiants et export CSV. */
@RestController
@RequestMapping("/api/admin")
public class AdminController {

    private final DossierService dossierService;
    private final DossierMapper mapper;
    private final ProcedureRepository procedureRepo;
    private final UtilisateurRepository utilisateurRepo;
    private final PasswordEncoder encoder;

    public AdminController(DossierService dossierService,
                           DossierMapper mapper,
                           ProcedureRepository procedureRepo,
                           UtilisateurRepository utilisateurRepo,
                           PasswordEncoder encoder) {
        this.dossierService = dossierService;
        this.mapper = mapper;
        this.procedureRepo = procedureRepo;
        this.utilisateurRepo = utilisateurRepo;
        this.encoder = encoder;
    }

    // ---------- Statistiques & Pilotage ----------

    public record StatsResponse(
            int totalDossiers,
            int enRetard,
            double tauxAcceptation,
            double delaiMoyenHeures,
            int totalUtilisateurs,
            int proceduresActives,
            Map<String, Long> parStatut,
            Map<String, Long> parType,
            Map<String, Long> parService,
            Map<String, Long> piecesManquantesFrequentes
    ) {}

    @GetMapping("/stats")
    public StatsResponse statistiques() {
        List<Dossier> tous = dossierService.tousLesDossiers();
        List<DossierResponse> reponses = tous.stream().map(mapper::versReponse).toList();

        Map<String, Long> parStatut = new LinkedHashMap<>();
        for (StatutDossier s : StatutDossier.values()) parStatut.put(s.name(), 0L);

        Map<String, Long> parType = new LinkedHashMap<>();
        Map<String, Long> parService = new LinkedHashMap<>();
        Map<String, Long> manquantes = new LinkedHashMap<>();

        int enRetard = 0;
        long acceptes = 0;
        long tranches = 0;
        double totalHeures = 0;
        int avecDelai = 0;

        for (int i = 0; i < tous.size(); i++) {
            Dossier d = tous.get(i);
            DossierResponse r = reponses.get(i);
            parStatut.merge(d.getStatut().name(), 1L, Long::sum);
            parType.merge(r.libelleDemande(), 1L, Long::sum);
            parService.merge(r.serviceCompetent(), 1L, Long::sum);
            if (r.enRetard()) enRetard++;
            if (d.getStatut() == StatutDossier.ACCEPTE) { acceptes++; tranches++; }
            else if (d.getStatut() == StatutDossier.REFUSE) { tranches++; }
            if (d.getDateDepot() != null && d.getDateDecision() != null) {
                long minutes = Math.max(1, Duration.between(d.getDateDepot(), d.getDateDecision()).toMinutes());
                totalHeures += minutes / 60.0;
                avecDelai++;
            }
            for (String m : r.piecesManquantes()) {
                manquantes.merge(m, 1L, Long::sum);
            }
        }

        double tauxAcceptation = tranches == 0 ? 0.0 : Math.round((acceptes * 1000.0) / tranches) / 10.0;
        double delaiMoyen = avecDelai == 0 ? 0.0 : Math.round((totalHeures * 10.0) / avecDelai) / 10.0;
        int actives = procedureRepo.findByActiveTrueOrderByLibelleAsc().size();

        return new StatsResponse(
                tous.size(),
                enRetard,
                tauxAcceptation,
                delaiMoyen,
                (int) utilisateurRepo.count(),
                actives,
                parStatut,
                parType,
                parService,
                manquantes
        );
    }

    @GetMapping("/dossiers")
    public List<DossierResponse> tousDossiers() {
        return dossierService.tousLesDossiers().stream().map(mapper::versReponse).toList();
    }

    @GetMapping(value = "/export-csv", produces = "text/csv; charset=UTF-8")
    public ResponseEntity<byte[]> exportCsv() {
        List<DossierResponse> dossiers = dossierService.tousLesDossiers().stream()
                .map(mapper::versReponse).toList();
        StringBuilder csv = new StringBuilder();
        csv.append('\uFEFF');
        csv.append("ID;Reference;Matricule;Etudiant;Filiere;Demarche;Service;Statut;DateDepot;DateDecision;Agent;EnRetard\n");
        for (DossierResponse d : dossiers) {
            csv.append(d.id()).append(';')
               .append(csvSafe(d.codeVerification())).append(';')
               .append(csvSafe(d.etudiantMatricule())).append(';')
               .append(csvSafe(d.etudiantNom())).append(';')
               .append(csvSafe(d.etudiantFiliere())).append(';')
               .append(csvSafe(d.libelleDemande())).append(';')
               .append(csvSafe(d.serviceCompetent())).append(';')
               .append(csvSafe(d.statut())).append(';')
               .append(d.dateDepot() != null ? d.dateDepot() : "").append(';')
               .append(d.dateDecision() != null ? d.dateDecision() : "").append(';')
               .append(csvSafe(d.agentDecisionNom())).append(';')
               .append(d.enRetard() ? "OUI" : "NON").append('\n');
        }
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"rapport_demarches_uasz.csv\"")
                .contentType(MediaType.parseMediaType("text/csv; charset=UTF-8"))
                .body(csv.toString().getBytes(StandardCharsets.UTF_8));
    }

    private String csvSafe(String s) {
        if (s == null) return "";
        return "\"" + s.replace("\"", "\"\"") + "\"";
    }

    // ---------- Gestion des comptes & Registre des etudiants ----------

    public record UtilisateurDto(
            Long id,
            String nom,
            String email,
            String role,
            String matricule,
            String ufr,
            String departement,
            String filiere,
            String niveau,
            String serviceAffecte,
            boolean actif
    ) {
        static UtilisateurDto depuis(Utilisateur u) {
            return new UtilisateurDto(
                    u.getId(), u.getNom(), u.getEmail(), u.getRole().name(),
                    u.getMatricule(), u.getUfr(), u.getDepartement(), u.getFiliere(), u.getNiveau(),
                    u.getServiceAffecte(), u.isActif()
            );
        }
    }

    public record CreerUtilisateurRequest(
            @NotBlank String nom,
            @NotBlank @Email String email,
            String motDePasse,
            @NotNull Role role,
            String matricule,
            String ufr,
            String departement,
            String filiere,
            String niveau,
            String serviceAffecte
    ) {}

    public record ModifierUtilisateurRequest(
            Role role,
            String serviceAffecte,
            Boolean actif
    ) {}

    @GetMapping("/utilisateurs")
    public List<UtilisateurDto> listerUtilisateurs() {
        return utilisateurRepo.findAllByOrderByRoleAscNomAsc().stream()
                .map(UtilisateurDto::depuis).toList();
    }

    @PostMapping("/utilisateurs")
    public ResponseEntity<UtilisateurDto> creerUtilisateur(@Valid @RequestBody CreerUtilisateurRequest req) {
        String email = req.email().trim().toLowerCase();
        if (utilisateurRepo.existsByEmail(email)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Cet e-mail existe déjà");
        }
        String mat = req.matricule() == null || req.matricule().isBlank()
                ? null : req.matricule().trim().toUpperCase();
        if (mat != null && utilisateurRepo.existsByMatricule(mat)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Ce numéro de carte étudiant existe déjà");
        }

        // Pour un etudiant, le numero de carte sert de mot de passe initial s'il n'est pas fourni
        String mdpBrut = (req.motDePasse() != null && !req.motDePasse().isBlank())
                ? req.motDePasse().trim()
                : mat;
        if (mdpBrut == null || mdpBrut.length() < 6) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Indique un mot de passe (ou un numéro de carte étudiant d'au moins 6 caractères)");
        }

        Utilisateur u = new Utilisateur();
        u.setNom(req.nom().trim());
        u.setEmail(email);
        u.setMotDePasse(encoder.encode(mdpBrut));
        u.setRole(req.role());
        u.setMatricule(mat);
        u.setUfr(trimOuNull(req.ufr()));
        u.setDepartement(trimOuNull(req.departement()));
        u.setFiliere(trimOuNull(req.filiere()));
        u.setNiveau(trimOuNull(req.niveau()));
        u.setServiceAffecte(trimOuNull(req.serviceAffecte()));
        u.setActif(true);
        return ResponseEntity.status(HttpStatus.CREATED).body(UtilisateurDto.depuis(utilisateurRepo.save(u)));
    }

    /**
     * Import en masse d'etudiants depuis un fichier CSV de la Scolarite.
     * Format attendu (separateur ';' ou ',') : matricule;nom;email;ufr;filiere;niveau
     * Le matricule sert automatiquement de mot de passe initial (hash BCrypt).
     */
    @PostMapping("/etudiants/import-csv")
    public Map<String, Object> importerEtudiantsCsv(@RequestParam("fichier") MultipartFile fichier) {
        if (fichier.isEmpty()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Le fichier CSV est vide");
        }
        int importes = 0;
        int ignores = 0;
        List<String> erreurs = new ArrayList<>();

        try (BufferedReader reader = new BufferedReader(
                new InputStreamReader(fichier.getInputStream(), StandardCharsets.UTF_8))) {
            String ligne;
            int num = 0;
            while ((ligne = reader.readLine()) != null) {
                num++;
                ligne = ligne.replace("\uFEFF", "").trim();
                if (ligne.isEmpty()) continue;
                String sep = ligne.contains(";") ? ";" : ",";
                String[] cols = ligne.split(sep, -1);
                // Sauter la ligne d'en-tete si presente
                if (num == 1 && cols[0].toLowerCase().contains("matricule")) continue;
                if (cols.length < 3) {
                    erreurs.add("Ligne " + num + " : 3 colonnes minimum requises (matricule;nom;email)");
                    continue;
                }
                String mat = cols[0].trim().toUpperCase();
                String nom = cols[1].trim();
                String email = cols[2].trim().toLowerCase();
                String ufr = cols.length > 3 ? trimOuNull(cols[3]) : null;
                String dept = cols.length > 6 ? trimOuNull(cols[4]) : null;
                String filiere = cols.length > 6 ? trimOuNull(cols[5]) : (cols.length > 4 ? trimOuNull(cols[4]) : null);
                String niveau = cols.length > 6 ? trimOuNull(cols[6]) : (cols.length > 5 ? trimOuNull(cols[5]) : null);

                if (mat.isEmpty() || nom.isEmpty() || !email.contains("@")) {
                    erreurs.add("Ligne " + num + " : données invalides (" + ligne + ")");
                    continue;
                }
                if (utilisateurRepo.existsByEmail(email) || utilisateurRepo.existsByMatricule(mat)) {
                    ignores++;
                    continue;
                }
                Utilisateur u = new Utilisateur();
                u.setMatricule(mat);
                u.setNom(nom);
                u.setEmail(email);
                u.setMotDePasse(encoder.encode(mat));
                u.setRole(Role.ETUDIANT);
                u.setUfr(ufr);
                u.setDepartement(dept);
                u.setFiliere(filiere);
                u.setNiveau(niveau);
                u.setActif(true);
                utilisateurRepo.save(u);
                importes++;
            }
        } catch (Exception e) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Impossible de lire le fichier CSV : " + e.getMessage());
        }

        return Map.of("importes", importes, "ignores", ignores, "erreurs", erreurs);
    }

    @PatchMapping("/utilisateurs/{id}")
    public UtilisateurDto modifierUtilisateur(@PathVariable Long id, @RequestBody ModifierUtilisateurRequest req) {
        Utilisateur u = utilisateurRepo.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Utilisateur introuvable"));
        if (req.role() != null) u.setRole(req.role());
        if (req.serviceAffecte() != null) u.setServiceAffecte(trimOuNull(req.serviceAffecte()));
        if (req.actif() != null) u.setActif(req.actif());
        return UtilisateurDto.depuis(utilisateurRepo.save(u));
    }

    // ---------- Gestion du catalogue des procedures ----------

    @GetMapping("/procedures")
    public List<ProcedureDto> listerProcedures() {
        return procedureRepo.findAllByOrderByLibelleAsc().stream()
                .map(ProcedureDto::depuis).toList();
    }

    @PostMapping("/procedures")
    public ResponseEntity<ProcedureDto> creerProcedure(@Valid @RequestBody ProcedureRequest req) {
        String code = req.code().trim().toUpperCase().replace(' ', '_');
        if (procedureRepo.existsByCode(code)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Une procédure avec ce code existe déjà");
        }
        Procedure p = new Procedure();
        appliquerProcedure(p, code, req);
        return ResponseEntity.status(HttpStatus.CREATED).body(ProcedureDto.depuis(procedureRepo.save(p)));
    }

    @PutMapping("/procedures/{id}")
    public ProcedureDto modifierProcedure(@PathVariable Long id, @Valid @RequestBody ProcedureRequest req) {
        Procedure p = procedureRepo.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Procédure introuvable"));
        appliquerProcedure(p, p.getCode(), req);
        return ProcedureDto.depuis(procedureRepo.save(p));
    }

    @PatchMapping("/procedures/{id}/toggle")
    public ProcedureDto basculerProcedure(@PathVariable Long id) {
        Procedure p = procedureRepo.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Procédure introuvable"));
        p.setActive(!p.isActive());
        return ProcedureDto.depuis(procedureRepo.save(p));
    }

    private void appliquerProcedure(Procedure p, String code, ProcedureRequest req) {
        p.setCode(code);
        p.setLibelle(req.libelle().trim());
        p.setServiceCompetent(req.serviceCompetent().trim());
        p.setDescription(req.description() == null ? "" : req.description().trim());
        p.setEtapes(req.etapes() == null ? "" : String.join("|", req.etapes()));
        p.setPiecesRequises(req.piecesRequises() == null ? "" : String.join(",", req.piecesRequises()));
        p.setDelaiJours(req.delaiJours());
        p.setActive(req.active() == null || req.active());
    }

    private String trimOuNull(String s) {
        return (s == null || s.isBlank()) ? null : s.trim();
    }
}
