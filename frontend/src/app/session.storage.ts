export interface Session {
  token: string;
  nom: string;
  email: string;
  role: 'ETUDIANT' | 'AGENT' | 'ADMIN';
  matricule?: string | null;
  filiere?: string | null;
  niveau?: string | null;
  serviceAffecte?: string | null;
}

const CLE = 'demarches_session';

export function lireSession(): Session | null {
  try {
    const brut = localStorage.getItem(CLE);
    return brut ? (JSON.parse(brut) as Session) : null;
  } catch {
    return null;
  }
}

export function ecrireSession(session: Session | null): void {
  try {
    if (session) {
      localStorage.setItem(CLE, JSON.stringify(session));
    } else {
      localStorage.removeItem(CLE);
    }
  } catch {
    // stockage indisponible : on ignore
  }
}
