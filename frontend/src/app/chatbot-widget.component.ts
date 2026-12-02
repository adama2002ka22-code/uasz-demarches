import { Component, NgZone, inject, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { Router, RouterLink } from '@angular/router';
import { AuthService } from './auth.service';
import { DossierService } from './dossier.service';
import { libelleStatut } from './dossier.models';
import { UaszSticker } from './uasz-sticker.component';

interface ChatMsg {
  auteur: 'user' | 'bot';
  texte: string;
  meta?: string;
  relais?: boolean;
  actionDemarche?: { code: string; label: string };
}

@Component({
  selector: 'app-chatbot-widget',
  standalone: true,
  imports: [FormsModule, RouterLink, UaszSticker],
  template: `
    @if (!surPageAssistant()) {
    @if (ouvert()) {
      <aside class="chat-win" aria-label="Assane — Assistant virtuel UASZ">
        <div class="chat-head">
          <div>
            <strong class="inline-sticker"><app-sticker name="ia" [size]="16" /> Assane · Assistant UASZ</strong>
            <div style="font-size: 0.72rem; opacity: 0.86">Texte & Vocal · Catalogue officiel</div>
          </div>
          <div class="chat-head-actions">
            <button
              class="chat-icon-btn"
              type="button"
              (click)="basculerLectureVocale()"
              [title]="voixActive() ? 'Couper la voix' : 'Lire les réponses à voix haute'"
              [attr.aria-label]="voixActive() ? 'Couper la voix' : 'Activer la voix'"
            >
              <app-sticker [name]="voixActive() ? 'son_on' : 'son_off'" [size]="16" />
            </button>
            <button
              class="chat-icon-btn"
              type="button"
              (click)="nouvelleConversation()"
              title="Nouvelle conversation"
              aria-label="Nouvelle conversation"
            >
              ↻
            </button>
            <a
              class="chat-icon-btn"
              routerLink="/assistant"
              (click)="fermer()"
              title="Ouvrir Assane · Aide UASZ en plein écran"
              aria-label="Ouvrir l'assistant en plein écran"
            >
              ↗
            </a>
            <button class="chat-close" type="button" (click)="fermer()" aria-label="Fermer">✕</button>
          </div>
        </div>

        <div class="chat-body" role="log" aria-live="polite">
          @for (m of messages(); track $index) {
            <div [class]="'chat-msg ' + m.auteur">
              <div>{{ m.texte }}</div>
              @if (m.actionDemarche; as act) {
                <button
                  class="btn sm"
                  style="margin-top: 8px; width: 100%"
                  type="button"
                  (click)="ouvrirFormulaireDemarche(act.code)"
                >
                  {{ act.label }}
                </button>
              }
              @if (m.meta) {
                <small class="chat-meta">{{ m.meta }}</small>
              }
            </div>
          }
          @if (chargement()) {
            <div class="chat-msg bot">Réflexion…</div>
          }
          @if (ecouteEnCours()) {
            <div class="chat-msg user" style="opacity: 0.85">🎤 Écoute en cours… parlez en français</div>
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
          @if (vocalSupporte) {
            <button
              class="chat-mic-btn"
              [class.ecoute]="ecouteEnCours()"
              type="button"
              (click)="basculerMicro()"
              [title]="ecouteEnCours() ? 'Arrêter le micro' : 'Parler au micro (vocal)'"
              aria-label="Dicter un message vocal"
            >
              <app-sticker [name]="ecouteEnCours() ? 'stop' : 'mic'" [size]="18" />
            </button>
          }
          <input
            name="chatInput"
            type="text"
            placeholder="Écris ou dicte ta question…"
            [(ngModel)]="saisie"
            autocomplete="off"
          />
          <button class="btn sm" type="submit" [disabled]="chargement() || !saisie.trim()">
            Envoyer
          </button>
        </form>
        <div class="chat-disclaimer">
          Assistant automatique : ne remplace pas la décision d'un agent.
        </div>
      </aside>
    }

    <button
      class="chat-fab inline-sticker"
      type="button"
      (click)="ouvert.set(!ouvert())"
      [attr.aria-expanded]="ouvert()"
    >
      @if (ouvert()) {
        <span>✕ Fermer</span>
      } @else {
        <app-sticker name="chat" [size]="18" />
        <span>Assane IA</span>
      }
    </button>
    }
  `,
})
export class ChatbotWidget {
  private service = inject(DossierService);
  private auth = inject(AuthService);
  private router = inject(Router);
  private zone = inject(NgZone);

  surPageAssistant(): boolean {
    return this.router.url.startsWith('/assistant');
  }
  readonly vocalSupporte =
    typeof window !== 'undefined' &&
    !!((window as any).SpeechRecognition || (window as any).webkitSpeechRecognition);

  ouvert = signal(false);
  chargement = signal(false);
  ecouteEnCours = signal(false);
  voixActive = signal(false);
  derniereDemarche = signal<string | null>(null);
  saisie = '';

  private recognition: any = null;

  messages = signal<ChatMsg[]>([
    {
      auteur: 'bot',
      texte:
        "Bonjour ! 😊 Je suis Assane, ton assistant virtuel à l'UASZ.\nTu peux m'écrire ou utiliser le micro (🎤) pour poser tes questions sur les démarches, les 4 UFR ou les services.",
    },
  ]);

  suggestions = signal<string[]>([
    'Certificat de scolarité',
    'Demande de bourse',
    "Les 4 UFR de l'UASZ",
    'Contacter mes profs',
  ]);

  fermer(): void {
    this.arreterMicro();
    this.stopperVoix();
    this.ouvert.set(false);
  }

  nouvelleConversation(): void {
    this.stopperVoix();
    this.derniereDemarche.set(null);
    this.messages.set([
      {
        auteur: 'bot',
        texte:
          "Nouvelle conversation démarrée ! 😊 Comment puis-je t'aider aujourd'hui à l'UASZ ?",
      },
    ]);
    this.suggestions.set([
      'Certificat de scolarité',
      'Demande de bourse',
      "Les 4 UFR de l'UASZ",
      'Contacter mes profs',
    ]);
  }

  basculerLectureVocale(): void {
    const next = !this.voixActive();
    this.voixActive.set(next);
    if (!next) this.stopperVoix();
  }

  basculerMicro(): void {
    if (this.ecouteEnCours()) {
      this.arreterMicro();
      return;
    }
    const SpeechRec = (window as any).SpeechRecognition || (window as any).webkitSpeechRecognition;
    if (!SpeechRec) return;

    this.stopperVoix();
    this.recognition = new SpeechRec();
    this.recognition.lang = 'fr-FR';
    this.recognition.interimResults = false;
    this.recognition.maxAlternatives = 1;

    this.recognition.onstart = () => this.zone.run(() => this.ecouteEnCours.set(true));
    this.recognition.onresult = (event: any) => {
      const transcript = event?.results?.[0]?.[0]?.transcript?.trim();
      this.zone.run(() => {
        this.ecouteEnCours.set(false);
        if (transcript) {
          this.voixActive.set(true);
          this.envoyer(transcript);
        }
      });
    };
    this.recognition.onerror = () => this.zone.run(() => this.ecouteEnCours.set(false));
    this.recognition.onend = () => this.zone.run(() => this.ecouteEnCours.set(false));

    try {
      this.recognition.start();
    } catch {
      this.ecouteEnCours.set(false);
    }
  }

  private arreterMicro(): void {
    if (this.recognition) {
      try {
        this.recognition.stop();
      } catch {
        // ignore
      }
      this.recognition = null;
    }
    this.ecouteEnCours.set(false);
  }

  private parler(texte: string): void {
    if (!this.voixActive() || typeof window === 'undefined' || !('speechSynthesis' in window)) return;
    this.stopperVoix();
    const propre = texte.replace(/[📌📋🏛️👨‍🏫🏢🎓🔐🤖📄🎫⚖️⚡💻📍🚀📚🪪💳📅🍽️📶🔄🔑🏥😊🌟💪✨•👉⚠️]/g, '');
    const utter = new SpeechSynthesisUtterance(propre);
    utter.lang = 'fr-FR';
    utter.rate = 1.02;
    window.speechSynthesis.speak(utter);
  }

  private stopperVoix(): void {
    if (typeof window !== 'undefined' && 'speechSynthesis' in window) {
      window.speechSynthesis.cancel();
    }
  }

  envoyer(texteRapide?: string): void {
    const q = (texteRapide ?? this.saisie).trim();
    if (!q || this.chargement()) return;
    this.saisie = '';
    this.messages.update((arr) => [...arr, { auteur: 'user', texte: q }]);

    const norm = q.toLowerCase().normalize('NFD').replace(/[\u0300-\u036f]/g, '');
    const session = this.auth.session();

    // Accès contextuel direct aux notifications depuis n'importe quelle page (Guichet, Annuaire, etc.)
    if (norm.includes('notification') || norm.includes('alerte')) {
      if (!session) {
        const rep = '🔐 Connecte-toi d’abord à ton espace UASZ pour consulter tes notifications personnelles.';
        this.ajouterReponseBot(rep, 'Confidentialité CDP');
        return;
      }
      this.chargement.set(true);
      this.service.notifications().subscribe({
        next: (res) => {
          this.chargement.set(false);
          const liste = res.items ?? [];
          if (liste.length === 0) {
            this.ajouterReponseBot('🔔 Aucune notification pour le moment.', 'Notifications en direct');
            return;
          }
          const lignes = liste
            .slice(0, 4)
            .map((n) => `• ${n.lue ? '' : '🆕 '}${n.titre} : ${n.message}`)
            .join('\n');
          const rep = `🔔 Tu as ${res.nonLues} notification(s) non lue(s) (${liste.length} au total) :\n\n${lignes}`;
          this.suggestions.set(['Mes dossiers', 'Certificat de scolarité', 'Merci !']);
          this.ajouterReponseBot(rep, 'Notifications en direct');
        },
        error: () => {
          this.chargement.set(false);
          this.ajouterReponseBot('Impossible de charger tes notifications pour le moment.');
        },
      });
      return;
    }

    // Accès contextuel direct au suivi de ses dossiers depuis n'importe quelle page
    if (
      (norm.includes('mes dossier') || norm.includes('mon dossier') || norm.includes('mes demande') || norm.includes('ou en est')) &&
      session?.role === 'ETUDIANT'
    ) {
      this.chargement.set(true);
      this.service.mesDossiers().subscribe({
        next: (list) => {
          this.chargement.set(false);
          if (list.length === 0) {
            this.ajouterReponseBot('📂 Tu n’as pas encore déposé de dossier. Clique sur « + Nouvelle démarche » pour commencer !', 'Suivi en direct');
            return;
          }
          const lignes = list
            .slice(0, 5)
            .map((d) => `• #${d.id} ${d.libelleDemande} — ${libelleStatut(d.statut)}`)
            .join('\n');
          const rep = `📂 Voici le statut en direct de tes ${list.length} dossier(s) :\n\n${lignes}`;
          this.suggestions.set(['Mes notifications', 'Temps d\'attente guichet', 'Merci !']);
          this.ajouterReponseBot(rep, 'Suivi en direct');
        },
        error: () => {
          this.chargement.set(false);
          this.ajouterReponseBot('Impossible de récupérer tes dossiers pour le moment.');
        },
      });
      return;
    }

    this.chargement.set(true);
    this.service.iaChat(q, this.derniereDemarche()).subscribe({
      next: (res) => {
        this.chargement.set(false);
        if (res.suggestionDemarche) {
          this.derniereDemarche.set(res.suggestionDemarche);
        }
        const pct = res.confiance != null ? `Confiance IA : ${Math.round(res.confiance * 100)} %` : '';
        const meta = res.relaisHumain
          ? 'Relais humain recommandé · Scolarité Centrale'
          : [res.serviceCompetent, pct].filter(Boolean).join(' · ');
        if (res.suggestionsRapides?.length) {
          this.suggestions.set(res.suggestionsRapides);
        }
        let action: { code: string; label: string } | undefined;
        if (res.suggestionDemarche) {
          action = {
            code: res.suggestionDemarche,
            label: `📝 Ouvrir le formulaire : ${res.libelleDemarche || res.suggestionDemarche}`,
          };
        } else if (norm.includes('entamer') || norm.includes('nouvelle demarche') || norm.includes('commencer')) {
          action = {
            code: 'NOUVEAU',
            label: '📝 Ouvrir « Nouvelle démarche »',
          };
        }
        this.ajouterReponseBot(res.reponse, meta || undefined, res.relaisHumain, action);
      },
      error: () => {
        this.chargement.set(false);
        this.ajouterReponseBot('Le service assistant ne répond pas pour le moment. Réessaie dans quelques secondes.');
      },
    });
  }

  ouvrirFormulaireDemarche(code: string): void {
    const s = this.auth.session();
    if (!s || s.role !== 'ETUDIANT') {
      this.ouvert.set(false);
      this.router.navigate(['/login']);
      return;
    }
    this.ouvert.set(false);
    this.router.navigate(['/etudiant'], {
      queryParams: code === 'NOUVEAU' ? { vue: 'NOUVEAU', t: Date.now() } : { demarche: code, t: Date.now() },
    });
  }

  private ajouterReponseBot(
    texte: string,
    meta?: string,
    relais = false,
    actionDemarche?: { code: string; label: string }
  ): void {
    this.messages.update((arr) => [...arr, { auteur: 'bot', texte, meta, relais, actionDemarche }]);
    this.parler(texte);
  }
}
