package sn.uasz.demarches.config;

import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.crypto.password.PasswordEncoder;
import sn.uasz.demarches.model.*;
import sn.uasz.demarches.repository.AuditIaRepository;
import sn.uasz.demarches.repository.ConnaissanceIaRepository;
import sn.uasz.demarches.repository.DossierRepository;
import sn.uasz.demarches.repository.HistoriqueStatutRepository;
import sn.uasz.demarches.repository.ProcedureRepository;
import sn.uasz.demarches.repository.UtilisateurRepository;
import sn.uasz.demarches.service.NotificationService;

import java.time.LocalDate;
import java.time.LocalDateTime;

/** Initialise le catalogue UASZ, le registre officiel des étudiants, les agents et les dossiers de démonstration. */
@Configuration
public class DataInitializer {

    @Bean
    CommandLineRunner initialiserDonnees(UtilisateurRepository userRepo,
                                         ProcedureRepository procRepo,
                                         DossierRepository dossierRepo,
                                         HistoriqueStatutRepository histoRepo,
                                         ConnaissanceIaRepository connaissanceRepo,
                                         AuditIaRepository auditRepo,
                                         NotificationService notifService,
                                         PasswordEncoder encoder) {
        return args -> {
            // 1. Catalogue multi-services UASZ (procédures distinctes et accents propres)
            creerProc(procRepo, "ATTESTATION",
                    "Attestation de réussite",
                    "Scolarité Centrale",
                    "Délivrance d'une attestation officielle prouvant la réussite aux examens à l'UASZ.",
                    "Dépôt en ligne|Vérification des pièces|Contrôle Scolarité|Document PDF avec QR code",
                    "CNI,CERTIFICAT_SCOLARITE", 2);

            creerProc(procRepo, "CERTIFICAT_SCOLARITE",
                    "Certificat de scolarité",
                    "Scolarité Centrale",
                    "Document officiel attestant l'inscription régulière de l'étudiant pour l'année universitaire en cours.",
                    "Dépôt en ligne|Vérification de la quittance|Validation Scolarité|Téléchargement PDF",
                    "CNI,QUITTANCE_INSCRIPTION", 1);

            creerProc(procRepo, "RELEVE_NOTES",
                    "Relevé de notes officiel",
                    "Département / Jury d'Examen",
                    "Demande de relevé de notes détaillé par semestre et unités d'enseignement.",
                    "Dépôt en ligne|Vérification des PV de jury|Signature numérique|Mise à disposition PDF",
                    "CNI,CERTIFICAT_SCOLARITE", 3);

            creerProc(procRepo, "BOURSE",
                    "Demande de bourse",
                    "Service des Bourses",
                    "Constitution du dossier d'attribution ou de renouvellement de bourse d'études.",
                    "Dépôt des justificatifs|Pré-contrôle des pièces|Commission des bourses|Notification et récépissé",
                    "CNI,CERTIFICAT_SCOLARITE,RELEVE_NOTES", 7);

            creerProc(procRepo, "AIDE_SOCIALE",
                    "Aide sociale universitaire",
                    "Service des Œuvres Sociales",
                    "Demande de soutien financier ou d'accompagnement social pour les étudiants en difficulté.",
                    "Dépôt du justificatif de revenus|Étude sociale|Décision de la commission|Notification",
                    "CNI,CERTIFICAT_SCOLARITE,ATTESTATION_REVENUS", 5);

            creerProc(procRepo, "CONVENTION_STAGE",
                    "Convention de stage",
                    "Direction des Stages & UFR",
                    "Validation tripartite de la convention de stage entre l'étudiant, l'organisme d'accueil et l'UASZ.",
                    "Dépôt de la lettre d'accueil|Vérification UFR|Validation Direction des Stages|PDF signé",
                    "CNI,CERTIFICAT_SCOLARITE,LETTRE_STAGE", 4);

            creerProc(procRepo, "RECLAMATION_NOTE",
                    "Réclamation de note",
                    "Département / Jury d'Examen",
                    "Demande formelle de vérification de copie ou de correction d'erreur de saisie sur un PV d'examen.",
                    "Dépôt motivé avec relevé|Transmission au chef de département|Vérification de la copie|Décision motivée",
                    "CNI,RELEVE_NOTES", 5);

            // 2. Étudiants pré-enregistrés par l'administration (les 4 UFR et tous les départements de l'UASZ)
            Utilisateur etudiant = creerEtudiant(userRepo, encoder,
                    "202201746", "Aminata Ka", "etudiant@uasz.sn",
                    "UFR-ST (Sciences et Technologies)", "Informatique", "Ingénierie Informatique (L2I)", "Licence 3");
            creerEtudiant(userRepo, encoder,
                    "202201751", "Mamadou Lamine Diagne", "mamadou.diagne@uasz.sn",
                    "UFR-ST (Sciences et Technologies)", "Informatique", "Systèmes Informatiques et Logiciels (SIL)", "Licence 3");
            creerEtudiant(userRepo, encoder,
                    "202300112", "Awa Ndiaye", "awa.ndiaye@uasz.sn",
                    "UFR-ST (Sciences et Technologies)", "Informatique", "Création Multimédia (LPCM)", "Licence 2");
            creerEtudiant(userRepo, encoder,
                    "202201304", "Cheikh Tidiane Sy", "cheikh.sy@uasz.sn",
                    "UFR-ST (Sciences et Technologies)", "Mathématiques", "Modélisation et Traitement Informatique des Données (MTID)", "Licence 3");
            creerEtudiant(userRepo, encoder,
                    "202300215", "Khadija Fall", "khadija.fall@uasz.sn",
                    "UFR-ST (Sciences et Technologies)", "Physique", "Physique-Chimie", "Licence 2");
            creerEtudiant(userRepo, encoder,
                    "202201420", "Moussa Badiane", "moussa.badiane@uasz.sn",
                    "UFR-ST (Sciences et Technologies)", "Chimie", "Licence Chimie", "Licence 3");
            creerEtudiant(userRepo, encoder,
                    "202300310", "Binta Coly", "binta.coly@uasz.sn",
                    "UFR-ST (Sciences et Technologies)", "Agroforesterie", "Licence Agroforesterie", "Licence 2");
            creerEtudiant(userRepo, encoder,
                    "202201518", "Lamine Sambou", "lamine.sambou@uasz.sn",
                    "UFR-ST (Sciences et Technologies)", "Géographie", "Licence Géographie", "Licence 3");

            Utilisateur etud2 = creerEtudiant(userRepo, encoder,
                    "202300538", "Ousmane Niang", "ousmane.niang@uasz.sn",
                    "UFR-SES (Sciences Économiques et Sociales)", "Management Informatisé des Organisations (MIO)", "Licence MIO", "Licence 2");
            creerEtudiant(userRepo, encoder,
                    "202201602", "Ndeye Fatou Sow", "ndeye.sow@uasz.sn",
                    "UFR-SES (Sciences Économiques et Sociales)", "Management Informatisé des Organisations (MIO)", "Master MIO", "Master 1");
            Utilisateur etud3 = creerEtudiant(userRepo, encoder,
                    "202300474", "Hawa Diallo", "hawa.diallo.uasz@uasz.sn",
                    "UFR-SES (Sciences Économiques et Sociales)", "Droit (Sciences Juridiques)", "Licence Droit des Affaires", "Licence 3");
            creerEtudiant(userRepo, encoder,
                    "202201644", "Serigne Modou Gueye", "serigne.gueye@uasz.sn",
                    "UFR-SES (Sciences Économiques et Sociales)", "Droit (Sciences Juridiques)", "Licence Droit Public", "Licence 2");
            creerEtudiant(userRepo, encoder,
                    "202300580", "Ramatoulaye Ba", "ramatoulaye.ba@uasz.sn",
                    "UFR-SES (Sciences Économiques et Sociales)", "Économie-Gestion", "Analyse et Politiques Économiques (APE)", "Licence 3");
            creerEtudiant(userRepo, encoder,
                    "202300595", "Babacar Cisse", "babacar.cisse@uasz.sn",
                    "UFR-SES (Sciences Économiques et Sociales)", "Sociologie", "Licence Sociologie", "Licence 2");
            creerEtudiant(userRepo, encoder,
                    "202201701", "Astou Diatta", "astou.diatta@uasz.sn",
                    "UFR-SES (Sciences Économiques et Sociales)", "Tourisme", "Licence Tourisme", "Licence 3");

            Utilisateur etud4 = creerEtudiant(userRepo, encoder,
                    "202300612", "Mariama Sane", "mariama.sane@uasz.sn",
                    "UFR-LASHU (Lettres, Arts et Sciences Humaines)", "Lettres Modernes", "Licence Lettres Modernes", "Licence 2");
            creerEtudiant(userRepo, encoder,
                    "202300640", "Abdoulaye Tendeng", "abdoulaye.tendeng@uasz.sn",
                    "UFR-LASHU (Lettres, Arts et Sciences Humaines)", "Langues Étrangères Appliquées (LEA)", "Licence LEA", "Licence 3");
            creerEtudiant(userRepo, encoder,
                    "202201815", "Seynabou Diedhiou", "seynabou.diedhiou@uasz.sn",
                    "UFR-LASHU (Lettres, Arts et Sciences Humaines)", "Histoire et Civilisations", "Licence Histoire et Civilisations", "Licence 3");

            Utilisateur etud5 = creerEtudiant(userRepo, encoder,
                    "202201890", "Ibrahima Badji", "ibrahima.badji@uasz.sn",
                    "UFR-2S (Sciences de la Santé)", "Médecine et Sciences de la Santé", "Cycle des Études Médicales", "Doctorat 2");
            creerEtudiant(userRepo, encoder,
                    "202300725", "Sokhna Aissatou Mbaye", "sokhna.mbaye@uasz.sn",
                    "UFR-2S (Sciences de la Santé)", "Médecine et Sciences de la Santé", "Cycle des Études Médicales", "Licence 2");

            // 3. Agents et Direction
            Utilisateur agent = creerStaff(userRepo, encoder,
                    "M. Ousmane Diop", "agent@uasz.sn", "Agent1234!", Role.AGENT, "Scolarité Centrale");
            creerStaff(userRepo, encoder,
                    "Direction UASZ", "admin@uasz.sn", "Admin1234!", Role.ADMIN, "Rectorat / Administration");

            // 4. Dossiers de démonstration (18 dossiers étalés sur Semaine / Mois / Semestre / Année)
            // Chaque période a un classement différent des demandes les plus fréquentes !
            if (dossierRepo.count() == 0) {
                // --- CETTE SEMAINE (<= 7 jours : 4 dossiers, #1 Certificat de scolarité) ---
                Dossier d1 = creerDossierDemo(dossierRepo, histoRepo,
                        "ATTESTATION", "Scolarité Centrale", etudiant, StatutDossier.ACCEPTE,
                        LocalDateTime.now().minusDays(2), LocalDateTime.now().minusHours(5),
                        agent, "Dossier conforme aux registres de la Scolarité (Licence 3 L2I).",
                        "Besoin de l'attestation pour mon dossier de stage.", "UASZ-2026-0001-VALIDE", null);
                notifService.notifier(etudiant, d1.getId(),
                        "Dossier #" + d1.getId() + " validé",
                        "Votre attestation officielle avec QR code (" + d1.getCodeVerification() + ") est prête en PDF.");

                Dossier d2 = creerDossierDemo(dossierRepo, histoRepo,
                        "CONVENTION_STAGE", "Direction des Stages & UFR", etudiant, StatutDossier.EN_EXAMEN,
                        LocalDateTime.now().minusDays(1), null,
                        null, null, "Stage de fin de cycle L3 Informatique à Ziguinchor.",
                        "UASZ-2026-0002-EXAMEN", LocalDate.now().plusDays(5));
                notifService.notifier(agent, d2.getId(),
                        "Dossier #" + d2.getId() + " à examiner",
                        "Aminata Ka (202201746) a soumis une convention de stage.");

                creerDossierDemo(dossierRepo, histoRepo,
                        "CERTIFICAT_SCOLARITE", "Scolarité Centrale", etud3, StatutDossier.ACCEPTE,
                        LocalDateTime.now().minusDays(3), LocalDateTime.now().minusDays(2),
                        agent, "Inscription régulière vérifiée (UFR-SES Droit).",
                        "Certificat pour dossier bancaire.", "UASZ-2026-0003-CERT1", null);

                creerDossierDemo(dossierRepo, histoRepo,
                        "CERTIFICAT_SCOLARITE", "Scolarité Centrale", etud2, StatutDossier.EN_EXAMEN,
                        LocalDateTime.now().minusDays(1).withHour(2).withMinute(18), null,
                        null, null, "Certificat de scolarité MIO.", "UASZ-2026-0004-CERT2", LocalDate.now().plusDays(2));

                // --- CE MOIS (8 à 28 jours : +5 dossiers -> 9 total, #1 Demande de bourse = 3) ---
                creerDossierDemo(dossierRepo, histoRepo,
                        "BOURSE", "Service des Bourses", etudiant, StatutDossier.A_COMPLETER,
                        LocalDateTime.now().minusDays(10), null,
                        null, "Merci de joindre votre relevé de notes.",
                        "Renouvellement bourse Licence 3.", "UASZ-2026-0005-BRS1", LocalDate.now().plusDays(4));

                creerDossierDemo(dossierRepo, histoRepo,
                        "BOURSE", "Service des Bourses", etud2, StatutDossier.EN_EXAMEN,
                        LocalDateTime.now().minusDays(14), null,
                        null, null, "Demande de bourse sociale UFR-SES.", "UASZ-2026-0006-BRS2", LocalDate.now().minusDays(1));

                creerDossierDemo(dossierRepo, histoRepo,
                        "BOURSE", "Service des Bourses", etud4, StatutDossier.ACCEPTE,
                        LocalDateTime.now().minusDays(18), LocalDateTime.now().minusDays(12),
                        agent, "Dossier bourse validé par la commission.",
                        "Première demande de bourse.", "UASZ-2026-0007-BRS3", null);

                creerDossierDemo(dossierRepo, histoRepo,
                        "AIDE_SOCIALE", "Service des Œuvres Sociales", etud2, StatutDossier.EN_EXAMEN,
                        LocalDateTime.now().minusDays(21), null,
                        null, null, "Aide sociale pour le semestre en cours.", "UASZ-2026-0008-SOC1", null);

                creerDossierDemo(dossierRepo, histoRepo,
                        "RECLAMATION_NOTE", "Département / Jury d'Examen", etud3, StatutDossier.RECU,
                        LocalDateTime.now().minusDays(25), null,
                        null, null, "Vérification note Droit des Affaires.", "UASZ-2026-0009-REC1", LocalDate.now().minusDays(2));

                // --- CE SEMESTRE (35 à 145 jours : +5 dossiers -> 14 total, #1 Attestation = 4) ---
                creerDossierDemo(dossierRepo, histoRepo,
                        "ATTESTATION", "Scolarité Centrale", etud4, StatutDossier.ACCEPTE,
                        LocalDateTime.now().minusDays(42), LocalDateTime.now().minusDays(40),
                        agent, "Attestation validée.", "Dossier candidature Master.", "UASZ-2026-0010-ATT2", null);

                creerDossierDemo(dossierRepo, histoRepo,
                        "ATTESTATION", "Scolarité Centrale", etud5, StatutDossier.ACCEPTE,
                        LocalDateTime.now().minusDays(65), LocalDateTime.now().minusDays(62),
                        agent, "Attestation UFR-2S validée.", "Stage hospitalier.", "UASZ-2026-0011-ATT3", null);

                creerDossierDemo(dossierRepo, histoRepo,
                        "ATTESTATION", "Scolarité Centrale", etud3, StatutDossier.ACCEPTE,
                        LocalDateTime.now().minusDays(95), LocalDateTime.now().minusDays(92),
                        agent, "Conforme.", "Concours administratif.", "UASZ-2026-0012-ATT4", null);

                creerDossierDemo(dossierRepo, histoRepo,
                        "RELEVE_NOTES", "Département / Jury d'Examen", etud4, StatutDossier.ACCEPTE,
                        LocalDateTime.now().minusDays(110), LocalDateTime.now().minusDays(107),
                        agent, "Relevé signé.", "Relevé Semestre 1.", "UASZ-2026-0013-REL1", null);

                creerDossierDemo(dossierRepo, histoRepo,
                        "AIDE_SOCIALE", "Service des Œuvres Sociales", etud5, StatutDossier.REFUSE,
                        LocalDateTime.now().minusDays(135), LocalDateTime.now().minusDays(130),
                        agent, "Justificatif de revenus manquant malgré relance.", "Aide logement.", "UASZ-2026-0014-SOC2", null);

                // --- CETTE ANNÉE (195 à 300 jours : +4 dossiers -> 18 total, #1 Relevé de notes = 5) ---
                creerDossierDemo(dossierRepo, histoRepo,
                        "RELEVE_NOTES", "Département / Jury d'Examen", etudiant, StatutDossier.ACCEPTE,
                        LocalDateTime.now().minusDays(200), LocalDateTime.now().minusDays(197),
                        agent, "Relevé L2 validé.", "Relevé L2 L2I.", "UASZ-2026-0015-REL2", null);

                creerDossierDemo(dossierRepo, histoRepo,
                        "RELEVE_NOTES", "Département / Jury d'Examen", etud2, StatutDossier.ACCEPTE,
                        LocalDateTime.now().minusDays(230), LocalDateTime.now().minusDays(227),
                        agent, "Relevé MIO validé.", "Relevé annuel MIO.", "UASZ-2026-0016-REL3", null);

                creerDossierDemo(dossierRepo, histoRepo,
                        "RELEVE_NOTES", "Département / Jury d'Examen", etud3, StatutDossier.ACCEPTE,
                        LocalDateTime.now().minusDays(260), LocalDateTime.now().minusDays(257),
                        agent, "Relevé Droit validé.", "Relevé L2 Droit.", "UASZ-2026-0017-REL4", null);

                creerDossierDemo(dossierRepo, histoRepo,
                        "RELEVE_NOTES", "Département / Jury d'Examen", etud5, StatutDossier.ACCEPTE,
                        LocalDateTime.now().minusDays(290), LocalDateTime.now().minusDays(286),
                        agent, "Relevé UFR-2S validé.", "Relevé annuel Médecine.", "UASZ-2026-0018-REL5", null);
            }

            // 5. Base de connaissances Q&R pré-entraînée du Chatbot (modifiable depuis Diagnostics IA)
            if (connaissanceRepo.count() == 0) {
                creerConnaissance(connaissanceRepo,
                        "logiciel, info logiciel, presentation, a propos, c'est quoi, plateforme uasz, qui a cree, groupe 11",
                        "Présentation UASZ Démarches",
                        "🏛️ UASZ Démarches (Groupe 11 — L3 L2I)\n\n"
                                + "Plateforme officielle de l'Université Assane Seck de Ziguinchor (« L'excellence, ma référence ») :\n"
                                + "• 7 démarches en ligne sur les 4 UFR (ST, SES, LASHU, 2S)\n"
                                + "• Orientation & pré-validation IA + PDF officiel avec QR code anti-fraude\n"
                                + "• Annuaire pro des enseignants/services & Guichet Live IoT\n"
                                + "• Sécurisée par carte étudiant et conforme Loi CDP Sénégal n° 2008-12.");

                creerConnaissance(connaissanceRepo,
                        "bibliotheque, bu, emprunt, livre, salle de lecture",
                        "Bibliothèque Universitaire",
                        "📚 Bibliothèque Universitaire (BU) UASZ\n\n"
                                + "• Horaires : Lun – Sam, 08h00 à 19h00.\n"
                                + "• Accès & emprunt : présente ta carte étudiant active (jusqu'à 3 ouvrages pour 14 jours).\n"
                                + "• Contact : bu@uasz.sn.");

                creerConnaissance(connaissanceRepo,
                        "carte perdue, duplicata carte, perte carte, refaire carte",
                        "Scolarité Centrale",
                        "🪪 Perte ou duplicata de carte étudiant\n\n"
                                + "• Pièces : déclaration de perte + copie CNI + quittance d'inscription.\n"
                                + "• Dépôt : Scolarité Centrale (Bât. Admin RDC, 08h00–16h30).\n"
                                + "• Tu peux réserver un ticket avant de passer dans « Guichet Live ».");

                creerConnaissance(connaissanceRepo,
                        "quittance, paiement, frais inscription, reinscription, payer",
                        "Scolarité / Agence Comptable",
                        "💳 Inscription, réinscription & quittance\n\n"
                                + "• Règle tes frais auprès de l'Agence Comptable ou partenaires agréés pour obtenir ta quittance.\n"
                                + "• Dès que tu as la quittance, dépose ta demande de Certificat de scolarité en ligne : l'IA le valide automatiquement !");

                creerConnaissance(connaissanceRepo,
                        "examen, rattrapage, deliberation, calendrier, session, pv",
                        "Département / Jury d'Examen",
                        "📅 Examens, délibérations & rattrapages\n\n"
                                + "• Les calendriers et PV sont affichés par chaque département (UFR-ST, SES, LASHU, 2S).\n"
                                + "• Après délibération, demande ton Relevé de notes ou dépose une Réclamation de note directement sur la plateforme.");

                creerConnaissance(connaissanceRepo,
                        "crous, restaurant, resto, pavillon, campus social, chambre, hebergement",
                        "CROUS-Z / Œuvres Sociales",
                        "🍽️ Campus social & hébergement (CROUS-Z)\n\n"
                                + "• Restauration & codification des chambres : gérées par le CROUS de Ziguinchor.\n"
                                + "• Pour un soutien financier ponctuel de l'université, dépose une demande « Aide sociale universitaire » en ligne.");

                creerConnaissance(connaissanceRepo,
                        "wifi, internet, reseau campus, mot de passe wifi, eduroam",
                        "DSI / Campus Numérique",
                        "📶 Wi-Fi & services numériques UASZ\n\n"
                                + "• Connecte-toi au réseau campus avec ton identifiant institutionnel (@uasz.sn).\n"
                                + "• En cas de souci d'accès ou d'e-mail @uasz.sn : dsi@uasz.sn.");

                creerConnaissance(connaissanceRepo,
                        "transfert, equivalence, changement filiere, reorientation",
                        "Scolarité / Direction Pédagogique",
                        "🔄 Transfert, équivalence & réorientation\n\n"
                                + "• Prépare : demande manuscrite, relevés de notes officiels, attestation de réussite et copie CNI.\n"
                                + "• Dépôt auprès de la Scolarité Centrale avant la clôture des commissions pédagogiques.");

                creerConnaissance(connaissanceRepo,
                        "changer mot de passe, mot de passe oublie, reinitialiser",
                        "Sécurité Compte",
                        "🔑 Mot de passe étudiant\n\n"
                                + "• Par défaut, ton mot de passe initial est ton numéro de carte étudiant.\n"
                                + "• En cas d'oubli après modification, contacte la Scolarité Centrale (scolarite@uasz.sn) avec ta carte pour réinitialisation.");

                creerConnaissance(connaissanceRepo,
                        "infirmerie, sante, medecin, urgence, malade",
                        "Service Médical UASZ",
                        "🏥 Service Médical & Infirmerie Campus\n\n"
                                + "• Infirmerie ouverte du lundi au vendredi (08h00 – 17h00) sur le campus de Diabir.\n"
                                + "• Pense à présenter ta carte étudiant ou ton Certificat de scolarité PDF.");
            }

            // 6. Journal d'audit IA anonymisé (initialisation démo)
            if (auditRepo.count() == 0) {
                creerAudit(auditRepo, LocalDateTime.now().minusHours(12), "AUTO_VALIDATION",
                        "Certificat de scolarité pour dossier bancaire", "CERTIFICAT_SCOLARITE",
                        "Scolarité Centrale", 0.91, "automatique", 0, "UFR-SES (Sciences Économiques et Sociales)");
                creerAudit(auditRepo, LocalDateTime.now().minusHours(7), "PRE_CONTROLE",
                        "Stage de fin de cycle L3 Informatique à Ziguinchor.", "CONVENTION_STAGE",
                        "Direction des Stages & UFR", 0.87, "agent", 5, "UFR-ST (Sciences et Technologies)");
                creerAudit(auditRepo, LocalDateTime.now().minusHours(3), "ORIENTATION",
                        "bjr jai besoin dune aide sociale pr mon logement", "AIDE_SOCIALE",
                        "Service des Œuvres Sociales", 0.78, "automatique", 6, "UFR-LASHU (Lettres, Arts et Sciences Humaines)");
                creerAudit(auditRepo, LocalDateTime.now().minusMinutes(45), "ORIENTATION",
                        "J'ai un problème urgent avec mon dossier", "RECLAMATION_NOTE",
                        "Département / Jury d'Examen", 0.36, "agent", 6, "UFR-2S (Sciences de la Santé)");
            }
        };
    }

    private void creerAudit(AuditIaRepository repo, LocalDateTime date, String source, String texte,
                            String cat, String service, double conf, String decision, Integer delai, String ufr) {
        AuditIa a = new AuditIa();
        a.setHorodatage(date);
        a.setSource(source);
        a.setTexteTronque(texte.length() > 60 ? texte.substring(0, 57) + "..." : texte);
        a.setCategoriePredite(cat);
        a.setServiceCompetent(service);
        a.setConfiance(conf);
        a.setDecision(decision);
        a.setDelaiEstimeJours(delai);
        a.setUfr(ufr);
        repo.save(a);
    }

    private void creerConnaissance(ConnaissanceIaRepository repo, String motsCles, String categorie, String reponse) {
        ConnaissanceIa c = new ConnaissanceIa();
        c.setMotsCles(motsCles);
        c.setCategorie(categorie);
        c.setReponse(reponse);
        repo.save(c);
    }

    private void creerProc(ProcedureRepository repo, String code, String libelle, String service,
                           String desc, String etapes, String pieces, int delai) {
        if (!repo.existsByCode(code)) {
            Procedure p = new Procedure();
            p.setCode(code);
            p.setLibelle(libelle);
            p.setServiceCompetent(service);
            p.setDescription(desc);
            p.setEtapes(etapes);
            p.setPiecesRequises(pieces);
            p.setDelaiJours(delai);
            p.setActive(true);
            repo.save(p);
        }
    }

    private Utilisateur creerEtudiant(UtilisateurRepository repo, PasswordEncoder encoder,
                                      String matricule, String nom, String email,
                                      String ufr, String departement, String filiere, String niveau) {
        return repo.findByEmail(email).orElseGet(() -> {
            Utilisateur u = new Utilisateur();
            u.setMatricule(matricule);
            u.setNom(nom);
            u.setEmail(email);
            u.setMotDePasse(encoder.encode(matricule));
            u.setRole(Role.ETUDIANT);
            u.setUfr(ufr);
            u.setDepartement(departement);
            u.setFiliere(filiere);
            u.setNiveau(niveau);
            u.setActif(true);
            return repo.save(u);
        });
    }

    private Utilisateur creerStaff(UtilisateurRepository repo, PasswordEncoder encoder,
                                   String nom, String email, String mdp, Role role, String service) {
        return repo.findByEmail(email).orElseGet(() -> {
            Utilisateur u = new Utilisateur();
            u.setNom(nom);
            u.setEmail(email);
            u.setMotDePasse(encoder.encode(mdp));
            u.setRole(role);
            u.setServiceAffecte(service);
            u.setActif(true);
            return repo.save(u);
        });
    }

    private Dossier creerDossierDemo(DossierRepository dossierRepo, HistoriqueStatutRepository histoRepo,
                                     String typeDemande, String service, Utilisateur etudiant, StatutDossier statut,
                                     LocalDateTime dateDepot, LocalDateTime dateDecision, Utilisateur agent,
                                     String motif, String commentaire, String code, LocalDate dateLimite) {
        Dossier d = new Dossier();
        d.setTypeDemande(typeDemande);
        d.setServiceCompetent(service);
        d.setEtudiant(etudiant);
        d.setStatut(statut);
        d.setDateDepot(dateDepot);
        d.setDateDecision(dateDecision);
        if (agent != null) d.setAgentDecisionNom(agent.getNom());
        d.setMotifDecision(motif);
        d.setCommentaireEtudiant(commentaire);
        d.setCodeVerification(code);
        d.setDateLimite(dateLimite);
        d = dossierRepo.save(d);
        tracer(histoRepo, d, null, StatutDossier.RECU, etudiant, dateDepot);
        if (statut != StatutDossier.RECU) {
            tracer(histoRepo, d, StatutDossier.RECU, statut, agent != null ? agent : etudiant,
                    dateDecision != null ? dateDecision : dateDepot.plusMinutes(15));
        }
        return d;
    }

    private void tracer(HistoriqueStatutRepository repo, Dossier d, StatutDossier ancien,
                        StatutDossier nouveau, Utilisateur auteur, LocalDateTime date) {
        HistoriqueStatut h = new HistoriqueStatut();
        h.setDossier(d);
        h.setAncienStatut(ancien);
        h.setNouveauStatut(nouveau);
        h.setAuteur(auteur);
        h.setDate(date);
        repo.save(h);
    }
}
