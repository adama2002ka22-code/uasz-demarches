import { Component, OnInit, computed, inject, signal } from '@angular/core';
import { DatePipe } from '@angular/common';
import { HttpErrorResponse } from '@angular/common/http';
import { FormsModule } from '@angular/forms';
import { ActivatedRoute, Router, RouterLink } from '@angular/router';
import { AuthService, messageErreur } from '../auth.service';
import { DossierService } from '../dossier.service';
import {
  DelaiEstimationDto,
  Dossier,
  NotificationDto,
  ProcedureDto,
  Statut,
  libellePiece,
  libelleStatut,
} from '../dossier.models';
import { UaszSticker } from '../uasz-sticker.component';

@Component({
  selector: 'app-etudiant',
  standalone: true,
  imports: [FormsModule, RouterLink, DatePipe, UaszSticker],
  template: `
    <header class="topbar">
      <div class="topbar-inner">
        <a class="brand" (click)="vue.set('LISTE')" style="cursor: pointer">
          <img class="uasz-logo-img sm" src="/images/logo-uasz.png" alt="Logo UASZ" />
          <div>
            <div class="brand-title">Portail UASZ</div>
            <div class="brand-sub">L'excellence, ma référence</div>
          </div>
        </a>
        <div class="topbar-actions">
          <button
            class="btn topbar-btn"
            type="button"
            (click)="vue.set(vue() === 'ANNUAIRE' ? 'LISTE' : 'ANNUAIRE')"
          >
            <app-sticker name="campus" [size]="15" />
            <span>{{ vue() === 'ANNUAIRE' ? 'Mes dossiers' : 'Annuaire & Services' }}</span>
          </button>
          <button class="btn topbar-btn" type="button" (click)="ouvrirNotifs.set(!ouvrirNotifs())">
            <app-sticker name="notif" [size]="15" />
            <span>Notifications</span>
            @if (nonLues() > 0) {
              <span class="notif-badge">{{ nonLues() }}</span>
            }
          </button>
          <a class="btn topbar-btn" routerLink="/guichet">Guichet Live</a>
          <a class="btn topbar-btn" routerLink="/verifier">Vérifier QR</a>
          <a
            class="btn topbar-btn"
            routerLink="/assistant"
            title="Ouvrir la page plein écran d'Assane · Aide UASZ"
          >
            <app-sticker name="chat" [size]="15" />
            <span>Aide UASZ</span>
          </a>
          <button class="btn topbar-btn" type="button" (click)="auth.deconnexion()">Déconnexion</button>
        </div>
      </div>
    </header>

    <main class="page page-narrow">
      @if (ouvrirNotifs()) {
        <section class="notif-panel">
          <div class="bloc-header" style="margin-bottom: 6px">
            <h2>Notifications ({{ nonLues() }} non lue(s))</h2>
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
                  @if (n.dossierId) {
                    <a class="btn secondaire sm" [routerLink]="['/etudiant/dossier', n.dossierId]" (click)="lire(n)">
                      Ouvrir
                    </a>
                  }
                </li>
              }
            </ul>
          }
        </section>
      }

      @if (erreur()) {
        <div class="erreur" role="alert" style="margin-bottom: 16px">
          <span>{{ erreur() }}</span>
          <button class="btn secondaire sm" type="button" (click)="charger()">Réessayer</button>
        </div>
      }

      <!-- VUE 1 : ACCUEIL MODERNE & DYNAMIQUE -->
      @if (vue() === 'LISTE') {
        <section class="hero-banner">
          <div>
            <div class="hero-kicker">✦ Espace Étudiant · Année 2025–2026</div>
            <h1>Bonjour {{ session?.nom }}</h1>
            <p>
              Dépose tes demandes en ligne, suis leur validation en direct et télécharge tes documents
              officiels sécurisés par QR code.
            </p>
            <div class="hero-actions">
              <button class="btn gold" type="button" (click)="ouvrirNouvelleDemande()">
                + Nouvelle démarche
              </button>
              <a class="btn glass" routerLink="/guichet">
                <app-sticker name="guichet" [size]="17" /> Guichet Scolarité
                @if (attenteGuichet() !== null) {
                  <span>· ~{{ attenteGuichet() }} min</span>
                }
              </a>
            </div>
          </div>

          <div class="student-id-card">
            <div class="id-card-top">
              <span>Carte Étudiant UASZ</span>
              <span>● Actif</span>
            </div>
            <div>
              <div class="id-card-name">{{ session?.nom }}</div>
              <div class="id-card-meta">
                {{ session?.niveau || 'Licence 3' }} · {{ session?.filiere || 'UASZ Ziguinchor' }}
              </div>
            </div>
            <div class="id-card-footer">
              <span class="id-card-num">{{ session?.matricule || 'N° étudiant' }}</span>
              <span>{{ compteurStatut('ACCEPTE') }} PDF validé(s)</span>
            </div>
          </div>
        </section>

        <!-- Indicateurs visuels colorés -->
        <section class="summary-grid">
          <div class="summary-card s-total">
            <span class="summary-icon sticker-badge sm"><app-sticker name="dossier" [size]="22" /></span>
            <div>
              <div class="summary-val">{{ dossiers().length }}</div>
              <div class="summary-lbl">Total dossiers</div>
            </div>
          </div>
          <div class="summary-card s-action">
            <span class="summary-icon sticker-badge sm"><app-sticker name="attente" [size]="22" /></span>
            <div>
              <div class="summary-val">{{ compteurAction() }}</div>
              <div class="summary-lbl">À compléter</div>
            </div>
          </div>
          <div class="summary-card s-examen">
            <span class="summary-icon sticker-badge sm"><app-sticker name="loupe" [size]="22" /></span>
            <div>
              <div class="summary-val">{{ compteurStatut('EN_EXAMEN') }}</div>
              <div class="summary-lbl">En examen</div>
            </div>
          </div>
          <div class="summary-card s-valide">
            <span class="summary-icon sticker-badge sm"><app-sticker name="valide" [size]="22" /></span>
            <div>
              <div class="summary-val">{{ compteurStatut('ACCEPTE') }}</div>
              <div class="summary-lbl">Validés (PDF)</div>
            </div>
          </div>
        </section>

        <!-- Catalogue visuel dynamique des démarches -->
        <div class="section-title">
          <h2>Catalogue des démarches UASZ</h2>
          <span class="discret">Clique sur une démarche pour démarrer</span>
        </div>

        <section class="quick-grid">
          @for (p of catalogue(); track p.code) {
            <button class="quick-tile" type="button" (click)="ouvrirNouvelleDemande(p.code)">
              <span class="quick-icon sticker-badge"><app-sticker [name]="p.code" [size]="24" /></span>
              <strong>{{ p.libelle }}</strong>
              <small>{{ p.serviceCompetent }} · {{ p.delaiJours }} j</small>
            </button>
          }
        </section>

        <!-- Suivi des dossiers -->
        <div class="section-title">
          <h2>Mes dossiers ({{ dossiers().length }})</h2>
          <div class="tabs" style="margin-bottom: 0">
            <button class="tab-btn" [class.actif]="filtreStatut() === 'TOUS'" type="button" (click)="filtreStatut.set('TOUS')">
              Tous <span class="tab-count">{{ dossiers().length }}</span>
            </button>
            <button class="tab-btn" [class.actif]="filtreStatut() === 'A_COMPLETER'" type="button" (click)="filtreStatut.set('A_COMPLETER')">
              À compléter <span class="tab-count">{{ compteurAction() }}</span>
            </button>
            <button class="tab-btn" [class.actif]="filtreStatut() === 'EN_EXAMEN'" type="button" (click)="filtreStatut.set('EN_EXAMEN')">
              En examen <span class="tab-count">{{ compteurStatut('EN_EXAMEN') }}</span>
            </button>
            <button class="tab-btn" [class.actif]="filtreStatut() === 'ACCEPTE'" type="button" (click)="filtreStatut.set('ACCEPTE')">
              Validés <span class="tab-count">{{ compteurStatut('ACCEPTE') }}</span>
            </button>
          </div>
        </div>

        @if (chargement()) {
          <p class="vide">Chargement de tes dossiers…</p>
        } @else if (dossiersFiltres().length === 0) {
          <div class="vide">
            Aucun dossier dans cette catégorie.
            <div style="margin-top: 10px">
              <button class="btn sm" type="button" (click)="ouvrirNouvelleDemande()">+ Créer une démarche</button>
            </div>
          </div>
        } @else {
          <div class="dossier-modern-list">
            @for (d of dossiersFiltres(); track d.id) {
              <div [class]="'dossier-modern statut-' + d.statut">
                <div>
                  <div class="dossier-titre">
                    <span>{{ d.libelleDemande }}</span>
                    <span [class]="'badge ' + d.statut">{{ libelleStatut(d.statut) }}</span>
                  </div>
                  <div class="discret">
                    Dossier #{{ d.id }} · {{ d.serviceCompetent }} · {{ d.dateDepot | date: 'dd/MM/yyyy' }}
                    @if (d.statut !== 'ACCEPTE' && d.statut !== 'REFUSE') {
                      · <strong class="inline-sticker"><app-sticker name="delai" [size]="14" /> Délai estimé IA : ~{{ d.delaiEstimeJours }} j</strong>
                    }
                  </div>
                  <div class="mini-progress-wrap">
                    <div class="mini-progress">
                      <div class="mini-progress-bar" [style.width.%]="progression(d.statut)"></div>
                    </div>
                    <small class="discret" style="margin: 0">{{ etapeTexte(d.statut) }}</small>
                  </div>
                </div>

                <div class="dossier-actions">
                  @if (d.statut === 'ACCEPTE') {
                    <button class="btn succes sm" type="button" (click)="telechargerPdfDirect(d)">
                      ↓ PDF officiel
                    </button>
                  }
                  <a class="btn secondaire sm" [routerLink]="['/etudiant/dossier', d.id]">
                    {{ d.statut === 'A_COMPLETER' || d.statut === 'RECU' ? 'Compléter →' : 'Détails →' }}
                  </a>
                </div>
              </div>
            }
          </div>
        }
      }

      <!-- VUE 2 : FORMULAIRE DÉDIÉ NOUVELLE DEMANDE -->
      @if (vue() === 'NOUVEAU') {
        <div class="page-header">
          <div>
            <h1>Nouvelle démarche</h1>
            <p class="discret">Sélectionne ta démarche ou laisse l'IA t'orienter en une phrase.</p>
          </div>
          <button class="btn secondaire sm" type="button" (click)="vue.set('LISTE')">
            ← Retour à l'accueil
          </button>
        </div>

        <section class="bloc">
          <div style="margin-bottom: 16px; padding-bottom: 14px; border-bottom: 1px solid var(--bord)">
            <label for="iaTxt" class="inline-sticker" style="margin-top: 0"><app-sticker name="ia" [size]="16" /> Orientation intelligente (facultatif)</label>
            <div class="ligne">
              <div>
                <input
                  id="iaTxt"
                  name="iaTxt"
                  type="text"
                  placeholder="Ex. Je veux faire signer ma convention de stage de L3…"
                  [(ngModel)]="phraseIa"
                  (keyup.enter)="orienterParIa()"
                />
              </div>
              <button
                class="btn secondaire"
                type="button"
                [disabled]="iaEnCours()"
                (click)="orienterParIa()"
              >
                {{ iaEnCours() ? 'Analyse…' : 'Proposer (IA)' }}
              </button>
            </div>
            <div class="chips-preview" style="margin-top: 8px">
              <span>Exemples rapides :</span>
              <button
                class="chip"
                style="cursor: pointer"
                type="button"
                (click)="testerExempleIa('Je veux faire signer ma convention de stage en entreprise')"
              >
                Stage
              </button>
              <button
                class="chip"
                style="cursor: pointer"
                type="button"
                (click)="testerExempleIa('Je souhaite renouveler ma bourse universitaire')"
              >
                Bourse
              </button>
              <button
                class="chip"
                style="cursor: pointer"
                type="button"
                (click)="testerExempleIa('Il y a une erreur sur ma note de partiel')"
              >
                Réclamation note
              </button>
            </div>
            @if (conseilIa()) {
              <div class="info" style="flex-direction: column; align-items: flex-start; gap: 8px">
                <span>{{ conseilIa() }}</span>
                @if (iaSelectionPrete()) {
                  <button
                    class="btn sm"
                    type="button"
                    [disabled]="creation()"
                    (click)="creer()"
                  >
                    {{ creation() ? 'Création…' : 'Créer « ' + libelleDemarche(typeChoisi()) + ' » et joindre mes pièces →' }}
                  </button>
                }
                @if (alternativesIa().length > 0) {
                  <div class="chips-preview" style="margin-top: 2px">
                    <span>Pistes IA (clique pour choisir) :</span>
                    @for (alt of alternativesIa(); track alt.categorie) {
                      <button
                        class="chip"
                        style="cursor: pointer"
                        type="button"
                        (click)="changerTypeDemande(alt.categorie)"
                      >
                        {{ libelleDemarche(alt.categorie) }} ({{ Math.round(alt.probabilite * 100) }} %)
                      </button>
                    }
                  </div>
                }
              </div>
            }
          </div>

          <form (ngSubmit)="creer()">
            <label for="type" style="margin-top: 0">Démarche souhaitée</label>
            <select
              id="type"
              name="type"
              [ngModel]="typeChoisi()"
              (ngModelChange)="changerTypeDemande($event)"
            >
              @for (p of catalogue(); track p.code) {
                <option [value]="p.code">{{ p.libelle }}</option>
              }
            </select>

            @if (procedureChoisie(); as proc) {
              <p class="discret" style="margin-top: 8px">
                {{ proc.serviceCompetent }} · Délai habituel : <strong>{{ proc.delaiJours }} jour(s)</strong>
              </p>
              @if (delaiEstime(); as est) {
                <div class="info" style="margin-top: 8px; margin-bottom: 8px">
                  <span>
                    <strong class="inline-sticker"><app-sticker name="delai" [size]="15" /> Délai estimé IA : {{ est.delaiEstimeJours }} jour(s)</strong>
                    (Charge {{ est.niveauCharge }} · {{ est.dossiersEnAttenteService }} dossier(s) en attente) —
                    {{ est.explication }}
                  </span>
                </div>
              }
              <div class="chips-preview">
                <span>Pièces à joindre :</span>
                @for (piece of proc.piecesRequises; track piece) {
                  <span class="chip">{{ libellePiece(piece) }}</span>
                }
              </div>
            }

            <label for="comm">Précision pour l'agent (facultatif)</label>
            <input
              id="comm"
              name="commentaire"
              type="text"
              placeholder="Ex. Pour mon dossier de stage ou de bourse…"
              [(ngModel)]="commentaire"
            />

            <details style="margin-top: 12px">
              <summary style="cursor: pointer; font-size: 0.85rem; color: var(--discret)">
                Option : indiquer une date limite souhaitée
              </summary>
              <div style="max-width: 240px; margin-top: 8px">
                <input id="limite" name="limite" type="date" [(ngModel)]="dateLimite" />
              </div>
            </details>

            <label class="consent-row">
              <input type="checkbox" name="consentement" [(ngModel)]="consentementCdp" />
              <span>
                J'autorise l'UASZ à traiter mes pièces pour cette démarche (Loi n° 2008-12 — CDP).
              </span>
            </label>

            <div class="decision-actions">
              <button class="btn" type="submit" [disabled]="creation() || !typeChoisi() || !consentementCdp">
                {{ creation() ? 'Création…' : 'Créer et joindre mes pièces →' }}
              </button>
              <button class="btn secondaire" type="button" (click)="vue.set('LISTE')">Annuler</button>
            </div>
          </form>
        </section>
      }
      <!-- VUE 3 : ANNUAIRE ADMINISTRATIF, ENSEIGNANTS (PRO) & COURS -->
      @if (vue() === 'ANNUAIRE') {
        <div class="page-header">
          <div>
            <h1>Annuaire & Services Administratifs UASZ</h1>
            <p class="discret">
              Contacts officiels, horaires des services et informations strictement professionnelles des enseignants & cours.
            </p>
          </div>
          <button class="btn secondaire sm" type="button" (click)="vue.set('LISTE')">← Retour à mes dossiers</button>
        </div>

        <section class="bloc">
          <h2 class="inline-sticker"><app-sticker name="campus" [size]="20" /> Services administratifs & horaires</h2>
          <div class="ufr-grid">
            @for (srv of servicesAdmin; track srv.nom) {
              <div class="ufr-card">
                <h3 class="inline-sticker"><app-sticker [name]="srv.sticker" [size]="20" /> {{ srv.nom }}</h3>
                <div class="discret" style="margin-bottom: 6px">{{ srv.mission }}</div>
                <div style="font-size: 0.84rem">
                  <div><strong>Lieu :</strong> {{ srv.lieu }}</div>
                  <div><strong>Horaires :</strong> {{ srv.horaires }}</div>
                  <div><strong>E-mail pro :</strong> <code>{{ srv.email }}</code></div>
                </div>
              </div>
            }
          </div>
        </section>

        <section class="bloc">
          <div class="toolbar-row">
            <div>
              <h2 class="inline-sticker" style="margin: 0"><app-sticker name="profs" [size]="20" /> Enseignants, Cours & Permanences (Infos professionnelles)</h2>
              <small class="discret">
                Conformité CDP (Loi n° 2008-12) : uniquement les coordonnées professionnelles universitaires (aucune donnée personnelle).
              </small>
            </div>
            <input
              type="search"
              placeholder="Rechercher un prof, un cours, une UFR ou filière…"
              [ngModel]="rechercheAnnuaire()"
              (ngModelChange)="rechercheAnnuaire.set($event)"
            />
          </div>

          <div class="table-wrap">
            <table class="data-table">
              <thead>
                <tr>
                  <th>Enseignant / Responsable</th>
                  <th>UFR & Département</th>
                  <th>Cours / Modules</th>
                  <th>Bureau & Permanence</th>
                  <th>Contact pro</th>
                </tr>
              </thead>
              <tbody>
                @for (p of annuaireFiltre(); track p.email) {
                  <tr>
                    <td>
                      <div><strong>{{ p.nom }}</strong></div>
                      <small class="discret">{{ p.fonction }}</small>
                    </td>
                    <td>
                      <div>{{ p.ufr }}</div>
                      <small class="discret">{{ p.departement }}</small>
                    </td>
                    <td>
                      <div class="chips-preview">
                        @for (c of p.cours; track c) {
                          <span class="chip">{{ c }}</span>
                        }
                      </div>
                    </td>
                    <td>
                      <div>{{ p.bureau }}</div>
                      <small class="discret">{{ p.permanence }}</small>
                    </td>
                    <td><code>{{ p.email }}</code></td>
                  </tr>
                }
              </tbody>
            </table>
          </div>
        </section>
      }
    </main>
  `,
})
export class EtudiantPage implements OnInit {
  auth = inject(AuthService);
  private service = inject(DossierService);
  private router = inject(Router);
  private route = inject(ActivatedRoute);

  session = this.auth.session();
  vue = signal<'LISTE' | 'NOUVEAU' | 'ANNUAIRE'>('LISTE');
  rechercheAnnuaire = signal('');

  readonly servicesAdmin = [
    {
      sticker: 'campus',
      nom: 'Scolarité Centrale',
      mission: 'Inscriptions, cartes étudiant, certificats de scolarité et attestations.',
      lieu: 'Bâtiment Administratif · Rez-de-chaussée',
      horaires: 'Lun – Ven · 08h00 à 16h30',
      email: 'scolarite@uasz.sn',
    },
    {
      sticker: 'bourse',
      nom: 'Service des Bourses',
      mission: 'Constitution et suivi des dossiers de bourses nationales et d’études.',
      lieu: 'Bâtiment Administratif · 1er étage, Porte 104',
      horaires: 'Lun – Ven · 08h30 à 16h00',
      email: 'bourses@uasz.sn',
    },
    {
      sticker: 'aide_sociale',
      nom: 'Service des Œuvres Sociales',
      mission: 'Aide sociale universitaire, accompagnement social et soutien étudiant.',
      lieu: 'Pavillon Social · Campus Diabir',
      horaires: 'Lun – Ven · 08h30 à 16h00',
      email: 'social@uasz.sn',
    },
    {
      sticker: 'stage',
      nom: 'Direction des Stages & UFR',
      mission: 'Conventions de stage, partenariats entreprises et insertion pro.',
      lieu: 'Bâtiment Pédagogique · Porte 208',
      horaires: 'Lun – Ven · 09h00 à 16h00',
      email: 'stages@uasz.sn',
    },
  ];

  readonly annuairePro = [
    {
      nom: 'Dr. Ousseynou Mbaye',
      fonction: 'Enseignant-Chercheur',
      ufr: 'UFR-ST',
      departement: 'Informatique (L2I)',
      cours: ['Intelligence Artificielle', 'Machine Learning', 'IoT'],
      bureau: 'Bâtiment Sciences · Bureau I-12',
      permanence: 'Mar & Jeu · 10h00 – 12h00',
      email: 'o.mbaye@uasz.sn',
    },
    {
      nom: 'Pr. Ibrahima Diagne',
      fonction: 'Chef de Département Informatique',
      ufr: 'UFR-ST',
      departement: 'Informatique (L2I / SIL)',
      cours: ['Génie Logiciel', 'Architecture SI'],
      bureau: 'Bâtiment Sciences · Bureau I-01',
      permanence: 'Lun & Mer · 11h00 – 13h00',
      email: 'dept.info@uasz.sn',
    },
    {
      nom: 'Dr. Mariama Diallo',
      fonction: 'Responsable Pédagogique MIO',
      ufr: 'UFR-SES',
      departement: 'Management Informatisé (MIO)',
      cours: ['Systèmes d’Information', 'Gestion de Projet'],
      bureau: 'Bâtiment SES · Bureau S-08',
      permanence: 'Mar & Ven · 09h30 – 11h30',
      email: 'mio.ses@uasz.sn',
    },
    {
      nom: 'Dr. Cheikh Fall',
      fonction: 'Responsable Licence Droit',
      ufr: 'UFR-SES',
      departement: 'Droit (Sciences Juridiques)',
      cours: ['Droit des Affaires', 'Droit du Numérique'],
      bureau: 'Bâtiment SES · Bureau D-04',
      permanence: 'Lun & Jeu · 14h00 – 16h00',
      email: 'droit.ses@uasz.sn',
    },
    {
      nom: 'Dr. Aminata Sane',
      fonction: 'Chef de Département Lettres Modernes',
      ufr: 'UFR-LASHU',
      departement: 'Lettres Modernes',
      cours: ['Littérature Francophone', 'Méthodologie'],
      bureau: 'Bâtiment LASHU · Bureau L-05',
      permanence: 'Mer · 10h00 – 13h00',
      email: 'lettres.lashu@uasz.sn',
    },
    {
      nom: 'Pr. Moussa Ndiaye',
      fonction: 'Coordinateur Études Médicales',
      ufr: 'UFR-2S',
      departement: 'Médecine et Sciences de la Santé',
      cours: ['Santé Publique', 'Stages Hospitaliers'],
      bureau: 'Pavillon Santé · Bureau M-02',
      permanence: 'Mar & Jeu · 14h00 – 16h00',
      email: 'ufr2s@uasz.sn',
    },
  ];

  annuaireFiltre = computed(() => {
    const q = this.rechercheAnnuaire().trim().toLowerCase();
    if (!q) return this.annuairePro;
    return this.annuairePro.filter(
      (p) =>
        p.nom.toLowerCase().includes(q) ||
        p.ufr.toLowerCase().includes(q) ||
        p.departement.toLowerCase().includes(q) ||
        p.fonction.toLowerCase().includes(q) ||
        p.cours.some((c) => c.toLowerCase().includes(q))
    );
  });

  catalogue = signal<ProcedureDto[]>([]);
  dossiers = signal<Dossier[]>([]);
  notifications = signal<NotificationDto[]>([]);
  nonLues = signal(0);
  ouvrirNotifs = signal(false);
  attenteGuichet = signal<number | null>(null);

  typeChoisi = signal('');
  filtreStatut = signal<'TOUS' | Statut>('TOUS');
  dateLimite = '';
  commentaire = '';
  phraseIa = '';
  consentementCdp = true;

  erreur = signal('');
  conseilIa = signal('');
  iaSelectionPrete = signal(false);
  alternativesIa = signal<{ categorie: string; service: string; probabilite: number }[]>([]);
  delaiEstime = signal<DelaiEstimationDto | null>(null);
  iaEnCours = signal(false);
  readonly Math = Math;
  chargement = signal(true);
  creation = signal(false);

  procedureChoisie = computed(
    () => this.catalogue().find((p) => p.code === this.typeChoisi()) ?? null
  );

  dossiersFiltres = computed(() => {
    const f = this.filtreStatut();
    if (f === 'TOUS') return this.dossiers();
    if (f === 'A_COMPLETER') {
      return this.dossiers().filter((d) => d.statut === 'A_COMPLETER' || d.statut === 'RECU');
    }
    return this.dossiers().filter((d) => d.statut === f);
  });

  compteurAction = computed(
    () => this.dossiers().filter((d) => d.statut === 'RECU' || d.statut === 'A_COMPLETER').length
  );

  libelleStatut = libelleStatut;
  libellePiece = libellePiece;

  ngOnInit(): void {
    this.charger();
    this.route.queryParams.subscribe((params) => {
      const code = params['demarche'];
      const vueParam = params['vue'];
      if (code) {
        this.ouvrirNouvelleDemande(String(code));
      } else if (vueParam === 'NOUVEAU') {
        this.ouvrirNouvelleDemande();
      }
    });
  }

  iconeDemarche(code: string): string {
    const map: Record<string, string> = {
      ATTESTATION: '🎓',
      CERTIFICAT_SCOLARITE: '📄',
      RELEVE_NOTES: '📊',
      BOURSE: '💰',
      AIDE_SOCIALE: '🤝',
      CONVENTION_STAGE: '💼',
      RECLAMATION_NOTE: '📝',
    };
    return map[code] ?? '📌';
  }

  progression(s: Statut): number {
    switch (s) {
      case 'RECU': return 25;
      case 'A_COMPLETER': return 40;
      case 'EN_EXAMEN': return 75;
      case 'ACCEPTE': return 100;
      case 'REFUSE': return 100;
    }
  }

  etapeTexte(s: Statut): string {
    switch (s) {
      case 'RECU': return 'Étape 1/4 · Pièces à joindre';
      case 'A_COMPLETER': return 'Action requise · Complément demandé';
      case 'EN_EXAMEN': return 'Étape 3/4 · En cours de vérification';
      case 'ACCEPTE': return 'Terminé · Document officiel prêt';
      case 'REFUSE': return 'Refusé · Recours possible';
    }
  }

  ouvrirNouvelleDemande(code?: string): void {
    const cible = code || this.typeChoisi();
    if (cible) {
      this.typeChoisi.set(cible);
      this.chargerEstimationDelai(cible);
    }
    this.conseilIa.set('');
    this.iaSelectionPrete.set(false);
    this.alternativesIa.set([]);
    this.vue.set('NOUVEAU');
  }

  libelleDemarche(code: string): string {
    return this.catalogue().find((p) => p.code === code)?.libelle ?? code;
  }

  changerTypeDemande(code: string): void {
    this.typeChoisi.set(code);
    this.chargerEstimationDelai(code);
  }

  private chargerEstimationDelai(code: string): void {
    if (!code) return;
    this.service.iaEstimerDelai(code).subscribe({
      next: (est) => this.delaiEstime.set(est),
      error: () => this.delaiEstime.set(null),
    });
  }

  compteurStatut(s: Statut): number {
    return this.dossiers().filter((d) => d.statut === s).length;
  }

  charger(): void {
    this.erreur.set('');
    this.chargement.set(true);
    this.service.catalogue().subscribe({
      next: (cat) => {
        this.catalogue.set(cat);
        if (!this.typeChoisi() && cat.length > 0) {
          this.typeChoisi.set(cat[0].code);
        }
      },
      error: (e: HttpErrorResponse) => this.erreur.set(messageErreur(e)),
    });
    this.service.mesDossiers().subscribe({
      next: (liste) => {
        this.dossiers.set(liste);
        this.chargement.set(false);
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
    this.service.iotEtat().subscribe({
      next: (e) => this.attenteGuichet.set(e.tempsAttenteEstimeMin ?? null),
    });
  }

  telechargerPdfDirect(d: Dossier): void {
    this.service.telechargerPdfEtudiant(d.id).subscribe({
      next: (blob) => {
        const url = URL.createObjectURL(blob);
        const a = document.createElement('a');
        a.href = url;
        a.download = `UASZ_Dossier_${d.id}.pdf`;
        a.click();
        setTimeout(() => URL.revokeObjectURL(url), 15000);
      },
      error: (e: HttpErrorResponse) => this.erreur.set(messageErreur(e)),
    });
  }

  lire(n: NotificationDto): void {
    if (!n.lue) {
      this.service.marquerNotificationLue(n.id).subscribe(() => this.charger());
    }
  }

  toutLire(): void {
    this.service.toutMarquerNotificationsLues().subscribe(() => this.charger());
  }

  testerExempleIa(exemple: string): void {
    this.phraseIa = exemple;
    this.orienterParIa();
  }

  orienterParIa(): void {
    const q = this.phraseIa.trim();
    if (!q) {
      this.iaSelectionPrete.set(false);
      this.alternativesIa.set([]);
      this.conseilIa.set(
        "Écris en une phrase ce que tu veux demander (ou clique sur un exemple ci-dessus) puis appuie sur Proposer (IA)."
      );
      return;
    }
    this.iaEnCours.set(true);
    this.conseilIa.set('');
    this.iaSelectionPrete.set(false);
    this.alternativesIa.set([]);
    this.service.iaOrienter(q).subscribe({
      next: (res) => {
        this.iaEnCours.set(false);
        const pct = Math.round(res.confiance * 100);
        if (res.categorie && !res.verificationHumaineRequise) {
          this.typeChoisi.set(res.categorie);
          this.chargerEstimationDelai(res.categorie);
          this.iaSelectionPrete.set(true);
          this.conseilIa.set(
            `✅ « ${this.libelleDemarche(res.categorie)} » a été pré-sélectionnée dans le formulaire ci-dessous (${pct} % de confiance · ${res.serviceCompetent}). Clique sur le bouton vert pour continuer !`
          );
        } else {
          this.alternativesIa.set((res.alternatives ?? []).filter((a) => a.probabilite >= 0.12));
          this.conseilIa.set(
            `Confiance modérée (${pct} %) — contrôle humain activé : choisis une piste ci-dessous ou précise ta phrase.`
          );
        }
      },
      error: (e: HttpErrorResponse) => {
        this.iaEnCours.set(false);
        this.erreur.set(messageErreur(e));
      },
    });
  }

  creer(): void {
    this.erreur.set('');
    this.creation.set(true);
    this.service
      .creer(this.typeChoisi(), this.dateLimite || null, this.commentaire, this.consentementCdp)
      .subscribe({
        next: (d) => {
          this.creation.set(false);
          this.router.navigate(['/etudiant/dossier', d.id]);
        },
        error: (e: HttpErrorResponse) => {
          this.erreur.set(messageErreur(e));
          this.creation.set(false);
        },
      });
  }
}
