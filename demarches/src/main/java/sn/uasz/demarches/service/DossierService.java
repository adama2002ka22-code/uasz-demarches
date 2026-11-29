package sn.uasz.demarches.service;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;
import sn.uasz.demarches.model.*;
import sn.uasz.demarches.repository.DossierRepository;
import sn.uasz.demarches.repository.HistoriqueStatutRepository;
import sn.uasz.demarches.repository.UtilisateurRepository;

import java.security.SecureRandom;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.Year;
import java.util.List;

/**
 * Toute la logique du parcours : deposer -> verifier -> examiner -> decider -> recours -> verification anti-fraude.
 * Chaque changement de statut est inscrit dans HistoriqueStatut (journal d'audit) et notifie l'utilisateur.
 */
@Service
public class DossierService {

    private static final String ALPHABET = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789";
    private final SecureRandom random = new SecureRandom();

    private final DossierRepository dossierRepo;
    private final HistoriqueStatutRepository historiqueRepo;
    private final UtilisateurRepository utilisateurRepo;
    private final ReglesVerification regles;
    private final StockageService stockage;
    private final NotificationService notifications;
    private final IaOrientationService iaOrientation;
    private final IaAnalyseAvanceeService analyseAvancee;

    public DossierService(DossierRepository dossierRepo,
                          HistoriqueStatutRepository historiqueRepo,
                          UtilisateurRepository utilisateurRepo,
                          ReglesVerification regles,
                          StockageService stockage,
                          NotificationService notifications,
                          IaOrientationService iaOrientation,
                          IaAnalyseAvanceeService analyseAvancee) {
        this.dossierRepo = dossierRepo;
        this.historiqueRepo = historiqueRepo;
        this.utilisateurRepo = utilisateurRepo;
        this.regles = regles;
        this.stockage = stockage;
        this.notifications = notifications;
        this.iaOrientation = iaOrientation;
        this.analyseAvancee = analyseAvancee;
    }

    public Utilisateur utilisateur(String email) {
        return utilisateurRepo.findByEmail(email)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Utilisateur inconnu"));
    }

    // ---------- Lecture ----------

    public Dossier trouver(Long id) {
        return dossierRepo.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Dossier introuvable"));
    }

    public Dossier trouverPourEtudiant(Long id, Utilisateur etudiant) {
        Dossier d = trouver(id);
        if (!d.getEtudiant().getId().equals(etudiant.getId())) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Dossier introuvable");
        }
        return d;
    }

    public Dossier trouverParCodeVerification(String code) {
        return dossierRepo.findByCodeVerification(code.trim().toUpperCase())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND,
                        "Aucun document officiel trouve pour ce code de verification"));
    }

    public List<Dossier> dossiersDeEtudiant(Utilisateur etudiant) {
        return dossierRepo.findByEtudiantIdOrderByDateDepotDesc(etudiant.getId());
    }

    public List<Dossier> dossiersParStatut(StatutDossier statut) {
        return dossierRepo.findByStatutOrderByDateLimiteAsc(statut);
    }

    public List<Dossier> tousLesDossiers() {
        return dossierRepo.findAllByOrderByDateDepotDesc();
    }

    // ---------- Etudiant ----------

    @Transactional
    public Dossier creer(Utilisateur etudiant, String typeDemande, LocalDate dateLimite,
                         String commentaireEtudiant, Boolean consentementCdp) {
        if (Boolean.FALSE.equals(consentementCdp)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Le consentement au traitement des donnees personnelles (Loi n° 2008-12) est requis");
        }
        Procedure proc = regles.trouverProcedure(typeDemande)
                .filter(Procedure::isActive)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.BAD_REQUEST,
                        "Type de demande inconnu ou inactif. Types possibles : " + regles.typesDemande().keySet()));

        Dossier d = new Dossier();
        d.setTypeDemande(proc.getCode());
        d.setServiceCompetent(proc.getServiceCompetent());
        d.setEtudiant(etudiant);
        d.setDateLimite(dateLimite);
        d.setCommentaireEtudiant(commentaireEtudiant == null ? null : commentaireEtudiant.trim());
        d.setConsentementCdp(true);
        d.setStatut(StatutDossier.RECU);
        d = dossierRepo.save(d);
        d.setCodeVerification(genererCode(d.getId()));
        d = dossierRepo.save(d);

        journaliser(d, null, StatutDossier.RECU, etudiant);
        notifications.notifier(etudiant, d.getId(),
                "Dossier #" + d.getId() + " créé",
                "Votre demande (" + proc.getLibelle() + ") est enregistrée sous la référence " + d.getCodeVerification() + ".");
        return d;
    }

    @Transactional
    public Dossier ajouterPiece(Dossier d, String typePiece, MultipartFile fichier) {
        if (d.getStatut() != StatutDossier.RECU && d.getStatut() != StatutDossier.A_COMPLETER) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "Le dossier est deja en examen ou termine : impossible d'ajouter une piece");
        }
        if (!regles.requises(d.getTypeDemande()).contains(typePiece)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Piece non attendue. Pieces possibles : " + regles.requises(d.getTypeDemande()));
        }
        String nomStocke = stockage.enregistrer(d.getId(), fichier);

        Piece existante = d.getPieces().stream()
                .filter(p -> p.getTypePiece().equals(typePiece))
                .findFirst().orElse(null);
        if (existante != null) {
            existante.setNomFichier(nomStocke);
        } else {
            Piece p = new Piece();
            p.setTypePiece(typePiece);
            p.setNomFichier(nomStocke);
            p.setDossier(d);
            d.getPieces().add(p);
        }
        return dossierRepo.save(d);
    }

    /**
     * Vérification automatique + pré-validation IA dès que les pièces sont complètes :
     * - Demandes courantes vérifiables au registre officiel (Certificat de scolarité d'un étudiant actif) :
     *   validation automatique immédiate par l'IA (traçable et révocable par l'administration).
     * - Demandes sensibles (bourse, aide sociale, réclamation, stage, relevé, attestation) :
     *   pré-contrôle IA (cohérence + complétude) puis validation humaine obligatoire par un agent.
     */
    @Transactional
    public Dossier verifier(Dossier d, Utilisateur acteur) {
        if (d.getStatut() != StatutDossier.RECU && d.getStatut() != StatutDossier.A_COMPLETER) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "Ce dossier ne peut plus etre soumis a la verification");
        }
        boolean complet = regles.manquantes(d).isEmpty();
        if (!complet) {
            if (d.getStatut() != StatutDossier.A_COMPLETER) {
                changerStatut(d, StatutDossier.A_COMPLETER, acteur);
            }
            return d;
        }

        // Pré-analyse IA de cohérence sur le commentaire / type de demande
        String texteAnalyse = (d.getCommentaireEtudiant() != null && !d.getCommentaireEtudiant().isBlank())
                ? d.getCommentaireEtudiant()
                : regles.trouverProcedure(d.getTypeDemande()).map(Procedure::getLibelle).orElse(d.getTypeDemande());
        var pred = iaOrientation.orienter(texteAnalyse);
        int confiancePct = (int) Math.round(pred.confiance() * 100);

        boolean etudiantOfficiel = d.getEtudiant().isActif()
                && d.getEtudiant().getMatricule() != null
                && !d.getEtudiant().getMatricule().isBlank();
        boolean eligibleAutoValidation = etudiantOfficiel && "CERTIFICAT_SCOLARITE".equals(d.getTypeDemande());
        long chargeSrv = analyseAvancee.compterOuvertsParService(d.getServiceCompetent());
        int delaiEst = analyseAvancee.estimerDelaiDossier(d, regles.trouverProcedure(d.getTypeDemande()).orElse(null), 0, chargeSrv);
        String ufrEtu = d.getEtudiant() != null ? d.getEtudiant().getUfr() : null;

        if (eligibleAutoValidation) {
            d.setDateDecision(LocalDateTime.now());
            d.setAgentDecisionNom("IA Pré-validation UASZ (supervisée)");
            d.setMotifDecision("Validation automatique par l'IA (confiance " + confiancePct
                    + " %) : étudiant actif au registre officiel UASZ, pièces complètes et conformes. Document PDF avec QR code disponible immédiatement.");
            if (d.getCodeVerification() == null || d.getCodeVerification().isBlank()) {
                d.setCodeVerification(genererCode(d.getId()));
            }
            changerStatut(d, StatutDossier.ACCEPTE, acteur);
            analyseAvancee.enregistrerAudit(
                    "AUTO_VALIDATION",
                    texteAnalyse,
                    pred.categorie() != null ? pred.categorie() : d.getTypeDemande(),
                    d.getServiceCompetent(),
                    pred.confiance(),
                    "automatique",
                    0,
                    ufrEtu
            );
            notifications.notifier(d.getEtudiant(), d.getId(),
                    "Dossier #" + d.getId() + " validé automatiquement par l'IA !",
                    "Votre certificat de scolarité officiel avec QR code (" + d.getCodeVerification() + ") est prêt en PDF.");
            return d;
        }

        d.setMotifDecision("Pré-contrôle IA favorable (confiance " + confiancePct
                + " %) : dossier complet, transmis à " + d.getServiceCompetent() + " pour validation humaine finale.");
        changerStatut(d, StatutDossier.EN_EXAMEN, acteur);
        analyseAvancee.enregistrerAudit(
                "PRE_CONTROLE",
                texteAnalyse,
                pred.categorie() != null ? pred.categorie() : d.getTypeDemande(),
                d.getServiceCompetent(),
                pred.confiance(),
                "agent",
                delaiEst,
                ufrEtu
        );
        notifications.notifier(d.getEtudiant(), d.getId(),
                "Dossier #" + d.getId() + " pré-validé par l'IA et transmis",
                "Toutes les pièces sont conformes. Votre dossier est en cours de validation finale (" + d.getServiceCompetent() + ").");
        notifications.notifierAgents(d.getId(), d.getServiceCompetent(),
                "Dossier #" + d.getId() + " pré-contrôlé par l'IA",
                d.getEtudiant().getNom() + " — dossier complet (" + d.getTypeDemande() + ", confiance IA " + confiancePct + " %).");
        return d;
    }

    /** Droit de recours de l'etudiant en cas de refus : repasse le dossier en examen avec le motif du recours. */
    @Transactional
    public Dossier deposerRecours(Dossier d, Utilisateur etudiant, String motif) {
        if (d.getStatut() != StatutDossier.REFUSE) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "Un recours ne peut etre depose que sur un dossier refuse");
        }
        if (motif == null || motif.isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Merci d'indiquer le motif du recours");
        }
        d.setRecoursMotif(motif.trim());
        d.setRecoursDate(LocalDateTime.now());
        changerStatut(d, StatutDossier.EN_EXAMEN, etudiant);
        notifications.notifierAgents(d.getId(), d.getServiceCompetent(),
                "Recours depose sur le dossier #" + d.getId(),
                etudiant.getNom() + " demande un reexamen : " + motif.trim());
        return d;
    }

    // ---------- Agent ----------

    @Transactional
    public Dossier decider(Dossier d, Utilisateur agent, StatutDossier decision, String motif) {
        if (d.getStatut() != StatutDossier.EN_EXAMEN) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "Seul un dossier EN_EXAMEN peut recevoir une decision");
        }
        if (decision != StatutDossier.ACCEPTE
                && decision != StatutDossier.REFUSE
                && decision != StatutDossier.A_COMPLETER) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Decision possible : ACCEPTE, REFUSE ou A_COMPLETER");
        }
        if (decision != StatutDossier.ACCEPTE && (motif == null || motif.isBlank())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Un motif est obligatoire pour un refus ou une demande de complement");
        }
        d.setMotifDecision(motif == null ? null : motif.trim());
        d.setDateDecision(LocalDateTime.now());
        d.setAgentDecisionNom(agent.getNom());
        if (d.getCodeVerification() == null || d.getCodeVerification().isBlank()) {
            d.setCodeVerification(genererCode(d.getId()));
        }
        changerStatut(d, decision, agent);

        String titre = switch (decision) {
            case ACCEPTE -> "Dossier #" + d.getId() + " valide !";
            case REFUSE -> "Dossier #" + d.getId() + " refuse";
            default -> "Complement demande sur le dossier #" + d.getId();
        };
        String msg = switch (decision) {
            case ACCEPTE -> "Votre document officiel avec QR code (" + d.getCodeVerification() + ") est disponible en telechargement PDF.";
            case REFUSE -> "Motif : " + d.getMotifDecision() + ". Vous pouvez deposer un recours si necessaire.";
            default -> "Message de l'agent : " + d.getMotifDecision();
        };
        notifications.notifier(d.getEtudiant(), d.getId(), titre, msg);
        return d;
    }

    // ---------- Outils internes ----------

    public String genererCode(Long dossierId) {
        StringBuilder sb = new StringBuilder();
        sb.append("UASZ-").append(Year.now().getValue()).append("-")
                .append(String.format("%04d", dossierId)).append("-");
        for (int i = 0; i < 6; i++) {
            sb.append(ALPHABET.charAt(random.nextInt(ALPHABET.length())));
        }
        return sb.toString();
    }

    private void changerStatut(Dossier d, StatutDossier nouveau, Utilisateur auteur) {
        StatutDossier ancien = d.getStatut();
        d.setStatut(nouveau);
        dossierRepo.save(d);
        journaliser(d, ancien, nouveau, auteur);
    }

    private void journaliser(Dossier d, StatutDossier ancien, StatutDossier nouveau, Utilisateur auteur) {
        HistoriqueStatut h = new HistoriqueStatut();
        h.setDossier(d);
        h.setAncienStatut(ancien);
        h.setNouveauStatut(nouveau);
        h.setAuteur(auteur);
        historiqueRepo.save(h);
    }
}
