import { Component, inject, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { DossierService } from './dossier.service';

interface ChatMsg {
  auteur: 'user' | 'bot';
  texte: string;
  meta?: string;
  relais?: boolean;
}

@Component({
  selector: 'app-chatbot-widget',
  standalone: true,
  imports: [FormsModule],
  template: `
    @if (ouvert()) {
      <aside class="chat-win" aria-label="Assistant administratif UASZ">
        <div class="chat-head">
          <div>
            <strong>Assistant UASZ</strong>
            <div style="font-size: 0.74rem; opacity: 0.85">Aide aux démarches · Catalogue validé</div>
          </div>
          <button class="chat-close" type="button" (click)="ouvert.set(false)" aria-label="Fermer">✕</button>
        </div>

        <div class="chat-body">
          @for (m of messages(); track $index) {
            <div [class]="'chat-msg ' + m.auteur">
              <div>{{ m.texte }}</div>
              @if (m.meta) {
                <small class="chat-meta">{{ m.meta }}</small>
              }
            </div>
          }
          @if (chargement()) {
            <div class="chat-msg bot">Réflexion…</div>
          }
        </div>

        @if (suggestions().length > 0) {
          <div class="chat-chips">
            @for (s of suggestions(); track s) {
              <button class="chat-chip" type="button" (click)="envoyer(s)">{{ s }}</button>
            }
          </div>
        }

        <form class="chat-foot" (ngSubmit)="envoyer()">
          <input
            name="chatInput"
            type="text"
            placeholder="Pose une question sur une démarche…"
            [(ngModel)]="saisie"
            autocomplete="off"
          />
          <button class="btn sm" type="submit" [disabled]="chargement() || !saisie.trim()">
            Envoyer
          </button>
        </form>
      </aside>
    }

    <button
      class="chat-fab"
      type="button"
      (click)="ouvert.set(!ouvert())"
      [attr.aria-expanded]="ouvert()"
    >
      {{ ouvert() ? '✕ Fermer' : '💬 Aide UASZ' }}
    </button>
  `,
})
export class ChatbotWidget {
  private service = inject(DossierService);

  ouvert = signal(false);
  chargement = signal(false);
  saisie = '';

  messages = signal<ChatMsg[]>([
    {
      auteur: 'bot',
      texte:
        "Bonjour ! Je peux t'orienter vers la bonne démarche UASZ, te donner les pièces requises ou le temps d'attente au guichet.",
    },
  ]);

  suggestions = signal<string[]>([
    'Attestation de réussite',
    'Pièces pour une bourse',
    'Convention de stage',
    "Temps d'attente guichet",
  ]);

  envoyer(texteRapide?: string): void {
    const q = (texteRapide ?? this.saisie).trim();
    if (!q || this.chargement()) return;
    this.saisie = '';
    this.messages.update((arr) => [...arr, { auteur: 'user', texte: q }]);
    this.chargement.set(true);

    this.service.iaChat(q).subscribe({
      next: (res) => {
        this.chargement.set(false);
        const pct = res.confiance != null ? `Confiance IA : ${Math.round(res.confiance * 100)} %` : '';
        const meta = res.relaisHumain
          ? 'Relais humain recommandé · Scolarité Centrale'
          : [res.serviceCompetent, pct].filter(Boolean).join(' · ');
        this.messages.update((arr) => [
          ...arr,
          { auteur: 'bot', texte: res.reponse, meta: meta || undefined, relais: res.relaisHumain },
        ]);
        if (res.suggestionsRapides?.length) {
          this.suggestions.set(res.suggestionsRapides);
        }
      },
      error: () => {
        this.chargement.set(false);
        this.messages.update((arr) => [
          ...arr,
          {
            auteur: 'bot',
            texte: 'Le service assistant ne répond pas. Vérifie que le backend Spring Boot est lancé.',
          },
        ]);
      },
    });
  }
}
