import { Component, NgZone, OnInit, inject, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { Router, RouterLink } from '@angular/router';
import { AuthService } from '../auth.service';
import { DossierService } from '../dossier.service';
import { libelleStatut } from '../dossier.models';
import { ThemeService } from '../theme.service';
import { UaszSticker } from '../uasz-sticker.component';

interface ChatMsg {
  auteur: 'user' | 'bot';
  texte: string;
  meta?: string;
  actionDemarche?: { code: string; label: string };
}

@Component({
  selector: 'app-assistant',
  standalone: true,
  imports: [FormsModule, RouterLink, UaszSticker],
  template: `
    <div class="assistant-shell">
      <header class="topbar">
        <div class="topbar-inner">
          <a class="brand" routerLink="/">
            <img class="uasz-logo-img sm" src="/images/logo-uasz.png" alt="Logo UASZ" />
            <div>
              <div class="brand-title inline-sticker"><app-sticker name="ia" [size]="18" /> Assane · Aide UASZ</div>
              <div class="brand-sub">Assistant virtuel officiel · Texte & Vocal</div>
            </div>
          </a>
          <div class="topbar-actions">
            <button class="btn topbar-btn" type="button" (click)="theme.basculer()">
              <app-sticker [name]="theme.sombre() ? 'soleil' : 'lune'" [size]="15" />
              <span>{{ theme.sombre() ? 'Clair' : 'Sombre' }}</span>
            </button>
            <button class="btn topbar-btn" type="button" (click)="basculerLectureVocale()">
              <app-sticker [name]="voixActive() ? 'son_on' : 'son_off'" [size]="15" />
              <span>{{ voixActive() ? 'Voix ON' : 'Voix OFF' }}</span>
            </button>
            <button class="btn topbar-btn" type="button" (click)="nouvelleConversation()">
              ↻ Nouveau chat
            </button>
            @if (auth.session(); as s) {
              <a class="btn topbar-btn" [routerLink]="s.role === 'ADMIN' ? '/admin' : s.role === 'AGENT' ? '/agent' : '/etudiant'">
                ← Mon espace
              </a>
            } @else {
              <a class="btn topbar-btn" routerLink="/">← Accueil</a>
            }
          </div>
        </div>
      </header>

      <main class="assistant-layout">
        <aside class="bloc assistant-topics">
          <h2>Thèmes rapides UASZ</h2>
          <p class="discret">Clique sur une question ou discute librement avec Assane :</p>

          <div class="assistant-topic-group">
            <small class="discret"><strong>Démarches administratives</strong></small>
            <div class="assistant-topic-list">
              <button class="chip chip-sticker" type="button" (click)="envoyer('Entamer une démarche')"><app-sticker name="fusee" [size]="14" /> Entamer une démarche</button>
              <button class="chip chip-sticker" type="button" (click)="envoyer('Certificat de scolarité')"><app-sticker name="certificat" [size]="14" /> Certificat de scolarité</button>
              <button class="chip chip-sticker" type="button" (click)="envoyer('Attestation de réussite')"><app-sticker name="attestation" [size]="14" /> Attestation de réussite</button>
              <button class="chip chip-sticker" type="button" (click)="envoyer('Relevé de notes')"><app-sticker name="releve" [size]="14" /> Relevé de notes</button>
              <button class="chip chip-sticker" type="button" (click)="envoyer('Demande de bourse')"><app-sticker name="bourse" [size]="14" /> Demande de bourse</button>
              <button class="chip chip-sticker" type="button" (click)="envoyer('Aide sociale')"><app-sticker name="aide_sociale" [size]="14" /> Aide sociale</button>
              <button class="chip chip-sticker" type="button" (click)="envoyer('Convention de stage')"><app-sticker name="stage" [size]="14" /> Convention de stage</button>
              <button class="chip chip-sticker" type="button" (click)="envoyer('Réclamation de note')"><app-sticker name="reclamation" [size]="14" /> Réclamation de note</button>
            </div>
          </div>

          <div class="assistant-topic-group">
            <small class="discret"><strong>Vie étudiante & Campus</strong></small>
            <div class="assistant-topic-list">
              <button class="chip chip-sticker" type="button" (click)="envoyer('Comment valider mon semestre et mes crédits ?')"><app-sticker name="lmd" [size]="14" /> Validation LMD & crédits</button>
              <button class="chip chip-sticker" type="button" (click)="envoyer('Examens et rattrapages')"><app-sticker name="examen" [size]="14" /> Examens & rattrapages</button>
              <button class="chip chip-sticker" type="button" (click)="envoyer('CROUS et restauration')"><app-sticker name="crous" [size]="14" /> CROUS & resto</button>
              <button class="chip chip-sticker" type="button" (click)="envoyer('Bibliothèque universitaire')"><app-sticker name="bu" [size]="14" /> Bibliothèque (BU)</button>
              <button class="chip chip-sticker" type="button" (click)="envoyer('Les 4 UFR de l\\'UASZ')"><app-sticker name="campus" [size]="14" /> Les 4 UFR</button>
              <button class="chip chip-sticker" type="button" (click)="envoyer('Contacter mes profs')"><app-sticker name="profs" [size]="14" /> Annuaire des profs</button>
              <button class="chip chip-sticker" type="button" (click)="envoyer('Horaires des services')"><app-sticker name="delai" [size]="14" /> Horaires & bureaux</button>
              <button class="chip chip-sticker" type="button" (click)="envoyer('Wi-Fi campus et connexion')"><app-sticker name="wifi" [size]="14" /> Wi-Fi & compte</button>
            </div>
          </div>

          @if (auth.session()) {
            <div class="assistant-topic-group">
              <small class="discret"><strong>Mon compte connecté</strong></small>
              <div class="assistant-topic-list">
                <button class="chip chip-sticker" type="button" (click)="envoyer('Mes notifications')"><app-sticker name="notif" [size]="14" /> Mes notifications</button>
                @if (auth.session()?.role === 'ETUDIANT') {
                  <button class="chip chip-sticker" type="button" (click)="envoyer('Mes dossiers')"><app-sticker name="dossier" [size]="14" /> Suivi de mes dossiers</button>
                }
              </div>
            </div>
          }
        </aside>

        <section class="bloc assistant-chat-card">
          <div class="assistant-chat-log" role="log" aria-live="polite">
            @for (m of messages(); track $index) {
              <div [class]="'chat-msg ' + m.auteur">
                <div>{{ m.texte }}</div>
                @if (m.actionDemarche; as act) {
                  <button
                    class="btn sm"
                    style="margin-top: 10px"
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
              name="assistantInput"
              type="text"
              placeholder="Pose n'importe quelle question (démarches, examens, bourses, UFR, campus)…"
              [(ngModel)]="saisie"
              autocomplete="off"
            />
            <button class="btn sm" type="submit" [disabled]="chargement() || !saisie.trim()">
              Envoyer
            </button>
          </form>
          <div class="chat-disclaimer">
            Assane IA · Même moteur et thème Émeraude & Or que votre portail UASZ — ne remplace pas la décision d'un agent.
          </div>
        </section>
      </main>
    </div>
  `,
})
export class AssistantPage implements OnInit {
  private service = inject(DossierService);
  auth = inject(AuthService);
  theme = inject(ThemeService);
  private router = inject(Router);
  private zone = inject(NgZone);

  readonly vocalSupporte =
    typeof window !== 'undefined' &&
    !!((window as any).SpeechRecognition || (window as any).webkitSpeechRecognition);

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
        "Bonjour ! 😊 Je suis Assane, ton assistant virtuel complet de l'UASZ.\nTu peux discuter avec moi comme avec un conseiller : démarches, examens, crédits LMD, bourses, CROUS, BU, profs ou vie de campus !",
    },
  ]);

  suggestions = signal<string[]>([
    'Entamer une démarche',
    'Tu sais lire ?',
    'Examens et rattrapages',
    'Les 4 UFR de l\'UASZ',
  ]);

  ngOnInit(): void {}

  nouvelleConversation(): void {
    this.stopperVoix();
    this.derniereDemarche.set(null);
    this.messages.set([
      {
        auteur: 'bot',
        texte: "Nouvelle conversation démarrée ! 😊 Dis-moi tout, comment puis-je t'aider aujourd'hui à l'UASZ ?",
      },
    ]);
    this.suggestions.set([
      'Entamer une démarche',
      'Certificat de scolarité',
      'CROUS & resto',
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
    const propre = texte.replace(/[📌📋🏛️👨‍🏫🏢🎓🔐🤖📄🎫⚖️⚡💻📍🚀📚🪪💳📅🍽️📶🔄🔑🏥😊🌟💪✨•👉⚠️🔔📂📝👀🗣️🌴📐⏱️]/g, '');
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

    if (norm.includes('notification') || norm.includes('alerte')) {
      if (!session) {
        this.ajouterReponseBot('🔐 Connecte-toi d’abord à ton espace UASZ pour consulter tes notifications personnelles.', 'Confidentialité CDP');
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
          const lignes = liste.slice(0, 5).map((n) => `• ${n.lue ? '' : '🆕 '}${n.titre} : ${n.message}`).join('\n');
          this.suggestions.set(['Mes dossiers', 'Entamer une démarche', 'Merci !']);
          this.ajouterReponseBot(`🔔 Tu as ${res.nonLues} notification(s) non lue(s) (${liste.length} au total) :\n\n${lignes}`, 'Notifications en direct');
        },
        error: () => {
          this.chargement.set(false);
          this.ajouterReponseBot('Impossible de charger tes notifications pour le moment.');
        },
      });
      return;
    }

    if (
      (norm.includes('mes dossier') || norm.includes('mon dossier') || norm.includes('mes demande') || norm.includes('ou en est')) &&
      session?.role === 'ETUDIANT'
    ) {
      this.chargement.set(true);
      this.service.mesDossiers().subscribe({
        next: (list) => {
          this.chargement.set(false);
          if (list.length === 0) {
            this.ajouterReponseBot('📂 Tu n’as pas encore déposé de dossier.', 'Suivi en direct', {
              code: 'NOUVEAU',
              label: '📝 Ouvrir « Nouvelle démarche »',
            });
            return;
          }
          const lignes = list.slice(0, 6).map((d) => `• #${d.id} ${d.libelleDemande} — ${libelleStatut(d.statut)} (est. ~${d.delaiEstimeJours} j)`).join('\n');
          this.suggestions.set(['Mes notifications', 'Entamer une démarche', 'Merci !']);
          this.ajouterReponseBot(`📂 Voici le statut en direct de tes ${list.length} dossier(s) :\n\n${lignes}`, 'Suivi en direct');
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
          action = { code: 'NOUVEAU', label: '📝 Ouvrir « Nouvelle démarche »' };
        }
        this.ajouterReponseBot(res.reponse, meta || undefined, action);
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
      this.router.navigate(['/login']);
      return;
    }
    this.router.navigate(['/etudiant'], {
      queryParams: code === 'NOUVEAU' ? { vue: 'NOUVEAU', t: Date.now() } : { demarche: code, t: Date.now() },
    });
  }

  private ajouterReponseBot(
    texte: string,
    meta?: string,
    actionDemarche?: { code: string; label: string }
  ): void {
    this.messages.update((arr) => [...arr, { auteur: 'bot', texte, meta, actionDemarche }]);
    this.parler(texte);
  }
}
