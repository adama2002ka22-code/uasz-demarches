"""
Pipeline d'entrainement et d'evaluation Machine Learning (CM2 - Dr. Ousseynou Mbaye) :
- Nettoyage et decoupage stratifie par groupe (80% train / 20% test) SANS FUITE DE TEMPLATES
  (les formulations presentes dans le jeu de test n'ont jamais ete vues pendant l'entrainement !)
- Vectorisation TF-IDF dans un Pipeline scikit-learn
- Comparaison en validation croisee 5-fold groupee/stratifiee de 3 modeles :
    1. Naive Bayes (MultinomialNB)
    2. Regression Logistique (LogisticRegression, regularisee)
    3. Foret Aleatoire (RandomForestClassifier)
- Evaluation finale realiste sur le jeu de test : Accuracy, Precision, Rappel, F1 macro, Matrice de confusion
- Export :
    - ia-service/models/orientation_model.joblib
    - ia-service/reports/evaluation_ml.json & predictions_test.csv
    - ia-service/reports/matrice_confusion.png & comparaison_modeles.png
    - demarches/src/main/resources/ml/orientation_model.json (inference locale Spring Boot)
"""
import json
import os
import joblib
import numpy as np
import pandas as pd
import matplotlib
matplotlib.use("Agg")
import matplotlib.pyplot as plt
import seaborn as sns

from sklearn.ensemble import RandomForestClassifier
from sklearn.feature_extraction.text import TfidfVectorizer
from sklearn.linear_model import LogisticRegression
from sklearn.metrics import (
    accuracy_score,
    classification_report,
    confusion_matrix,
    f1_score,
    precision_score,
    recall_score,
)
from sklearn.model_selection import StratifiedGroupKFold, cross_val_score
from sklearn.naive_bayes import MultinomialNB
from sklearn.pipeline import FeatureUnion, Pipeline

SERVICES = {
    "ATTESTATION": "Scolarité Centrale",
    "CERTIFICAT_SCOLARITE": "Scolarité Centrale",
    "RELEVE_NOTES": "Département / Jury d'Examen",
    "BOURSE": "Service des Bourses",
    "AIDE_SOCIALE": "Service des Œuvres Sociales",
    "CONVENTION_STAGE": "Direction des Stages & UFR",
    "RECLAMATION_NOTE": "Département / Jury d'Examen",
}


def exporter_json_pour_spring(pipe: Pipeline, eval_data: dict, dest_path: str):
    """Exporte le vocabulaire TF-IDF (mots + char_wb anti-fautes) et les poids pour Spring Boot."""
    os.makedirs(os.path.dirname(dest_path), exist_ok=True)
    features = pipe.named_steps["tfidf"]
    clf = pipe.named_steps["clf"]

    if isinstance(features, FeatureUnion):
        word_vec: TfidfVectorizer = features.transformer_list[0][1]
        char_vec: TfidfVectorizer = features.transformer_list[1][1]
        vocab = {k: int(v) for k, v in word_vec.vocabulary_.items()}
        idf = [float(x) for x in word_vec.idf_]
        char_vocab = {k: int(v) for k, v in char_vec.vocabulary_.items()}
        char_idf = [float(x) for x in char_vec.idf_]
        ngram_range = list(word_vec.ngram_range)
        char_ngram_range = list(char_vec.ngram_range)
        word_count = len(idf)
    else:
        vocab = {k: int(v) for k, v in features.vocabulary_.items()}
        idf = [float(x) for x in features.idf_]
        char_vocab = {}
        char_idf = []
        ngram_range = list(features.ngram_range)
        char_ngram_range = [3, 5]
        word_count = len(idf)

    payload = {
        "modelType": clf.__class__.__name__,
        "classes": [str(c) for c in clf.classes_],
        "services": SERVICES,
        "vocabulary": vocab,
        "idf": idf,
        "ngramRange": ngram_range,
        "wordFeatureCount": word_count,
        "charVocabulary": char_vocab,
        "charIdf": char_idf,
        "charNgramRange": char_ngram_range,
        "evaluation": eval_data,
    }
    if hasattr(clf, "coef_") and hasattr(clf, "intercept_"):
        payload["coef"] = [[float(v) for v in row] for row in clf.coef_]
        payload["intercept"] = [float(v) for v in clf.intercept_]
    elif hasattr(clf, "feature_log_prob_") and hasattr(clf, "class_log_prior_"):
        payload["coef"] = [[float(v) for v in row] for row in clf.feature_log_prob_]
        payload["intercept"] = [float(v) for v in clf.class_log_prior_]

    with open(dest_path, "w", encoding="utf-8") as f:
        json.dump(payload, f, ensure_ascii=False)
    print(f"Export Spring Boot JSON : {dest_path}")


def main():
    base_dir = os.path.dirname(os.path.abspath(__file__))
    csv_path = os.path.join(base_dir, "data", "demandes_uasz.csv")
    models_dir = os.path.join(base_dir, "models")
    reports_dir = os.path.join(base_dir, "reports")
    os.makedirs(models_dir, exist_ok=True)
    os.makedirs(reports_dir, exist_ok=True)

    # 1. Chargement et nettoyage
    df = pd.read_csv(csv_path)
    df = df.dropna(subset=["texte_demande", "categorie"]).drop_duplicates(subset=["texte_demande"]).reset_index(drop=True)
    X = df["texte_demande"].astype(str)
    y = df["categorie"].astype(str)
    groups = df["groupe_phrase"].astype(str) if "groupe_phrase" in df.columns else df["id"].astype(str)
    classes = sorted(y.unique().tolist())

    # 2. Decoupage stratifie PAR GROUPE (80% train / 20% test) : aucune fuite de formulation !
    splitter = StratifiedGroupKFold(n_splits=5, shuffle=True, random_state=42)
    train_idx, test_idx = next(splitter.split(X, y, groups))
    X_train, X_test = X.iloc[train_idx], X.iloc[test_idx]
    y_train, y_test = y.iloc[train_idx], y.iloc[test_idx]
    g_train = groups.iloc[train_idx]

    def fabriquer_vecteurs():
        return FeatureUnion([
            ("word", TfidfVectorizer(lowercase=True, strip_accents="unicode", ngram_range=(1, 2), min_df=1, sublinear_tf=True)),
            ("char", TfidfVectorizer(lowercase=True, strip_accents="unicode", analyzer="char_wb", ngram_range=(3, 5), min_df=3, sublinear_tf=True)),
        ])

    # 3. Comparaison de 3 modeles en validation croisee 5-fold groupee/stratifiee (CM2)
    candidats = {
        "Naive Bayes (MultinomialNB)": Pipeline([
            ("tfidf", fabriquer_vecteurs()),
            ("clf", MultinomialNB(alpha=0.5)),
        ]),
        "Régression Logistique": Pipeline([
            ("tfidf", fabriquer_vecteurs()),
            ("clf", LogisticRegression(max_iter=1500, C=2.5, random_state=42)),
        ]),
        "Forêt Aléatoire": Pipeline([
            ("tfidf", fabriquer_vecteurs()),
            ("clf", RandomForestClassifier(n_estimators=200, max_depth=16, random_state=42)),
        ]),
    }

    cv = StratifiedGroupKFold(n_splits=5, shuffle=True, random_state=42)
    comparaison = []
    meilleur_nom = None
    meilleur_score_cv = -1.0
    meilleur_pipe = None

    print("=== Validation croisee 5-fold groupee (F1 macro, sans fuite de donnees) ===")
    for nom, pipe in candidats.items():
        scores = cross_val_score(pipe, X_train, y_train, cv=cv, groups=g_train, scoring="f1_macro")
        moy = float(np.mean(scores))
        ecart = float(np.std(scores))
        pipe.fit(X_train, y_train)
        y_pred = pipe.predict(X_test)
        res = {
            "modele": nom,
            "cv_f1_macro_moy": round(moy, 4),
            "cv_f1_macro_std": round(ecart, 4),
            "test_accuracy": round(float(accuracy_score(y_test, y_pred)), 4),
            "test_precision_macro": round(float(precision_score(y_test, y_pred, average="macro", zero_division=0)), 4),
            "test_rappel_macro": round(float(recall_score(y_test, y_pred, average="macro", zero_division=0)), 4),
            "test_f1_macro": round(float(f1_score(y_test, y_pred, average="macro", zero_division=0)), 4),
        }
        comparaison.append(res)
        print(f"- {nom:30s} | CV F1={moy:.4f} (+/- {ecart:.4f}) | Test Acc={res['test_accuracy']:.4f} | Test F1={res['test_f1_macro']:.4f}")

        if moy > meilleur_score_cv or (abs(moy - meilleur_score_cv) < 1e-4 and "Logistique" in nom):
            meilleur_score_cv = moy
            meilleur_nom = nom
            meilleur_pipe = pipe

    # 4. Evaluation detaillee du modele retenu
    y_pred_best = meilleur_pipe.predict(X_test)
    probas_best = meilleur_pipe.predict_proba(X_test)
    confiances = np.max(probas_best, axis=1)

    cm = confusion_matrix(y_test, y_pred_best, labels=classes)
    rapport_texte = classification_report(y_test, y_pred_best, labels=classes, zero_division=0)
    print(f"\nModele retenu : {meilleur_nom}")
    print(rapport_texte)

    df_pred = pd.DataFrame({
        "texte_demande": X_test.values,
        "categorie_reelle": y_test.values,
        "categorie_predite": y_pred_best,
        "confiance": np.round(confiances, 4),
        "correct": y_test.values == y_pred_best,
    })
    df_pred.to_csv(os.path.join(reports_dir, "predictions_test.csv"), index=False, encoding="utf-8")

    # Graphique 1 : Matrice de confusion
    plt.figure(figsize=(8.5, 6.5))
    sns.heatmap(cm, annot=True, fmt="d", cmap="Greens", xticklabels=classes, yticklabels=classes)
    plt.title(f"Matrice de confusion — {meilleur_nom} (7 démarches, split groupé 80/20)")
    plt.xlabel("Catégorie prédite")
    plt.ylabel("Catégorie réelle")
    plt.xticks(rotation=30, ha="right")
    plt.yticks(rotation=0)
    plt.tight_layout()
    plt.savefig(os.path.join(reports_dir, "matrice_confusion.png"), dpi=150)
    plt.close()

    # Graphique 2 : Comparaison des 3 modeles
    plt.figure(figsize=(8.5, 4.6))
    noms = [c["modele"] for c in comparaison]
    cv_vals = [c["cv_f1_macro_moy"] for c in comparaison]
    test_vals = [c["test_f1_macro"] for c in comparaison]
    x = np.arange(len(noms))
    w = 0.35
    plt.bar(x - w / 2, cv_vals, width=w, label="CV 5-fold (F1 macro)", color="#0e6245")
    plt.bar(x + w / 2, test_vals, width=w, label="Jeu de test (F1 macro)", color="#d97706")
    plt.xticks(x, noms)
    plt.ylim(0.5, 1.02)
    plt.ylabel("Score F1 macro")
    plt.title("Comparaison des 3 modèles supervisés (UASZ — 7 démarches)")
    plt.legend()
    plt.tight_layout()
    plt.savefig(os.path.join(reports_dir, "comparaison_modeles.png"), dpi=150)
    plt.close()

    # 5. Sauvegarde modele et rapport JSON
    model_path = os.path.join(models_dir, "orientation_model.joblib")
    joblib.dump(meilleur_pipe, model_path)

    eval_data = {
        "dataset_lignes": int(len(df)),
        "train_lignes": int(len(X_train)),
        "test_lignes": int(len(X_test)),
        "classes": classes,
        "modele_retenu": meilleur_nom,
        "comparaison": comparaison,
        "matrice_confusion": cm.tolist(),
        "limites": [
            "Découpage stratifié par groupe (80 % entraînement / 20 % test) sans fuite de formulations, garantissant des scores réalistes sans sur-apprentissage.",
            "Les demandes proches (ex. Bourse vs Aide sociale, Relevé vs Réclamation) obtiennent une confiance plus modérée et déclenchent une validation humaine.",
            "Jeu de données synthétique pédagogique à enrichir progressivement avec de vraies demandes anonymisées de l'UASZ.",
        ],
    }
    eval_path = os.path.join(reports_dir, "evaluation_ml.json")
    with open(eval_path, "w", encoding="utf-8") as f:
        json.dump(eval_data, f, ensure_ascii=False, indent=2)

    spring_dest = os.path.join(
        base_dir, "..", "demarches", "src", "main", "resources", "ml", "orientation_model.json"
    )
    exporter_json_pour_spring(meilleur_pipe, eval_data, spring_dest)
    print(f"Rapport sauvegarde : {eval_path}")


if __name__ == "__main__":
    main()
