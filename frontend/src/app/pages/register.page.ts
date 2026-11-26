import { Component, inject, signal } from '@angular/core';
import { HttpErrorResponse } from '@angular/common/http';
import { FormsModule } from '@angular/forms';
import { RouterLink } from '@angular/router';
import { AuthService, messageErreur } from '../auth.service';

@Component({
  selector: 'app-register',
  standalone: true,
  imports: [FormsModule, RouterLink],
  template: `
    <div class="centre">
      <form class="carte" (ngSubmit)="envoyer()">
        <span class="auth-badge">UASZ · Inscription étudiant</span>
        <h1>Créer un compte</h1>
        <p class="sous-titre">Dépose et suis tes démarches administratives en ligne</p>

        <label for="nom">Nom complet</label>
        <input
          id="nom"
          name="nom"
          type="text"
          placeholder="Ex. Aminata Ka"
          [(ngModel)]="nom"
          required
          autocomplete="name"
        />

        <label for="email">Adresse e-mail</label>
        <input
          id="email"
          name="email"
          type="email"
          placeholder="etudiant@uasz.sn"
          [(ngModel)]="email"
          required
          autocomplete="username"
        />

        <label for="mdp">Mot de passe (8 caractères minimum)</label>
        <input
          id="mdp"
          name="motDePasse"
          type="password"
          placeholder="Au moins 8 caractères"
          [(ngModel)]="motDePasse"
          required
          minlength="8"
          autocomplete="new-password"
        />

        @if (erreur()) {
          <div class="erreur" role="alert">{{ erreur() }}</div>
        }

        <button class="primaire" type="submit" [disabled]="chargement()">
          {{ chargement() ? 'Création du compte…' : "S'inscrire et continuer" }}
        </button>

        <p class="lien">Déjà inscrit ? <a routerLink="/login">Se connecter</a></p>
      </form>
    </div>
  `,
})
export class RegisterPage {
  private auth = inject(AuthService);

  nom = '';
  email = '';
  motDePasse = '';
  erreur = signal('');
  chargement = signal(false);

  envoyer(): void {
    this.erreur.set('');
    this.chargement.set(true);
    this.auth.inscription(this.nom, this.email, this.motDePasse).subscribe({
      next: () => this.auth.allerAuTableauDeBord(),
      error: (e: HttpErrorResponse) => {
        this.erreur.set(e.status === 409 ? 'Cet e-mail est déjà utilisé.' : messageErreur(e));
        this.chargement.set(false);
      },
    });
  }
}
