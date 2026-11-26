# Module IA & IoT — Démarches Administratives UASZ

Livrables Machine Learning, Chatbot et simulation IoT (alignés sur le CM1/CM2 du Dr. Ousseynou Mbaye).

## Fichiers générés
- `data/demandes_uasz.csv` — 360 demandes étudiantes fictives et anonymisées sur 6 démarches UASZ.
- `train_model.py` — Découpage stratifié 80/20, `Pipeline` TF-IDF, validation croisée 5-fold comparant **3 modèles** (*Naïve Bayes*, *Régression Logistique*, *Forêt Aléatoire*), évaluation sur test final (F1 macro, précision, rappel, matrice de confusion) et export `.joblib` + JSON pour Spring Boot.
- `models/orientation_model.joblib` — Modèle scikit-learn entraîné.
- `reports/evaluation_ml.json` & `reports/predictions_test.csv` — Résultats chiffrés et limites documentées.
- `reports/matrice_confusion.png` & `reports/comparaison_modeles.png` — Graphiques prêts pour le rapport et la soutenance.
- `api_server.py` — Microservice REST autonome sur le port `8000` (`/predict`, `/chat`, `/metrics`).
- `iot_simulator.py` — Simulateur IoT (clairement étiqueté `simule: true`) envoyant des mesures guichet & salle d'archives vers Spring Boot (`POST /api/iot/mesures`).

## Commandes
```powershell
# 1. Regénérer le jeu de données et ré-entraîner les 3 modèles
python ia-service\generate_dataset.py
python ia-service\train_model.py

# 2. (Optionnel) Lancer le microservice Python REST sur le port 8000
python ia-service\api_server.py

# 3. (Optionnel) Lancer le simulateur IoT en continu vers Spring Boot (port 8081)
python ia-service\iot_simulator.py
```
*(Le backend Spring Boot embarque aussi les poids TF-IDF + Régression Logistique dans `resources/ml/orientation_model.json`, donc l'orientation IA et le chatbot fonctionnent même si seul Spring Boot est démarré.)*
