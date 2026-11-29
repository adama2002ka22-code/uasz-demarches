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
      <!-- BARRE DE NAVIGATION ÉPURÉE AVEC PILL ACTIF -->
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
            <a class="nav-pill-active" href="#top">Accueil</a>
            <a href="#comment">Fonctionnement</a>
            <a href="#demarches">Démarches</a>
            <a href="#ufr">Les 4 UFR</a>
            <a routerLink="/verifier">Vérifier un QR</a>
            <a routerLink="/guichet">Guichet live</a>
            <a routerLink="/assistant">💬 Aide UASZ</a>
          </nav>

          <div class="landing-cta-group">
            <a class="btn secondaire sm pill-btn mobile-only-btn" routerLink="/assistant" title="Aide UASZ">
              💬 Aide
            </a>
            <button
              class="btn secondaire sm pill-btn"
              type="button"
              (click)="theme.basculer()"
              [title]="theme.sombre() ? 'Mode clair' : 'Mode sombre'"
            >
              {{ theme.sombre() ? '☀️ Clair' : '🌙 Sombre' }}
            </button>
            @if (auth.session(); as s) {
              <button class="btn sm pill-btn btn-glow" type="button" (click)="allerEspace()">
                Mon espace ({{ s.role }}) →
              </button>
            } @else {
              <a class="btn sm pill-btn btn-glow" routerLink="/login">Se connecter →</a>
            }
          </div>
        </div>
      </header>

      <!-- 1. HERO ÉDITORIAL -->
      <section id="top" class="landing-hero">
        <div class="landing-container landing-hero-grid">
          <div class="landing-hero-copy">
            <div class="landing-kicker">
              <span>🏛️</span>
              Université Assane Seck de Ziguinchor · Portail Numérique
            </div>
            <h1>
              Vos démarches universitaires,
              <span class="gradient-text">simples, rapides et sécurisées.</span>
            </h1>
            <p class="landing-lead">
              Effectuez vos démarches universitaires en ligne, suivez vos dossiers en temps réel et
              <strong>obtenez vos documents officiels</strong> avec une authentification sécurisée par
              <strong>QR code</strong>.
            </p>

            <div class="landing-hero-actions">
              @if (auth.session()) {
                <button class="btn lg pill-btn btn-glow" type="button" (click)="allerEspace()">
                  Accéder à mon espace →
                </button>
              } @else {
                <a class="btn lg pill-btn btn-glow" routerLink="/login">Accéder à mon espace →</a>
              }
              <a class="btn secondaire lg pill-btn" routerLink="/verifier">🔍 Vérifier un document</a>
            </div>
          </div>

          <div class="landing-hero-visual">
            <div class="hero-image-frame">
              <img
                src="/images/hero-uasz.jpg"
                alt="Étudiants de l'Université Assane Seck de Ziguinchor utilisant la plateforme numérique"
              />
              <div class="floating-badge fb-top">
                <span class="fb-ico">🤖</span>
                <div>
                  <strong>Assistant IA intégré</strong>
                  <small>Oriente et vérifie vos pièces</small>
                </div>
              </div>
              <div class="floating-badge fb-bottom">
                <span class="fb-ico">✅</span>
                <div>
                  <strong>PDF signé avec QR code</strong>
                  <small>Authenticité vérifiable en 1 scan</small>
                </div>
              </div>
            </div>
          </div>
        </div>

        <!-- 4 CARTES PILLIERS + BARRE DE CONFIANCE -->
        <div class="landing-container" style="margin-top: 46px">
          <div class="section-divider-title">
            <span></span>
            <h2>Tout ce dont vous avez besoin, <em class="hl-lime">au même endroit.</em></h2>
            <span></span>
          </div>

          <div class="pillar-grid">
            <a class="pillar-card" routerLink="/login">
              <span class="pillar-icon">📄</span>
              <div class="pillar-text">
                <strong>Demandes administratives</strong>
                <small>Attestations, certificats, bourses, stages et relevés.</small>
              </div>
              <span class="pillar-arrow">→</span>
            </a>

            <a class="pillar-card" routerLink="/login">
              <span class="pillar-icon">📈</span>
              <div class="pillar-text">
                <strong>Suivi des dossiers</strong>
                <small>Consultez l'évolution de vos demandes en temps réel.</small>
              </div>
              <span class="pillar-arrow">→</span>
            </a>

            <a class="pillar-card" routerLink="/verifier">
              <span class="pillar-icon">🔍</span>
              <div class="pillar-text">
                <strong>Vérification QR</strong>
                <small>Vérifiez l'authenticité de vos documents officiels.</small>
              </div>
              <span class="pillar-arrow">→</span>
            </a>

            <a class="pillar-card" href="#comment">
              <span class="pillar-icon">🤖</span>
              <div class="pillar-text">
                <strong>Assistant intelligent</strong>
                <small>Orientation IA et pré-validation rapide de vos pièces.</small>
              </div>
              <span class="pillar-arrow">→</span>
            </a>
          </div>

          <div class="trust-banner-bar">
            <div class="trust-banner-item">
              <span class="trust-banner-ico">👥</span>
              <div>
                <strong>+15 000</strong>
                <span>Étudiants accompagnés (4 UFR)</span>
              </div>
            </div>
            <div class="trust-banner-sep"></div>
            <div class="trust-banner-item">
              <span class="trust-banner-ico">🛡️</span>
              <div>
                <strong>100 %</strong>
                <span>Documents PDF sécurisés par QR</span>
              </div>
            </div>
            <div class="trust-banner-sep"></div>
            <div class="trust-banner-item">
              <span class="trust-banner-ico">⚡</span>
              <div>
                <strong>En quelques clics</strong>
                <span>Vos démarches simplifiées</span>
              </div>
            </div>
          </div>
        </div>
      </section>

      <!-- 2. COMMENT ÇA MARCHE (2 GRANDES CARTES SPLIT LUMINEUSES) -->
      <section id="comment" class="landing-section">
        <div class="landing-container">
          <div class="section-divider-title">
            <span></span>
            <h2>Une plateforme pensée pour <em class="hl-lime">les étudiants</em> et l'administration</h2>
            <span></span>
          </div>
          <p class="discret" style="text-align: center; margin: -18px auto 34px; max-width: 660px">
            De la connexion directe sans inscription jusqu'au téléchargement du document officiel vérifiable.
          </p>

          <div class="showcase-split-grid">
            <article class="showcase-split-card">
              <div class="showcase-split-copy">
                <span class="split-circle-ico">⚡</span>
                <h3>Démarches en ligne ultra-simples</h3>
                <p>
                  Connectez-vous avec votre n° de carte étudiant : l'IA oriente votre dossier,
                  contrôle vos pièces et valide instantanément les certificats de scolarité.
                </p>
                <a class="btn secondaire sm pill-btn split-btn" routerLink="/login">Découvrir →</a>
              </div>
              <div class="showcase-split-img">
                <img
                  src="/images/feature-ai-doc.jpg"
                  alt="Validation intelligente par IA et document PDF sécurisé par QR code"
                />
              </div>
            </article>

            <article class="showcase-split-card">
              <div class="showcase-split-copy">
                <span class="split-circle-ico">🎧</span>
                <h3>Accompagnement personnalisé</h3>
                <p>
                  Consultez le temps d'attente en direct au guichet IoT, réservez un ticket numérique
                  et accédez à l'annuaire pro des enseignants et services.
                </p>
                <a class="btn secondaire sm pill-btn split-btn" routerLink="/guichet">Contacter le guichet →</a>
              </div>
              <div class="showcase-split-img">
                <img
                  src="/images/feature-iot-campus.jpg"
                  alt="Guichet connecté IoT et suivi analytique du campus UASZ"
                  (error)="onIotImgError($event)"
                />
              </div>
            </article>
          </div>
        </div>
      </section>

      <!-- 3. CATALOGUE OFFICIEL DES DÉMARCHES (4 COLONNES LUMINEUSES) -->
      <section id="demarches" class="landing-section landing-section-alt">
        <div class="landing-container">
          <div class="section-divider-title">
            <span></span>
            <h2>Toutes vos démarches administratives au <em class="hl-lime">même endroit</em></h2>
            <span></span>
          </div>

          <div class="landing-proc-grid-4">
            @for (p of procedures(); track p.code) {
              <a class="landing-proc-tile" routerLink="/login">
                <div class="landing-proc-top">
                  <span class="landing-proc-ico glow-ico">{{ icone(p.code) }}</span>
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

      <!-- 4. LES 4 UFR DE L'UASZ -->
      <section id="ufr" class="landing-section">
        <div class="landing-container">
          <div class="section-divider-title">
            <span></span>
            <h2>Connectée aux <em class="hl-lime">4 UFR</em> de l'Université Assane Seck</h2>
            <span></span>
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

      <!-- 5. BANNIÈRE FINALE CTA -->
      <section class="landing-cta-wrap">
        <div class="landing-container">
          <div class="landing-cta-card">
            <div>
              <h2>Prêt à démarrer votre démarche ?</h2>
              <p>Étudiant, agent de scolarité ou administrateur : accédez à votre espace dédié en quelques secondes.</p>
            </div>
            <div class="landing-hero-actions">
              <a class="btn lg gold pill-btn" routerLink="/login">Connexion UASZ →</a>
              <a class="btn glass lg pill-btn" routerLink="/guichet">🎫 Voir le guichet live</a>
            </div>
          </div>
        </div>
      </section>

      <footer class="landing-footer">
        <div class="landing-container landing-footer-inner">
          <div class="landing-brand">
            <img class="uasz-logo-img sm" src="/images/logo-uasz.png" alt="Logo UASZ" />
            <div>
              <strong>Université Assane Seck de Ziguinchor (UASZ)</strong>
              <div class="discret">« L'excellence, ma référence » · Groupe 11 L3 L2I · Conformité Loi CDP Sénégal n° 2008-12</div>
            </div>
          </div>
          <div class="landing-footer-links">
            <a routerLink="/login">Connexion</a>
            <a routerLink="/verifier">Vérifier un document</a>
            <a routerLink="/guichet">Guichet live</a>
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
