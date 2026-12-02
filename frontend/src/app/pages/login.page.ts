import { Component, inject, signal } from '@angular/core';
import { HttpErrorResponse } from '@angular/common/http';
import { FormsModule } from '@angular/forms';
import { RouterLink } from '@angular/router';
import { AuthService, messageErreur } from '../auth.service';
import { UaszSticker } from '../uasz-sticker.component';

@Component({
  selector: 'app-login',
  standalone: true,
  imports: [FormsModule, RouterLink, UaszSticker],
  template: `
    <div class="auth-split">
      <section class="auth-hero">
        <div>
          <a class="brand" routerLink="/">
            <img class="uasz-logo-img" src="/images/logo-uasz.png" alt="Logo officiel UASZ" />
            <div>
              <div class="brand-title">Université Assane Seck de Ziguinchor</div>
              <div class="brand-sub">L'excellence, ma référence · Portail Numérique</div>
            </div>
          </a>

          <h2>Vos démarches universitaires, rapides, traçables et sécurisées.</h2>
          <p style="color: rgba(255,255,255,0.82); max-width: 460px; margin: 0">
            Une plateforme pensée pour les étudiants et les services de l'UASZ, combinant
            dématérialisation, orientation par IA responsable et suivi de file d'attente IoT.
          </p>

          <ul class="auth-features">
            <li>
              <app-sticker name="certificat" [size]="22" />
              <div>
                <strong>Attestations PDF avec QR code anti-fraude</strong>
                <div style="opacity: 0.82">Authenticité vérifiable en ligne en 2 secondes.</div>
              </div>
            </li>
            <li>
              <app-sticker name="ia" [size]="22" />
              <div>
                <strong>Assistant IA & orientation supervisée</strong>
                <div style="opacity: 0.82">Guide les étudiants tout en gardant la décision humaine.</div>
              </div>
            </li>
            <li>
              <app-sticker name="guichet" [size]="22" />
              <div>
                <strong>Guichet intelligent & suivi temps réel</strong>
                <div style="opacity: 0.82">Ticket numérique, notifications et droit de recours.</div>
              </div>
            </li>
          </ul>
        </div>

        <div style="font-size: 0.8rem; opacity: 0.75">
          Conforme à la Loi sénégalaise n° 2008-12 (CDP) · Groupe 11 L3 L2I
        </div>
      </section>

      <section class="auth-panel">
        <form class="carte" (ngSubmit)="envoyer()">
          <a class="mobile-auth-brand" routerLink="/">
            <img class="uasz-logo-img sm" src="/images/logo-uasz.png" alt="Logo officiel UASZ" />
            <div>
              <strong>UASZ Démarches</strong>
              <small>L'excellence, ma référence</small>
            </div>
          </a>
          <span class="auth-badge">Connexion sécurisée</span>
          <h1>Bienvenue</h1>
          <p class="sous-titre">
            @if (mode() === 'ETUDIANT') {
              Utilise ton e-mail institutionnel et ton numéro de carte étudiant.
            } @else {
              Espace réservé aux agents et à la direction administrative.
            }
          </p>

          <div class="seg-tabs">
            <button
              class="seg-btn"
              [class.actif]="mode() === 'ETUDIANT'"
              type="button"
              (click)="changerMode('ETUDIANT')"
            >
              Étudiant
            </button>
            <button
              class="seg-btn"
              [class.actif]="mode() === 'STAFF'"
              type="button"
              (click)="changerMode('STAFF')"
            >
              Administration
            </button>
          </div>

          <label for="email">
            {{ mode() === 'ETUDIANT' ? 'E-mail institutionnel (ou n° de carte)' : 'Adresse e-mail' }}
          </label>
          <input
            id="email"
            name="email"
            type="text"
            [placeholder]="mode() === 'ETUDIANT' ? 'etudiant@uasz.sn' : 'agent@uasz.sn'"
            [(ngModel)]="email"
            required
            autocomplete="username"
          />

          <label for="mdp">
            {{ mode() === 'ETUDIANT' ? 'Numéro de carte étudiant' : 'Mot de passe' }}
          </label>
          <input
            id="mdp"
            name="motDePasse"
            type="password"
            [placeholder]="mode() === 'ETUDIANT' ? 'Ex. 202201746' : '••••••••'"
            [(ngModel)]="motDePasse"
            required
            autocomplete="current-password"
          />

          @if (erreur()) {
            <div class="erreur" role="alert">{{ erreur() }}</div>
          }

          <button class="primaire" type="submit" [disabled]="chargement()">
            {{ chargement() ? 'Connexion…' : 'Se connecter' }}
          </button>

          <div class="demo-box">
            <strong>Comptes de démonstration :</strong>
            <div class="demo-actions">
              <button
                class="btn secondaire sm"
                type="button"
                (click)="remplirDemo('ETUDIANT', 'etudiant@uasz.sn', '202201746')"
              >
                Étudiant
              </button>
              <button
                class="btn secondaire sm"
                type="button"
                (click)="remplirDemo('STAFF', 'agent@uasz.sn', 'Agent1234!')"
              >
                Agent
              </button>
              <button
                class="btn secondaire sm"
                type="button"
                (click)="remplirDemo('STAFF', 'admin@uasz.sn', 'Admin1234!')"
              >
                Admin
              </button>
            </div>
          </div>

          <p class="lien">
            <a routerLink="/verifier" style="display: inline-flex; align-items: center; gap: 6px">
              <app-sticker name="loupe" [size]="16" /> Vérifier un document officiel (QR code)
            </a>
          </p>
        </form>
      </section>
    </div>
  `,
})
export class LoginPage {
  private auth = inject(AuthService);

  mode = signal<'ETUDIANT' | 'STAFF'>('ETUDIANT');
  email = '';
  motDePasse = '';
  erreur = signal('');
  chargement = signal(false);

  changerMode(m: 'ETUDIANT' | 'STAFF'): void {
    this.mode.set(m);
    this.erreur.set('');
  }

  remplirDemo(m: 'ETUDIANT' | 'STAFF', email: string, mdp: string): void {
    this.mode.set(m);
    this.email = email;
    this.motDePasse = mdp;
    this.erreur.set('');
  }

  envoyer(): void {
    this.erreur.set('');
    this.chargement.set(true);
    this.auth.connexion(this.email, this.motDePasse).subscribe({
      next: () => this.auth.allerAuTableauDeBord(),
      error: (e: HttpErrorResponse) => {
        this.erreur.set(messageErreur(e));
        this.chargement.set(false);
      },
    });
  }
}
