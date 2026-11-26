"""
Genere un jeu de donnees synthetique realiste, varie et equilibre (420 demandes d'etudiants UASZ,
7 classes) pour l'entrainement du classifieur supervise des demarches administratives.
Inclut des formulations variees, abreviations et cas frontieres realistes (sans fuite de templates)
afin d'eviter le sur-apprentissage (score artificiel de 1.0) et d'obtenir une evaluation robuste.
"""
import csv
import os
import random

random.seed(42)

SERVICES = {
    "ATTESTATION": "Scolarité Centrale",
    "CERTIFICAT_SCOLARITE": "Scolarité Centrale",
    "RELEVE_NOTES": "Département / Jury d'Examen",
    "BOURSE": "Service des Bourses",
    "AIDE_SOCIALE": "Service des Œuvres Sociales",
    "CONVENTION_STAGE": "Direction des Stages & UFR",
    "RECLAMATION_NOTE": "Département / Jury d'Examen",
}

INTROS = [
    "Bonjour,", "Bonsoir,", "Salut,", "S'il vous plaît,", "Urgent :",
    "Madame, Monsieur,", "Bonjour la scolarité,", "Excusez-moi,", "",
]

FINALES = [
    "en L3 L2I", "à l'UFR-ST", "en MIO UFR-SES", "en Droit", "à l'UFR-LASHU",
    "en Médecine UFR-2S", "pour cette année", "rapidement svp", "merci d'avance",
    "pour mon dossier", "pour 2025-2026", "avant vendredi", "", "",
]

# Phrases variees + quelques formulations naturelles proches d'autres classes (cas frontieres)
PHRASES_PAR_CLASSE = {
    "ATTESTATION": [
        "je voudrais mon attestation de réussite",
        "j'ai validé ma Licence et j'ai besoin du papier officiel de succès",
        "comment retirer mon attestation provisoire de diplôme",
        "je souhaite télécharger le document prouvant ma réussite aux examens",
        "besoin d'une attestation de fin de cycle signée",
        "je veux prouver mon passage en niveau supérieur",
        "où récupérer mon attestation de validation de semestre",
        "demande d'attestation officielle après délibération du jury",
        "j'ai réussi mes examens et je dois fournir un justificatif officiel",
        "obtenir mon certificat de réussite de licence",
        "attestation de succès pour un concours administratif",
        "papier de fin d'année attestant que j'ai validé mon année",
        "est-il possible d'avoir une copie signée de mon attestation de diplôme",
        "je dois prouver mon diplôme de licence pour un stage en entreprise",
        "mon attestation officielle prouvant ma validation des UE",
        "besoin du document de réussite pour mon dossier de candidature Master",
        "je cherche le document de la scolarité qui confirme ma réussite",
        "comment obtenir le justificatif officiel de passage en L3",
        "document administratif prouvant mon succès universitaire",
        "demande de papier officiel suite à la réussite de mon année",
    ],
    "CERTIFICAT_SCOLARITE": [
        "je veux un certificat de scolarité",
        "besoin de ma preuve d'inscription régulière à l'UASZ",
        "comment obtenir le justificatif prouvant que je suis inscrit cette année",
        "j'ai ma quittance et je voudrais mon certificat d'étudiant",
        "certificat de scolarité exigé par la banque",
        "justificatif de scolarité pour la couverture maladie et les transports",
        "prouver mon statut d'étudiant régulièrement inscrit",
        "imprimer mon certificat d'inscription pédagogique de l'année en cours",
        "document officiel confirmant mon inscription à Ziguinchor",
        "faire établir mon papier de scolarité avec ma quittance",
        "attestation d'inscription régulière pour l'administration",
        "besoin d'un document de scolarité prouvant ma présence en cours",
        "comment télécharger mon justificatif d'étudiant actif",
        "je cherche un papier de la scolarité confirmant mon inscription",
        "certificat officiel de fréquentation universitaire",
        "justificatif administratif de mon inscription en licence",
        "document prouvant que je suis bien étudiant à l'université",
        "demande de certificat après paiement de la quittance d'inscription",
        "j'ai besoin d'une preuve officielle de scolarité pour un dossier",
        "obtenir un papier prouvant mon inscription universitaire",
    ],
    "RELEVE_NOTES": [
        "je souhaite obtenir mon relevé de notes officiel",
        "comment avoir mes bulletins de notes du semestre",
        "besoin du détail de mes notes et moyennes par unité d'enseignement",
        "retirer mon relevé annuel signé par le jury d'examen",
        "télécharger mes résultats officiels de l'année dernière",
        "copie certifiée de mon relevé de notes pour candidater en Master",
        "je veux la liste complète de mes crédits et moyennes validées",
        "obtenir mon relevé semestriel auprès du département",
        "demande de bulletin officiel des résultats d'examen",
        "j'ai besoin de mes notes officielles pour mon dossier de bourse",
        "document officiel récapitulant mes notes de Licence 2",
        "récupérer mon relevé de crédits et moyennes générales",
        "imprimer mon relevé de notes certifié avec QR code",
        "comment obtenir le détail des résultats de mes examens",
        "je demande une édition officielle de mes notes du semestre 5",
        "bulletin de notes officiel signé par le responsable pédagogique",
        "j'ai besoin de mon relevé pour constituer mon dossier de stage",
        "avoir la fiche officielle de mes moyennes semestrielles",
        "obtenir les résultats détaillés de toutes mes matières",
        "demande d'extrait officiel de mes notes au département",
    ],
    "BOURSE": [
        "je veux déposer une demande de bourse nationale",
        "comment renouveler ma bourse d'études cette année",
        "quelles pièces fournir pour mon dossier de bourse universitaire",
        "soumettre ma candidature à l'allocation de bourse",
        "je souhaite compléter mon renouvellement de bourse",
        "suivi de mon dossier au service des bourses",
        "obtenir une bourse d'excellence ou bourse d'études",
        "formulaire d'attribution de bourse pour étudiant",
        "j'ai besoin de mes papiers pour renouveler mon allocation mensuelle",
        "comment faire une première demande de bourse à l'UASZ",
        "dossier complet pour percevoir ma bourse universitaire",
        "demande de maintien de ma bourse après passage en niveau supérieur",
        "je voudrais solliciter une bourse pour financer mes études",
        "vérifier mon éligibilité à la bourse d'études",
        "déposer mon relevé et certificat au service des bourses",
        "renouvellement annuel de ma bourse d'étudiant",
        "aide financière sous forme de bourse nationale",
        "inscription sur la liste des bénéficiaires de bourse",
        "je veux déposer ma demande d'allocation universitaire",
        "constitution du dossier d'attribution de bourse d'études",
    ],
    "AIDE_SOCIALE": [
        "je sollicite une aide sociale universitaire",
        "demande de soutien financier d'urgence auprès des œuvres sociales",
        "j'ai des difficultés financières pour mon logement et ma nourriture",
        "déposer un justificatif de revenus au service des œuvres sociales",
        "comment bénéficier d'un accompagnement social étudiant",
        "besoin d'une aide exceptionnelle pour payer mes frais de vie",
        "je traverse une situation sociale difficile et je demande un appui",
        "dossier d'assistance sociale pour étudiant en précarité",
        "solliciter un secours financier au pavillon social",
        "demande d'appui social pour le logement sur le campus",
        "comment obtenir une aide financière ponctuelle des œuvres sociales",
        "j'ai besoin d'un soutien social pour poursuivre mon semestre",
        "déposer mon attestation de revenus pour une aide étudiante",
        "commission des œuvres sociales pour un secours d'urgence",
        "accompagnement financier pour étudiant sans ressources",
        "demande d'aide sociale avec justificatif familial",
        "je cherche une assistance financière hors bourse nationale",
        "soutien matériel et financier pour étudiant en difficulté",
        "comment faire une demande d'aide au service social de l'UASZ",
        "besoin d'une subvention sociale pour mes frais de santé et logement",
    ],
    "CONVENTION_STAGE": [
        "je dois faire signer ma convention de stage académique",
        "déposer une demande de convention pour mon stage en entreprise",
        "obtenir l'accord tripartite pour mon stage de fin de cycle",
        "j'ai ma lettre d'accueil d'entreprise pour valider mon stage",
        "faire parapher ma convention de stage par l'UFR et la Direction des Stages",
        "demande de convention obligatoire pour mon stage pratique",
        "enregistrer mon stage professionnel à Ziguinchor",
        "faire approuver mon départ en stage de Licence 3",
        "document tripartite entre l'entreprise, l'étudiant et l'UASZ",
        "soumettre ma lettre d'acceptation de stage pour signature",
        "comment obtenir la convention officielle pour commencer mon stage",
        "validation administrative de mon stage en informatique",
        "signer le contrat de stage avec l'entreprise d'accueil",
        "j'ai trouvé une structure d'accueil et il me faut la convention",
        "demande de signature de la Direction des Stages",
        "convention de stage hospitalier ou en cabinet juridique",
        "faire valider mon stage de fin d'études par l'administration",
        "dossier de stage avec lettre d'accueil et certificat",
        "besoin de la convention signée avant le début de mon stage",
        "procédure pour faire signer une convention de stage UASZ",
    ],
    "RECLAMATION_NOTE": [
        "je veux déposer une réclamation sur ma note d'examen",
        "il y a une erreur de saisie sur le PV de délibération",
        "demander la vérification de ma copie d'examen corrigée",
        "signaler une note manquante sur mon relevé d'examen",
        "faire un recours suite à une anomalie sur ma moyenne",
        "ma note de TP a été mal reportée sur le procès-verbal",
        "contester mon résultat d'examen auprès du chef de département",
        "je voudrais consulter ma copie car ma note me semble fausse",
        "signaler une erreur dans le calcul de ma moyenne de jury",
        "réclamation officielle sur une note absente ou erronée",
        "j'ai composé mais j'apparais absent sur l'affichage des notes",
        "demande de correction d'une note sur le PV du semestre",
        "vérification de copie suite à un problème de notation",
        "il manque une matière dans le calcul de mes notes d'examen",
        "contestation formelle d'une note après publication des résultats",
        "erreur de report entre ma copie et le bulletin de notes",
        "demande de révision de note transmise au jury d'examen",
        "je signale une incohérence sur mes résultats du semestre",
        "recours pédagogique pour faire corriger une note injustifiée",
        "problème de note sur mon relevé, je demande une vérification",
    ],
}

# Quelques variantes courtes / bruits realistes
TYPOS = [("é", "e"), ("è", "e"), ("ê", "e"), ("à", "a"), ("ç", "c")]


def ajouter_variation_naturelle(texte: str) -> str:
    # 25% des demandes sans accents (tres frequent sur mobile)
    if random.random() < 0.25:
        for a, b in TYPOS:
            texte = texte.replace(a, b)
    return texte


def main():
    base_dir = os.path.dirname(os.path.abspath(__file__))
    data_dir = os.path.join(base_dir, "data")
    os.makedirs(data_dir, exist_ok=True)
    csv_path = os.path.join(data_dir, "demandes_uasz.csv")

    rows = []
    idx = 1
    for cat, phrases in PHRASES_PAR_CLASSE.items():
        # 60 demandes par classe (3 variantes naturelles par phrase distincte) -> 420 lignes
        for base_phrase in phrases:
            generes_pour_phrase = set()
            tries = 0
            while len(generes_pour_phrase) < 3 and tries < 30:
                tries += 1
                intro = random.choice(INTROS)
                fin = random.choice(FINALES)
                t = f"{intro} {base_phrase} {fin}".strip()
                t = " ".join(t.split())
                t = ajouter_variation_naturelle(t)
                if t not in generes_pour_phrase:
                    generes_pour_phrase.add(t)
                    rows.append({
                        "id": idx,
                        "texte_demande": t,
                        "categorie": cat,
                        "service_cible": SERVICES[cat],
                        "groupe_phrase": f"{cat}_{phrases.index(base_phrase)}",
                    })
                    idx += 1

    random.shuffle(rows)
    for i, r in enumerate(rows, 1):
        r["id"] = i

    with open(csv_path, "w", newline="", encoding="utf-8") as f:
        writer = csv.DictWriter(
            f, fieldnames=["id", "texte_demande", "categorie", "service_cible", "groupe_phrase"]
        )
        writer.writeheader()
        writer.writerows(rows)

    print(f"Dataset genere : {csv_path} ({len(rows)} lignes, {len(PHRASES_PAR_CLASSE)} classes)")


if __name__ == "__main__":
    main()
