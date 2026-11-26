"""
Microservice REST Python (IA Orientation + Chatbot UASZ) sur le port 8000.
Utilise uniquement la bibliotheque standard HTTP de Python + le modele scikit-learn (.joblib).
Lancement : python ia-service/api_server.py
"""
import json
import os
from http.server import BaseHTTPRequestHandler, ThreadingHTTPServer
import joblib
import numpy as np

BASE_DIR = os.path.dirname(os.path.abspath(__file__))
MODEL_PATH = os.path.join(BASE_DIR, "models", "orientation_model.joblib")
EVAL_PATH = os.path.join(BASE_DIR, "reports", "evaluation_ml.json")

SERVICES = {
    "ATTESTATION": "Scolarité Centrale",
    "CERTIFICAT_SCOLARITE": "Scolarité Centrale",
    "RELEVE_NOTES": "Département / Jury d'Examen",
    "BOURSE": "Service des Bourses et Œuvres Sociales",
    "CONVENTION_STAGE": "Direction des Stages & UFR",
    "RECLAMATION_NOTE": "Département / Jury d'Examen",
}

KB_DEMARCHES = {
    "ATTESTATION": {
        "libelle": "Attestation de réussite / d'inscription",
        "pieces": ["Carte nationale d'identité (CNI)", "Certificat de scolarité"],
        "delai": "2 jours ouvrés",
        "service": "Scolarité Centrale",
    },
    "CERTIFICAT_SCOLARITE": {
        "libelle": "Certificat de scolarité",
        "pieces": ["Carte nationale d'identité (CNI)", "Quittance d'inscription"],
        "delai": "1 jour ouvré",
        "service": "Scolarité Centrale",
    },
    "RELEVE_NOTES": {
        "libelle": "Relevé de notes officiel",
        "pieces": ["Carte nationale d'identité (CNI)", "Certificat de scolarité"],
        "delai": "3 jours ouvrés",
        "service": "Département / Jury d'Examen",
    },
    "BOURSE": {
        "libelle": "Demande de bourse / aide sociale",
        "pieces": ["CNI", "Certificat de scolarité", "Relevé de notes", "Attestation de revenus"],
        "delai": "7 jours ouvrés",
        "service": "Service des Bourses et Œuvres Sociales",
    },
    "CONVENTION_STAGE": {
        "libelle": "Convention de stage académique",
        "pieces": ["CNI", "Certificat de scolarité", "Lettre d'accueil de stage"],
        "delai": "4 jours ouvrés",
        "service": "Direction des Stages & UFR",
    },
    "RECLAMATION_NOTE": {
        "libelle": "Réclamation de note / examen",
        "pieces": ["CNI", "Relevé de notes"],
        "delai": "5 jours ouvrés",
        "service": "Département / Jury d'Examen",
    },
}

MODEL = joblib.load(MODEL_PATH) if os.path.exists(MODEL_PATH) else None
EVAL = json.load(open(EVAL_PATH, encoding="utf-8")) if os.path.exists(EVAL_PATH) else {}


def predire(texte: str) -> dict:
    if MODEL is None:
        return {"erreur": "Modèle non entraîné. Exécutez train_model.py d'abord."}
    probas = MODEL.predict_proba([texte])[0]
    classes = list(MODEL.classes_)
    ordre = np.argsort(probas)[::-1]
    top = [
        {
            "categorie": str(classes[i]),
            "service": SERVICES.get(str(classes[i]), "Scolarité Centrale"),
            "probabilite": round(float(probas[i]), 4),
        }
        for i in ordre[:3]
    ]
    best = top[0]
    seuil_confiance = 0.45
    return {
        "categorie": best["categorie"],
        "serviceCompetent": best["service"],
        "confiance": best["probabilite"],
        "verificationHumaineRequise": best["probabilite"] < seuil_confiance,
        "alternatives": top,
        "source": "python-sklearn",
    }


def repondre_chat(question: str) -> dict:
    q = question.strip().lower()
    if any(m in q for m in ["bonjour", "salut", "bonsoir"]):
        return {
            "reponse": "Bonjour ! Je suis l'assistant administratif de l'UASZ. Indique-moi la démarche qui t'intéresse (attestation, certificat, relevé, bourse, stage, réclamation) ou pose ta question sur la connexion ou le QR code.",
            "suggestionDemarche": None,
            "relaisHumain": False,
        }
    if any(m in q for m in ["connecter", "mot de passe", "carte", "matricule", "inscription"]):
        return {
            "reponse": "Il n'y a pas d'inscription libre : connecte-toi directement avec ton e-mail institutionnel et ton numéro de carte étudiant. Si ton matricule n'est pas reconnu, contacte la Scolarité Centrale.",
            "suggestionDemarche": None,
            "relaisHumain": False,
        }
    if any(m in q for m in ["qr", "fraude", "verifier", "vérifier", "authentique", "pdf"]):
        return {
            "reponse": "Chaque dossier dispose d'un PDF officiel avec un QR code unique. N'importe qui peut vérifier son authenticité sans compte sur la page « Vérifier QR » du portail.",
            "suggestionDemarche": None,
            "relaisHumain": False,
        }
    if any(m in q for m in ["file", "attente", "ticket", "guichet", "iot"]):
        return {
            "reponse": "Dans l'onglet « Guichet & IoT », tu peux consulter le temps d'attente estimé en direct et prendre un ticket numérique avant de te déplacer à la Scolarité.",
            "suggestionDemarche": None,
            "relaisHumain": False,
        }

    pred = predire(question)
    if pred.get("verificationHumaineRequise", True):
        return {
            "reponse": "Je ne dispose pas d'une information suffisamment fiable pour répondre avec certitude à cette question. Pour éviter toute erreur, je te recommande de contacter directement un agent de la Scolarité Centrale.",
            "suggestionDemarche": None,
            "confiance": pred.get("confiance", 0.0),
            "relaisHumain": True,
        }

    cat = pred["categorie"]
    info = KB_DEMARCHES[cat]
    pieces_txt = ", ".join(info["pieces"])
    return {
        "reponse": (
            f"Pour « {info['libelle']} » ({info['service']}), le délai habituel est de {info['delai']}. "
            f"Pièces à préparer : {pieces_txt}. Tu peux démarrer ce dossier en un clic depuis « + Nouvelle demande »."
        ),
        "suggestionDemarche": cat,
        "serviceCompetent": info["service"],
        "confiance": pred["confiance"],
        "relaisHumain": False,
    }


class Handler(BaseHTTPRequestHandler):
    def _send(self, code: int, payload: dict):
        data = json.dumps(payload, ensure_ascii=False).encode("utf-8")
        self.send_response(code)
        self.send_header("Content-Type", "application/json; charset=utf-8")
        self.send_header("Access-Control-Allow-Origin", "*")
        self.send_header("Access-Control-Allow-Headers", "Content-Type")
        self.send_header("Access-Control-Allow-Methods", "GET, POST, OPTIONS")
        self.send_header("Content-Length", str(len(data)))
        self.end_headers()
        self.wfile.write(data)

    def do_OPTIONS(self):
        self._send(200, {"ok": True})

    def do_GET(self):
        if self.path == "/health":
            self._send(200, {"status": "UP", "modelLoaded": MODEL is not None})
        elif self.path == "/metrics":
            self._send(200, EVAL)
        else:
            self._send(404, {"erreur": "Route inconnue"})

    def do_POST(self):
        length = int(self.headers.get("Content-Length", "0"))
        raw = self.rfile.read(length).decode("utf-8") if length > 0 else "{}"
        body = json.loads(raw)
        if self.path == "/predict":
            self._send(200, predire(body.get("texte", "")))
        elif self.path == "/chat":
            self._send(200, repondre_chat(body.get("message", "")))
        else:
            self._send(404, {"erreur": "Route inconnue"})


if __name__ == "__main__":
    server = ThreadingHTTPServer(("127.0.0.1", 8000), Handler)
    print("Microservice IA/Chatbot UASZ démarré sur http://127.0.0.1:8000")
    server.serve_forever()
