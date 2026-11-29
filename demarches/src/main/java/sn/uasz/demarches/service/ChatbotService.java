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
 * Assistant conversationnel unifié UASZ ("Assane — Assistant UASZ") :
 * - Combine le meilleur des deux chatbots du Groupe 11 :
 *   1. Mémoire de contexte (suivi sur la dernière démarche : pièces, étapes, délai, service)
 *   2. Mode clarification sur les questions ambiguës
 *   3. Conversation naturelle et empathique (salutations, humeur, stress, questions ouvertes)
 *   4. Base Q&R administrable en direct (Diagnostics IA) + catalogue officiel + classifieur ML supervisé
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
        return repondre(message, null);
    }

    public ChatResponse repondre(String message, String derniereDemarche) {
        if (message == null || message.isBlank()) {
            return new ChatResponse(
                    "Bonjour ! Je suis Assane, ton assistant virtuel à l'UASZ.\nComment vas-tu aujourd'hui ? De quoi as-tu besoin ?",
                    derniereDemarche, null, null, null, false,
                    List.of("Certificat de scolarité", "Demande de bourse", "Les 4 UFR de l'UASZ", "Contacter mes profs")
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
                            derniereDemarche, null, c.getCategorie(), 0.99, false,
                            List.of("Liste des démarches", "Les 4 UFR de l'UASZ", "Merci !")
                    );
                }
            }
        }

        // 1. Suivi contextuel sur la dernière démarche discutée (complémentarité chatbot Hawa)
        if (derniereDemarche != null && !derniereDemarche.isBlank()) {
            Procedure ctxProc = procedureRepo.findByCode(derniereDemarche).orElse(null);
            if (ctxProc != null) {
                if (contient(q, "quelles pieces", "quelle piece", "pieces a fournir", "pieces fournir", "justificatif", "documents requis")
                        && !mentionneAutreDemarche(q)) {
                    String pieces = ctxProc.listePiecesRequises().stream()
                            .map(p -> "• " + LIBELLES_PIECES.getOrDefault(p, p))
                            .collect(Collectors.joining("\n"));
                    return new ChatResponse(
                            "📎 Pièces à fournir pour « " + ctxProc.getLibelle() + " » :\n\n" + pieces
                                    + "\n\nTu peux les téléverser (PDF ou photo nette) dès la création de ton dossier.",
                            ctxProc.getCode(), ctxProc.getLibelle(), ctxProc.getServiceCompetent(), 0.98, false,
                            List.of("Quelles sont les étapes ?", "Quel est le délai ?", "Quel service contacter ?")
                    );
                }
                if (contient(q, "etapes", "etape", "comment proceder", "procedure", "suite")
                        && !mentionneAutreDemarche(q)) {
                    List<String> etapes = ctxProc.listeEtapes();
                    StringBuilder sb = new StringBuilder("🪜 Étapes pour « " + ctxProc.getLibelle() + " » :\n\n");
                    for (int i = 0; i < etapes.size(); i++) {
                        sb.append(i + 1).append(". ").append(etapes.get(i)).append("\n");
                    }
                    sb.append("\nService responsable : ").append(ctxProc.getServiceCompetent()).append(".");
                    return new ChatResponse(
                            sb.toString(),
                            ctxProc.getCode(), ctxProc.getLibelle(), ctxProc.getServiceCompetent(), 0.98, false,
                            List.of("Quelles pièces fournir ?", "Quel est le délai ?", "Merci !")
                    );
                }
                if (contient(q, "quel service", "qui contacter", "ou deposer", "quel bureau")
                        && !mentionneAutreDemarche(q)) {
                    return new ChatResponse(
                            "🏢 Pour « " + ctxProc.getLibelle() + " », le service compétent est : "
                                    + ctxProc.getServiceCompetent()
                                    + ".\n\nHoraires habituels : Lun – Ven, 08h00 à 16h30 (ou dépôt 24h/24 sur la plateforme).",
                            ctxProc.getCode(), ctxProc.getLibelle(), ctxProc.getServiceCompetent(), 0.98, false,
                            List.of("Quelles pièces fournir ?", "Quelles sont les étapes ?", "Temps d'attente guichet")
                    );
                }
                if (contient(q, "quel delai", "quel est le delai", "combien de temps", "duree", "quand")
                        && !mentionneAutreDemarche(q)) {
                    return new ChatResponse(
                            "⏱️ Le délai maximum garanti pour « " + ctxProc.getLibelle() + " » est de "
                                    + ctxProc.getDelaiJours() + " jour(s) ouvré(s)."
                                    + ("CERTIFICAT_SCOLARITE".equals(ctxProc.getCode())
                                    ? "\n⚡ Avec des pièces complètes, l'IA peut même le valider instantanément !" : ""),
                            ctxProc.getCode(), ctxProc.getLibelle(), ctxProc.getServiceCompetent(), 0.98, false,
                            List.of("Quelles pièces fournir ?", "Quelles sont les étapes ?", "Merci !")
                    );
                }
                if (contient(q, "frais", "tarif", "tarifs", "prix", "cout", "coute", "montant", "combien ca coute", "payant", "gratuit")
                        && !mentionneAutreDemarche(q)) {
                    return new ChatResponse(
                            "ℹ️ Transparence sur les frais — « " + ctxProc.getLibelle() + " »\n\n"
                                    + "Les frais et droits administratifs exacts ne sont pas publiés automatiquement dans cette base afin d'éviter toute erreur.\n"
                                    + "• Service compétent : " + ctxProc.getServiceCompetent() + "\n"
                                    + "• Rapproche-toi de la Scolarité Centrale ou de l'Agence Comptable pour confirmation officielle.",
                            ctxProc.getCode(), ctxProc.getLibelle(), ctxProc.getServiceCompetent(), 0.96, true,
                            List.of("Quelles pièces fournir ?", "Quelles sont les étapes ?", "Horaires des services")
                    );
                }
                if (contient(q, "conditions", "condition", "eligible", "eligibilite", "criteres", "critere", "qui peut")
                        && !mentionneAutreDemarche(q)) {
                    return new ChatResponse(
                            "ℹ️ Conditions d'éligibilité — « " + ctxProc.getLibelle() + " »\n\n"
                                    + "Les critères précis d'attribution relèvent de la validation officielle du service "
                                    + ctxProc.getServiceCompetent() + ".\n"
                                    + "• Pour un dossier complet, vérifie d'abord les pièces requises et ton statut d'inscription régulière à l'UASZ.",
                            ctxProc.getCode(), ctxProc.getLibelle(), ctxProc.getServiceCompetent(), 0.95, true,
                            List.of("Quelles pièces fournir ?", "Quel est le délai ?", "Horaires des services")
                    );
                }
            }
        }

        // 2. Remerciements / politesse / clôture
        if (contient(q, "merci", "remercie", "au revoir", "a bientot", "bonne journee", "bonne soiree", "bonne nuit", "bye", "tchao")
                || q.equals("ok") || q.equals("d'accord") || q.equals("daccord") || q.equals("daccor")
                || q.equals("super") || q.equals("parfait") || q.equals("genial") || q.equals("c'est bon") || q.equals("non merci")) {
            return new ChatResponse(
                    "Avec grand plaisir ! 😊\nJe reste là 24h/24 si tu as besoin d'un coup de main pour tes démarches à l'UASZ. Bon courage pour la suite !",
                    derniereDemarche, null, null, null, false,
                    List.of("Liste des démarches", "Les 4 UFR de l'UASZ", "Vérifier un QR code")
            );
        }

        // 3. Empathie / humeur / conversation naturelle (style ChatGPT)
        if (contient(q, "stresse", "inquiet", "panique", "perdu", "fatigue", "difficile", "complique", "galere", "peur", "bloque")) {
            return new ChatResponse(
                    "Respire, on va régler ça ensemble étape par étape ! 💪\n"
                            + "Dis-moi simplement ce qui te bloque (une démarche urgente, un dossier à compléter, une note ou un contact) et je te guide tout de suite.",
                    derniereDemarche, null, null, null, false,
                    List.of("Certificat de scolarité", "Demande de bourse", "Aide sociale", "Contacter mes profs")
            );
        }

        if (contient(q, "ca va", "comment vas", "comment tu vas", "tu vas bien", "la forme", "quoi de neuf")) {
            return new ChatResponse(
                    "Je vais super bien, merci de demander ! 😊 Et toi, comment se passent tes études à l'UASZ ?\nDis-moi comment je peux t'aider aujourd'hui.",
                    derniereDemarche, null, null, null, false,
                    List.of("J'ai une question", "Liste des démarches", "Les 4 UFR de l'UASZ", "Temps d'attente guichet")
            );
        }

        if (contient(q, "je vais bien", "ca va bien", "tres bien", "super bien", "tranquille", "hamdoulilah", "alhamdoulilah", "content")) {
            return new ChatResponse(
                    "Ravi de l'entendre ! 🌟\nQuelle démarche ou information aimerais-tu vérifier aujourd'hui ?",
                    derniereDemarche, null, null, null, false,
                    List.of("Certificat de scolarité", "Attestation de réussite", "Demande de bourse", "Convention de stage")
            );
        }

        if (contient(q, "ton nom", "tu t'appelles", "comment t'appelles", "t'appelles comment")) {
            return new ChatResponse(
                    "Je m'appelle Assane — l'assistant virtuel de l'Université Assane Seck de Ziguinchor ! 🎓\nTu peux m'écrire ou me parler au micro (🎤) pour tout ce qui concerne tes démarches.",
                    derniereDemarche, null, null, null, false,
                    List.of("En quoi es-tu utile ?", "Liste des démarches", "Les 4 UFR de l'UASZ")
            );
        }

        if (contient(q, "j'ai une question", "jai une question", "une question", "aide moi", "aide-moi", "peux tu m'aider", "tu peux m'aider")) {
            return new ChatResponse(
                    "Je t'écoute ! 😊 Pose-moi ta question directement (à l'écrit ou avec le bouton micro 🎤) — que ce soit sur une démarche, tes pièces, un enseignant, une UFR ou le guichet.",
                    derniereDemarche, null, null, null, false,
                    List.of("Liste des démarches", "Comment fonctionne l'application ?", "Contacter mes profs", "Les 4 UFR de l'UASZ")
            );
        }

        // 4. Salutations
        if (contient(q, "bonjour", "salut", "bonsoir", "coucou", "salam", "hello", "hey", "wesh", "nanga def")) {
            return new ChatResponse(
                    "Bonjour ! 😊 Je suis Assane, l'assistant virtuel de l'UASZ.\nComment vas-tu ? Je peux t'aider sur tes démarches, les 4 UFR, l'annuaire des profs ou le guichet live — dis-moi tout !",
                    derniereDemarche, null, null, null, false,
                    List.of("Ça va bien !", "Certificat de scolarité", "Demande de bourse", "Les 4 UFR de l'UASZ")
            );
        }

        // 5. Capacités / Utilité / Fonctionnement de l'application / Limites
        if (contient(q, "utile", "capable", "sers a quoi", "tu fais quoi", "que fais-tu", "qui es-tu", "qui es tu",
                "toutes les reponses", "toute les reponse", "tes limites", "que sais-tu", "que peux-tu",
                "coordonner", "organiser", "resumer", "comment ca marche", "comment fonction", "application",
                "plateforme", "besoin d'aide")) {
            return new ChatResponse(
                    "🚀 Comment fonctionne UASZ Démarches :\n\n"
                            + "1. Connexion directe : ton e-mail @uasz.sn + ton n° de carte étudiant.\n"
                            + "2. Démarches en ligne : dépose ta demande + pièces (7 démarches officielles).\n"
                            + "3. Validation IA & Agents : validation express par IA sur les certificats de scolarité complets, contrôle humain obligatoire sur les dossiers sensibles.\n"
                            + "4. PDF officiel & QR code : vérifiable par tout employeur en 1 scan.\n"
                            + "5. Infos campus : « 🏫 Annuaire & Services » (profs, cours, horaires) et « 🎫 Guichet Live ».",
                    derniereDemarche, null, null, null, false,
                    List.of("Liste des démarches", "Les 4 UFR de l'UASZ", "Contacter mes profs", "Horaires des services")
            );
        }

        // 6. Localisation rapide ("où ça ?")
        if (q.equals("ou sa") || q.equals("ou ca") || q.equals("ou ?") || q.equals("ou")
                || contient(q, "ou trouver", "ou se trouve", "ou est")) {
            return new ChatResponse(
                    "📍 Où trouver chaque espace dans l'application :\n\n"
                            + "• Annuaire profs & services : bouton « 🏫 Annuaire & Services » en haut de ton espace étudiant.\n"
                            + "• Nouvelle demande : bouton « + Nouvelle démarche » sur ton tableau de bord.\n"
                            + "• File d'attente & ticket : lien « Guichet Live ».\n"
                            + "• Contrôle QR code : lien « Vérifier QR » (sans compte).",
                    derniereDemarche, null, null, null, false,
                    List.of("Contacter mes profs", "Liste des démarches", "Horaires des services")
            );
        }

        // 7. Liste complète des démarches
        if (contient(q, "quelles demarches", "liste des demarches", "toutes les demarches")) {
            List<Procedure> procs = procedureRepo.findByActiveTrueOrderByLibelleAsc();
            StringBuilder sb = new StringBuilder("📋 Les 7 démarches disponibles à l'UASZ :\n\n");
            for (Procedure p : procs) {
                sb.append("• ").append(p.getLibelle())
                        .append(" — ").append(p.getDelaiJours()).append(" j max (")
                        .append(p.getServiceCompetent()).append(")\n");
            }
            sb.append("\nDis-moi celle qui t'intéresse pour voir les pièces et les étapes !");
            return new ChatResponse(
                    sb.toString(),
                    null, null, null, null, false,
                    List.of("Certificat de scolarité", "Demande de bourse", "Aide sociale", "Convention de stage")
            );
        }

        // 8. Filière L2I / Informatique
        if (contient(q, "l2i", "ingenierie informatique", "sil", "lpcm", "genie logiciel", "informatique")) {
            return new ChatResponse(
                    "💻 Filière Ingénierie Informatique (L2I)\n\n"
                            + "• Rattachement : UFR-ST · Département d'Informatique\n"
                            + "• Parcours : Licence L2I, SIL, LPCM et Master Génie Logiciel\n"
                            + "• Domaines : Génie logiciel, Bases de données, Réseaux, IA & IoT\n"
                            + "• Contacts pro : onglet « 🏫 Annuaire & Services » de ton espace étudiant.",
                    derniereDemarche, null, "Département d'Informatique (UFR-ST)", null, false,
                    List.of("Contacter mes profs", "Horaires des services", "Convention de stage")
            );
        }

        // 9. Enseignants / Profs / Cours
        if (contient(q, "prof", "enseignant", "docteur", "mbaye", "cours", "module", "bureau", "permanence", "annuaire", "chef de departement")) {
            return new ChatResponse(
                    "👨‍🏫 Contacter un enseignant (infos professionnelles uniquement)\n\n"
                            + "Ouvre « 🏫 Annuaire & Services » dans ton espace étudiant pour chercher par nom, cours ou UFR.\n\n"
                            + "Exemples :\n"
                            + "• Dr. Ousseynou Mbaye (IA & IoT · UFR-ST) — o.mbaye@uasz.sn · Mar & Jeu 10h-12h\n"
                            + "• Pr. Ibrahima Diagne (Chef Dép. Informatique) — dept.info@uasz.sn\n"
                            + "• Dr. Mariama Diallo (Resp. MIO · UFR-SES) — mio.ses@uasz.sn\n"
                            + "• Dr. Cheikh Fall (Resp. Droit · UFR-SES) — droit.ses@uasz.sn",
                    derniereDemarche, null, "Annuaire Professionnel UASZ", null, false,
                    List.of("Horaires des services", "Les 4 UFR de l'UASZ", "Réclamation de note")
            );
        }

        // 10. Horaires et bureaux des services administratifs
        if (contient(q, "horaire", "ouvert", "ouverture", "contact", "telephone", "email", "bureau scolarite", "administration")) {
            return new ChatResponse(
                    "🏢 Services administratifs UASZ (Lun – Ven)\n\n"
                            + "• Scolarité Centrale : 08h00 – 16h30 · Bât. Admin RDC · scolarite@uasz.sn\n"
                            + "• Service des Bourses : 08h30 – 16h00 · 1er étage Porte 104 · bourses@uasz.sn\n"
                            + "• Œuvres Sociales : 08h30 – 16h00 · Pavillon Social · social@uasz.sn\n"
                            + "• Direction des Stages : 09h00 – 16h00 · Bât. Pédagogique Porte 208 · stages@uasz.sn",
                    derniereDemarche, null, "Scolarité Centrale", null, false,
                    List.of("Temps d'attente guichet", "Certificat de scolarité", "Contacter mes profs")
            );
        }

        // 11. Les 4 UFR de l'UASZ
        if (contient(q, "ufr", "departement", "filiere", "mio", "lashu", "ufr-st", "ufr-ses", "ufr-2s", "medecine", "droit")) {
            return new ChatResponse(
                    "🎓 Les 4 UFR de l'UASZ\n\n"
                            + "1. UFR-ST (Sciences & Technologies)\n   • Informatique (L2I, SIL, LPCM), Maths, Physique, Chimie, Agroforesterie, Géographie\n\n"
                            + "2. UFR-SES (Sciences Économiques & Sociales)\n   • MIO, Droit (Sciences Juridiques), Économie-Gestion, Sociologie, Tourisme\n\n"
                            + "3. UFR-LASHU (Lettres, Arts & Sciences Humaines)\n   • Lettres Modernes, LEA, Histoire et Civilisations\n\n"
                            + "4. UFR-2S (Sciences de la Santé)\n   • Médecine et Sciences de la Santé",
                    derniereDemarche, null, "Scolarité Centrale", null, false,
                    List.of("Filière L2I", "Contacter mes profs", "Liste des démarches")
            );
        }

        // 12. Inscription / Réinscription / Connexion / Carte étudiant (distinction claire kb Hawa)
        if (contient(q, "inscription administrative", "reinscription", "re-inscription", "inscription annuelle", "renouveler mon inscription", "certificat d'inscription")) {
            return new ChatResponse(
                    "📝 Inscription administrative / Réinscription UASZ\n\n"
                            + "1. Vérifie ton dossier auprès du service des inscriptions (Scolarité Centrale).\n"
                            + "2. Règle les droits auprès de l'Agence Comptable pour obtenir ta quittance.\n"
                            + "3. Pièces usuelles : CNI, preuve d'admission ou carte de l'année précédente, quittance de paiement, photos d'identité.\n"
                            + "4. Dépose ensuite ton « Certificat de scolarité » en ligne pour validation IA immédiate !",
                    "CERTIFICAT_SCOLARITE", "Certificat de scolarité", "Scolarité Centrale", 0.95, false,
                    List.of("Certificat de scolarité", "Première inscription", "Horaires des services")
            );
        }
        if (contient(q, "inscription", "pre-inscription", "preinscription", "premiere inscription", "s'inscrire", "nouveau bachelier")) {
            return new ChatResponse(
                    "🎓 Première inscription / Préinscription à l'UASZ\n\n"
                            + "1. Renseigne-toi sur la formation visée (4 UFR) et le calendrier officiel d'admission.\n"
                            + "2. Pièces de base : pièce d'identité (CNI), acte de naissance, diplôme du baccalauréat (ou dernier diplôme), photos d'identité.\n"
                            + "3. Après admission, finalise ton « Inscription administrative » pour activer ton statut étudiant.\n\n"
                            + "⚠️ Les frais et dates exactes sont fixés chaque rentrée par le Rectorat / Scolarité Centrale.",
                    derniereDemarche, null, "Scolarité Centrale", 0.93, false,
                    List.of("Inscription administrative", "Les 4 UFR de l'UASZ", "Certificat de scolarité")
            );
        }
        if (contient(q, "connecter", "connexion", "mot de passe", "carte", "matricule", "compte")) {
            return new ChatResponse(
                    "🔐 Connexion plateforme UASZ Démarches\n\n"
                            + "• Aucun compte à créer : utilise ton e-mail @uasz.sn et ton numéro de carte étudiant (matricule) comme mot de passe initial.\n"
                            + "• En cas de perte de carte ou mot de passe oublié après modification, contacte la Scolarité Centrale.",
                    derniereDemarche, null, "Scolarité Centrale", null, false,
                    List.of("Certificat de scolarité", "Horaires des services")
            );
        }

        // 13. Validation IA / CDP / QR / PDF / Guichet / Recours
        if (contient(q, "validation automatique", "ia ", "intelligence artificielle", "cdp", "donnees personnelles", "securite")) {
            return new ChatResponse(
                    "🤖 Rôle de l'IA & Protection des données\n\n"
                            + "• Certificat de scolarité complet (étudiant actif) : validation automatique immédiate par l'IA.\n"
                            + "• Dossiers sensibles (bourses, aides sociales, recours) : pré-contrôle IA puis décision humaine obligatoire.\n"
                            + "• Confidentialité : conforme à la Loi sénégalaise n° 2008-12 (CDP).",
                    derniereDemarche, null, null, null, false,
                    List.of("Certificat de scolarité", "Demande de bourse", "Vérifier un QR code")
            );
        }

        if (contient(q, "qr", "fraude", "verifier", "authentique", "pdf", "telecharger")) {
            return new ChatResponse(
                    "📄 Documents PDF & QR code anti-fraude\n\n"
                            + "• Chaque dossier validé génère un PDF officiel signé avec un QR code unique.\n"
                            + "• Tout employeur ou tiers peut vérifier son authenticité en 1 scan sans compte dans « Vérifier QR ».",
                    derniereDemarche, null, null, null, false,
                    List.of("Attestation de réussite", "Certificat de scolarité")
            );
        }

        if (contient(q, "file", "attente", "ticket", "guichet", "iot", "archive", "temps d'attente")) {
            return new ChatResponse(
                    "🎫 Guichet Live & File d'attente IoT\n\n"
                            + "• Consulte le temps d'attente estimé en direct dans « Guichet Live ».\n"
                            + "• Réserve un ticket numérique avant de te déplacer à la Scolarité Centrale.",
                    derniereDemarche, null, "Scolarité Centrale", null, false,
                    List.of("Horaires des services", "Certificat de scolarité")
            );
        }

        if (contient(q, "recours", "refus", "refuse", "contester")) {
            return new ChatResponse(
                    "⚖️ Droit de recours étudiant\n\n"
                            + "• Si un dossier est refusé, clique sur « Déposer un recours » directement dans le dossier.\n"
                            + "• Explique ton motif : il repasse immédiatement en réexamen par un agent.",
                    derniereDemarche, null, null, null, false,
                    List.of("Réclamation de note", "Horaires des services")
            );
        }

        // 14. Démarches explicites (y compris Bourse sociale / Aide sociale)
        if (contient(q, "aide sociale", "bourse sociale", "oeuvre sociale", "oeuvres sociales", "social", "logement", "difficulte financiere", "soutien financier")) {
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

        // 15. Clarification sur termes génériques (complémentarité chatbot Hawa)
        if (contient(q, "papier", "document", "dossier", "aide financiere", "demande")) {
            return new ChatResponse(
                    "Ta demande peut concerner plusieurs démarches à l'UASZ. Laquelle t'intéresse ?",
                    null, null, "Scolarité Centrale", 0.70, false,
                    List.of("Certificat de scolarité", "Attestation de réussite", "Demande de bourse", "Aide sociale")
            );
        }

        // 16. Classifieur ML supervisé TF-IDF + Régression Logistique
        IaOrientationService.PredictionResult pred = ia.orienter(message);
        if (pred.verificationHumaineRequise() || pred.categorie() == null) {
            return new ChatResponse(
                    "Je veux bien te répondre sans me tromper 😊\n\nPeux-tu préciser ta question ou choisir un sujet ci-dessous ?\n• Une démarche (certificat, attestation, bourse, aide sociale, stage, relevé, réclamation)\n• Les 4 UFR, les horaires ou contacter un enseignant",
                    derniereDemarche, null, "Scolarité Centrale", pred.confiance(), true,
                    List.of("Liste des démarches", "Les 4 UFR de l'UASZ", "Contacter mes profs", "Horaires des services")
            );
        }

        return repondrePourProcedure(pred.categorie(), pred.confiance());
    }

    private boolean mentionneAutreDemarche(String q) {
        return contient(q, "bourse", "aide sociale", "stage", "convention", "reclamation", "releve", "certificat", "attestation");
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
        List<String> suggestions = new java.util.ArrayList<>(List.of("Quelles sont les étapes ?", "Quel service contacter ?"));
        switch (code) {
            case "ATTESTATION" -> suggestions.add("Relevé de notes");
            case "RELEVE_NOTES" -> suggestions.add("Attestation de réussite");
            case "BOURSE" -> suggestions.add("Aide sociale");
            case "AIDE_SOCIALE" -> suggestions.add("Demande de bourse");
            default -> suggestions.add("Liste des démarches");
        }
        suggestions.add("Merci !");
        String reponse = String.format(
                "📌 %s\n\n• Service : %s\n• Délai max : %d jour(s)\n\nPièces exigées :\n%s%s\n\nSouhaites-tu voir les étapes détaillées ?",
                proc.getLibelle(), proc.getServiceCompetent(), proc.getDelaiJours(), pieces, noteAuto
        );
        return new ChatResponse(
                reponse,
                proc.getCode(),
                proc.getLibelle(),
                proc.getServiceCompetent(),
                confiance,
                false,
                suggestions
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
