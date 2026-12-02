import { Component, OnInit, inject, signal } from '@angular/core';
import { Router, RouterLink } from '@angular/router';
import { AuthService } from '../auth.service';
import { DossierService } from '../dossier.service';
import { ProcedureDto } from '../dossier.models';
import { ThemeService } from '../theme.service';
import { UASZ_UFRS } from '../uasz-structure';
import { UaszSticker } from '../uasz-sticker.component';

@Component({
  selector: 'app-accueil',
  standalone: true,
  imports: [RouterLink, UaszSticker],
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
            <a routerLink="/assistant"><app-sticker name="chat" [size]="15" /> Aide UASZ</a>
          </nav>

          <div class="landing-cta-group">
            <button
              class="btn secondaire sm pill-btn"
              type="button"
              (click)="theme.basculer()"
              [title]="theme.sombre() ? 'Mode clair' : 'Mode sombre'"
            >
              <app-sticker [name]="theme.sombre() ? 'soleil' : 'lune'" [size]="15" />
              <span class="nav-btn-lbl">{{ theme.sombre() ? 'Clair' : 'Sombre' }}</span>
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
              <app-sticker name="campus" [size]="18" />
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
              <a class="btn secondaire lg pill-btn" routerLink="/verifier">
                <app-sticker name="loupe" [size]="18" /> Vérifier un document
              </a>
            </div>
          </div>

          <div class="landing-hero-visual">
            <div class="hero-image-frame">
              <img
                src="/images/hero-uasz.jpg"
                alt="Étudiants de l'Université Assane Seck de Ziguinchor utilisant la plateforme numérique"
              />
              <div class="floating-badge fb-top">
                <span class="fb-ico"><app-sticker name="ia" [size]="24" /></span>
                <div>
                  <strong>Assane IA · Portail UASZ</strong>
                  <small>Oriente en texte, vocal &amp; 4 UFR</small>
                </div>
              </div>
              <div class="floating-badge fb-bottom">
                <span class="fb-ico"><app-sticker name="qr" [size]="24" /></span>
                <div>
                  <strong>PDF officiel UASZ + QR code</strong>
                  <small>Vérifiable en 1 scan · Loi CDP n° 2008-12</small>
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
              <span class="pillar-icon sticker-badge"><app-sticker name="certificat" [size]="24" /></span>
              <div class="pillar-text">
                <strong>Démarches 4 UFR (UASZ)</strong>
                <small>Certificats, attestations, bourses, stages &amp; relevés.</small>
              </div>
              <span class="pillar-arrow">→</span>
            </a>

            <a class="pillar-card" routerLink="/login">
              <span class="pillar-icon sticker-badge"><app-sticker name="delai" [size]="24" /></span>
              <div class="pillar-text">
                <strong>Suivi &amp; Délai estimé IA</strong>
                <small>Évolution en direct, alertes &amp; délai calculé selon charge.</small>
              </div>
              <span class="pillar-arrow">→</span>
            </a>

            <a class="pillar-card" routerLink="/verifier">
              <span class="pillar-icon sticker-badge"><app-sticker name="qr" [size]="24" /></span>
              <div class="pillar-text">
                <strong>Contrôle QR Anti-Fraude</strong>
                <small>Authenticité des documents UASZ vérifiée en 1 scan.</small>
              </div>
              <span class="pillar-arrow">→</span>
            </a>

            <a class="pillar-card" routerLink="/assistant">
              <span class="pillar-icon sticker-badge"><app-sticker name="ia" [size]="24" /></span>
              <div class="pillar-text">
                <strong>Assane IA (Texte &amp; Vocal)</strong>
                <small>Conseiller 24h/24, vie campus Diabir &amp; formulaire direct.</small>
              </div>
              <span class="pillar-arrow">→</span>
            </a>
          </div>

          <div class="trust-banner-bar">
            <div class="trust-banner-item">
              <span class="trust-banner-ico sticker-badge sm"><app-sticker name="etudiants" [size]="24" /></span>
              <div>
                <strong>4 UFR connectées</strong>
                <span>ST · SES · LASHU · 2S (Diabir, Ziguinchor)</span>
              </div>
            </div>
            <div class="trust-banner-sep"></div>
            <div class="trust-banner-item">
              <span class="trust-banner-ico sticker-badge sm"><app-sticker name="cdp" [size]="24" /></span>
              <div>
                <strong>Loi CDP n° 2008-12</strong>
                <span>Consentement &amp; audit IA anonymisé</span>
              </div>
            </div>
            <div class="trust-banner-sep"></div>
            <div class="trust-banner-item">
              <span class="trust-banner-ico sticker-badge sm"><app-sticker name="express" [size]="24" /></span>
              <div>
                <strong>Validation express IA</strong>
                <span>Certificat de scolarité complet en quelques secondes</span>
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
                <span class="split-circle-ico"><app-sticker name="express" [size]="24" /></span>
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
                <span class="split-circle-ico"><app-sticker name="guichet" [size]="24" /></span>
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
                  <span class="landing-proc-ico glow-ico sticker-badge">
                    <app-sticker [name]="p.code" [size]="26" />
                  </span>
                  <span class="landing-delay-pill">
                    <app-sticker name="delai" [size]="14" /> {{ p.delaiJours }} j max
                  </span>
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
              <a class="btn glass lg pill-btn" routerLink="/guichet">
                <app-sticker name="guichet" [size]="18" /> Voir le guichet live
              </a>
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
