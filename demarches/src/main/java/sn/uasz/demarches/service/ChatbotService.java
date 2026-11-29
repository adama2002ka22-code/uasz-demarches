package sn.uasz.demarches.service;

import org.springframework.stereotype.Service;
import sn.uasz.demarches.model.ConnaissanceIa;
import sn.uasz.demarches.model.Procedure;
import sn.uasz.demarches.repository.ConnaissanceIaRepository;
import sn.uasz.demarches.repository.ProcedureRepository;

import java.text.Normalizer;
import java.util.*;
import java.util.stream.Collectors;

/**
 * Assistant conversationnel unifié UASZ ("Assane — Assistant UASZ") :
 * - Répond aux questions administratives ET à la vie étudiante générale à l'UASZ
 * - Mémoire de contexte (suivi sur la dernière démarche), tolérance aux fautes et ton naturel
 * - Base Q&R administrable en direct + FAQ campus structurée + classifieur ML supervisé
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

    private record FaqEntry(
            String categorie,
            List<String> motsCles,
            String reponse,
            List<String> suggestions,
            String demarcheLiee
    ) {}

    private static final List<FaqEntry> FAQ_CAMPUS = List.of(
            new FaqEntry(
                    "Annuaire Professionnel UASZ",
                    List.of("prof", "professeur", "enseignant", "docteur", "mbaye", "diagne", "diallo", "permanence", "annuaire", "chef de departement", "contacter prof"),
                    "👨‍🏫 Contacter un enseignant (infos professionnelles uniquement)\n\n"
                            + "Ouvre l'onglet « 🏫 Annuaire & Services » en haut de ton espace étudiant pour chercher par nom, cours ou UFR.\n\n"
                            + "Exemples :\n"
                            + "• Dr. Ousseynou Mbaye (IA & IoT · UFR-ST) — o.mbaye@uasz.sn · Mar & Jeu 10h-12h\n"
                            + "• Pr. Ibrahima Diagne (Chef Dép. Informatique) — dept.info@uasz.sn\n"
                            + "• Dr. Mariama Diallo (Resp. MIO · UFR-SES) — mio.ses@uasz.sn\n"
                            + "• Dr. Cheikh Fall (Resp. Droit · UFR-SES) — droit.ses@uasz.sn",
                    List.of("Horaires des services", "Les 4 UFR de l'UASZ", "Réclamation de note"),
                    null
            ),
            new FaqEntry(
                    "Scolarité Centrale",
                    List.of("horaire", "ouvert", "ouverture", "contact", "telephone", "email", "bureau scolarite", "administration", "ou aller"),
                    "🏢 Services administratifs UASZ (Lun – Ven)\n\n"
                            + "• Scolarité Centrale : 08h00 – 16h30 · Bât. Admin RDC · scolarite@uasz.sn\n"
                            + "• Service des Bourses : 08h30 – 16h00 · 1er étage Porte 104 · bourses@uasz.sn\n"
                            + "• Œuvres Sociales : 08h30 – 16h00 · Pavillon Social · social@uasz.sn\n"
                            + "• Direction des Stages : 09h00 – 16h00 · Bât. Pédagogique Porte 208 · stages@uasz.sn",
                    List.of("Temps d'attente guichet", "Certificat de scolarité", "Contacter mes profs"),
                    null
            ),
            new FaqEntry(
                    "Scolarité Centrale",
                    List.of("ufr", "departement", "filiere", "mio", "lashu", "ufr-st", "ufr-ses", "ufr-2s", "medecine", "droit", "lettres", "chimie", "physique", "maths", "agroforesterie", "geographie", "sociologie", "tourisme"),
                    "🎓 Les 4 UFR officielles de l'UASZ\n\n"
                            + "1. UFR-ST (Sciences & Technologies) : Informatique (L2I, SIL, LPCM), Maths, Physique, Chimie, Agroforesterie, Géographie.\n"
                            + "2. UFR-SES (Sciences Économiques & Sociales) : MIO, Droit, Économie-Gestion, Sociologie, Tourisme.\n"
                            + "3. UFR-LASHU (Lettres, Arts & Sciences Humaines) : Lettres Modernes, LEA, Histoire & Civilisations.\n"
                            + "4. UFR-2S (Sciences de la Santé) : Médecine et Sciences de la Santé.",
                    List.of("Filière L2I", "Contacter mes profs", "Liste des démarches"),
                    null
            ),
            new FaqEntry(
                    "Département d'Informatique (UFR-ST)",
                    List.of("l2i", "ingenierie informatique", "sil", "lpcm", "genie logiciel", "informatique"),
                    "💻 Filière Ingénierie Informatique (L2I)\n\n"
                            + "• Rattachement : UFR-ST · Département d'Informatique\n"
                            + "• Parcours : Licence L2I, SIL, LPCM et Master Génie Logiciel\n"
                            + "• Modules clés : Génie logiciel, Bases de données, Réseaux, IA & IoT\n"
                            + "• Retrouve les contacts et permanences dans « 🏫 Annuaire & Services ».",
                    List.of("Convention de stage", "Contacter mes profs", "Horaires des services"),
                    "CONVENTION_STAGE"
            ),
            new FaqEntry(
                    "Pédagogie & Examens (LMD)",
                    List.of("moyenne", "valider", "validation", "semestre", "ue", "credit", "credits", "lmd", "compensation", "ajourne", "redoublement", "passage conditionnel", "enjambement"),
                    "📊 Règles LMD, crédits & validation à l'UASZ\n\n"
                            + "• Une UE est validée avec une moyenne >= 10/20 ; les crédits (30 par semestre, 60 par an) sont capitalisables.\n"
                            + "• Compensation & passage conditionnel : selon le règlement pédagogique de ton UFR et les délibérations de jury.\n"
                            + "• Besoin d'un justificatif officiel de résultats ? Demande ton Relevé de notes en ligne.",
                    List.of("Relevé de notes", "Réclamation de note", "Examens et rattrapages"),
                    "RELEVE_NOTES"
            ),
            new FaqEntry(
                    "Département / Jury d'Examen",
                    List.of("examen", "examens", "partiel", "partiels", "rattrapage", "session", "deliberation", "pv", "calendrier examen", "convocation", "copie"),
                    "📅 Examens, délibérations & rattrapages\n\n"
                            + "• Les calendriers d'examens et PV de délibération sont affichés par chaque département (UFR-ST, SES, LASHU, 2S).\n"
                            + "• En cas d'erreur de report ou de calcul après affichage des PV, dépose une « Réclamation de note » avec ton relevé.\n"
                            + "• N'oublie pas ta carte étudiant et ta convocation le jour des épreuves.",
                    List.of("Réclamation de note", "Relevé de notes", "Attestation de réussite"),
                    "RECLAMATION_NOTE"
            ),
            new FaqEntry(
                    "Assiduité & Obligations",
                    List.of("obligatoire", "oblige", "suis-je oblige", "presence", "assiduite", "td", "tp", "cm", "absence", "absences", "justifier absence", "certificat medical"),
                    "📌 Assiduité, TD/TP & obligations étudiantes\n\n"
                            + "• La présence aux Travaux Dirigés (TD) et Travaux Pratiques (TP) est généralement obligatoire pour être autorisé à composer.\n"
                            + "• En cas d'absence pour raison médicale ou cas de force majeure, dépose rapidement un justificatif (certificat médical) au secrétariat de ton département.\n"
                            + "• Côté démarches sur la plateforme : le consentement CDP et les pièces exigées sont obligatoires pour valider un dossier.",
                    List.of("Infirmerie & santé", "Contacter mes profs", "Liste des démarches"),
                    null
            ),
            new FaqEntry(
                    "Direction des Stages & Soutenances",
                    List.of("soutenance", "memoire", "pfe", "projet fin etude", "rapport stage", "jury soutenance", "stage obligatoire"),
                    "🎓 Stages & Soutenances (Licence / Master)\n\n"
                            + "• En fin de cycle (ex. L3 L2I / MIO), un stage ou projet tutoré est requis avec une Convention de stage signée avant le démarrage.\n"
                            + "• Dépose ta lettre d'accueil dans « Convention de stage » sur ce portail.\n"
                            + "• Rapproche-toi de ton encadreur ou responsable de filière pour les dates de dépôt de mémoire et jurys.",
                    List.of("Convention de stage", "Attestation de réussite", "Contacter mes profs"),
                    "CONVENTION_STAGE"
            ),
            new FaqEntry(
                    "Scolarité / Agence Comptable",
                    List.of("frais", "payer", "paiement", "quittance", "combien coute", "coute", "tarif", "tarifs", "prix", "droit inscription", "droits", "gratuit", "exoneration"),
                    "💳 Frais d'inscription & droits administratifs\n\n"
                            + "• L'utilisation de la plateforme UASZ Démarches (dépôt en ligne, IA, QR code) est 100 % gratuite.\n"
                            + "• Les droits d'inscription annuels sont réglés auprès de l'Agence Comptable (ou partenaires agréés) contre une quittance officielle.\n"
                            + "• Pour ne jamais induire en erreur, rapproche-toi de la Scolarité Centrale pour les montants exacts selon ton cycle (Licence/Master/Doctorat).",
                    List.of("Inscription administrative", "Certificat de scolarité", "Horaires des services"),
                    "CERTIFICAT_SCOLARITE"
            ),
            new FaqEntry(
                    "Service des Bourses (UASZ / DBSN)",
                    List.of("dbsn", "bourse nationale", "tranche", "allocation", "retard bourse", "taux bourse", "paiement bourse"),
                    "💰 Bourses nationales & renouvellement\n\n"
                            + "• Pour une attribution ou un renouvellement universitaire, dépose un dossier « Demande de bourse » (CNI, certificat de scolarité, relevé de notes).\n"
                            + "• Pour le paiement des tranches DBSN ou un blocage bancaire/carte, consulte le Service des Bourses (1er étage, Porte 104, bourses@uasz.sn).\n"
                            + "• En cas de difficulté financière urgente hors bourse, tu peux demander l'Aide sociale universitaire.",
                    List.of("Demande de bourse", "Aide sociale", "Horaires des services"),
                    "BOURSE"
            ),
            new FaqEntry(
                    "CROUS-Z / Campus Social",
                    List.of("crous", "crousz", "restaurant", "resto", "manger", "repas", "ticket resto", "chambre", "pavillon", "codification", "hebergement", "cite universitaire"),
                    "🍽️ Restauration & hébergement (CROUS-Z)\n\n"
                            + "• Le CROUS de Ziguinchor gère les restaurants universitaires, les tickets repas et la codification des chambres en pavillons.\n"
                            + "• Pense à avoir ta carte étudiant ou ton Certificat de scolarité à jour pour tes démarches au CROUS-Z.\n"
                            + "• Pour une aide financière ponctuelle côté université, utilise la démarche « Aide sociale ».",
                    List.of("Aide sociale", "Certificat de scolarité", "Infirmerie & santé"),
                    "AIDE_SOCIALE"
            ),
            new FaqEntry(
                    "Bibliothèque Universitaire",
                    List.of("bibliotheque", "bu", "emprunt", "livre", "livres", "salle de lecture", "travailler", "reviser"),
                    "📚 Bibliothèque Universitaire (BU) UASZ\n\n"
                            + "• Ouverte du lundi au samedi de 08h00 à 19h00 pour la lecture et les révisions.\n"
                            + "• Emprunt jusqu'à 3 ouvrages pendant 14 jours sur présentation de ta carte étudiant active.\n"
                            + "• Contact BU : bu@uasz.sn.",
                    List.of("Horaires des services", "Wi-Fi campus", "Certificat de scolarité"),
                    null
            ),
            new FaqEntry(
                    "DSI / Campus Numérique",
                    List.of("wifi", "wi-fi", "eduroam", "internet", "reseau campus", "dsi", "email uasz", "messagerie", "mot de passe wifi"),
                    "📶 Wi-Fi, e-mail @uasz.sn & services numériques\n\n"
                            + "• Connecte-toi au réseau Wi-Fi campus avec ton identifiant institutionnel (@uasz.sn).\n"
                            + "• Sur cette plateforme, ton mot de passe initial est ton numéro de carte étudiant (matricule).\n"
                            + "• Support technique DSI : dsi@uasz.sn.",
                    List.of("Connexion plateforme", "Bibliothèque (BU)", "Perte de carte"),
                    null
            ),
            new FaqEntry(
                    "Service Médical UASZ",
                    List.of("infirmerie", "sante", "medecin", "malade", "urgence", "medical", "soin", "hopital"),
                    "🏥 Service Médical & Infirmerie Campus\n\n"
                            + "• L'infirmerie est ouverte du lundi au vendredi (08h00 – 17h00) sur le campus de Diabir.\n"
                            + "• Présente ta carte étudiant ou ton Certificat de scolarité PDF téléchargé depuis ce portail.",
                    List.of("Certificat de scolarité", "Aide sociale", "Justifier une absence"),
                    null
            ),
            new FaqEntry(
                    "Vie de Campus & Localisation",
                    List.of("diabir", "ziguinchor", "campus", "localisation", "adresse", "transport", "bus", "sport", "association", "amicale", "club"),
                    "🌴 Campus UASZ à Ziguinchor (Diabir)\n\n"
                            + "• Campus principal situé à Diabir (BP 523, Ziguinchor), desservi par les transports et bus universitaires.\n"
                            + "• Vie associative & sport : amicales d'UFR, clubs techniques (info, entrepreneuriat) et tournois inter-UFR toute l'année.\n"
                            + "• Services administratifs ouverts du lundi au vendredi dès 08h00.",
                    List.of("Les 4 UFR de l'UASZ", "Horaires des services", "Bibliothèque (BU)"),
                    null
            ),
            new FaqEntry(
                    "Scolarité Centrale",
                    List.of("carte perdue", "duplicata carte", "perte carte", "refaire carte", "perdu ma carte"),
                    "🪪 Perte ou duplicata de carte étudiant\n\n"
                            + "• Pièces à réunir : déclaration de perte, copie de la CNI et quittance d'inscription.\n"
                            + "• Dépôt à la Scolarité Centrale (Bât. Admin RDC, 08h00 – 16h30).\n"
                            + "• Réserve un ticket dans « Guichet Live » avant de te déplacer pour éviter la file !",
                    List.of("Temps d'attente guichet", "Horaires des services", "Certificat de scolarité"),
                    null
            ),
            new FaqEntry(
                    "Scolarité / Direction Pédagogique",
                    List.of("transfert", "equivalence", "changement filiere", "reorientation", "changer de filiere", "mobilite"),
                    "🔄 Transfert, équivalence & réorientation\n\n"
                            + "• Prépare : demande manuscrite adressée au Recteur/Directeur d'UFR, relevés de notes officiels, attestation de réussite et copie CNI.\n"
                            + "• Dépôt auprès de la Scolarité Centrale avant la clôture des commissions pédagogiques.",
                    List.of("Relevé de notes", "Attestation de réussite", "Horaires des services"),
                    "RELEVE_NOTES"
            ),
            new FaqEntry(
                    "Master & Doctorat",
                    List.of("master", "doctorat", "these", "candidature master", "ecole doctorale"),
                    "🎓 Poursuite en Master & Doctorat à l'UASZ\n\n"
                            + "• Les appels à candidatures Master sont publiés par chaque UFR (ST, SES, LASHU, 2S).\n"
                            + "• Prépare à l'avance ton Attestation de réussite et tes Relevés de notes certifiés via cette plateforme (avec QR code vérifiable).",
                    List.of("Attestation de réussite", "Relevé de notes", "Les 4 UFR de l'UASZ"),
                    "ATTESTATION"
            ),
            new FaqEntry(
                    "Sécurité, IA & Projet UASZ",
                    List.of("validation automatique", "intelligence artificielle", "cdp", "donnees personnelles", "securite", "anonymat", "groupe 11", "iot", "capteur", "archive", "qr", "fraude", "authentique"),
                    "🤖 IA, IoT, Sécurité QR & Protection des données\n\n"
                            + "• Validation IA : automatique uniquement sur le Certificat de scolarité complet d'un étudiant actif ; contrôle humain obligatoire sur bourses, aides et réclamations.\n"
                            + "• QR code anti-fraude : chaque PDF validé est authentifiable en 1 scan sans compte dans « Vérifier QR ».\n"
                            + "• IoT & Guichet : suivi en direct de la file d'attente et surveillance de la conservation des archives.\n"
                            + "• Confidentialité conforme à la Loi sénégalaise n° 2008-12 (CDP).",
                    List.of("Temps d'attente guichet", "Vérifier un QR code", "Certificat de scolarité"),
                    null
            ),
            new FaqEntry(
                    "Méthodologie & Conseils Étudiants",
                    List.of("conseil", "reussir", "etudier", "methodologie", "organisation", "revision", "motiver", "motivation"),
                    "🌟 Conseils pour réussir ton semestre à l'UASZ\n\n"
                            + "• Relis tes TD régulièrement chaque semaine et profite des permanences de tes enseignants (« 🏫 Annuaire & Services »).\n"
                            + "• Travaille en groupe à la BU (08h-19h) et garde une marge de sécurité sur les échéances administratives.\n"
                            + "• Besoin d'un document administratif ? Je suis là pour te faire gagner du temps !",
                    List.of("Bibliothèque (BU)", "Contacter mes profs", "Liste des démarches"),
                    null
            )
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
                    "Bonjour ! Je suis Assane, ton assistant virtuel à l'UASZ.\nComment vas-tu aujourd'hui ? Tu peux me poser n'importe quelle question sur tes démarches ou la vie étudiante !",
                    derniereDemarche, null, null, null, false,
                    List.of("Entamer une démarche", "Certificat de scolarité", "Les 4 UFR de l'UASZ", "Examens et rattrapages")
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

        // 1. Suivi contextuel sur la dernière démarche discutée
        if (derniereDemarche != null && !derniereDemarche.isBlank()) {
            Procedure ctxProc = procedureRepo.findByCode(derniereDemarche).orElse(null);
            if (ctxProc != null && !mentionneAutreDemarche(q)) {
                ChatResponse ctxRep = repondreContexteProcedure(q, ctxProc);
                if (ctxRep != null) return ctxRep;
            }
        }

        // 2. Remerciements / politesse / clôture
        if (contient(q, "merci", "remercie", "au revoir", "a bientot", "bonne journee", "bonne soiree", "bonne nuit", "bye", "tchao")
                || q.equals("ok") || q.equals("d'accord") || q.equals("daccord") || q.equals("daccor")
                || q.equals("super") || q.equals("parfait") || q.equals("genial") || q.equals("c'est bon") || q.equals("non merci")) {
            return new ChatResponse(
                    "Avec grand plaisir ! 😊\nJe reste disponible 24h/24 si tu as d'autres questions sur l'UASZ ou tes démarches. Bon courage pour tes études !",
                    derniereDemarche, null, null, null, false,
                    List.of("Entamer une démarche", "Liste des démarches", "Les 4 UFR de l'UASZ")
            );
        }

        // 3. Empathie / humeur / conversation naturelle
        if (contient(q, "stresse", "inquiet", "panique", "perdu", "fatigue", "difficile", "complique", "galere", "peur", "bloque")) {
            return new ChatResponse(
                    "Respire, on va régler ça ensemble étape par étape ! 💪\n"
                            + "Dis-moi simplement ce qui te bloque (une démarche urgente, un examen, une bourse, un prof à joindre ou un souci de dossier) et je t'oriente tout de suite.",
                    derniereDemarche, null, null, null, false,
                    List.of("Certificat de scolarité", "Demande de bourse", "Aide sociale", "Contacter mes profs")
            );
        }

        if (contient(q, "ca va", "comment vas", "comment tu vas", "tu vas bien", "la forme", "quoi de neuf")) {
            return new ChatResponse(
                    "Je vais super bien, merci ! 😊 Et toi, comment avancent tes cours à l'UASZ ?\nPose-moi n'importe quelle question (démarches, UFR, examens, CROUS, BU, profs…).",
                    derniereDemarche, null, null, null, false,
                    List.of("Entamer une démarche", "Examens et rattrapages", "Les 4 UFR de l'UASZ", "CROUS & resto")
            );
        }

        if (contient(q, "je vais bien", "ca va bien", "tres bien", "super bien", "tranquille", "hamdoulilah", "alhamdoulilah", "content")) {
            return new ChatResponse(
                    "Ravi de l'entendre ! 🌟\nDe quoi as-tu besoin aujourd'hui ?",
                    derniereDemarche, null, null, null, false,
                    List.of("Entamer une démarche", "Certificat de scolarité", "Demande de bourse", "Bibliothèque (BU)")
            );
        }

        if (contient(q, "ton nom", "tu t'appelles", "comment t'appelles", "t'appelles comment")) {
            return new ChatResponse(
                    "Je m'appelle Assane — l'assistant virtuel de l'Université Assane Seck de Ziguinchor ! 🎓\nTu peux m'écrire ou me parler au micro (🎤) sur tes démarches ou la vie du campus.",
                    derniereDemarche, null, null, null, false,
                    List.of("En quoi es-tu utile ?", "Entamer une démarche", "Les 4 UFR de l'UASZ")
            );
        }

        if (contient(q, "tu m'entends", "tu mentends", "m'entends", "entendu", "micro", "allo", "test micro", "tu m'ecoutes", "tu mecoutes")) {
            return new ChatResponse(
                    "Oui, je t'entends et je te lis parfaitement ! 🎤👀\nTu peux me parler au micro ou m'écrire naturellement : pose-moi n'importe quelle question !",
                    derniereDemarche, null, null, null, false,
                    List.of("Tu sais lire ?", "Entamer une démarche", "Les 4 UFR de l'UASZ", "Examens et rattrapages")
            );
        }

        if (contient(q, "tu peux lire", "sais-tu lire", "tu sais lire", "peux tu lire", "pouvais lire", "tu lis", "lire mes", "lire un fichier", "lire un pdf", "lire des images", "voir mes fichiers")) {
            return new ChatResponse(
                    "👀 Oui, je lis instantanément tout ce que tu m'écris ou dictes ici !\n\n"
                            + "• Ce que je sais faire : lire tes questions, comprendre tes demandes (même avec des fautes), lire tes notifications/dossiers connectés et te répondre à l'écrit ou à voix haute (🔊).\n"
                            + "• Ma limite honnête : pour les pièces scannées (PDF/CNI), je vérifie qu'elles sont bien jointes, mais c'est un agent de l'UASZ qui lit le contenu détaillé sur les dossiers sensibles.",
                    derniereDemarche, null, "Assistant UASZ", 0.96, false,
                    List.of("Entamer une démarche", "Tu parles quelles langues ?", "Examens et rattrapages", "Liste des démarches")
            );
        }

        if (contient(q, "quelle langue", "quelles langues", "tu parles", "wolof", "anglais", "francais", "tu comprends")) {
            return new ChatResponse(
                    "🗣️ Je comprends et réponds principalement en français (à l'écrit comme à la voix 🎤🔊).\n"
                            + "Je reconnais aussi quelques expressions courantes comme « salam » ou « nanga def » ! Dis-moi comment je peux t'aider aujourd'hui.",
                    derniereDemarche, null, "Assistant UASZ", 0.95, false,
                    List.of("Entamer une démarche", "Examens et rattrapages", "CROUS & resto", "Les 4 UFR de l'UASZ")
            );
        }

        if (contient(q, "es-tu un robot", "tu es un robot", "t'es un robot", "tu es humain", "es tu humain", "t'es humain", "une ia", "quel age", "qui t'a cree", "qui ta cree")) {
            return new ChatResponse(
                    "🤖 Je suis Assane, un assistant virtuel créé pour les étudiants de l'UASZ (projet IA & IoT du Groupe 11 — L3 L2I) !\n"
                            + "Je suis là pour discuter avec toi simplement, répondre à tes questions sur le campus et lancer tes démarches administratives.",
                    derniereDemarche, null, "Assistant UASZ", 0.95, false,
                    List.of("Tu sais lire ?", "Entamer une démarche", "Les 4 UFR de l'UASZ", "Examens et rattrapages")
            );
        }

        if (q.equals("rien") || q.equals("pas grand chose") || q.equals("pas grand-chose") || q.equals("juste discuter")
                || q.equals("oui") || q.equals("non") || q.equals("peut etre") || q.equals("peut-etre") || q.equals("je sais pas") || q.equals("je ne sais pas")) {
            return new ChatResponse(
                    "Pas de souci 😊 Prends ton temps ! Si tu veux juste explorer, clique sur un sujet ci-dessous ou demande-moi n'importe quoi sur tes études à l'UASZ.",
                    derniereDemarche, null, null, null, false,
                    List.of("Entamer une démarche", "Examens et rattrapages", "CROUS & resto", "Conseils pour réussir")
            );
        }

        if (contient(q, "bonjour", "salut", "bonsoir", "coucou", "salam", "hello", "hey", "wesh", "nanga def")) {
            String accueil = contient(q, "bonsoir") ? "Bonsoir !" : "Bonjour !";
            return new ChatResponse(
                    accueil + " 😊 Je suis Assane, l'assistant virtuel de l'UASZ.\nComment vas-tu ? Je peux répondre sur tes démarches, les 4 UFR, les examens, le CROUS, la BU ou les profs — dis-moi tout !",
                    derniereDemarche, null, null, null, false,
                    List.of("Entamer une démarche", "Certificat de scolarité", "Les 4 UFR de l'UASZ", "Examens et rattrapages")
            );
        }

        if (contient(q, "j'ai une question", "jai une question", "une question", "aide moi", "aide-moi", "peux tu m'aider", "tu peux m'aider")) {
            return new ChatResponse(
                    "Je t'écoute ! 😊 Pose-moi ta question directement (à l'écrit ou au micro 🎤) sur :\n• Une démarche administrative\n• Les examens, crédits LMD, soutenances ou stages\n• Les UFR, profs, horaires, BU, CROUS ou Wi-Fi",
                    derniereDemarche, null, null, null, false,
                    List.of("Entamer une démarche", "Examens et rattrapages", "CROUS & resto", "Contacter mes profs")
            );
        }

        // 4. Démarrer / entamer une démarche ou comprendre la plateforme
        if (contient(q, "entamer", "commencer", "nouvelle demarche", "faire une demarche", "lancer une demarche",
                "information concernant les demande", "infos sur les demande")) {
            return new ChatResponse(
                    "🚀 Pour entamer une démarche sur UASZ Démarches :\n\n"
                            + "1. Clique sur le bouton « 📝 Ouvrir Nouvelle démarche » juste ci-dessous (ou sur une carte du catalogue).\n"
                            + "2. Choisis la démarche souhaitée et vérifie le délai estimé par l'IA.\n"
                            + "3. Ajoute tes pièces (PDF/photo) et soumets pour vérification.\n\n"
                            + "Quelle démarche veux-tu lancer ?",
                    derniereDemarche, null, "Scolarité Centrale", 0.94, false,
                    List.of("Certificat de scolarité", "Attestation de réussite", "Demande de bourse", "Convention de stage")
            );
        }

        if (contient(q, "utile", "capable", "sers a quoi", "tu fais quoi", "que fais-tu", "qui es-tu", "qui es tu",
                "comment ca marche", "comment fonction", "application", "plateforme", "besoin d'aide")) {
            return new ChatResponse(
                    "🚀 Comment fonctionne UASZ Démarches :\n\n"
                            + "1. Connexion directe : e-mail @uasz.sn + numéro de carte étudiant.\n"
                            + "2. Démarches en ligne : 7 procédures officielles avec délai estimé IA en temps réel.\n"
                            + "3. Pré-validation IA & Agents : validation express sur certificat complet, contrôle humain sur dossiers sensibles.\n"
                            + "4. PDF & QR code anti-fraude vérifiable par tout employeur.\n"
                            + "5. Vie campus : « 🏫 Annuaire & Services », « 🎫 Guichet Live IoT » et moi-même pour tes questions !",
                    derniereDemarche, null, null, null, false,
                    List.of("Entamer une démarche", "Liste des démarches", "Les 4 UFR de l'UASZ", "Horaires des services")
            );
        }

        // 5. Liste complète des démarches & navigation rapide
        if (contient(q, "quelles demarches", "liste des demarches", "toutes les demarches")) {
            List<Procedure> procs = procedureRepo.findByActiveTrueOrderByLibelleAsc();
            StringBuilder sb = new StringBuilder("📋 Les 7 démarches officielles sur le portail :\n\n");
            for (Procedure p : procs) {
                sb.append("• ").append(p.getLibelle())
                        .append(" — ").append(p.getDelaiJours()).append(" j max (")
                        .append(p.getServiceCompetent()).append(")\n");
            }
            sb.append("\nChoisis-en une pour voir les pièces ou ouvrir directement le formulaire !");
            return new ChatResponse(
                    sb.toString(),
                    null, null, null, null, false,
                    List.of("Certificat de scolarité", "Demande de bourse", "Aide sociale", "Convention de stage")
            );
        }

        if (q.equals("ou sa") || q.equals("ou ca") || q.equals("ou ?") || q.equals("ou")
                || contient(q, "ou trouver", "ou se trouve")) {
            return new ChatResponse(
                    "📍 Repères dans l'application :\n\n"
                            + "• Nouvelle demande : « + Nouvelle démarche » (ou le bouton ci-dessous après choix).\n"
                            + "• Profs & horaires : « 🏫 Annuaire & Services » en haut de l'écran.\n"
                            + "• File d'attente : « Guichet Live » · QR code : « Vérifier QR ».",
                    derniereDemarche, null, null, null, false,
                    List.of("Contacter mes profs", "Liste des démarches", "Horaires des services")
            );
        }

        // 6. Inscription / Réinscription / Connexion / Compte
        if (contient(q, "inscription administrative", "reinscription", "re-inscription", "inscription annuelle", "renouveler mon inscription", "certificat d'inscription")) {
            return new ChatResponse(
                    "📝 Inscription administrative / Réinscription UASZ\n\n"
                            + "1. Vérifie ton dossier auprès de la Scolarité Centrale.\n"
                            + "2. Règle les droits auprès de l'Agence Comptable pour obtenir ta quittance.\n"
                            + "3. Pièces usuelles : CNI, preuve d'admission ou carte étudiant de l'année précédente, quittance, photos d'identité.\n"
                            + "4. Dépose ensuite ton « Certificat de scolarité » en ligne pour validation IA immédiate !",
                    "CERTIFICAT_SCOLARITE", "Certificat de scolarité", "Scolarité Centrale", 0.95, false,
                    List.of("Certificat de scolarité", "Première inscription", "Horaires des services")
            );
        }
        if (contient(q, "inscription", "pre-inscription", "preinscription", "premiere inscription", "s'inscrire", "nouveau bachelier")) {
            return new ChatResponse(
                    "🎓 Première inscription / Préinscription à l'UASZ\n\n"
                            + "1. Renseigne-toi sur les formations (4 UFR) et le calendrier officiel d'admission.\n"
                            + "2. Pièces usuelles : CNI, acte de naissance, diplôme du baccalauréat (ou dernier diplôme), photos d'identité.\n"
                            + "3. Finalise ensuite ton inscription administrative pour activer ton statut étudiant.",
                    derniereDemarche, null, "Scolarité Centrale", 0.93, false,
                    List.of("Inscription administrative", "Les 4 UFR de l'UASZ", "Certificat de scolarité")
            );
        }
        if (contient(q, "connecter", "connexion", "mot de passe", "matricule", "mon compte")) {
            return new ChatResponse(
                    "🔐 Connexion au portail UASZ Démarches\n\n"
                            + "• Utilise ton e-mail institutionnel (@uasz.sn) et ton numéro de carte étudiant (matricule) comme mot de passe initial.\n"
                            + "• En cas de perte de carte ou mot de passe oublié, contacte la Scolarité Centrale (scolarite@uasz.sn).",
                    derniereDemarche, null, "Scolarité Centrale", 0.95, false,
                    List.of("Certificat de scolarité", "Perte de carte", "Wi-Fi campus")
            );
        }

        // 7. Guichet / Recours
        if (contient(q, "file", "attente", "ticket", "guichet", "temps d'attente")) {
            return new ChatResponse(
                    "🎫 Guichet Live & File d'attente IoT\n\n"
                            + "• Consulte le temps d'attente en direct dans « Guichet Live ».\n"
                            + "• Prends un ticket numérique avant de te déplacer à la Scolarité Centrale.",
                    derniereDemarche, null, "Scolarité Centrale", 0.95, false,
                    List.of("Horaires des services", "Certificat de scolarité")
            );
        }

        if (contient(q, "recours", "refus", "refuse", "contester")) {
            return new ChatResponse(
                    "⚖️ Droit de recours étudiant\n\n"
                            + "• Si un dossier est refusé, ouvre-le et clique sur « Déposer un recours ».\n"
                            + "• Explique ton motif : le dossier repasse immédiatement en réexamen par un agent.",
                    derniereDemarche, null, null, 0.94, false,
                    List.of("Réclamation de note", "Horaires des services")
            );
        }

        // 8. Démarches explicites (catalogue officiel)
        if (contient(q, "aide sociale", "bourse sociale", "oeuvre sociale", "oeuvres sociales", "difficulte financiere", "soutien financier")) {
            return repondrePourProcedure("AIDE_SOCIALE", 0.94);
        }
        if (contient(q, "bourse", "boursier") && !contient(q, "dbsn", "tranche", "retard bourse")) {
            return repondrePourProcedure("BOURSE", 0.93);
        }
        if (contient(q, "convention", "signer stage", "stage en entreprise") || (contient(q, "stage") && !contient(q, "soutenance", "memoire", "pfe"))) {
            return repondrePourProcedure("CONVENTION_STAGE", 0.94);
        }
        if (contient(q, "reclamation", "erreur de note", "correction note", "erreur note")) {
            return repondrePourProcedure("RECLAMATION_NOTE", 0.92);
        }
        if (contient(q, "releve", "bulletin de note", "mes notes")) {
            return repondrePourProcedure("RELEVE_NOTES", 0.92);
        }
        if (contient(q, "certificat de scolarite", "inscription reguliere") || (contient(q, "scolarite") && !contient(q, "bureau scolarite", "horaire"))) {
            return repondrePourProcedure("CERTIFICAT_SCOLARITE", 0.95);
        }
        if (contient(q, "attestation", "reussite", "diplome")) {
            return repondrePourProcedure("ATTESTATION", 0.93);
        }

        // 9. Scoring sur la FAQ campus complète (questions générales étudiantes & vie universitaire)
        FaqEntry meilleureFaq = trouverMeilleureFaq(q);
        if (meilleureFaq != null) {
            String codeLie = meilleureFaq.demarcheLiee() != null ? meilleureFaq.demarcheLiee() : derniereDemarche;
            String libLie = codeLie != null
                    ? procedureRepo.findByCode(codeLie).map(Procedure::getLibelle).orElse(null)
                    : null;
            return new ChatResponse(
                    meilleureFaq.reponse(),
                    codeLie,
                    libLie,
                    meilleureFaq.categorie(),
                    0.90,
                    false,
                    meilleureFaq.suggestions()
            );
        }

        // 10. Clarification sur termes très génériques
        if (contient(q, "papier", "document", "dossier", "aide financiere", "demande")) {
            return new ChatResponse(
                    "Ta question peut correspondre à plusieurs démarches à l'UASZ. Choisis celle qui correspond à ton besoin :",
                    null, null, "Scolarité Centrale", 0.72, false,
                    List.of("Certificat de scolarité", "Attestation de réussite", "Demande de bourse", "Aide sociale")
            );
        }

        // 11. Classifieur ML supervisé TF-IDF (mots + char_wb anti-fautes)
        IaOrientationService.PredictionResult pred = ia.orienter(message);
        if (!pred.verificationHumaineRequise() && pred.categorie() != null) {
            return repondrePourProcedure(pred.categorie(), pred.confiance());
        }

        // 12. Fallback intelligent & conversationnel (sans boucle robotique)
        boolean coupee = q.endsWith("de") || q.contains(", de") || q.length() < 12;
        if (coupee) {
            return new ChatResponse(
                    "On dirait que ta phrase a été coupée au micro 🎤 ! Tu peux la reprendre en entier ou cliquer sur un thème ci-dessous.",
                    derniereDemarche, null, "Assistant UASZ", 0.40, false,
                    List.of("Entamer une démarche", "Examens et rattrapages", "Les 4 UFR de l'UASZ", "CROUS & resto")
            );
        }

        if (pred.categorie() != null && pred.confiance() >= 0.25) {
            String lib = procedureRepo.findByCode(pred.categorie()).map(Procedure::getLibelle).orElse(pred.categorie());
            List<String> pistes = new ArrayList<>();
            pistes.add(lib);
            for (IaOrientationService.AlternativePrediction alt : pred.alternatives()) {
                String altLib = procedureRepo.findByCode(alt.categorie()).map(Procedure::getLibelle).orElse(alt.categorie());
                if (!pistes.contains(altLib)) pistes.add(altLib);
                if (pistes.size() >= 3) break;
            }
            pistes.add("Examens et rattrapages");
            return new ChatResponse(
                    "Je ne suis pas sûr à 100 %, mais ta demande ressemble à « " + lib + " » (" + Math.round(pred.confiance() * 100) + " %).\n"
                            + "Clique sur la proposition qui correspond ou précise si ta question porte sur les examens, les UFR ou la vie sur le campus :",
                    pred.categorie(), lib, pred.serviceCompetent(), pred.confiance(), true,
                    pistes
            );
        }

        return new ChatResponse(
                "Je peux t'aider sur deux volets à l'UASZ — dis-moi lequel t'intéresse :\n"
                        + "• Démarches & dossiers : certificat, attestation, relevé, bourse, aide sociale, stage, réclamation.\n"
                        + "• Vie étudiante & études : examens/LMD, soutenances, frais/CROUS, BU, Wi-Fi, infirmerie, 4 UFR ou annuaire des profs.",
                derniereDemarche, null, "Scolarité Centrale", pred.confiance(), true,
                List.of("Entamer une démarche", "Examens et rattrapages", "CROUS & resto", "Contacter mes profs")
        );
    }

    private ChatResponse repondreContexteProcedure(String q, Procedure ctxProc) {
        if (contient(q, "quelles pieces", "quelle piece", "pieces a fournir", "pieces fournir", "justificatif", "documents requis")) {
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
        if (contient(q, "etapes", "etape", "comment proceder", "procedure", "suite")) {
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
        if (contient(q, "quel service", "qui contacter", "ou deposer", "quel bureau")) {
            return new ChatResponse(
                    "🏢 Pour « " + ctxProc.getLibelle() + " », le service compétent est : "
                            + ctxProc.getServiceCompetent()
                            + ".\n\nHoraires habituels : Lun – Ven, 08h00 à 16h30 (ou dépôt 24h/24 sur la plateforme).",
                    ctxProc.getCode(), ctxProc.getLibelle(), ctxProc.getServiceCompetent(), 0.98, false,
                    List.of("Quelles pièces fournir ?", "Quelles sont les étapes ?", "Temps d'attente guichet")
            );
        }
        if (contient(q, "quel delai", "quel est le delai", "combien de temps", "duree", "quand")) {
            return new ChatResponse(
                    "⏱️ Le délai maximum garanti pour « " + ctxProc.getLibelle() + " » est de "
                            + ctxProc.getDelaiJours() + " jour(s) ouvré(s)."
                            + ("CERTIFICAT_SCOLARITE".equals(ctxProc.getCode())
                            ? "\n⚡ Avec des pièces complètes, l'IA peut même le valider instantanément !" : ""),
                    ctxProc.getCode(), ctxProc.getLibelle(), ctxProc.getServiceCompetent(), 0.98, false,
                    List.of("Quelles pièces fournir ?", "Quelles sont les étapes ?", "Merci !")
            );
        }
        if (contient(q, "frais", "tarif", "tarifs", "prix", "cout", "coute", "montant", "combien ca coute", "payant", "gratuit")) {
            return new ChatResponse(
                    "ℹ️ Transparence sur les frais — « " + ctxProc.getLibelle() + " »\n\n"
                            + "Le dépôt sur la plateforme est gratuit. Les éventuels droits administratifs exacts relèvent de "
                            + ctxProc.getServiceCompetent() + " / l'Agence Comptable.",
                    ctxProc.getCode(), ctxProc.getLibelle(), ctxProc.getServiceCompetent(), 0.96, true,
                    List.of("Quelles pièces fournir ?", "Quelles sont les étapes ?", "Horaires des services")
            );
        }
        if (contient(q, "conditions", "condition", "eligible", "eligibilite", "criteres", "critere", "obligatoire", "oblige")) {
            return new ChatResponse(
                    "ℹ️ Conditions & obligations — « " + ctxProc.getLibelle() + " »\n\n"
                            + "Les pièces obligatoires sont listées ci-dessus et ta demande doit respecter ton inscription régulière à l'UASZ. "
                            + "La décision finale d'éligibilité relève de : " + ctxProc.getServiceCompetent() + ".",
                    ctxProc.getCode(), ctxProc.getLibelle(), ctxProc.getServiceCompetent(), 0.95, false,
                    List.of("Quelles pièces fournir ?", "Quel est le délai ?", "Horaires des services")
            );
        }
        return null;
    }

    private FaqEntry trouverMeilleureFaq(String q) {
        String[] tokens = q.split("\\s+");
        FaqEntry best = null;
        int bestScore = 0;

        for (FaqEntry entry : FAQ_CAMPUS) {
            int score = 0;
            for (String kw : entry.motsCles()) {
                if (kw.contains(" ")) {
                    if (q.contains(kw)) score += 4;
                } else if (q.contains(kw)) {
                    score += (kw.length() >= 5 ? 3 : 2);
                } else if (kw.length() >= 5) {
                    String prefix = kw.substring(0, 4);
                    for (String tok : tokens) {
                        if (tok.length() >= 4 && tok.startsWith(prefix)) {
                            score += 1;
                            break;
                        }
                    }
                }
            }
            if (score > bestScore) {
                bestScore = score;
                best = entry;
            }
        }
        return bestScore >= 2 ? best : null;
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
        List<String> suggestions = new ArrayList<>(List.of("Quelles sont les étapes ?", "Quel service contacter ?"));
        switch (code) {
            case "ATTESTATION" -> suggestions.add("Relevé de notes");
            case "RELEVE_NOTES" -> suggestions.add("Attestation de réussite");
            case "BOURSE" -> suggestions.add("Aide sociale");
            case "AIDE_SOCIALE" -> suggestions.add("Demande de bourse");
            default -> suggestions.add("Liste des démarches");
        }
        suggestions.add("Merci !");
        String reponse = String.format(
                "📌 %s\n\n• Service : %s\n• Délai max : %d jour(s)\n\nPièces exigées :\n%s%s\n\nSouhaites-tu voir les étapes détaillées ou ouvrir le formulaire ci-dessous ?",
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
