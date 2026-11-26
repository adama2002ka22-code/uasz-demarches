import { Component, OnInit, inject, signal } from '@angular/core';
import { Router, RouterLink } from '@angular/router';
import { AuthService } from '../auth.service';
import { DossierService } from '../dossier.service';
import { ProcedureDto } from '../dossier.models';
import { ThemeService } from '../theme.service';
import { UASZ_UFRS } from '../uasz-structure';

@Component({
  selector: 'app-accueil',
  standalone: true,
  imports: [RouterLink],
  template: `
    <div class="landing-page">
      <!-- BARRE DE NAVIGATION TRANSPARENTE / GLASS -->
      <header class="landing-nav">
        <div class="landing-nav-inner">
          <a class="landing-brand" routerLink="/">
            <img class="uasz-logo-img" src="/images/logo-uasz.png" alt="Logo officiel UASZ" />
            <div>
              <div class="landing-brand-title">UASZ Démarches</div>
              <div class="landing-brand-sub">L'excellence, ma référence</div>
            </div>
          </a>

          <nav class="landing-links">
            <a href="#comment">Fonctionnement</a>
            <a href="#demarches">Démarches</a>
            <a href="#ufr">Les 4 UFR</a>
            <a routerLink="/verifier">Vérifier un QR</a>
            <a routerLink="/guichet">Guichet live</a>
          </nav>

          <div class="landing-cta-group">
            <button
              class="btn secondaire sm"
              type="button"
              (click)="theme.basculer()"
              [title]="theme.sombre() ? 'Mode clair' : 'Mode sombre'"
            >
              {{ theme.sombre() ? '☀️ Clair' : '🌙 Sombre' }}
            </button>
            @if (auth.session(); as s) {
              <button class="btn sm" type="button" (click)="allerEspace()">
                Mon espace ({{ s.role }}) →
              </button>
            } @else {
              <a class="btn sm" routerLink="/login">Se connecter →</a>
            }
          </div>
        </div>
      </header>

      <!-- HERO ÉDITORIAL MAGNIFIQUE -->
      <section class="landing-hero">
        <div class="landing-container landing-hero-grid">
          <div class="landing-hero-copy">
            <div class="landing-kicker">
              <span class="kicker-dot"></span>
              Université Assane Seck de Ziguinchor · Portail Numérique
            </div>
            <h1>
              Vos démarches universitaires,
              <span class="gradient-text">simples, rapides et vérifiées.</span>
            </h1>
            <p class="landing-lead">
              Déposez vos demandes en ligne avec votre numéro de carte étudiant, bénéficiez d'une
              <strong>orientation et pré-validation par IA</strong>, suivez votre dossier en temps réel
              et téléchargez vos attestations officielles sécurisées par <strong>QR code anti-fraude</strong>.
            </p>

            <div class="landing-hero-actions">
              <a class="btn lg" routerLink="/login">Accéder à mon espace →</a>
              <a class="btn secondaire lg" routerLink="/verifier">🔍 Vérifier un document</a>
            </div>

            <div class="landing-trust-row">
              <div class="trust-stat">
                <strong>4 UFR</strong>
                <span>ST · SES · LASHU · 2S</span>
              </div>
              <div class="trust-stat">
                <strong>7 démarches</strong>
                <span>100 % dématérialisées</span>
              </div>
              <div class="trust-stat">
                <strong>IA + QR</strong>
                <span>Validation rapide & anti-fraude</span>
              </div>
            </div>
          </div>

          <div class="landing-hero-visual">
            <div class="hero-image-frame">
              <img
                src="/images/hero-uasz.jpg"
                alt="Étudiants de l'Université Assane Seck de Ziguinchor utilisant la plateforme numérique"
              />
              <div class="floating-badge fb-top">
                <span>🤖</span>
                <div>
                  <strong>Assistant IA intégré</strong>
                  <small>Oriente et vérifie vos pièces</small>
                </div>
              </div>
              <div class="floating-badge fb-bottom">
                <span>✅</span>
                <div>
                  <strong>PDF signé avec QR code</strong>
                  <small>Authenticité vérifiable en 1 scan</small>
                </div>
              </div>
            </div>
          </div>
        </div>
      </section>

      <!-- COMMENT ÇA MARCHE (VISUELS PARLANTS) -->
      <section id="comment" class="landing-section">
        <div class="landing-container">
          <div class="landing-section-head">
            <span class="section-eyebrow">Comment ça fonctionne</span>
            <h2>Une plateforme pensée pour les étudiants et l'administration</h2>
            <p class="discret">
              De la connexion directe sans inscription jusqu'au téléchargement du document officiel vérifiable.
            </p>
          </div>

          <div class="showcase-grid">
            <article class="showcase-card">
              <div class="showcase-media">
                <img
                  src="/images/feature-ai-doc.jpg"
                  alt="Validation intelligente par IA et document PDF sécurisé par QR code"
                />
              </div>
              <div class="showcase-body">
                <span class="step-tag">01 · Dépôt & Validation IA</span>
                <h3>Dépôt guidé et vérification instantanée</h3>
                <p>
                  Connectez-vous directement avec votre <strong>e-mail &#64;uasz.sn</strong> et votre
                  <strong>numéro de carte étudiant</strong>. L'IA oriente votre demande, contrôle vos pièces
                  et peut valider instantanément les demandes courantes (certificat de scolarité).
                </p>
                <ul class="check-list">
                  <li>✓ Aucun compte à créer — registre officiel de la Scolarité</li>
                  <li>✓ Chatbot disponible 24h/24 pour les pièces et délais</li>
                  <li>✓ Contrôle humain garanti sur les dossiers sensibles (bourses, recours)</li>
                </ul>
              </div>
            </article>

            <article class="showcase-card">
              <div class="showcase-media">
                <img
                  src="/images/feature-iot-campus.jpg"
                  alt="Guichet connecté IoT et suivi analytique du campus UASZ"
                  (error)="onIotImgError($event)"
                />
              </div>
              <div class="showcase-body">
                <span class="step-tag">02 · Suivi Live & Guichet IoT</span>
                <h3>Zéro file d'attente inutile au campus</h3>
                <p>
                  Consultez l'affluence en direct au guichet, prenez un <strong>ticket numérique</strong>
                  avant de vous déplacer, et téléchargez vos attestations officielles en PDF dès validation.
                </p>
                <ul class="check-list">
                  <li>✓ Notifications à chaque changement de statut</li>
                  <li>✓ Pilotage Admin par UFR, département, filière et période</li>
                  <li>✓ Conformité protection des données (Loi CDP Sénégal n° 2008-12)</li>
                </ul>
              </div>
            </article>
          </div>
        </div>
      </section>

      <!-- APERÇU EN DIRECT DES DÉMARCHES -->
      <section id="demarches" class="landing-section landing-section-alt">
        <div class="landing-container">
          <div class="landing-section-head">
            <span class="section-eyebrow">Catalogue officiel</span>
            <h2>Toutes vos démarches administratives au même endroit</h2>
          </div>

          <div class="landing-proc-grid">
            @for (p of procedures(); track p.code) {
              <a class="landing-proc-tile" routerLink="/login">
                <div class="landing-proc-top">
                  <span class="landing-proc-ico">{{ icone(p.code) }}</span>
                  <span class="landing-delay-pill">⏱️ {{ p.delaiJours }} j max</span>
                </div>
                <h3>{{ p.libelle }}</h3>
                <p>{{ p.description }}</p>
                <div class="landing-proc-srv">{{ p.serviceCompetent }} →</div>
              </a>
            }
          </div>
        </div>
      </section>

      <!-- LES 4 UFR DE L'UASZ -->
      <section id="ufr" class="landing-section">
        <div class="landing-container">
          <div class="landing-section-head">
            <span class="section-eyebrow">Couverture universitaire</span>
            <h2>Connectée aux 4 UFR de l'Université Assane Seck de Ziguinchor</h2>
          </div>

          <div class="ufr-grid">
            @for (u of ufrs; track u.nom) {
              <div class="ufr-card">
                <h3>{{ u.nom }}</h3>
                <div class="chips-preview">
                  @for (dep of u.departements; track dep.nom) {
                    <span class="chip">{{ dep.nom }}</span>
                  }
                </div>
              </div>
            }
          </div>
        </div>
      </section>

      <!-- BANNIÈRE FINALE CTA -->
      <section class="landing-cta-banner">
        <div class="landing-container landing-cta-inner">
          <div>
            <h2>Prêt à démarrer votre démarche ?</h2>
            <p>Étudiant, agent de scolarité ou administrateur : accédez à votre espace dédié en quelques secondes.</p>
          </div>
          <div class="landing-hero-actions">
            <a class="btn lg gold" routerLink="/login">Connexion UASZ →</a>
            <a class="btn glass lg" routerLink="/guichet">🎫 Voir le guichet live</a>
          </div>
        </div>
      </section>

      <footer class="landing-footer">
        <div class="landing-container landing-footer-inner">
          <div class="landing-brand">
            <img class="uasz-logo-img sm" src="/images/logo-uasz.png" alt="Logo UASZ" />
            <div>
              <strong>Université Assane Seck de Ziguinchor (UASZ)</strong>
              <div class="discret">« L'excellence, ma référence » · Groupe 11 L3 L2I · Données protégées (CDP)</div>
            </div>
          </div>
          <div class="landing-footer-links">
            <a routerLink="/login">Connexion</a>
            <a routerLink="/verifier">Vérifier un document</a>
            <a routerLink="/guichet">Guichet IoT</a>
          </div>
        </div>
      </footer>
    </div>
  `,
})
export class AccueilPage implements OnInit {
  auth = inject(AuthService);
  theme = inject(ThemeService);
  private service = inject(DossierService);
  private router = inject(Router);

  procedures = signal<ProcedureDto[]>([]);
  readonly ufrs = UASZ_UFRS;

  ngOnInit(): void {
    this.service.catalogue().subscribe({
      next: (list) => this.procedures.set(list),
      error: () => {},
    });
  }

  allerEspace(): void {
    const role = this.auth.session()?.role;
    this.router.navigate([role === 'ADMIN' ? '/admin' : role === 'AGENT' ? '/agent' : '/etudiant']);
  }

  icone(code: string): string {
    const map: Record<string, string> = {
      ATTESTATION: '🎓',
      CERTIFICAT_SCOLARITE: '🪪',
      RELEVE_NOTES: '📊',
      BOURSE: '💰',
      AIDE_SOCIALE: '🤝',
      CONVENTION_STAGE: '🏢',
      RECLAMATION_NOTE: '📝',
    };
    return map[code] ?? '📄';
  }

  onIotImgError(event: Event): void {
    const img = event.target as HTMLImageElement;
    if (!img.src.endsWith('/images/hero-uasz.jpg')) {
      img.src = '/images/hero-uasz.jpg';
    }
  }
}
