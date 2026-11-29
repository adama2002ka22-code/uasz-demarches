export type Statut = 'RECU' | 'A_COMPLETER' | 'EN_EXAMEN' | 'ACCEPTE' | 'REFUSE';

export const STATUTS_LISTE: Statut[] = ['EN_EXAMEN', 'RECU', 'A_COMPLETER', 'ACCEPTE', 'REFUSE'];

export interface PieceDto {
  id: number;
  typePiece: string;
  nomFichier: string;
}

export interface HistoriqueDto {
  ancienStatut: Statut | null;
  nouveauStatut: Statut;
  date: string;
  auteur: string | null;
}

export interface Dossier {
  id: number;
  typeDemande: string;
  libelleDemande: string;
  serviceCompetent: string;
  delaiJours: number;
  delaiEstimeJours: number;
  enRetard: boolean;
  anomalieDetectee: boolean;
  scoreAnomalie: number;
  motifAnomalie: string | null;
  statut: Statut;
  dateDepot: string;
  dateLimite: string | null;
  commentaireEtudiant: string | null;
  motifDecision: string | null;
  dateDecision: string | null;
  agentDecisionNom: string | null;
  codeVerification: string | null;
  recoursMotif: string | null;
  recoursDate: string | null;
  etudiantNom: string;
  etudiantMatricule: string | null;
  etudiantUfr: string | null;
  etudiantDepartement: string | null;
  etudiantFiliere: string | null;
  pieces: PieceDto[];
  piecesManquantes: string[];
  historique: HistoriqueDto[];
}

export interface ProcedureDto {
  id: number;
  code: string;
  libelle: string;
  serviceCompetent: string;
  description: string;
  etapes: string[];
  piecesRequises: string[];
  delaiJours: number;
  active: boolean;
}

export interface NotificationDto {
  id: number;
  dossierId: number | null;
  titre: string;
  message: string;
  lue: boolean;
  dateCreation: string;
}

export interface NotificationsResponse {
  nonLues: number;
  items: NotificationDto[];
}

export interface VerificationResponse {
  authentique: boolean;
  valide: boolean;
  codeVerification: string;
  dossierId: number;
  typeDemande: string;
  libelleDemande: string;
  serviceCompetent: string;
  beneficiaire: string;
  matricule: string | null;
  filiere: string | null;
  statut: Statut;
  dateDepot: string;
  dateDecision: string | null;
  agentSignataire: string | null;
  qrSvg: string;
}

export interface StatsResponse {
  totalDossiers: number;
  enRetard: number;
  tauxAcceptation: number;
  delaiMoyenHeures: number;
  totalUtilisateurs: number;
  proceduresActives: number;
  parStatut: Record<string, number>;
  parType: Record<string, number>;
  parService: Record<string, number>;
  piecesManquantesFrequentes: Record<string, number>;
}

export interface UtilisateurAdminDto {
  id: number;
  nom: string;
  email: string;
  role: 'ETUDIANT' | 'AGENT' | 'ADMIN';
  matricule: string | null;
  ufr: string | null;
  departement: string | null;
  filiere: string | null;
  niveau: string | null;
  serviceAffecte: string | null;
  actif: boolean;
}

export interface ImportCsvResult {
  importes: number;
  ignores: number;
  erreurs: string[];
}

export interface DelaiEstimationDto {
  typeDemande: string;
  libelleDemande: string;
  serviceCompetent: string;
  delaiHabituelJours: number;
  delaiEstimeJours: number;
  dossiersEnAttenteService: number;
  niveauCharge: string;
  explication: string;
}

export interface PilotageIaDto {
  previsionCharge: {
    dossiersOuverts: number;
    moyenneJour30j: number;
    previsionDemain: number;
    seuilAlertePic: number;
    alertePic: boolean;
    chargeParService: {
      service: string;
      dossiersOuverts: number;
      delaiEstimeMoyen: number;
      surcharge: boolean;
    }[];
  };
  equiteParUfr: {
    ufr: string;
    totalDossiers: number;
    tauxValidePct: number;
    delaiEstimeMoyen: number;
    nbAnomalies: number;
  }[];
  anomaliesActives: {
    dossierId: number;
    libelleDemande: string;
    serviceCompetent: string;
    ufr: string;
    scoreAnomalie: number;
    motifAnomalie: string;
    statut: Statut;
  }[];
  journalAudit: {
    id: number;
    horodatage: string;
    source: string;
    texteTronque: string;
    categoriePredite: string;
    serviceCompetent: string | null;
    confiance: number;
    decision: string;
    delaiEstimeJours: number | null;
    ufr: string | null;
  }[];
}

const STATUTS: Record<string, string> = {
  RECU: 'Reçu',
  A_COMPLETER: 'À compléter',
  EN_EXAMEN: 'En examen',
  ACCEPTE: 'Validé',
  REFUSE: 'Refusé',
};

const PIECES: Record<string, string> = {
  CNI: "Carte nationale d'identité (CNI)",
  CERTIFICAT_SCOLARITE: 'Certificat de scolarité',
  RELEVE_NOTES: 'Relevé de notes',
  ATTESTATION_REVENUS: 'Attestation de revenus',
  QUITTANCE_INSCRIPTION: "Quittance d'inscription",
  LETTRE_STAGE: "Lettre d'accueil de stage",
};

export function libelleStatut(s: string): string {
  return STATUTS[s] ?? s;
}

export function libellePiece(p: string): string {
  return PIECES[p] ?? p;
}

export function nomAffiche(nomFichier: string): string {
  const i = nomFichier.indexOf('_');
  return i >= 0 ? nomFichier.substring(i + 1) : nomFichier;
}
