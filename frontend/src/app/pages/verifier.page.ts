import { Component, OnInit, inject, signal } from '@angular/core';
import { DatePipe } from '@angular/common';
import { HttpErrorResponse } from '@angular/common/http';
import { FormsModule } from '@angular/forms';
import { DomSanitizer, SafeHtml } from '@angular/platform-browser';
import { ActivatedRoute, RouterLink } from '@angular/router';
import { messageErreur } from '../auth.service';
import { DossierService } from '../dossier.service';
import { VerificationResponse, libelleStatut } from '../dossier.models';

@Component({
  selector: 'app-verifier',
  standalone: true,
  imports: [FormsModule, RouterLink, DatePipe],
  template: `
    <header class="topbar">
      <div class="topbar-inner">
        <a class="brand" routerLink="/">
          <img class="uasz-logo-img sm" src="/images/logo-uasz.png" alt="Logo UASZ" />
          <div>
            <div class="brand-title">Vérification Anti-Fraude — UASZ</div>
            <div class="brand-sub">Contrôle public d'authenticité des documents administratifs</div>
          </div>
        </a>
        <div class="topbar-actions">
          <a class="btn topbar-btn" routerLink="/login">Connexion portail</a>
        </div>
      </div>
    </header>

    <main class="page page-narrow">
      <section class="bloc">
        <h1>Vérifier un document officiel</h1>
        <p class="discret">
          Saisis le code unique figurant sur le récépissé ou l'attestation PDF (ou scanne son QR code).
        </p>

        <form class="ligne" style="margin-top: 16px" (ngSubmit)="lancer()">
          <div>
            <label for="code">Code de vérification anti-fraude</label>
            <input
              id="code"
              name="code"
              type="text"
              placeholder="Ex. UASZ-2026-0001-VALIDE"
              [(ngModel)]="codeSaisi"
              required
            />
          </div>
          <button class="btn" type="submit" [disabled]="chargement() || !codeSaisi.trim()">
            {{ chargement() ? 'Vérification…' : 'Vérifier le document' }}
          </button>
          <button
            class="btn secondaire"
            type="button"
            (click)="testerDemo()"
          >
            Tester code démo
          </button>
        </form>

        @if (erreur()) {
          <div class="erreur" role="alert">{{ erreur() }}</div>
        }
      </section>

      @if (resultat(); as r) {
        <section class="bloc">
          <div class="bloc-header">
            <div>
              <h2>
                @if (r.valide) {
                  ✓ Document authentique et officiellement validé
                } @else {
                  ℹ Dossier authentique (non encore validé définitivement)
                }
              </h2>
              <p class="discret">Référence contrôlée : <strong>{{ r.codeVerification }}</strong></p>
            </div>
            <span [class]="'badge ' + r.statut">{{ libelleStatut(r.statut) }}</span>
          </div>

          @if (r.valide) {
            <div class="succes-box" style="margin-bottom: 16px">
              <span>
                Ce document a bien été délivré et approuvé par <strong>{{ r.serviceCompetent }}</strong>
                de l'Université Assane Seck de Ziguinchor.
              </span>
            </div>
          } @else {
            <div class="note" style="margin-bottom: 16px">
              <span>
                Ce code correspond à un dossier enregistré, mais son statut actuel est
                <strong>{{ libelleStatut(r.statut) }}</strong> (ne vaut pas attestation finale).
              </span>
            </div>
          }

          <div class="qr-card">
            <div class="qr-box" [innerHTML]="qrSafe()"></div>
            <div style="flex: 1 1 260px">
              <p style="margin: 0 0 8px"><strong>Démarche :</strong> {{ r.libelleDemande }}</p>
              <p style="margin: 0 0 8px"><strong>Service compétent :</strong> {{ r.serviceCompetent }}</p>
              <p style="margin: 0 0 8px"><strong>Bénéficiaire :</strong> {{ r.beneficiaire }}
                @if (r.matricule) {
                  <span>(Carte {{ r.matricule }})</span>
                }
              </p>
              @if (r.filiere) {
                <p style="margin: 0 0 8px"><strong>Filière :</strong> {{ r.filiere }}</p>
              }
              <p style="margin: 0 0 8px">
                <strong>Date de dépôt :</strong> {{ r.dateDepot | date: 'dd/MM/yyyy à HH:mm' }}
              </p>
              @if (r.dateDecision) {
                <p style="margin: 0 0 8px">
                  <strong>Date de décision :</strong> {{ r.dateDecision | date: 'dd/MM/yyyy à HH:mm' }}
                </p>
              }
              @if (r.agentSignataire) {
                <p style="margin: 0"><strong>Agent signataire :</strong> {{ r.agentSignataire }}</p>
              }
            </div>
          </div>
        </section>
      }
    </main>
  `,
})
export class VerifierPage implements OnInit {
  private service = inject(DossierService);
  private route = inject(ActivatedRoute);
  private sanitizer = inject(DomSanitizer);

  codeSaisi = '';
  chargement = signal(false);
  erreur = signal('');
  resultat = signal<VerificationResponse | null>(null);
  qrSafe = signal<SafeHtml>('');

  libelleStatut = libelleStatut;

  ngOnInit(): void {
    const codeParam = this.route.snapshot.paramMap.get('code');
    if (codeParam) {
      this.codeSaisi = codeParam;
      this.lancer();
    }
  }

  testerDemo(): void {
    this.codeSaisi = 'UASZ-2026-0001-VALIDE';
    this.lancer();
  }

  lancer(): void {
    const code = this.codeSaisi.trim();
    if (!code) return;
    this.erreur.set('');
    this.resultat.set(null);
    this.chargement.set(true);
    this.service.verifierPublic(code).subscribe({
      next: (res) => {
        this.resultat.set(res);
        this.qrSafe.set(this.sanitizer.bypassSecurityTrustHtml(res.qrSvg));
        this.chargement.set(false);
      },
      error: (e: HttpErrorResponse) => {
        this.erreur.set(
          e.status === 404
            ? 'Code introuvable : aucun document officiel UASZ ne correspond à cette référence.'
            : messageErreur(e)
        );
        this.chargement.set(false);
      },
    });
  }
}
