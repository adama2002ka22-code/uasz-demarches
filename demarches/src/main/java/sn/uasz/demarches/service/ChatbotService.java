package sn.uasz.demarches.service;

import org.springframework.stereotype.Service;
import sn.uasz.demarches.model.ConnaissanceIa;
import sn.uasz.demarches.model.Procedure;
import sn.uasz.demarches.repository.ConnaissanceIaRepository;
import sn.uasz.demarches.repository.ProcedureRepository;

import java.text.Normalizer;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * Chatbot administratif UASZ structuré, conversationnel et encadré :
 * - Réponses aérées et coordonnées (titres, puces, étapes claires)
 * - Intègre les règles Q&R personnalisées ajoutées par l'Admin dans Diagnostics IA
 * - Gère salutations, remerciements, capacités/limites, UFR, L2I, contacts pro enseignants, horaires et démarches
 * - Utilise le classifieur ML supervisé + catalogue officiel en base (aucune hallucination)
 */
@Service
public class ChatbotService {

    private static final Map<String, String> LIBELLES_PIECES = Map.of(
            "CNI", "Pièce d'identité (CNI)",
            "CERTIFICAT_SCOLARITE", "Certificat de scolarité",
            "QUITTANCE_INSCRIPTION", "Quittance d'inscription",
            "RELEVE_NOTES", "Relevé de notes",
            "ATTESTATION_REVENUS", "Justificatif de revenus",
            "LETTRE_STAGE", "Lettre d'accueil de stage"
    );

    private final IaOrientationService ia;
    private final ProcedureRepository procedureRepo;
    private final ConnaissanceIaRepository connaissanceRepo;

    public ChatbotService(IaOrientationService ia,
                          ProcedureRepository procedureRepo,
                          ConnaissanceIaRepository connaissanceRepo) {
        this.ia = ia;
        this.procedureRepo = procedureRepo;
        this.connaissanceRepo = connaissanceRepo;
    }

    public record ChatResponse(
            String reponse,
            String suggestionDemarche,
            String libelleDemarche,
            String serviceCompetent,
            Double confiance,
            boolean relaisHumain,
            List<String> suggestionsRapides
    ) {}

    public ChatResponse repondre(String message) {
        if (message == null || message.isBlank()) {
            return new ChatResponse(
                    "Bonjour ! Je suis l'assistant virtuel de l'UASZ.\nComment puis-je t'aider aujourd'hui ?",
                    null, null, null, null, false,
                    List.of("En quoi es-tu utile ?", "Certificat de scolarité", "Les 4 UFR de l'UASZ", "Contacter mes profs")
            );
        }

        String q = normaliser(message);

        // 0. Règles Q&R personnalisées ajoutées par l'administrateur dans Diagnostics IA
        for (ConnaissanceIa c : connaissanceRepo.findAllByOrderByDateCreationDesc()) {
            String[] cles = normaliser(c.getMotsCles()).split("[,;]+");
            for (String cle : cles) {
                String k = cle.trim();
                if (!k.isEmpty() && q.contains(k)) {
                    return new ChatResponse(
                            c.getReponse(),
                            null, null, c.getCategorie(), 0.99, false,
                            List.of("Liste des démarches", "Les 4 UFR de l'UASZ", "Merci !")
                    );
                }
            }
        }

        // 1. Remerciements / politesse / clôture
        if (contient(q, "merci", "remercie", "au revoir", "a bientot", "bonne journee", "bonne soiree", "bye", "tchao")
                || q.equals("ok") || q.equals("d'accord") || q.equals("daccord") || q.equals("daccor")
                || q.equals("super") || q.equals("parfait") || q.equals("genial") || q.equals("c'est bon") || q.equals("non merci")) {
            return new ChatResponse(
                    "Avec grand plaisir ! 😊\nN'hésite pas si tu as besoin d'aide pour une démarche à l'UASZ. Bonne continuation !",
                    null, null, null, null, false,
                    List.of("En quoi es-tu utile ?", "Les 4 UFR de l'UASZ", "Vérifier un QR code")
            );
        }

        // 2. Salutations
        if (contient(q, "bonjour", "salut", "bonsoir", "coucou", "salam", "hello", "hey", "ca va", "comment vas")) {
            return new ChatResponse(
                    "Bonjour ! Bienvenue sur le portail de l'UASZ.\n\nVoici comment je peux t'aider :\n• T'orienter vers la bonne démarche (pièces et délais)\n• Te donner les infos sur les 4 UFR et filières\n• T'indiquer les horaires des services et l'annuaire pro des enseignants\n• Suivre le guichet live ou la vérification QR code",
                    null, null, null, null, false,
                    List.of("Certificat de scolarité", "Demande de bourse", "Les 4 UFR de l'UASZ", "Contacter mes profs")
            );
        }

        // 3. Capacités / Utilité / Fonctionnement de l'application / Limites
        if (contient(q, "utile", "capable", "sers a quoi", "tu fais quoi", "que fais-tu", "qui es-tu", "qui es tu",
                "toutes les reponses", "toute les reponse", "tes limites", "que sais-tu", "que peux-tu",
                "coordonner", "organiser", "resumer", "comment ca marche", "comment fonction", "application",
                "plateforme", "besoin d'aide")) {
            return new ChatResponse(
                    "🚀 Comment fonctionne la plateforme UASZ Démarches :\n\n"
                            + "1. Connexion directe : utilise ton e-mail @uasz.sn et ton n° de carte étudiant (sans créer de compte).\n"
                            + "2. Démarches en ligne : dépose ta demande + pièces (certificat, attestation, relevé, bourse, aide sociale, stage, réclamation).\n"
                            + "3. Validation IA & Agents : les certificats de scolarité complets sont validés automatiquement ; les dossiers sensibles sont validés par un agent.\n"
                            + "4. Document PDF & QR : télécharge ton attestation officielle vérifiable en 1 scan.\n"
                            + "5. Infos campus : consulte « 🏫 Annuaire & Services » (profs, cours, horaires) et « 🎫 Guichet Live ».\n\n"
                            + "⚠️ Par confidentialité (Loi CDP), je ne communique jamais de données privées d'autres étudiants.",
                    null, null, null, null, false,
                    List.of("Liste des démarches", "Les 4 UFR de l'UASZ", "Contacter mes profs", "Horaires des services")
            );
        }

        // 3b. Question courte de localisation ("où ça ?", "où trouver ?")
        if (q.equals("ou sa") || q.equals("ou ca") || q.equals("ou ?") || q.equals("ou")
                || contient(q, "ou trouver", "ou se trouve", "ou est")) {
            return new ChatResponse(
                    "📍 Où trouver chaque espace dans l'application :\n\n"
                            + "• Annuaire profs & services : connecte-toi en tant qu'étudiant puis clique sur « 🏫 Annuaire & Services » dans la barre du haut.\n"
                            + "• Nouvelle demande : bouton doré « + Nouvelle démarche » sur ton tableau de bord étudiant.\n"
                            + "• File d'attente & ticket : lien « Guichet Live » dans la barre du haut.\n"
                            + "• Contrôle QR code : lien « Vérifier QR » (accessible même sans compte).",
                    null, null, null, null, false,
                    List.of("Contacter mes profs", "Liste des démarches", "Horaires des services")
            );
        }

        // 4. Liste complète des démarches
        if (contient(q, "quelles demarches", "liste des demarches", "toutes les demarches")) {
            List<Procedure> procs = procedureRepo.findByActiveTrueOrderByLibelleAsc();
            StringBuilder sb = new StringBuilder("📋 Démarches disponibles à l'UASZ :\n\n");
            for (Procedure p : procs) {
                sb.append("• ").append(p.getLibelle())
                        .append(" — ").append(p.getDelaiJours()).append(" j max (")
                        .append(p.getServiceCompetent()).append(")\n");
            }
            sb.append("\nÉcris le nom d'une démarche pour connaître ses pièces exactes.");
            return new ChatResponse(
                    sb.toString(),
                    null, null, null, null, false,
                    List.of("Certificat de scolarité", "Demande de bourse", "Aide sociale", "Convention de stage")
            );
        }

        // 5. Filière L2I / Informatique
        if (contient(q, "l2i", "ingenierie informatique", "sil", "lpcm", "genie logiciel", "informatique")) {
            return new ChatResponse(
                    "💻 Filière Ingénierie Informatique (L2I)\n\n"
                            + "• Rattachement : UFR-ST · Département d'Informatique\n"
                            + "• Parcours : Licence L2I, SIL, LPCM et Master Génie Logiciel\n"
                            + "• Domaines : Génie logiciel, Bases de données, Réseaux, IA & IoT\n"
                            + "• Contacts pro : onglet « Annuaire & Services » de ton espace étudiant.",
                    null, null, "Département d'Informatique (UFR-ST)", null, false,
                    List.of("Contacter mes profs", "Horaires des services", "Convention de stage")
            );
        }

        // 6. Enseignants / Profs / Cours / Permanences
        if (contient(q, "prof", "enseignant", "docteur", "mbaye", "cours", "module", "bureau", "permanence", "annuaire", "chef de departement")) {
            return new ChatResponse(
                    "👨‍🏫 Contacter un enseignant (infos professionnelles uniquement)\n\n"
                            + "Ouvre l'onglet « 🏫 Annuaire & Services » en haut de ton espace étudiant pour rechercher par nom, cours ou UFR.\n\n"
                            + "Exemples de contacts officiels :\n"
                            + "• Dr. Ousseynou Mbaye (IA & IoT · UFR-ST)\n  Bureau I-12 · Mar & Jeu 10h-12h · o.mbaye@uasz.sn\n"
                            + "• Pr. Ibrahima Diagne (Chef Dép. Informatique)\n  Bureau I-01 · Lun & Mer 11h-13h · dept.info@uasz.sn\n"
                            + "• Dr. Mariama Diallo (Resp. MIO · UFR-SES) · mio.ses@uasz.sn\n"
                            + "• Dr. Cheikh Fall (Resp. Droit · UFR-SES) · droit.ses@uasz.sn",
                    null, null, "Annuaire Professionnel UASZ", null, false,
                    List.of("Horaires des services", "Les 4 UFR de l'UASZ", "Réclamation de note")
            );
        }

        // 7. Horaires et bureaux des services administratifs
        if (contient(q, "horaire", "ouvert", "ouverture", "contact", "telephone", "email", "bureau scolarite", "administration")) {
            return new ChatResponse(
                    "🏢 Services administratifs UASZ (Lun – Ven)\n\n"
                            + "• Scolarité Centrale : 08h00 – 16h30 · Bât. Admin RDC · scolarite@uasz.sn\n"
                            + "• Service des Bourses : 08h30 – 16h00 · 1er étage Porte 104 · bourses@uasz.sn\n"
                            + "• Œuvres Sociales : 08h30 – 16h00 · Pavillon Social · social@uasz.sn\n"
                            + "• Direction des Stages : 09h00 – 16h00 · Bât. Pédagogique Porte 208 · stages@uasz.sn",
                    null, null, "Scolarité Centrale", null, false,
                    List.of("Temps d'attente guichet", "Certificat de scolarité", "Contacter mes profs")
            );
        }

        // 8. Les 4 UFR de l'UASZ (format structuré !)
        if (contient(q, "ufr", "departement", "filiere", "mio", "lashu", "ufr-st", "ufr-ses", "ufr-2s", "medecine", "droit")) {
            return new ChatResponse(
                    "🎓 Les 4 UFR de l'UASZ\n\n"
                            + "1. UFR-ST (Sciences & Technologies)\n   • Informatique (L2I, SIL, LPCM), Maths, Physique, Chimie, Agroforesterie, Géographie\n\n"
                            + "2. UFR-SES (Sciences Économiques & Sociales)\n   • MIO, Droit (Sciences Juridiques), Économie-Gestion, Sociologie, Tourisme\n\n"
                            + "3. UFR-LASHU (Lettres, Arts & Sciences Humaines)\n   • Lettres Modernes, LEA, Histoire et Civilisations\n\n"
                            + "4. UFR-2S (Sciences de la Santé)\n   • Médecine et Sciences de la Santé",
                    null, null, "Scolarité Centrale", null, false,
                    List.of("Filière L2I", "Contacter mes profs", "Liste des démarches")
            );
        }

        // 9. Connexion / Carte étudiant / Mot de passe
        if (contient(q, "connecter", "connexion", "mot de passe", "carte", "matricule", "inscription", "compte")) {
            return new ChatResponse(
                    "🔐 Connexion étudiant UASZ\n\n"
                            + "• Pas d'inscription libre : ton compte est déjà créé par la Scolarité.\n"
                            + "• Identifiant : ton e-mail @uasz.sn (ou ton numéro de carte).\n"
                            + "• Mot de passe initial : ton numéro de carte étudiant (modifiable ensuite).",
                    null, null, "Scolarité Centrale", null, false,
                    List.of("Certificat de scolarité", "En quoi es-tu utile ?")
            );
        }

        // 10. Validation IA / CDP
        if (contient(q, "validation automatique", "ia ", "intelligence artificielle", "cdp", "donnees personnelles", "securite")) {
            return new ChatResponse(
                    "🤖 Rôle de l'IA & Protection des données\n\n"
                            + "• Certificat de scolarité complet (étudiant actif) : validation automatique immédiate par l'IA.\n"
                            + "• Dossiers sensibles (bourses, aides sociales, recours) : pré-contrôle IA puis décision humaine obligatoire.\n"
                            + "• Confidentialité : conforme à la Loi sénégalaise n° 2008-12 (CDP).",
                    null, null, null, null, false,
                    List.of("Certificat de scolarité", "Demande de bourse", "Vérifier un QR code")
            );
        }

        // 11. QR code / PDF
        if (contient(q, "qr", "fraude", "verifier", "authentique", "pdf", "telecharger", "document")) {
            return new ChatResponse(
                    "📄 Documents PDF & QR code anti-fraude\n\n"
                            + "• Chaque dossier validé génère un PDF officiel signé avec un QR code unique.\n"
                            + "• Tout employeur ou tiers peut vérifier son authenticité en 2 secondes sans compte dans « Vérifier QR ».",
                    null, null, null, null, false,
                    List.of("Attestation de réussite", "Certificat de scolarité")
            );
        }

        // 12. File d'attente / Guichet / IoT
        if (contient(q, "file", "attente", "ticket", "guichet", "iot", "archive", "temps d'attente")) {
            return new ChatResponse(
                    "🎫 Guichet Live & File d'attente\n\n"
                            + "• Consulte le temps d'attente estimé en direct dans « Guichet Live ».\n"
                            + "• Réserve un ticket numérique avant de te déplacer à la Scolarité Centrale.",
                    null, null, "Scolarité Centrale", null, false,
                    List.of("Horaires des services", "Certificat de scolarité")
            );
        }

        // 13. Recours / Refus
        if (contient(q, "recours", "refus", "refuse", "contester")) {
            return new ChatResponse(
                    "⚖️ Droit de recours étudiant\n\n"
                            + "• Si un dossier est refusé, clique sur « Déposer un recours » directement dans le dossier.\n"
                            + "• Explique ton motif : le dossier repasse automatiquement en réexamen auprès d'un agent.",
                    null, null, null, null, false,
                    List.of("Réclamation de note", "Horaires des services")
            );
        }

        // 14. Démarches explicites (dont Aide sociale séparée de Bourse)
        if (contient(q, "aide sociale", "oeuvre sociale", "oeuvres sociales", "social", "logement", "difficulte financiere", "soutien financier")) {
            return repondrePourProcedure("AIDE_SOCIALE", 0.94);
        }
        if (contient(q, "bourse", "boursier")) {
            return repondrePourProcedure("BOURSE", 0.93);
        }
        if (contient(q, "stage", "convention", "entreprise")) {
            return repondrePourProcedure("CONVENTION_STAGE", 0.94);
        }
        if (contient(q, "reclamation", "erreur de note", "correction note", "copie")) {
            return repondrePourProcedure("RECLAMATION_NOTE", 0.92);
        }
        if (contient(q, "releve", "bulletin", "notes")) {
            return repondrePourProcedure("RELEVE_NOTES", 0.92);
        }
        if (contient(q, "certificat de scolarite", "scolarite", "inscription reguliere")) {
            return repondrePourProcedure("CERTIFICAT_SCOLARITE", 0.95);
        }
        if (contient(q, "attestation", "reussite", "diplome")) {
            return repondrePourProcedure("ATTESTATION", 0.93);
        }

        // 15. Repli sur le classifieur ML supervisé TF-IDF + Régression Logistique
        IaOrientationService.PredictionResult pred = ia.orienter(message);
        if (pred.verificationHumaineRequise() || pred.categorie() == null) {
            return new ChatResponse(
                    "Je préfère ne pas deviner pour éviter de t'induire en erreur.\n\nChoisis un sujet ou précise ta question :\n• Une démarche (attestation, certificat, bourse, aide sociale, stage, relevé)\n• Les 4 UFR ou la filière L2I\n• Les horaires ou l'annuaire pro des enseignants",
                    null, null, "Scolarité Centrale", pred.confiance(), true,
                    List.of("En quoi es-tu utile ?", "Liste des démarches", "Les 4 UFR de l'UASZ", "Contacter mes profs")
            );
        }

        return repondrePourProcedure(pred.categorie(), pred.confiance());
    }

    private ChatResponse repondrePourProcedure(String code, double confiance) {
        Procedure proc = procedureRepo.findByCode(code).orElse(null);
        if (proc == null) {
            return new ChatResponse(
                    "Cette démarche relève de la Scolarité Centrale. Contacte le service pour connaître les pièces à jour.",
                    code, code, "Scolarité Centrale", confiance, true,
                    List.of("Liste des démarches")
            );
        }
        String pieces = proc.listePiecesRequises().stream()
                .map(p -> "• " + LIBELLES_PIECES.getOrDefault(p, p))
                .collect(Collectors.joining("\n"));
        String noteAuto = "CERTIFICAT_SCOLARITE".equals(code)
                ? "\n\n⚡ Validation express : dès que tes pièces sont jointes, l'IA peut valider ce certificat automatiquement !"
                : "";
        String reponse = String.format(
                "📌 %s\n\n• Service : %s\n• Délai max : %d jour(s)\n\nPièces exigées :\n%s%s\n\n👉 Clique sur « + Nouvelle démarche » pour lancer ton dossier.",
                proc.getLibelle(), proc.getServiceCompetent(), proc.getDelaiJours(), pieces, noteAuto
        );
        return new ChatResponse(
                reponse,
                proc.getCode(),
                proc.getLibelle(),
                proc.getServiceCompetent(),
                confiance,
                false,
                List.of("Liste des démarches", "Horaires des services", "Merci !")
        );
    }

    private String normaliser(String texte) {
        String sansAccents = Normalizer.normalize(texte, Normalizer.Form.NFD)
                .replaceAll("\\p{M}+", "");
        return sansAccents.trim().toLowerCase(Locale.FRENCH);
    }

    private boolean contient(String texte, String... mots) {
        for (String m : mots) {
            if (texte.contains(m)) return true;
        }
        return false;
    }
}
