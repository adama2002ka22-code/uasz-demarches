import { Component, OnInit, inject, signal } from '@angular/core';
import { DatePipe } from '@angular/common';
import { HttpErrorResponse } from '@angular/common/http';
import { RouterLink } from '@angular/router';
import { AuthService, messageErreur } from '../auth.service';
import { DossierService } from '../dossier.service';

@Component({
  selector: 'app-guichet',
  standalone: true,
  imports: [RouterLink, DatePipe],
  template: `
    <header class="topbar">
      <div class="topbar-inner">
        <a class="brand" [routerLink]="retourUrl()">
          <img class="uasz-logo-img sm" src="/images/logo-uasz.png" alt="Logo UASZ" />
          <div>
            <div class="brand-title">Guichet & IoT — UASZ</div>
            <div class="brand-sub">Affluence temps réel et capteurs salle d'archives</div>
          </div>
        </a>
        <div class="topbar-actions">
          <a class="btn topbar-btn" [routerLink]="retourUrl()">← Retour</a>
          <button class="btn topbar-btn" type="button" (click)="charger()">Actualiser</button>
        </div>
      </div>
    </header>

    <main class="page page-narrow">
      @if (erreur()) {
        <div class="erreur" role="alert" style="margin-bottom: 16px">{{ erreur() }}</div>
      }

      @if (etat(); as e) {
        @if (e.simule) {
          <div class="info" style="margin-top: 0; margin-bottom: 18px">
            <span>
              <strong>Mode démonstration :</strong> les mesures capteurs ci-dessous sont
              <strong>simulées</strong> (capteur <code>{{ e.capteur }}</code>, dernière mesure
              {{ e.dateMesure | date: 'HH:mm:ss' }}).
            </span>
          </div>
        }

        <div class="stat-strip">
          <div class="stat-item"><strong>{{ e.personnesEnAttente }}</strong> en attente</div>
          <div class="stat-item"><strong>~{{ e.tempsAttenteEstimeMin }} min</strong> d'attente estimée</div>
          <div class="stat-item"><strong>{{ e.guichetsOuverts }}</strong> guichet(s) ouvert(s)</div>
        </div>

        <div class="stats-grid">
          <section class="bloc">
            <h2>File d'attente Scolarité</h2>
            @if (e.ticketAppele; as t) {
              <div class="succes-box" style="margin-bottom: 14px">
                <span>
                  Ticket en cours : <strong>{{ t.numero }}</strong> → Guichet {{ t.guichet }}
                  ({{ t.etudiantNom }})
                </span>
              </div>
            } @else {
              <p class="discret" style="margin-bottom: 14px">Aucun ticket appelé pour le moment.</p>
            }

            @if (monTicket(); as mt) {
              <div class="note" style="margin-bottom: 14px">
                <span>Ton ticket numérique : <strong>{{ mt.numero }}</strong> ({{ mt.service }})</span>
              </div>
            }

            <div class="decision-actions">
              @if (session) {
                <button class="btn" type="button" [disabled]="action()" (click)="prendreTicket()">
                  + Prendre un ticket numérique
                </button>
              } @else {
                <a class="btn secondaire" routerLink="/login">Se connecter pour prendre un ticket</a>
              }
              @if (estStaff()) {
                <button class="btn succes" type="button" [disabled]="action()" (click)="appelerSuivant()">
                  Appeler le suivant
                </button>
              }
            </div>

            @if (e.ticketsEnAttente?.length > 0) {
              <div style="margin-top: 16px">
                <strong style="font-size: 0.88rem">Tickets en attente ({{ e.ticketsEnAttente.length }}) :</strong>
                <div class="chips-preview">
                  @for (tk of e.ticketsEnAttente; track tk.id) {
                    <span class="chip">{{ tk.numero }} · {{ tk.etudiantNom }}</span>
                  }
                </div>
              </div>
            }
          </section>

          <section class="bloc">
            <div class="bloc-header">
              <h2>Capteurs salle d'archives</h2>
              @if (e.alerteArchives) {
                <span class="badge-retard">Alerte seuil</span>
              } @else {
                <span class="badge ACCEPTE">Conditions normales</span>
              }
            </div>

            <div class="stat-strip" style="margin-bottom: 12px">
              <div class="stat-item"><strong>{{ e.temperatureArchives }} °C</strong> température</div>
              <div class="stat-item"><strong>{{ e.humiditeArchives }} %</strong> humidité</div>
            </div>

            <p class="discret">
              Seuils de protection des archives papier : température ≤ 28 °C et humidité ≤ 65 %.
            </p>

            @if (estStaff()) {
              <div class="decision-actions">
                <button class="btn secondaire sm" type="button" [disabled]="action()" (click)="simuler()">
                  Simuler une nouvelle mesure IoT
                </button>
              </div>
            }
          </section>
        </div>
      } @else if (!erreur()) {
        <p class="vide">Chargement des capteurs…</p>
      }
    </main>
  `,
})
export class GuichetPage implements OnInit {
  private auth = inject(AuthService);
  private service = inject(DossierService);

  session = this.auth.session();
  etat = signal<any>(null);
  monTicket = signal<any>(null);
  erreur = signal('');
  action = signal(false);

  ngOnInit(): void {
    this.charger();
  }

  estStaff(): boolean {
    return this.session?.role === 'AGENT' || this.session?.role === 'ADMIN';
  }

  retourUrl(): string {
    if (this.session?.role === 'ADMIN') return '/admin';
    if (this.session?.role === 'AGENT') return '/agent';
    if (this.session?.role === 'ETUDIANT') return '/etudiant';
    return '/login';
  }

  charger(): void {
    this.erreur.set('');
    this.service.iotEtat().subscribe({
      next: (res) => this.etat.set(res),
      error: (e: HttpErrorResponse) => this.erreur.set(messageErreur(e)),
    });
  }

  prendreTicket(): void {
    this.action.set(true);
    this.service.iotPrendreTicket('Scolarité Centrale').subscribe({
      next: (tk) => {
        this.monTicket.set(tk);
        this.action.set(false);
        this.charger();
      },
      error: (e: HttpErrorResponse) => {
        this.erreur.set(messageErreur(e));
        this.action.set(false);
      },
    });
  }

  appelerSuivant(): void {
    this.action.set(true);
    this.service.iotAppelerSuivant().subscribe({
      next: (res) => {
        this.etat.set(res);
        this.action.set(false);
      },
      error: (e: HttpErrorResponse) => {
        this.erreur.set(messageErreur(e));
        this.action.set(false);
      },
    });
  }

  simuler(): void {
    this.action.set(true);
    this.service.iotSimuler().subscribe({
      next: (res) => {
        this.etat.set(res);
        this.action.set(false);
      },
      error: (e: HttpErrorResponse) => {
        this.erreur.set(messageErreur(e));
        this.action.set(false);
      },
    });
  }
}
