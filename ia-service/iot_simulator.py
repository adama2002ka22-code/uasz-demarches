"""
Simulateur IoT (donnees clairement identifiees comme SIMULEES - cahier des charges section 4.5).
Envoie des mesures de file d'attente (guichet Scolarite) et d'environnement (salle d'archives)
vers l'API Spring Boot POST http://localhost:8081/api/iot/mesures.
"""
import json
import random
import time
import urllib.request

API_URL = "http://localhost:8081/api/iot/mesures"


def generer_mesure() -> dict:
    personnes = random.randint(2, 18)
    temp = round(random.uniform(22.0, 31.5), 1)
    humidite = round(random.uniform(42.0, 72.0), 1)
    return {
        "capteur": "SIMULATEUR-UASZ-01",
        "simule": True,
        "personnesEnAttente": personnes,
        "guichetsOuverts": 2 if personnes < 10 else 3,
        "temperatureArchives": temp,
        "humiditeArchives": humidite,
    }


def envoyer_une_fois():
    payload = generer_mesure()
    req = urllib.request.Request(
        API_URL,
        data=json.dumps(payload).encode("utf-8"),
        headers={"Content-Type": "application/json"},
        method="POST",
    )
    with urllib.request.urlopen(req, timeout=5) as resp:
        print("Mesure IoT envoyee :", payload, "-> HTTP", resp.status)


if __name__ == "__main__":
    print("Simulateur IoT UASZ actif (Ctrl+C pour arreter)...")
    while True:
        try:
            envoyer_une_fois()
        except Exception as e:
            print("Backend non joignable sur 8081 :", e)
        time.sleep(10)
