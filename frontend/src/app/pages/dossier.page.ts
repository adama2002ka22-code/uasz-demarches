import { Component, OnInit, computed, inject, signal } from '@angular/core';
import { DatePipe } from '@angular/common';
import { HttpErrorResponse } from '@angular/common/http';
import { FormsModule } from '@angular/forms';
import { ActivatedRoute, RouterLink } from '@angular/router';
import { AuthService, messageErreur } from '../auth.service';
import { DossierService } from '../dossier.service';
import {
  Dossier,
  libellePiece,
  libelleStatut,
  nomAffiche,
} from '../dossier.models';
import { UaszSticker } from '../uasz-sticker.component';

@Component({
  selector: 'app-dossier',
  standalone: true,
  imports: [RouterLink, DatePipe, FormsModule, UaszSticker],
  template: `
    <header class="topbar">
      <div class="topbar-inner">
        <a class="brand" routerLink="/etudiant">
          <img class="uasz-logo-img sm" src="/images/logo-uasz.png" alt="Logo UASZ" />
          <div>
            <div class="brand-title">Démarches UASZ</div>
            <div class="brand-sub">Dossier #{{ id }}</div>
          </div>
        </a>
        <div class="topbar-actions">
          <a class="btn topbar-btn" routerLink="/etudiant">← Mes dossiers</a>
          <button class="btn topbar-btn" type="button" (click)="auth.deconnexion()">Déconnexion</button>
        </div>
      </div>
    </header>

    <main class="page page-narrow">
      @if (erreur()) {
        <div class="erreur" role="alert" style="margin-bottom: 16px">
          <span>{{ erreur() }}</span>
          <button class="btn secondaire sm" type="button" (click)="charger()">Réessayer</button>
        </div>
      }

      @if (dossier(); as d) {
        <section class="bloc">
          <div class="bloc-header">
            <div>
              <h1>{{ d.libelleDemande }}</h1>
              <p class="discret">
                Dossier #{{ d.id }} · {{ d.serviceCompetent }} · Déposé le {{ d.dateDepot | date: 'dd/MM/yyyy' }}
                @if (d.statut !== 'ACCEPTE' && d.statut !== 'REFUSE') {
                  · <strong class="inline-sticker"><app-sticker name="delai" [size]="15" /> Délai estimé IA : ~{{ d.delaiEstimeJours }} j</strong>
                }
              </p>
            </div>
            <span [class]="'badge ' + d.statut">{{ libelleStatut(d.statut) }}</span>
          </div>

          <div class="stepper">
            <div class="step done">1. Déposé</div>
            <div
              class="step"
              [class.done]="d.piecesManquantes.length === 0"
              [class.current]="(d.statut === 'RECU' || d.statut === 'A_COMPLETER') && d.piecesManquantes.length > 0"
            >
              2. Pièces ({{ d.pieces.length }}/{{ piecesRequises().length }})
            </div>
            <div
              class="step"
              [class.done]="d.statut === 'ACCEPTE' || d.statut === 'REFUSE'"
              [class.current]="d.statut === 'EN_EXAMEN'"
            >
              3. Examen
            </div>
            <div
              class="step"
              [class.done]="d.statut === 'ACCEPTE'"
              [class.refused]="d.statut === 'REFUSE'"
            >
              4. {{ d.statut === 'ACCEPTE' ? 'Validé' : d.statut === 'REFUSE' ? 'Refusé' : 'Décision' }}
            </div>
          </div>

          @if (d.statut === 'ACCEPTE') {
            <div class="succes-box">
              <span>Document validé par {{ d.agentDecisionNom || "l'administration" }}.</span>
              <button class="btn succes sm" type="button" [disabled]="pdfEnCours()" (click)="telechargerPdf(d)">
                {{ pdfEnCours() ? 'Génération…' : '↓ Télécharger PDF officiel' }}
              </button>
            </div>
          }

          @if (d.motifDecision && (d.statut === 'A_COMPLETER' || d.statut === 'REFUSE')) {
            <div [class]="d.statut === 'REFUSE' ? 'erreur' : 'note'">
              <span><strong>Message de l'agent :</strong> {{ d.motifDecision }}</span>
            </div>
          }

          @if (d.statut === 'REFUSE') {
            <div style="margin-top: 14px; padding-top: 14px; border-top: 1px solid var(--bord)">
              <label for="recours" style="margin-top: 0">Demander un réexamen (recours)</label>
              <textarea
                id="recours"
                name="recours"
                placeholder="Explique brièvement pourquoi tu demandes un réexamen…"
                [(ngModel)]="motifRecours"
              ></textarea>
              <div class="decision-actions">
                <button
                  class="btn alerte sm"
                  type="button"
                  [disabled]="recoursEnCours() || !motifRecours.trim()"
                  (click)="envoyerRecours(d)"
                >
                  {{ recoursEnCours() ? 'Envoi…' : 'Déposer un recours' }}
                </button>
              </div>
            </div>
          }

          @if (message()) {
            <div class="info">{{ message() }}</div>
          }
        </section>

        <section class="bloc">
          <div class="bloc-header">
            <h2>Pièces justificatives</h2>
            <span class="discret">PDF, JPG ou PNG · 5 Mo max</span>
          </div>

          <ul class="pieces">
            @for (type of piecesRequises(); track type) {
              <li>
                <div>
                  <strong>{{ libellePiece(type) }}</strong>
                  @if (fournie(d, type); as p) {
                    <span class="ok">✓ {{ nomAffiche(p.nomFichier) }}</span>
                  } @else {
                    <span class="manque">Manquante</span>
                  }
                </div>
                <div class="dossier-actions">
                  @if (fournie(d, type); as p) {
                    <button class="btn secondaire sm" type="button" (click)="voirPiece(d.id, p.id)">Voir</button>
                  }
                  @if (modifiable()) {
                    <label class="fichier">
                      {{ envoiEnCours() === type ? 'Envoi…' : fournie(d, type) ? 'Remplacer' : 'Ajouter' }}
                      <input type="file" accept=".pdf,.jpg,.jpeg,.png" (change)="envoyer(d, type, $event)" />
                    </label>
                  }
                </div>
              </li>
            }
          </ul>

          @if (modifiable()) {
            <button class="btn" type="button" (click)="verifier(d)" [disabled]="verification()">
              {{ verification() ? 'Vérification…' : 'Soumettre pour vérification' }}
            </button>
          }
        </section>

        <details class="details-box">
          <summary>Historique, récépissé PDF et vérification anti-fraude</summary>
          <div class="decision-actions" style="margin-top: 0; margin-bottom: 14px">
            <button class="btn secondaire sm" type="button" [disabled]="pdfEnCours()" (click)="telechargerPdf(d)">
              ↓ Télécharger PDF (QR code)
            </button>
            @if (d.codeVerification) {
              <a class="btn secondaire sm" [routerLink]="['/verifier', d.codeVerification]">
                Vérifier {{ d.codeVerification }}
              </a>
            }
          </div>
          <ul class="histo">
            @for (h of d.historique; track $index) {
              <li>
                <strong>{{ h.date | date: 'dd/MM/yyyy HH:mm' }}</strong> —
                @if (h.ancienStatut) {
                  {{ libelleStatut(h.ancienStatut) }} →
                }
                <strong>{{ libelleStatut(h.nouveauStatut) }}</strong>
                @if (h.auteur) {
                  <span class="discret"> ({{ h.auteur }})</span>
                }
              </li>
            }
          </ul>
        </details>
      } @else if (!erreur()) {
        <p class="vide">Chargement…</p>
      }
    </main>
  `,
})
export class DossierPage implements OnInit {
  auth = inject(AuthService);
  private service = inject(DossierService);
  private route = inject(ActivatedRoute);

  readonly id = Number(this.route.snapshot.paramMap.get('id'));

  dossier = signal<Dossier | null>(null);
  types = signal<Record<string, string[]>>({});
  erreur = signal('');
  message = signal('');
  envoiEnCours = signal('');
  verification = signal(false);
  pdfEnCours = signal(false);
  recoursEnCours = signal(false);
  motifRecours = '';

  modifiable = computed(() => {
    const statut = this.dossier()?.statut;
    return statut === 'RECU' || statut === 'A_COMPLETER';
  });

  piecesRequises = computed(() => {
    const d = this.dossier();
    return d ? (this.types()[d.typeDemande] ?? []) : [];
  });

  libelleStatut = libelleStatut;
  libellePiece = libellePiece;
  nomAffiche = nomAffiche;

  ngOnInit(): void {
    this.charger();
  }

  charger(): void {
    this.erreur.set('');
    this.service.types().subscribe({
      next: (t) => this.types.set(t),
      error: (e: HttpErrorResponse) => this.erreur.set(messageErreur(e)),
    });
    this.service.detail(this.id).subscribe({
      next: (d) => this.dossier.set(d),
      error: (e: HttpErrorResponse) => this.erreur.set(messageErreur(e)),
    });
  }

  fournie(d: Dossier, type: string) {
    return d.pieces.find((p) => p.typePiece === type) ?? null;
  }

  voirPiece(dossierId: number, pieceId: number): void {
    this.service.telechargerPieceEtudiant(dossierId, pieceId).subscribe({
      next: (blob) => {
        const url = URL.createObjectURL(blob);
        window.open(url, '_blank', 'noopener');
        setTimeout(() => URL.revokeObjectURL(url), 60000);
      },
      error: (e: HttpErrorResponse) => this.erreur.set(messageErreur(e)),
    });
  }

  telechargerPdf(d: Dossier): void {
    this.pdfEnCours.set(true);
    this.service.telechargerPdfEtudiant(d.id).subscribe({
      next: (blob) => {
        this.pdfEnCours.set(false);
        const url = URL.createObjectURL(blob);
        const a = document.createElement('a');
        a.href = url;
        a.download = `UASZ_Dossier_${d.id}.pdf`;
        a.click();
        setTimeout(() => URL.revokeObjectURL(url), 15000);
      },
      error: (e: HttpErrorResponse) => {
        this.pdfEnCours.set(false);
        this.erreur.set(messageErreur(e));
      },
    });
  }

  envoyerRecours(d: Dossier): void {
    this.recoursEnCours.set(true);
    this.erreur.set('');
    this.service.deposerRecours(d.id, this.motifRecours).subscribe({
      next: (maj) => {
        this.dossier.set(maj);
        this.motifRecours = '';
        this.recoursEnCours.set(false);
        this.message.set('Recours envoyé pour réexamen.');
      },
      error: (e: HttpErrorResponse) => {
        this.recoursEnCours.set(false);
        this.erreur.set(messageErreur(e));
      },
    });
  }

  envoyer(d: Dossier, type: string, event: Event): void {
    const input = event.target as HTMLInputElement;
    const fichier = input.files?.[0];
    if (!fichier) return;
    this.erreur.set('');
    this.message.set('');
    this.envoiEnCours.set(type);
    this.service.ajouterPiece(d.id, type, fichier).subscribe({
      next: (maj) => {
        this.dossier.set(maj);
        this.envoiEnCours.set('');
        this.message.set(`Pièce « ${libellePiece(type)} » ajoutée.`);
        input.value = '';
      },
      error: (e: HttpErrorResponse) => {
        this.erreur.set(messageErreur(e));
        this.envoiEnCours.set('');
        input.value = '';
      },
    });
  }

  verifier(d: Dossier): void {
    this.erreur.set('');
    this.message.set('');
    this.verification.set(true);
    this.service.verifier(d.id).subscribe({
      next: (maj) => {
        this.dossier.set(maj);
        this.verification.set(false);
        this.message.set(
          maj.statut === 'EN_EXAMEN'
            ? 'Dossier complet : transmis à un agent pour examen.'
            : 'Pièces manquantes : ' + maj.piecesManquantes.map(libellePiece).join(', ') + '.'
        );
      },
      error: (e: HttpErrorResponse) => {
        this.erreur.set(messageErreur(e));
        this.verification.set(false);
      },
    });
  }
}
