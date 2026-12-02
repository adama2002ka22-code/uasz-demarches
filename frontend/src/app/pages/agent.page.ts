import { Component, OnInit, computed, inject, signal } from '@angular/core';
import { DatePipe } from '@angular/common';
import { HttpErrorResponse } from '@angular/common/http';
import { FormsModule } from '@angular/forms';
import { RouterLink } from '@angular/router';
import { forkJoin } from 'rxjs';
import { AuthService, messageErreur } from '../auth.service';
import { DossierService } from '../dossier.service';
import {
  Dossier,
  NotificationDto,
  STATUTS_LISTE,
  Statut,
  libellePiece,
  libelleStatut,
  nomAffiche,
} from '../dossier.models';
import { UaszSticker } from '../uasz-sticker.component';

@Component({
  selector: 'app-agent',
  standalone: true,
  imports: [FormsModule, DatePipe, RouterLink, UaszSticker],
  template: `
    <header class="topbar">
      <div class="topbar-inner">
        <a class="brand" routerLink="/">
          <img class="uasz-logo-img sm" src="/images/logo-uasz.png" alt="Logo UASZ" />
          <div>
            <div class="brand-title">Espace Agent — UASZ</div>
            <div class="brand-sub">{{ session?.nom }}</div>
          </div>
        </a>
        <div class="topbar-actions">
          <button class="btn topbar-btn" type="button" (click)="ouvrirNotifs.set(!ouvrirNotifs())">
            <app-sticker name="notif" [size]="16" /> Notifications
            @if (nonLues() > 0) {
              <span class="notif-badge">{{ nonLues() }}</span>
            }
          </button>
          @if (session?.role === 'ADMIN') {
            <a class="btn topbar-btn" routerLink="/admin">Administration</a>
          }
          <a class="btn topbar-btn" routerLink="/guichet">Guichet & IoT</a>
          <button class="btn topbar-btn" type="button" (click)="auth.deconnexion()">Déconnexion</button>
        </div>
      </div>
    </header>

    <main class="page">
      @if (ouvrirNotifs()) {
        <section class="notif-panel">
          <div class="bloc-header" style="margin-bottom: 6px">
            <h2>Notifications ({{ nonLues() }})</h2>
            <div class="dossier-actions">
              @if (nonLues() > 0) {
                <button class="btn secondaire sm" type="button" (click)="toutLire()">Tout lire</button>
              }
              <button class="btn secondaire sm" type="button" (click)="ouvrirNotifs.set(false)">Fermer</button>
            </div>
          </div>
          @if (notifications().length === 0) {
            <p class="vide">Aucune notification.</p>
          } @else {
            <ul class="notif-list">
              @for (n of notifications(); track n.id) {
                <li class="notif-item" [class.non-lue]="!n.lue">
                  <div>
                    <strong>{{ n.titre }}</strong>
                    <div class="discret">{{ n.message }}</div>
                  </div>
                  <small class="discret">{{ n.dateCreation | date: 'dd/MM HH:mm' }}</small>
                </li>
              }
            </ul>
          }
        </section>
      }

      <div class="page-header">
        <h1>Traitement des dossiers</h1>
        <button class="btn secondaire sm" type="button" (click)="chargerTout()">Actualiser</button>
      </div>

      @if (erreur()) {
        <div class="erreur" role="alert" style="margin-bottom: 16px">{{ erreur() }}</div>
      }
      @if (message()) {
        <div class="succes-box" style="margin-bottom: 16px">{{ message() }}</div>
      }

      <div class="tabs">
        @for (s of statuts; track s) {
          <button
            class="tab-btn"
            [class.actif]="statutActif() === s"
            type="button"
            (click)="choisirStatut(s)"
          >
            {{ libelleStatut(s) }}
            <span class="tab-count">{{ compteurs()[s] }}</span>
          </button>
        }
      </div>

      <div class="agent-grid">
        <section class="bloc" style="padding: 14px">
          <input
            type="search"
            style="margin-bottom: 10px"
            placeholder="Rechercher étudiant, carte ou démarche…"
            [ngModel]="recherche()"
            (ngModelChange)="recherche.set($event)"
          />

          @if (chargement()) {
            <p class="vide">Chargement…</p>
          } @else if (dossiersFiltres().length === 0) {
            <p class="vide">Aucun dossier ici.</p>
          } @else {
            <div>
              @for (d of dossiersFiltres(); track d.id) {
                <div
                  class="dossier-row"
                  [class.selectionne]="selection()?.id === d.id"
                  style="cursor: pointer"
                  (click)="selectionner(d)"
                >
                  <div>
                    <strong>#{{ d.id }} · {{ d.libelleDemande }}</strong>
                    <div class="discret">
                      {{ d.etudiantNom }}
                      @if (d.etudiantMatricule) {
                        ({{ d.etudiantMatricule }})
                      }
                    </div>
                  </div>
                  <div style="display: flex; gap: 6px; align-items: center; flex-wrap: wrap">
                    @if (d.anomalieDetectee) {
                      <span class="badge-anomalie inline-sticker"><app-sticker name="alerte" [size]="14" /> Alerte {{ d.scoreAnomalie }}</span>
                    }
                    @if (d.enRetard) {
                      <span class="badge-retard">Retard</span>
                    }
                  </div>
                </div>
              }
            </div>
          }
        </section>

        <section class="bloc">
          @if (selection(); as d) {
            <div class="bloc-header">
              <div>
                <h2>#{{ d.id }} · {{ d.libelleDemande }}</h2>
                <p class="discret">
                  <strong>{{ d.etudiantNom }}</strong>
                  @if (d.etudiantMatricule) {
                    · Carte {{ d.etudiantMatricule }}
                  }
                  @if (d.etudiantFiliere) {
                    · {{ d.etudiantFiliere }}
                  }
                  @if (d.statut !== 'ACCEPTE' && d.statut !== 'REFUSE') {
                    · <span class="inline-sticker"><app-sticker name="delai" [size]="14" /> Délai estimé IA : ~{{ d.delaiEstimeJours }} j</span>
                  }
                </p>
              </div>
              <span [class]="'badge ' + d.statut">{{ libelleStatut(d.statut) }}</span>
            </div>

            @if (d.anomalieDetectee) {
              <div class="note" style="margin-bottom: 12px">
                <span>
                  <strong class="inline-sticker"><app-sticker name="alerte" [size]="15" /> Signalement IA (score {{ d.scoreAnomalie }}/100) :</strong>
                  {{ d.motifAnomalie }} — Vérification attentive recommandée avant décision.
                </span>
              </div>
            }

            @if (d.commentaireEtudiant) {
              <div class="info" style="margin-bottom: 12px">
                <span><strong>Note étudiant :</strong> {{ d.commentaireEtudiant }}</span>
              </div>
            }

            @if (d.recoursMotif) {
              <div class="note" style="margin-bottom: 12px">
                <span><strong>Recours :</strong> {{ d.recoursMotif }}</span>
              </div>
            }

            <h3 style="font-size: 0.94rem; margin: 14px 0 8px">Pièces ({{ d.pieces.length }})</h3>
            @if (d.pieces.length === 0) {
              <p class="vide">Aucune pièce jointe.</p>
            } @else {
              <ul class="pieces">
                @for (p of d.pieces; track p.id) {
                  <li>
                    <div>
                      <strong>{{ libellePiece(p.typePiece) }}</strong>
                      <span class="ok">{{ nomAffiche(p.nomFichier) }}</span>
                    </div>
                    <button
                      class="btn secondaire sm"
                      type="button"
                      [disabled]="pieceEnCours() === p.id"
                      (click)="ouvrirPiece(d.id, p.id, p.nomFichier)"
                    >
                      Voir
                    </button>
                  </li>
                }
              </ul>
            }

            @if (d.statut === 'EN_EXAMEN') {
              <div style="margin-top: 16px; padding-top: 14px; border-top: 1px solid var(--bord)">
                <label for="motif" style="margin-top: 0">Motif / observation</label>
                <textarea
                  id="motif"
                  name="motif"
                  placeholder="Obligatoire en cas de refus ou demande de complément…"
                  [(ngModel)]="motif"
                ></textarea>

                @if (erreurDecision()) {
                  <div class="erreur" role="alert">{{ erreurDecision() }}</div>
                }

                <div class="decision-actions">
                  <button class="btn succes" type="button" [disabled]="traitement()" (click)="decider(d, 'ACCEPTE')">
                    ✓ Valider
                  </button>
                  <button class="btn alerte" type="button" [disabled]="traitement()" (click)="decider(d, 'A_COMPLETER')">
                    Complément
                  </button>
                  <button class="btn danger" type="button" [disabled]="traitement()" (click)="decider(d, 'REFUSE')">
                    Refuser
                  </button>
                </div>
              </div>
            } @else if (d.motifDecision) {
              <div class="info" style="margin-top: 14px">
                <span><strong>Décision :</strong> {{ d.motifDecision }}</span>
              </div>
            }

            <details style="margin-top: 18px; padding-top: 12px; border-top: 1px solid var(--bord)">
              <summary style="cursor: pointer; font-size: 0.88rem; font-weight: 600; color: var(--principal)">
                PDF officiel et historique ({{ d.historique.length }})
              </summary>
              <div class="decision-actions" style="margin-bottom: 12px">
                <button class="btn secondaire sm" type="button" (click)="telechargerPdf(d)">↓ PDF officiel</button>
                @if (d.codeVerification) {
                  <a class="btn secondaire sm" [routerLink]="['/verifier', d.codeVerification]">
                    QR {{ d.codeVerification }}
                  </a>
                }
              </div>
              <ul class="histo">
                @for (h of d.historique; track $index) {
                  <li>
                    <strong>{{ h.date | date: 'dd/MM HH:mm' }}</strong> — {{ libelleStatut(h.nouveauStatut) }}
                    @if (h.auteur) {
                      <span class="discret"> ({{ h.auteur }})</span>
                    }
                  </li>
                }
              </ul>
            </details>
          } @else {
            <p class="vide">Sélectionne un dossier dans la liste.</p>
          }
        </section>
      </div>
    </main>
  `,
})
export class AgentPage implements OnInit {
  auth = inject(AuthService);
  private service = inject(DossierService);

  session = this.auth.session();
  readonly statuts = STATUTS_LISTE;

  statutActif = signal<Statut>('EN_EXAMEN');
  dossiersParStatut = signal<Record<Statut, Dossier[]>>({
    RECU: [],
    A_COMPLETER: [],
    EN_EXAMEN: [],
    ACCEPTE: [],
    REFUSE: [],
  });
  notifications = signal<NotificationDto[]>([]);
  nonLues = signal(0);
  ouvrirNotifs = signal(false);

  recherche = signal('');
  selection = signal<Dossier | null>(null);
  motif = '';

  chargement = signal(true);
  traitement = signal(false);
  pieceEnCours = signal<number | null>(null);
  erreur = signal('');
  erreurDecision = signal('');
  message = signal('');

  compteurs = computed(() => {
    const map = this.dossiersParStatut();
    return {
      RECU: map.RECU.length,
      A_COMPLETER: map.A_COMPLETER.length,
      EN_EXAMEN: map.EN_EXAMEN.length,
      ACCEPTE: map.ACCEPTE.length,
      REFUSE: map.REFUSE.length,
    };
  });

  dossiersFiltres = computed(() => {
    const liste = this.dossiersParStatut()[this.statutActif()] ?? [];
    const q = this.recherche().trim().toLowerCase();
    if (!q) return liste;
    return liste.filter(
      (d) =>
        String(d.id).includes(q) ||
        d.etudiantNom.toLowerCase().includes(q) ||
        (d.etudiantMatricule ?? '').toLowerCase().includes(q) ||
        d.libelleDemande.toLowerCase().includes(q)
    );
  });

  libelleStatut = libelleStatut;
  libellePiece = libellePiece;
  nomAffiche = nomAffiche;

  ngOnInit(): void {
    this.chargerTout();
  }

  chargerTout(): void {
    this.erreur.set('');
    this.chargement.set(true);
    forkJoin({
      RECU: this.service.agentLister('RECU'),
      A_COMPLETER: this.service.agentLister('A_COMPLETER'),
      EN_EXAMEN: this.service.agentLister('EN_EXAMEN'),
      ACCEPTE: this.service.agentLister('ACCEPTE'),
      REFUSE: this.service.agentLister('REFUSE'),
    }).subscribe({
      next: (res) => {
        this.dossiersParStatut.set(res);
        this.chargement.set(false);
        const listeActive = res[this.statutActif()];
        if (!this.selection() && listeActive.length > 0) {
          this.selection.set(listeActive[0]);
        }
      },
      error: (e: HttpErrorResponse) => {
        this.erreur.set(messageErreur(e));
        this.chargement.set(false);
      },
    });
    this.service.notifications().subscribe({
      next: (res) => {
        this.notifications.set(res.items);
        this.nonLues.set(res.nonLues);
      },
    });
  }

  toutLire(): void {
    this.service.toutMarquerNotificationsLues().subscribe(() => this.chargerTout());
  }

  choisirStatut(s: Statut): void {
    this.statutActif.set(s);
    this.erreurDecision.set('');
    this.selection.set(this.dossiersParStatut()[s][0] ?? null);
    this.motif = '';
  }

  selectionner(d: Dossier): void {
    this.selection.set(d);
    this.motif = '';
    this.erreurDecision.set('');
    this.message.set('');
  }

  telechargerPdf(d: Dossier): void {
    this.service.agentTelechargerPdf(d.id).subscribe({
      next: (blob) => {
        const url = URL.createObjectURL(blob);
        const a = document.createElement('a');
        a.href = url;
        a.download = `UASZ_Dossier_${d.id}.pdf`;
        a.click();
        setTimeout(() => URL.revokeObjectURL(url), 15000);
      },
      error: (e: HttpErrorResponse) => this.erreurDecision.set(messageErreur(e)),
    });
  }

  ouvrirPiece(dossierId: number, pieceId: number, nomFichier: string): void {
    this.pieceEnCours.set(pieceId);
    this.service.agentTelechargerPiece(dossierId, pieceId).subscribe({
      next: (blob) => {
        this.pieceEnCours.set(null);
        const url = URL.createObjectURL(blob);
        const w = window.open(url, '_blank', 'noopener');
        if (!w) {
          const a = document.createElement('a');
          a.href = url;
          a.download = nomAffiche(nomFichier);
          a.click();
        }
        setTimeout(() => URL.revokeObjectURL(url), 60000);
      },
      error: (e: HttpErrorResponse) => {
        this.pieceEnCours.set(null);
        this.erreurDecision.set(messageErreur(e));
      },
    });
  }

  decider(d: Dossier, decision: 'ACCEPTE' | 'REFUSE' | 'A_COMPLETER'): void {
    this.erreurDecision.set('');
    this.message.set('');
    if (decision !== 'ACCEPTE' && !this.motif.trim()) {
      this.erreurDecision.set('Indique un motif pour refuser ou demander un complément.');
      return;
    }
    this.traitement.set(true);
    this.service.agentDecider(d.id, decision, this.motif).subscribe({
      next: (maj) => {
        this.traitement.set(false);
        this.motif = '';
        this.message.set(`Dossier #${maj.id} mis à jour : ${libelleStatut(maj.statut)}.`);
        this.chargerTout();
        this.selection.set(maj);
      },
      error: (e: HttpErrorResponse) => {
        this.traitement.set(false);
        this.erreurDecision.set(messageErreur(e));
      },
    });
  }
}
