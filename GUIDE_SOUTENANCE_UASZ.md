# Guide Complet de Soutenance — Plateforme UASZ Démarches
**Université Assane Seck de Ziguinchor (UASZ) · Groupe 11 — L3 Ingénierie Informatique (L2I)**  
*Cours IA & IoT — Dr. Ousseynou Mbaye*

> Ce guide rassemble **tout** ce dont tu as besoin pour comprendre et défendre le projet sans stress : le cours ML expliqué simplement, chaque fonction Python du modèle, où intervient l'IA dans l'application, tous les boutons/rôles, le scénario de démonstration en direct et les réponses aux questions du professeur.

---

## 1. Comprendre l'IA & le Pipeline Python (de zéro, lien direct avec le cours et le TP)

### 1.1 Régression Linéaire (ton TP) vs Classification / Régression Logistique (notre projet)

| Critère | Ton TP de Régression | Notre projet UASZ Démarches |
|---|---|---|
| **Ce qu'on prédit (`y`)** | Un **nombre continu** (ex. prix, note, température) | Une **catégorie** parmi **7 démarches** (`ATTESTATION`, `CERTIFICAT_SCOLARITE`, `RELEVE_NOTES`, `BOURSE`, `AIDE_SOCIALE`, `CONVENTION_STAGE`, `RECLAMATION_NOTE`) |
| **Variable d'entrée (`X`)** | Des colonnes numériques | Une **phrase écrite par l'étudiant** (ex. *"Je veux mon certificat de scolarité"*) |
| **Algorithme principal** | `LinearRegression` | `LogisticRegression` (comparée à `MultinomialNB` et `RandomForestClassifier`) |
| **Comment évaluer ?** | `R²` (coefficient de détermination), `MSE`, `MAE` | **Accuracy**, **Précision**, **Rappel**, **F1-score macro**, **Matrice de confusion** |
| **Pourquoi pas `1.0` ?** | Un `R² = 1.0` parfait cache souvent un sur-apprentissage | Un `F1 = 1.0` parfait signifie que le modèle a appris par cœur les phrases de test au lieu de généraliser |

**Si le prof te demande « quel est votre R ? » ou « où est la corrélation entre variables ? »** :
- *« En régression (comme dans le TP), on calcule le coefficient R² entre deux variables numériques. Ici, on fait de la **classification de texte**, donc on évalue avec l'**Accuracy (`0.7619`)**, le **F1-score macro test (`0.7577`)** et le **F1 en validation croisée 5-fold (`0.8569`)**. Le lien appris par le modèle n'est pas entre deux colonnes numériques, mais entre **la présence/poids des mots (TF-IDF)** et **la probabilité de chaque démarche**. »*

---

### 1.2 C'est quoi la vectorisation **TF-IDF** ?

Un algorithme de Machine Learning ne sait pas lire du texte (*« demande de bourse »*) : il ne comprend que des **nombres**.  
La **vectorisation** (`TfidfVectorizer`) transforme chaque phrase en un tableau de nombres (un vecteur).

**TF-IDF** signifie *Term Frequency – Inverse Document Frequency* :
- **TF (fréquence dans la phrase)** : plus un mot apparaît dans la demande, plus il pèse.
- **IDF (rareté dans tout le jeu de données)** :
  - Les mots très communs partout (*« bonjour », « je », « veux », « pour », « de »*) reçoivent un **poids très faible**.
  - Les mots spécifiques (*« bourse », « quittance », « convention », « stage », « copie », « PV »*) reçoivent un **poids très fort**.
- **`ngram_range=(1, 2)`** : le modèle regarde les mots seuls (*unigrammes* : `"bourse"`) **et** les paires de mots (*bigrammes* : `"aide sociale"`, `"releve notes"`).
- **`strip_accents="unicode"`** : ignore les accents (`"réussite"` = `"reussite"`).

---

### 1.3 Comment fonctionne la **Régression Logistique** ?

1. Pour chacune des 7 démarches, elle multiplie le poids TF-IDF de chaque mot par un coefficient appris (`coef_`) et ajoute une constante (`intercept_`).
2. Elle applique la fonction **Softmax** pour transformer ces 7 scores en **7 probabilités dont la somme vaut 100 %**.
3. Elle compare la meilleure probabilité au **seuil de confiance** (réglable dans `⚙️ Diagnostics IA`) : en dessous du seuil, elle déclenche un **relais humain**.

---

### 1.4 Chaque importation et fonction Python utilisée

- `pandas` (`pd.read_csv`, `head()`, `dropna()`, `drop_duplicates()`) : charge et nettoie le fichier `ia-service/data/demandes_uasz.csv` (420 demandes, 7 classes).
- `numpy` (`np.mean`, `np.std`, `np.max`) : calculs de moyennes, écarts-types et probabilités maximales.
- `StratifiedGroupKFold(n_splits=5)` : découpage **80 % entraînement / 20 % test par groupe** sans fuite de formulations entre train et test.
- `Pipeline([("tfidf", ...), ("clf", ...)])` : enchaîne TF-IDF + classifieur sans aucune fuite de données sur le test.
- `TfidfVectorizer(...)` : convertit le texte en matrice numérique.
- `MultinomialNB`, `LogisticRegression`, `RandomForestClassifier` : les 3 algorithmes comparés en validation croisée 5-fold (`cross_val_score`).
- `fit(X_train, y_train)` : entraîne le modèle sur les 336 demandes d'entraînement.
- `predict(X_test)` & `predict_proba(X_test)` : prédit les catégories et probabilités sur les 84 demandes de test.
- `accuracy_score`, `precision_score`, `recall_score`, `f1_score`, `confusion_matrix` : calcule les scores réels.
- `matplotlib` / `seaborn` : génère `matrice_confusion.png` et `comparaison_modeles.png`.
- `joblib.dump()` & `exporter_json_pour_spring()` : exporte le modèle vers `demarches/src/main/resources/ml/orientation_model.json` pour Spring Boot.

### 1.5 Nos vrais résultats (zéro sur-apprentissage)

| Modèle comparé | CV F1 macro (5-fold) | Accuracy test | F1 macro test | Décision |
|---|---|---|---|---|
| Naive Bayes (`MultinomialNB`) | `0.8110 ± 0.0555` | `0.7381` | `0.7366` | Baseline rapide |
| **Régression Logistique** | **`0.8569 ± 0.0526`** | **`0.7619`** | **`0.7577`** | **Retenu** |
| Forêt Aléatoire (`RandomForest`) | `0.8127 ± 0.0683` | `0.7857` | `0.7800` | Plus lourd |

---

## 2. Où intervient l'IA vs où l'IA N'intervient PAS

- **IA utilisée** : Orientation dans *Nouvelle démarche* (ML), Chatbot *Aide UASZ* (Règles Q&R + ML + relais humain), Validation automatique du *Certificat de scolarité* complet d'un étudiant actif & pré-contrôle IA des dossiers sensibles, *Diagnostics IA* Admin (seuil, testeur live, entraînement manuel Q&R).
- **Code classique (sans IA)** : Connexion JWT & rôles, génération PDF A4 + QR code anti-fraude, Annuaire pro, Import/Export CSV, Filtres multi-critères, Statistiques temporelles, Module IoT simulé (Guichet & Archives).

---

## 3. Scénario de Démonstration en Direct devant Dr. Mbaye (6 minutes)

1. **Accueil (`/`)** : Logo UASZ, visuels, 7 démarches, 4 UFR, bascule **`🌙 Sombre / ☀️ Clair`**, test rapide du Chatbot (`Bonjour`, `c'est quoi ce logiciel ?`, `Les 4 UFR`).
2. **Test EN DIRECT de la validation automatique IA (`/etudiant`)** : Connexion `etudiant@uasz.sn` / `202201746` → `+ Nouvelle démarche` → Assistant IA → créer un **Certificat de scolarité** → joindre les 2 pièces → cliquer **`Soumettre pour vérification`** → le dossier passe **immédiatement à `Validé`**, l'historique indique **`IA Pré-validation UASZ (supervisée)`**, et le **PDF officiel avec QR code** est téléchargeable aussitôt ! Montrer aussi **`🏫 Annuaire & Services`**.
3. **Validation humaine sur dossier sensible (`/agent`)** : Connexion `agent@uasz.sn` / `Agent1234!` → valider une **Demande de bourse** ou **Convention de stage**.
4. **Vérification QR (`/verifier`) & Guichet IoT (`/guichet`)** : Tester `UASZ-2026-0001-VALIDE`, puis prendre un ticket numérique et simuler une mesure IoT.
5. **Pilotage Admin & Diagnostics IA (`/admin`)** : Connexion `admin@uasz.sn` / `Admin1234!` → basculer **Semaine / Mois / Semestre / Année** dans *Vue d'ensemble*, filtrer par `UFR-SES → MIO / Droit`, ouvrir **`⚙️ Diagnostics IA`** pour montrer le tableau sans sur-apprentissage, le **Testeur ML en direct**, le **curseur de seuil** et les **10 règles Q&R du Chatbot**.

---

## 4. Top 10 Questions Pièges de Dr. Ousseynou Mbaye & Réponses Prêtes

1. **Pourquoi le score n'est pas à `1.0` ?** → Split stratifié par groupe (`StratifiedGroupKFold` 80/20) sans fuite de formulations : évite le sur-apprentissage ; les erreurs proches (Bourse vs Aide sociale) justifient le seuil de confiance et le relais humain.
2. **Pourquoi la Régression Logistique ?** → Meilleur CV F1 (`0.8569`), plus stable (`± 0.0526`), probabilités calibrées et export léger en JSON pour Spring Boot.
3. **Comment évitez-vous la fuite de données ?** → `TfidfVectorizer` dans un `Pipeline` (ajusté uniquement sur `X_train`) + découpage par groupe.
4. **L'IA peut-elle refuser une bourse ?** → Jamais : validation automatique uniquement sur le *Certificat de scolarité* complet d'un étudiant actif ; validation humaine obligatoire sur tout dossier sensible.
5. **Comment distinguer une validation IA d'une validation Agent ?** → Journal d'audit `HistoriqueStatut` + champ `agentDecisionNom` (`IA Pré-validation UASZ (supervisée)` vs nom de l'agent).
6. **Le Chatbot peut-il halluciner ?** → Non : pas de LLM libre, uniquement catalogue officiel en base + règles Q&R validées + classifieur supervisé.
7. **Les capteurs IoT sont-ils réels ?** → Non, simulés par `iot_simulator.py` et explicitement étiquetés « Mode démonstration : mesures simulées ».
8. **Conformité données personnelles ?** → Loi CDP Sénégal n° 2008-12 : consentement explicite, BCrypt, JWT, séparation stricte des rôles, coordonnées pro uniquement dans l'annuaire.
9. **Anti-fraude des documents ?** → PDF signé + QR code ISO-18004 vérifiable publiquement sans compte sur `/verifier/{code}`.
10. **Limites et perspectives ?** → Entraîner sur de vraies demandes anonymisées de l'UASZ, brancher de vrais capteurs ESP32/MQTT, migrer H2 vers PostgreSQL/MySQL, ajouter des comptes Directeurs d'UFR et Enseignants.
