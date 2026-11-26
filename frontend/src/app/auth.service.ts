import { Injectable, inject } from '@angular/core';
import { HttpClient, HttpErrorResponse } from '@angular/common/http';
import { Router } from '@angular/router';
import { Observable, tap } from 'rxjs';
import { Session, ecrireSession, lireSession } from './session.storage';

export const API =
  typeof window !== 'undefined' &&
  ['localhost', '127.0.0.1'].includes(window.location.hostname) &&
  window.location.port !== '8081'
    ? 'http://localhost:8081/api'
    : '/api';

export function messageErreur(e: HttpErrorResponse): string {
  if (e.status === 0) {
    return 'Le serveur démarre ou ne répond pas. Patiente quelques secondes puis réessaie.';
  }
  const message = e.error?.message;
  if (e.status === 401) {
    return message || 'E-mail ou numéro de carte / mot de passe incorrect.';
  }
  if (e.status === 403) {
    return message || 'Accès refusé pour ce compte.';
  }
  if (e.status === 400) {
    if (message && !String(message).startsWith('Validation failed')) {
      return message;
    }
    return 'Données invalides : vérifie les champs saisis.';
  }
  return message || 'Une erreur est survenue.';
}

@Injectable({ providedIn: 'root' })
export class AuthService {
  private http = inject(HttpClient);
  private router = inject(Router);

  session(): Session | null {
    return lireSession();
  }

  connexion(email: string, motDePasse: string): Observable<Session> {
    return this.http
      .post<Session>(`${API}/auth/login`, { email: email.trim(), motDePasse: motDePasse.trim() })
      .pipe(tap((s) => ecrireSession(s)));
  }

  inscription(nom: string, email: string, motDePasse: string): Observable<Session> {
    return this.http
      .post<Session>(`${API}/auth/register`, { nom, email, motDePasse })
      .pipe(tap((s) => ecrireSession(s)));
  }

  deconnexion(): void {
    ecrireSession(null);
    this.router.navigate(['/login']);
  }

  allerAuTableauDeBord(): void {
    const s = lireSession();
    if (s?.role === 'ADMIN') {
      this.router.navigate(['/admin']);
    } else if (s?.role === 'AGENT') {
      this.router.navigate(['/agent']);
    } else {
      this.router.navigate(['/etudiant']);
    }
  }
}
