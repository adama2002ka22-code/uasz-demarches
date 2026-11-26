# Démarches Administratives — UASZ (Groupe 11)

Plateforme web de gestion des démarches administratives de l'Université Assane Seck de Ziguinchor (Spring Boot 3 + Angular 21).

## Fonctionnalités Phase 1 (implémentées)
- **Connexion directe sans inscription libre** : l'administration importe la liste officielle des étudiants (CSV `matricule;nom;email;ufr;filiere;niveau`), et chaque étudiant se connecte avec son **e-mail institutionnel + numéro de carte étudiant** (modifiable ensuite).
- **Catalogue multi-services administrable** (6 démarches UASZ pré-chargées).
- **Parcours complet de dossier** : consentement CDP (Loi n° 2008-12), pièces justificatives, contrôle automatique par règles, examen par agent, décisions motivées, **droit de recours** et journal d'audit.
- **Documents officiels PDF + QR Code anti-fraude** (avec matricule & filière) + page publique `/verifier/{code}`.
- **Notifications internes** et **Espace Administrateur** (statistiques, alertes SLA, export CSV, gestion démarches et import CSV étudiants).

## Comptes de démonstration (créés au démarrage)
- **Étudiant** : `etudiant@uasz.sn` / `202201746` (Aminata Ka — L3 L2I)
- **Agent** : `agent@uasz.sn` / `Agent1234!`
- **Administrateur** : `admin@uasz.sn` / `Admin1234!`
- **Code de vérification anti-fraude démo** : `UASZ-2026-0001-VALIDE`

## Lancement
1. **Backend (port 8081)** : exécuter `DemarchesApplication` dans IntelliJ (JDK 17).
2. **Frontend (port 4200)** : dans `frontend/`, lancer `npm start` puis ouvrir `http://localhost:4200`.
