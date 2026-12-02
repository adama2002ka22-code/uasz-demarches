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
  PilotageIaDto,
  ProcedureDto,
  StatsResponse,
  Statut,
  UtilisateurAdminDto,
  libellePiece,
  libelleStatut,
} from '../dossier.models';
import { UASZ_UFRS, departementsOfficiels, filieresOfficielles } from '../uasz-structure';
import { UaszSticker } from '../uasz-sticker.component';

type SectionAdmin = 'APERCU' | 'DOSSIERS' | 'ETUDIANTS' | 'AGENTS' | 'CATALOGUE' | 'IA';
type PeriodeFiltre = 'TOUT' | 'SEMAINE' | 'MOIS' | 'SEMESTRE' | 'ANNEE';

@Component({
  selector: 'app-admin',
  standalone: true,
  imports: [FormsModule, RouterLink, DatePipe, UaszSticker],
  template: `
    <div class="admin-shell">
      <!-- MENU LATÉRAL CLAIR (ÉPURÉ & ORIENTÉ MÉTIER) -->
      <aside class="admin-sidebar">
        <div class="admin-sidebar-head">
          <a class="brand" routerLink="/">
            <img class="uasz-logo-img sm" src="/images/logo-uasz.png" alt="Logo UASZ" />
            <div>
              <div class="brand-title">Admin UASZ</div>
              <div class="brand-sub">{{ session?.nom }}</div>
            </div>
          </a>
          <button
            class="admin-mobile-toggle"
            type="button"
            (click)="menuMobileOuvert.set(!menuMobileOuvert())"
            [attr.aria-expanded]="menuMobileOuvert()"
          >
            {{ menuMobileOuvert() ? '✕ Fermer' : '☰ Menu' }}
          </button>
        </div>

        <div class="sidebar-drawer" [class.ouvert]="menuMobileOuvert()">

        <div>
          <div class="sidebar-section">Pilotage</div>
          <nav class="sidebar-nav">
            <button class="nav-item" [class.actif]="section() === 'APERCU'" type="button" (click)="ouvrir('APERCU')">
              <span class="nav-item-left"><app-sticker name="releve" [size]="16" /> Vue d'ensemble</span>
            </button>
            <button class="nav-item" [class.actif]="section() === 'DOSSIERS'" type="button" (click)="ouvrir('DOSSIERS')">
              <span class="nav-item-left"><app-sticker name="dossier" [size]="16" /> Recherche Dossiers</span>
              <span class="nav-pill">{{ dossiers().length }}</span>
            </button>
            <button class="nav-item" [class.actif]="section() === 'CATALOGUE'" type="button" (click)="ouvrir('CATALOGUE')">
              <span class="nav-item-left"><app-sticker name="catalogue" [size]="16" /> Démarches</span>
              <span class="nav-pill">{{ procedures().length }}</span>
            </button>
          </nav>
        </div>

        <div>
          <div class="sidebar-section">Communauté</div>
          <nav class="sidebar-nav">
            <button class="nav-item" [class.actif]="section() === 'ETUDIANTS'" type="button" (click)="ouvrir('ETUDIANTS')">
              <span class="nav-item-left"><app-sticker name="etudiants" [size]="16" /> Étudiants</span>
              <span class="nav-pill">{{ etudiants().length }}</span>
            </button>
            <button class="nav-item" [class.actif]="section() === 'AGENTS'" type="button" (click)="ouvrir('AGENTS')">
              <span class="nav-item-left"><app-sticker name="equipe" [size]="16" /> Agents & Équipe</span>
              <span class="nav-pill">{{ staff().length }}</span>
            </button>
          </nav>
        </div>

        <div>
          <div class="sidebar-section">Accès rapides</div>
          <nav class="sidebar-nav">
            <a class="nav-item" routerLink="/agent">
              <span class="nav-item-left"><app-sticker name="valide" [size]="16" /> Espace Agent</span>
            </a>
            <a class="nav-item" routerLink="/guichet">
              <span class="nav-item-left"><app-sticker name="guichet" [size]="16" /> Guichet Live</span>
            </a>
            <a class="nav-item" routerLink="/verifier">
              <span class="nav-item-left"><app-sticker name="loupe" [size]="16" /> Vérifier QR</span>
            </a>
          </nav>
        </div>

        <div class="sidebar-footer">
          <button class="nav-item" [class.actif]="section() === 'IA'" type="button" (click)="ouvrir('IA')">
            <span class="nav-item-left"><app-sticker name="reglages" [size]="16" /> Diagnostics IA</span>
          </button>
          <a class="nav-item" routerLink="/">
            <span class="nav-item-left"><app-sticker name="accueil" [size]="16" /> Page d'accueil</span>
          </a>
          <button class="nav-item" type="button" (click)="auth.deconnexion()">
            <span class="nav-item-left"><app-sticker name="sortie" [size]="16" /> Déconnexion</span>
          </button>
        </div>
        </div>
      </aside>

      <!-- CONTENU PRINCIPAL -->
      <main class="admin-main">
        <!-- BARRE DE RECHERCHE INSTANTANÉE GLOBALE (STYLE COMMANDE DIRECTE) -->
        <div class="quick-cmd-wrap">
          <div class="quick-cmd-bar">
            <span class="quick-cmd-ico"><app-sticker name="express" [size]="18" /></span>
            <input
              type="search"
              placeholder="Recherche instantanée : étudiant, n° carte (202201746), dossier # ou démarche…"
              [ngModel]="commandeRapide()"
              (ngModelChange)="commandeRapide.set($event)"
            />
            @if (commandeRapide()) {
              <button class="btn secondaire sm" type="button" (click)="commandeRapide.set('')">Effacer</button>
            }
          </div>
          @if (resultatsRapides().length > 0) {
            <div class="quick-cmd-results">
              @for (item of resultatsRapides(); track item.cle) {
                <button class="quick-cmd-item" type="button" (click)="executerResultatRapide(item)">
                  <span class="quick-cmd-type">{{ item.badge }}</span>
                  <div class="quick-cmd-text">
                    <strong>{{ item.titre }}</strong>
                    <small class="discret">{{ item.sousTitre }}</small>
                  </div>
                  <span class="discret">→</span>
                </button>
              }
            </div>
          }
        </div>
        @if (erreur()) {
          <div class="erreur" role="alert" style="margin-bottom: 16px">
            <span>{{ erreur() }}</span>
            <button class="btn secondaire sm" type="button" (click)="chargerTout()">Réessayer</button>
          </div>
        }
        @if (message()) {
          <div class="succes-box" style="margin-bottom: 16px">
            <span>{{ message() }}</span>
            <button class="btn secondaire sm" type="button" (click)="message.set('')">OK</button>
          </div>
        }

        <!-- 1. VUE D'ENSEMBLE ANALYTIQUE (SEMAINE / MOIS / ANNÉE + TOP DÉMARCHES + UFR) -->
        @if (section() === 'APERCU') {
          <div class="page-header">
            <div>
              <h1>Vue d'ensemble</h1>
              <p class="discret">
                Analyse des demandes les plus fréquentes par semaine, mois, semestre, année et par UFR.
              </p>
            </div>
            <div class="dossier-actions">
              <button class="btn secondaire sm" type="button" (click)="chargerTout()">Actualiser</button>
              <button class="btn sm" type="button" (click)="exporterCsv()">↓ Exporter CSV</button>
            </div>
          </div>

          <!-- Sélecteur de période + UFR -->
          <div class="toolbar-row">
            <div class="tabs" style="margin-bottom: 0">
              <button class="tab-btn" [class.actif]="periodeApercu() === 'SEMAINE'" type="button" (click)="periodeApercu.set('SEMAINE')">
                Cette semaine
              </button>
              <button class="tab-btn" [class.actif]="periodeApercu() === 'MOIS'" type="button" (click)="periodeApercu.set('MOIS')">
                Ce mois
              </button>
              <button class="tab-btn" [class.actif]="periodeApercu() === 'SEMESTRE'" type="button" (click)="periodeApercu.set('SEMESTRE')">
                Ce semestre
              </button>
              <button class="tab-btn" [class.actif]="periodeApercu() === 'ANNEE'" type="button" (click)="periodeApercu.set('ANNEE')">
                Cette année
              </button>
              <button class="tab-btn" [class.actif]="periodeApercu() === 'TOUT'" type="button" (click)="periodeApercu.set('TOUT')">
                Tout
              </button>
            </div>

            <div class="ufr-filter-select">
              <select [ngModel]="ufrApercu()" (ngModelChange)="ufrApercu.set($event)">
                <option value="TOUS">Toutes les UFR</option>
                @for (u of ufrsDisponibles(); track u) {
                  <option [value]="u">{{ u }}</option>
                }
              </select>
            </div>
          </div>

          <section class="summary-grid">
            <div class="summary-card s-total">
              <span class="summary-icon sticker-badge sm"><app-sticker name="dossier" [size]="22" /></span>
              <div>
                <div class="summary-val">{{ dossiersApercu().length }}</div>
                <div class="summary-lbl">Demandes ({{ libellePeriode(periodeApercu()) }})</div>
              </div>
            </div>
            <div class="summary-card s-valide">
              <span class="summary-icon sticker-badge sm"><app-sticker name="trophee" [size]="22" /></span>
              <div>
                <div class="summary-val" style="font-size: 1rem">
                  {{ topDemarchesApercu()[0]?.cle || 'Aucune' }}
                </div>
                <div class="summary-lbl">
                  Plus fréquente ({{ topDemarchesApercu()[0]?.valeur || 0 }})
                </div>
              </div>
            </div>
            <div class="summary-card s-examen">
              <span class="summary-icon sticker-badge sm"><app-sticker name="loupe" [size]="22" /></span>
              <div>
                <div class="summary-val">{{ nbApercuParStatut('EN_EXAMEN') }}</div>
                <div class="summary-lbl">En examen</div>
              </div>
            </div>
            <div class="summary-card s-action">
              <span class="summary-icon sticker-badge sm"><app-sticker name="alerte" [size]="22" /></span>
              <div>
                <div class="summary-val">{{ nbApercuEnRetard() }}</div>
                <div class="summary-lbl">En retard SLA</div>
              </div>
            </div>
          </section>

          <div class="stats-grid">
            <section class="bloc">
              <h2>Demandes les plus fréquentes ({{ libellePeriode(periodeApercu()) }})</h2>
              @if (topDemarchesApercu().length === 0) {
                <p class="vide">Aucune demande sur cette période.</p>
              } @else {
                <div class="bar-list">
                  @for (item of topDemarchesApercu(); track item.cle; let idx = $index) {
                    <div class="bar-row">
                      <div class="bar-head">
                        <span>
                          @if (idx === 0) {
                            <span class="badge ACCEPTE" style="margin-right: 6px">#1</span>
                          }
                          {{ item.cle }}
                        </span>
                        <span>{{ item.valeur }} ({{ pourcent(item.valeur, dossiersApercu().length) }} %)</span>
                      </div>
                      <div class="bar-track">
                        <div class="bar-fill" [style.width.%]="pourcent(item.valeur, dossiersApercu().length)"></div>
                      </div>
                    </div>
                  }
                </div>
              }
            </section>

            <section class="bloc">
              <h2>Volume par UFR</h2>
              @if (parUfrApercu().length === 0) {
                <p class="vide">Aucune demande sur cette période.</p>
              } @else {
                <div class="bar-list">
                  @for (item of parUfrApercu(); track item.cle) {
                    <div class="bar-row">
                      <div class="bar-head">
                        <span>{{ item.cle }}</span>
                        <span>{{ item.valeur }}</span>
                      </div>
                      <div class="bar-track">
                        <div class="bar-fill" [style.width.%]="pourcent(item.valeur, dossiersApercu().length)"></div>
                      </div>
                    </div>
                  }
                </div>
              }
            </section>

            <section class="bloc">
              <h2>Répartition par statut</h2>
              <div class="bar-list">
                @for (item of parStatutApercu(); track item.cle) {
                  <div class="bar-row">
                    <div class="bar-head">
                      <span>{{ libelleStatut(item.cle) }}</span>
                      <span>{{ item.valeur }}</span>
                    </div>
                    <div class="bar-track">
                      <div class="bar-fill" [style.width.%]="pourcent(item.valeur, dossiersApercu().length)"></div>
                    </div>
                  </div>
                }
              </div>
            </section>
          </div>
        }

        <!-- 2. RECHERCHE MULTI-CRITÈRES STYLE SQL -->
        @if (section() === 'DOSSIERS') {
          <div class="page-header">
            <div>
              <h1>Recherche multi-critères des dossiers</h1>
              <p class="discret">
                Combine UFR, département, filière, démarche, étudiant et période comme une requête SQL.
              </p>
            </div>
            <div class="dossier-actions">
              <button class="btn secondaire sm" type="button" (click)="exporterCsvFiltre()">
                ↓ Exporter cette sélection ({{ dossiersFiltres().length }})
              </button>
              <a class="btn sm" routerLink="/agent">Traiter (Agent) →</a>
            </div>
          </div>

          <section class="bloc">
            <div class="ligne" style="margin-bottom: 10px">
              <div>
                <label for="fQ">Étudiant / N° Carte / #Dossier</label>
                <input
                  id="fQ"
                  type="search"
                  placeholder="Nom, carte 202201746, référence…"
                  [ngModel]="rechercheDossier()"
                  (ngModelChange)="rechercheDossier.set($event); pageDossier.set(1)"
                />
              </div>
              <div>
                <label for="fUfr">UFR</label>
                <select
                  id="fUfr"
                  [ngModel]="filtreUfr()"
                  (ngModelChange)="filtreUfr.set($event); filtreDept.set('TOUS'); filtreFiliere.set('TOUS'); pageDossier.set(1)"
                >
                  <option value="TOUS">Toutes les UFR</option>
                  @for (u of ufrsDisponibles(); track u) {
                    <option [value]="u">{{ u }}</option>
                  }
                </select>
              </div>
              <div>
                <label for="fDept">Département</label>
                <select
                  id="fDept"
                  [ngModel]="filtreDept()"
                  (ngModelChange)="filtreDept.set($event); filtreFiliere.set('TOUS'); pageDossier.set(1)"
                >
                  <option value="TOUS">Tous les départements</option>
                  @for (dep of departementsDisponibles(); track dep) {
                    <option [value]="dep">{{ dep }}</option>
                  }
                </select>
              </div>
              <div>
                <label for="fFil">Filière</label>
                <select
                  id="fFil"
                  [ngModel]="filtreFiliere()"
                  (ngModelChange)="filtreFiliere.set($event); pageDossier.set(1)"
                >
                  <option value="TOUS">Toutes les filières</option>
                  @for (f of filieresDisponibles(); track f) {
                    <option [value]="f">{{ f }}</option>
                  }
                </select>
              </div>
            </div>

            <div class="ligne" style="margin-bottom: 14px">
              <div>
                <label for="fType">Démarche</label>
                <select
                  id="fType"
                  [ngModel]="filtreType()"
                  (ngModelChange)="filtreType.set($event); pageDossier.set(1)"
                >
                  <option value="TOUS">Toutes les démarches</option>
                  @for (p of procedures(); track p.code) {
                    <option [value]="p.code">{{ p.libelle }}</option>
                  }
                </select>
              </div>
              <div>
                <label for="fStat">Statut</label>
                <select
                  id="fStat"
                  [ngModel]="filtreDossier()"
                  (ngModelChange)="filtreDossier.set($event); pageDossier.set(1)"
                >
                  <option value="TOUS">Tous les statuts</option>
                  <option value="RECU">Reçu</option>
                  <option value="A_COMPLETER">À compléter</option>
                  <option value="EN_EXAMEN">En examen</option>
                  <option value="ACCEPTE">Validé</option>
                  <option value="REFUSE">Refusé</option>
                </select>
              </div>
              <div>
                <label for="fPer">Période</label>
                <select
                  id="fPer"
                  [ngModel]="filtrePeriode()"
                  (ngModelChange)="filtrePeriode.set($event); pageDossier.set(1)"
                >
                  <option value="TOUT">Toutes les périodes</option>
                  <option value="SEMAINE">Cette semaine (7 jours)</option>
                  <option value="MOIS">Ce mois (30 jours)</option>
                  <option value="SEMESTRE">Ce semestre (6 mois)</option>
                  <option value="ANNEE">Cette année</option>
                </select>
              </div>
            </div>

            <div class="toolbar-row">
              <div class="dossier-actions">
                <label style="display: inline-flex; align-items: center; gap: 6px; margin: 0; font-weight: 500; cursor: pointer">
                  <input
                    type="checkbox"
                    style="width: auto"
                    [ngModel]="filtreRetardSeul()"
                    (ngModelChange)="filtreRetardSeul.set($event); pageDossier.set(1)"
                  />
                  Uniquement en retard SLA
                </label>
                <button class="btn secondaire sm" type="button" (click)="reinitialiserFiltres()">
                  Réinitialiser les filtres
                </button>
              </div>
              <span class="discret">
                <strong>{{ dossiersFiltres().length }}</strong> résultat(s) sur {{ dossiers().length }}
              </span>
            </div>

            @if (dossiersFiltres().length === 0) {
              <p class="vide">Aucun dossier ne correspond à ces critères.</p>
            } @else {
              <div class="table-wrap">
                <table class="data-table">
                  <thead>
                    <tr>
                      <th>#</th>
                      <th>Étudiant</th>
                      <th>UFR / Département</th>
                      <th>Démarche</th>
                      <th>Statut</th>
                      <th>Date</th>
                    </tr>
                  </thead>
                  <tbody>
                    @for (d of dossiersPagines(); track d.id) {
                      <tr>
                        <td><strong>#{{ d.id }}</strong></td>
                        <td>
                          <div><strong>{{ d.etudiantNom }}</strong></div>
                          @if (d.etudiantMatricule) {
                            <small class="discret">Carte {{ d.etudiantMatricule }}</small>
                          }
                        </td>
                        <td>
                          <div>{{ d.etudiantUfr || '-' }}</div>
                          <small class="discret">
                            {{ d.etudiantDepartement || '' }}
                            @if (d.etudiantFiliere) {
                              · {{ d.etudiantFiliere }}
                            }
                          </small>
                        </td>
                        <td>
                          <div>{{ d.libelleDemande }}</div>
                          <small class="discret">{{ d.serviceCompetent }}</small>
                        </td>
                        <td>
                          <span [class]="'badge ' + d.statut">{{ libelleStatut(d.statut) }}</span>
                          @if (d.enRetard) {
                            <span class="badge-retard" style="margin-left: 6px">Retard</span>
                          }
                          @if (d.anomalieDetectee) {
                            <span class="badge-anomalie" style="margin-left: 6px" [title]="d.motifAnomalie || ''">
                              ⚠️ Alerte IA
                            </span>
                          }
                        </td>
                        <td>{{ d.dateDepot | date: 'dd/MM/yyyy' }}</td>
                      </tr>
                    }
                  </tbody>
                </table>
              </div>

              @if (totalPagesDossiers() > 1) {
                <div class="toolbar-row" style="margin-top: 14px; margin-bottom: 0">
                  <button class="btn secondaire sm" type="button" [disabled]="pageDossier() <= 1" (click)="pageDossier.set(pageDossier() - 1)">
                    ← Précédent
                  </button>
                  <span class="discret">Page {{ pageDossier() }} / {{ totalPagesDossiers() }}</span>
                  <button class="btn secondaire sm" type="button" [disabled]="pageDossier() >= totalPagesDossiers()" (click)="pageDossier.set(pageDossier() + 1)">
                    Suivant →
                  </button>
                </div>
              }
            }
          </section>
        }

        <!-- 3. REGISTRE DES ÉTUDIANTS -->
        @if (section() === 'ETUDIANTS') {
          <div class="page-header">
            <div>
              <h1>Registre des étudiants ({{ etudiants().length }})</h1>
              <p class="discret">
                Importe la liste officielle de la Scolarité : chaque étudiant se connecte avec son e-mail et son n° de carte.
              </p>
            </div>
            <div class="dossier-actions">
              <label class="fichier">
                {{ importEnCours() ? 'Import…' : '↑ Importer CSV Scolarité' }}
                <input type="file" accept=".csv,.txt" (change)="importerCsv($event)" />
              </label>
              <button class="btn sm" type="button" (click)="formEtudiant.set(!formEtudiant())">
                {{ formEtudiant() ? 'Fermer' : '+ Ajouter un étudiant' }}
              </button>
            </div>
          </div>

          @if (formEtudiant()) {
            <section class="bloc">
              <h2>Nouvel étudiant</h2>
              <form (ngSubmit)="creerEtudiant()">
                <div class="ligne">
                  <div>
                    <label for="eMat">N° carte</label>
                    <input id="eMat" name="eMat" placeholder="202300419" [(ngModel)]="newEtud.matricule" required />
                  </div>
                  <div>
                    <label for="eNom">Nom complet</label>
                    <input id="eNom" name="eNom" placeholder="Abdourahmane Diaw" [(ngModel)]="newEtud.nom" required />
                  </div>
                  <div>
                    <label for="eEmail">E-mail institutionnel</label>
                    <input id="eEmail" name="eEmail" type="email" placeholder="nom@uasz.sn" [(ngModel)]="newEtud.email" required />
                  </div>
                </div>
                <div class="ligne" style="margin-top: 10px">
                  <div>
                    <label for="eUfr">UFR</label>
                    <select id="eUfr" name="eUfr" [(ngModel)]="newEtud.ufr" (ngModelChange)="onNewEtudUfrChange($event)">
                      @for (u of ufrsOfficiels; track u.nom) {
                        <option [value]="u.nom">{{ u.nom }}</option>
                      }
                    </select>
                  </div>
                  <div>
                    <label for="eDept">Département</label>
                    <select id="eDept" name="eDept" [(ngModel)]="newEtud.departement" (ngModelChange)="onNewEtudDeptChange($event)">
                      @for (dep of departementsPourNouvelEtud(); track dep) {
                        <option [value]="dep">{{ dep }}</option>
                      }
                    </select>
                  </div>
                  <div>
                    <label for="eFil">Filière</label>
                    <select id="eFil" name="eFil" [(ngModel)]="newEtud.filiere">
                      @for (f of filieresPourNouvelEtud(); track f) {
                        <option [value]="f">{{ f }}</option>
                      }
                    </select>
                  </div>
                  <button class="btn" type="submit" [disabled]="actionEnCours()">Enregistrer</button>
                </div>
              </form>
            </section>
          }

          <section class="bloc">
            <div class="ligne" style="margin-bottom: 12px">
              <div>
                <label for="etQ">Recherche étudiant</label>
                <input
                  id="etQ"
                  type="search"
                  placeholder="Nom, n° carte ou e-mail…"
                  [ngModel]="rechercheEtud()"
                  (ngModelChange)="rechercheEtud.set($event); pageEtud.set(1)"
                />
              </div>
              <div>
                <label for="etUfr">UFR</label>
                <select
                  id="etUfr"
                  [ngModel]="filtreEtudUfr()"
                  (ngModelChange)="filtreEtudUfr.set($event); filtreEtudDept.set('TOUS'); filtreEtudFiliere.set('TOUS'); pageEtud.set(1)"
                >
                  <option value="TOUS">Toutes les UFR</option>
                  @for (u of ufrsDisponibles(); track u) {
                    <option [value]="u">{{ u }}</option>
                  }
                </select>
              </div>
              <div>
                <label for="etDept">Département</label>
                <select
                  id="etDept"
                  [ngModel]="filtreEtudDept()"
                  (ngModelChange)="filtreEtudDept.set($event); filtreEtudFiliere.set('TOUS'); pageEtud.set(1)"
                >
                  <option value="TOUS">Tous les départements</option>
                  @for (dep of departementsEtudDisponibles(); track dep) {
                    <option [value]="dep">{{ dep }}</option>
                  }
                </select>
              </div>
              <div>
                <label for="etFil">Filière</label>
                <select
                  id="etFil"
                  [ngModel]="filtreEtudFiliere()"
                  (ngModelChange)="filtreEtudFiliere.set($event); pageEtud.set(1)"
                >
                  <option value="TOUS">Toutes les filières</option>
                  @for (f of filieresEtudDisponibles(); track f) {
                    <option [value]="f">{{ f }}</option>
                  }
                </select>
              </div>
            </div>

            <div class="toolbar-row">
              <div class="dossier-actions">
                <button class="btn secondaire sm" type="button" (click)="reinitialiserFiltresEtud()">
                  Réinitialiser
                </button>
                <span class="discret">
                  <strong>{{ etudiantsFiltres().length }}</strong> étudiant(s) sur {{ etudiants().length }}
                </span>
              </div>
              <small class="discret">Import massif CSV : <code>matricule;nom;email;ufr;departement;filiere;niveau</code></small>
            </div>

            @if (etudiantsFiltres().length === 0) {
              <p class="vide">Aucun étudiant ne correspond à ces critères.</p>
            } @else {
              <div class="table-wrap">
                <table class="data-table">
                  <thead>
                    <tr>
                      <th>N° Carte</th>
                      <th>Nom complet</th>
                      <th>UFR / Département</th>
                      <th>Filière</th>
                      <th>État</th>
                      <th>Actions</th>
                    </tr>
                  </thead>
                  <tbody>
                    @for (u of etudiantsPagines(); track u.id) {
                      <tr>
                        <td><code>{{ u.matricule || '-' }}</code></td>
                        <td>
                          <div><strong>{{ u.nom }}</strong></div>
                          <small class="discret">{{ u.email }}</small>
                        </td>
                        <td>
                          <div>{{ u.ufr || '-' }}</div>
                          <small class="discret">{{ u.departement || '' }}</small>
                        </td>
                        <td>{{ u.niveau ? u.niveau + ' · ' : '' }}{{ u.filiere || '-' }}</td>
                        <td>
                          <span [class]="u.actif ? 'badge ACCEPTE' : 'badge REFUSE'">
                            {{ u.actif ? 'Actif' : 'Désactivé' }}
                          </span>
                        </td>
                        <td>
                          <div class="dossier-actions">
                            <button class="btn secondaire sm" type="button" (click)="voirDemandesEtudiant(u)">
                              Demandes ({{ nbDossiersEtudiant(u) }})
                            </button>
                            <button class="btn secondaire sm" type="button" (click)="basculerUtilisateur(u)">
                              {{ u.actif ? 'Désactiver' : 'Réactiver' }}
                            </button>
                          </div>
                        </td>
                      </tr>
                    }
                  </tbody>
                </table>
              </div>

              @if (totalPagesEtud() > 1) {
                <div class="toolbar-row" style="margin-top: 14px; margin-bottom: 0">
                  <button class="btn secondaire sm" type="button" [disabled]="pageEtud() <= 1" (click)="pageEtud.set(pageEtud() - 1)">
                    ← Précédent
                  </button>
                  <span class="discret">Page {{ pageEtud() }} / {{ totalPagesEtud() }}</span>
                  <button class="btn secondaire sm" type="button" [disabled]="pageEtud() >= totalPagesEtud()" (click)="pageEtud.set(pageEtud() + 1)">
                    Suivant →
                  </button>
                </div>
              }
            }
          </section>
        }

        <!-- 4. AGENTS & DIRECTION -->
        @if (section() === 'AGENTS') {
          <div class="page-header">
            <div>
              <h1>Agents et Direction ({{ staff().length }})</h1>
              <p class="discret">Gère les agents habilités par service administratif.</p>
            </div>
            <button class="btn sm" type="button" (click)="formStaff.set(!formStaff())">
              {{ formStaff() ? 'Fermer' : '+ Ajouter un agent' }}
            </button>
          </div>

          @if (formStaff()) {
            <section class="bloc">
              <h2>Nouvel agent / administrateur</h2>
              <form class="ligne" (ngSubmit)="creerStaff()">
                <div>
                  <label for="sNom">Nom complet</label>
                  <input id="sNom" name="sNom" placeholder="Mme Fatou Ndiaye" [(ngModel)]="newStaff.nom" required />
                </div>
                <div>
                  <label for="sEmail">E-mail</label>
                  <input id="sEmail" name="sEmail" type="email" placeholder="agent2@uasz.sn" [(ngModel)]="newStaff.email" required />
                </div>
                <div>
                  <label for="sMdp">Mot de passe (8+ car.)</label>
                  <input id="sMdp" name="sMdp" type="password" [(ngModel)]="newStaff.motDePasse" minlength="8" required />
                </div>
                <div>
                  <label for="sRole">Rôle</label>
                  <select id="sRole" name="sRole" [(ngModel)]="newStaff.role">
                    <option value="AGENT">AGENT</option>
                    <option value="ADMIN">ADMIN</option>
                  </select>
                </div>
                <div>
                  <label for="sServ">Service affecté</label>
                  <input id="sServ" name="sServ" [(ngModel)]="newStaff.serviceAffecte" required />
                </div>
                <button class="btn" type="submit" [disabled]="actionEnCours()">Créer</button>
              </form>
            </section>
          }

          <section class="bloc">
            <div class="table-wrap">
              <table class="data-table">
                <thead>
                  <tr>
                    <th>Nom</th>
                    <th>E-mail</th>
                    <th>Rôle</th>
                    <th>Service affecté</th>
                    <th>État</th>
                    <th></th>
                  </tr>
                </thead>
                <tbody>
                  @for (u of staff(); track u.id) {
                    <tr>
                      <td><strong>{{ u.nom }}</strong></td>
                      <td>{{ u.email }}</td>
                      <td><span class="badge EN_EXAMEN">{{ u.role }}</span></td>
                      <td>{{ u.serviceAffecte || '-' }}</td>
                      <td>
                        <span [class]="u.actif ? 'badge ACCEPTE' : 'badge REFUSE'">
                          {{ u.actif ? 'Actif' : 'Désactivé' }}
                        </span>
                      </td>
                      <td>
                        <button class="btn secondaire sm" type="button" (click)="basculerUtilisateur(u)">
                          {{ u.actif ? 'Désactiver' : 'Réactiver' }}
                        </button>
                      </td>
                    </tr>
                  }
                </tbody>
              </table>
            </div>
          </section>
        }

        <!-- 5. CATALOGUE DES DÉMARCHES -->
        @if (section() === 'CATALOGUE') {
          <div class="page-header">
            <div>
              <h1>Catalogue des démarches ({{ procedures().length }})</h1>
              <p class="discret">
                Configure les démarches officielles, leurs délais maximums de traitement, les pièces exigées et les étapes.
              </p>
            </div>
            <button class="btn sm" type="button" (click)="formProc.set(!formProc())">
              {{ formProc() ? 'Fermer' : '+ Nouvelle démarche' }}
            </button>
          </div>

          <section class="summary-grid">
            <div class="summary-card s-total">
              <span class="summary-icon sticker-badge sm"><app-sticker name="catalogue" [size]="22" /></span>
              <div>
                <div class="summary-val">{{ procedures().length }}</div>
                <div class="summary-lbl">Démarches au catalogue</div>
              </div>
            </div>
            <div class="summary-card s-valide">
              <span class="summary-icon sticker-badge sm"><app-sticker name="valide" [size]="22" /></span>
              <div>
                <div class="summary-val">{{ nbProceduresActives() }}</div>
                <div class="summary-lbl">Actives pour les étudiants</div>
              </div>
            </div>
            <div class="summary-card s-examen">
              <span class="summary-icon sticker-badge sm"><app-sticker name="campus" [size]="22" /></span>
              <div>
                <div class="summary-val">{{ servicesCatalogue().length }}</div>
                <div class="summary-lbl">Services responsables</div>
              </div>
            </div>
            <div class="summary-card s-action">
              <span class="summary-icon sticker-badge sm"><app-sticker name="delai" [size]="22" /></span>
              <div>
                <div class="summary-val">{{ delaiMoyenCatalogue() }} j</div>
                <div class="summary-lbl">Délai moyen garanti</div>
              </div>
            </div>
          </section>

          @if (formProc()) {
            <section class="bloc">
              <h2>Ajouter une nouvelle démarche</h2>
              <form (ngSubmit)="creerProcedure()">
                <div class="ligne">
                  <div>
                    <label for="pCode">Code unique</label>
                    <input id="pCode" name="pCode" placeholder="DUPLICATA_CARTE" [(ngModel)]="newProc.code" required />
                  </div>
                  <div>
                    <label for="pLib">Libellé officiel</label>
                    <input id="pLib" name="pLib" placeholder="Duplicata de carte étudiant" [(ngModel)]="newProc.libelle" required />
                  </div>
                  <div>
                    <label for="pServ">Service responsable</label>
                    <input id="pServ" name="pServ" [(ngModel)]="newProc.serviceCompetent" required />
                  </div>
                  <div style="flex: 0 1 130px">
                    <label for="pDelai">Délai max (jours)</label>
                    <input id="pDelai" name="pDelai" type="number" min="1" [(ngModel)]="newProc.delaiJours" required />
                  </div>
                </div>
                <div class="ligne" style="margin-top: 10px">
                  <div>
                    <label for="pDesc">Description</label>
                    <input id="pDesc" name="pDesc" placeholder="Description claire affichée à l'étudiant…" [(ngModel)]="newProc.description" />
                  </div>
                  <div>
                    <label for="pPieces">Pièces requises (séparées par virgule)</label>
                    <input id="pPieces" name="pPieces" [(ngModel)]="newProc.piecesTexte" />
                  </div>
                  <button class="btn" type="submit" [disabled]="actionEnCours()">Ajouter</button>
                </div>
              </form>
            </section>
          }

          <!-- Onglets colorés par service responsable -->
          <div class="service-tabs" role="tablist">
            <button
              class="service-tab"
              [class.actif]="filtreServiceProc() === 'TOUS'"
              type="button"
              (click)="filtreServiceProc.set('TOUS')"
            >
              <span class="inline-sticker"><app-sticker name="ia" [size]="15" /> Tous les services</span>
              <span class="service-tab-count">{{ procedures().length }}</span>
            </button>
            @for (srv of servicesCatalogue(); track srv) {
              <button
                class="service-tab"
                [class.actif]="filtreServiceProc() === srv"
                [style.--srv-color]="couleurService(srv).accent"
                type="button"
                (click)="filtreServiceProc.set(srv)"
              >
                <span class="service-tab-dot"></span>
                <span>{{ srv }}</span>
                <span class="service-tab-count">{{ nbProceduresService(srv) }}</span>
              </button>
            }
          </div>

          <div class="toolbar-row">
            <input
              type="search"
              placeholder="Filtrer une démarche par nom, code ou pièce…"
              [ngModel]="rechercheProc()"
              (ngModelChange)="rechercheProc.set($event)"
            />
            <span class="discret">
              <strong>{{ proceduresFiltrees().length }}</strong> démarche(s) affichée(s)
            </span>
          </div>

          @if (groupesCatalogue().length === 0) {
            <section class="bloc">
              <p class="vide">Aucune démarche ne correspond à votre recherche.</p>
            </section>
          } @else if (filtreServiceProc() === 'TOUS') {
            <!-- VUE GLOBALE : Synthèse compacte groupée par service coloré -->
            @for (grp of groupesCatalogue(); track grp.service) {
              <section
                class="bloc service-group-bloc"
                [style.--srv-color]="couleurService(grp.service).accent"
                [style.--srv-bg]="couleurService(grp.service).bg"
              >
                <div class="service-group-head">
                  <h2>
                    <span class="service-pill-color"><app-sticker name="campus" [size]="15" /> {{ grp.service }}</span>
                  </h2>
                  <div class="dossier-actions">
                    <span class="discret">{{ grp.items.length }} démarche{{ grp.items.length > 1 ? 's' : '' }}</span>
                    <button class="btn secondaire sm" type="button" (click)="filtreServiceProc.set(grp.service)">
                      Ouvrir ce service →
                    </button>
                  </div>
                </div>

                <div class="table-wrap">
                  <table class="data-table">
                    <thead>
                      <tr>
                        <th>Démarche</th>
                        <th>Délai max</th>
                        <th>Pièces exigées</th>
                        <th>Statut</th>
                        <th>Actions</th>
                      </tr>
                    </thead>
                    <tbody>
                      @for (p of grp.items; track p.id) {
                        <tr>
                          <td>
                            <div class="proc-row-title">
                              <span class="proc-row-icon sticker-badge"><app-sticker [name]="p.code" [size]="22" /></span>
                              <div>
                                <div><strong>{{ p.libelle }}</strong></div>
                                @if (p.description) {
                                  <small class="discret">{{ p.description }}</small>
                                }
                              </div>
                            </div>
                          </td>
                          <td><strong>{{ p.delaiJours }} j</strong></td>
                          <td>
                            <div class="chips-preview">
                              @for (piece of p.piecesRequises; track piece) {
                                <span class="chip">{{ libellePiece(piece) }}</span>
                              }
                            </div>
                          </td>
                          <td>
                            <span [class]="p.active ? 'badge ACCEPTE' : 'badge REFUSE'">
                              {{ p.active ? 'Active' : 'Inactive' }}
                            </span>
                          </td>
                          <td>
                            <div class="dossier-actions">
                              <button
                                class="btn secondaire sm"
                                type="button"
                                (click)="procOuverte.set(procOuverte() === p.id ? null : p.id)"
                              >
                                {{ procOuverte() === p.id ? 'Masquer' : 'Étapes' }}
                              </button>
                              <button class="btn secondaire sm" type="button" (click)="voirDemandesProcedure(p.code)">
                                Dossiers ({{ nbDossiersProcedure(p.code) }})
                              </button>
                              <button class="btn secondaire sm" type="button" (click)="basculerProcedure(p)">
                                {{ p.active ? 'Désactiver' : 'Réactiver' }}
                              </button>
                            </div>
                          </td>
                        </tr>
                        @if (procOuverte() === p.id && p.etapes.length) {
                          <tr class="proc-circuit-row">
                            <td colspan="5">
                              <div class="admin-proc-steps">
                                <strong style="margin-right: 6px">Circuit :</strong>
                                @for (etape of p.etapes; track etape; let i = $index; let last = $last) {
                                  <span class="step-pill">{{ i + 1 }}. {{ etape }}</span>
                                  @if (!last) {
                                    <span class="discret">→</span>
                                  }
                                }
                              </div>
                            </td>
                          </tr>
                        }
                      }
                    </tbody>
                  </table>
                </div>
              </section>
            }
          } @else {
            <!-- VUE FOCALISÉE D'UN SERVICE : Bannière thématique + Fiches détaillées avec circuit visible -->
            <div
              class="service-focus-banner"
              [style.--srv-color]="couleurService(filtreServiceProc()).accent"
            >
              <div>
                <span class="hero-tag">Service administratif UASZ</span>
                <h2 class="inline-sticker"><app-sticker name="campus" [size]="20" /> {{ filtreServiceProc() }}</h2>
                <p style="margin: 0; opacity: 0.88">
                  Vue détaillée des procédures, pièces exigées et circuits de validation gérés par ce service.
                </p>
              </div>
              <div class="service-focus-stats">
                <div class="service-focus-kpi">
                  <strong>{{ proceduresFiltrees().length }}</strong>
                  <span>Démarche(s)</span>
                </div>
                <div class="service-focus-kpi">
                  <strong>{{ nbDossiersService(filtreServiceProc()) }}</strong>
                  <span>Dossier(s) reçus</span>
                </div>
                <button
                  class="btn secondaire sm"
                  style="align-self: center; background: #fff"
                  type="button"
                  (click)="ouvrirAjoutPourService(filtreServiceProc())"
                >
                  + Ajouter ici
                </button>
              </div>
            </div>

            <div
              class="service-focus-list"
              [style.--srv-color]="couleurService(filtreServiceProc()).accent"
              [style.--srv-bg]="couleurService(filtreServiceProc()).bg"
            >
              @for (p of proceduresFiltrees(); track p.id) {
                <article class="service-focus-card">
                  <div class="service-focus-card-top">
                    <div class="proc-row-title">
                      <span class="proc-row-icon sticker-badge" style="width: 44px; height: 44px">
                        <app-sticker [name]="p.code" [size]="26" />
                      </span>
                      <div>
                        <h3 style="margin: 0 0 3px; font-size: 1.08rem">{{ p.libelle }}</h3>
                        <small class="discret">
                          Code <code>{{ p.code }}</code> · Délai garanti : <strong>{{ p.delaiJours }} jour{{ p.delaiJours > 1 ? 's' : '' }}</strong>
                        </small>
                      </div>
                    </div>
                    <div class="dossier-actions">
                      <span [class]="p.active ? 'badge ACCEPTE' : 'badge REFUSE'">
                        {{ p.active ? 'Active' : 'Inactive' }}
                      </span>
                      <button class="btn secondaire sm" type="button" (click)="voirDemandesProcedure(p.code)">
                        Voir dossiers ({{ nbDossiersProcedure(p.code) }})
                      </button>
                      <button class="btn secondaire sm" type="button" (click)="basculerProcedure(p)">
                        {{ p.active ? 'Désactiver' : 'Réactiver' }}
                      </button>
                    </div>
                  </div>

                  @if (p.description) {
                    <p style="margin: 0; color: var(--discret); font-size: 0.92rem">{{ p.description }}</p>
                  }

                  <div class="service-focus-cols">
                    <div>
                      <div style="font-size: 0.76rem; font-weight: 700; text-transform: uppercase; color: var(--muted); margin-bottom: 8px">
                        Pièces justificatives ({{ p.piecesRequises.length }})
                      </div>
                      <div class="chips-preview">
                        @for (piece of p.piecesRequises; track piece) {
                          <span class="chip">✓ {{ libellePiece(piece) }}</span>
                        }
                      </div>
                    </div>

                    @if (p.etapes.length) {
                      <div>
                        <div style="font-size: 0.76rem; font-weight: 700; text-transform: uppercase; color: var(--muted); margin-bottom: 8px">
                          Circuit complet de validation
                        </div>
                        <div class="admin-proc-steps">
                          @for (etape of p.etapes; track etape; let i = $index; let last = $last) {
                            <span class="step-pill">{{ i + 1 }}. {{ etape }}</span>
                            @if (!last) {
                              <span class="discret">→</span>
                            }
                          }
                        </div>
                      </div>
                    }
                  </div>
                </article>
              }
            </div>
          }
        }

        <!-- 6. DIAGNOSTICS IA, SEUIL DE CONFIANCE & ENTRAÎNEMENT MANUEL DU CHATBOT -->
        @if (section() === 'IA') {
          <div class="page-header">
            <div>
              <h1>Diagnostics IA & Entraînement du Chatbot</h1>
              <p class="discret">
                Supervise les scores réalistes du modèle (sans sur-apprentissage), ajuste le seuil de confiance et enrichis directement les réponses du chatbot.
              </p>
            </div>
            @if (metriquesIa(); as ml) {
              <span class="badge ACCEPTE">Retenu : {{ ml.modele_retenu }}</span>
            }
          </div>

          <!-- 6.1 AJUSTEMENT DIRECT DU SEUIL + TESTEUR EN DIRECT -->
          <div class="stats-grid">
            <section class="bloc">
              <h2 class="inline-sticker"><app-sticker name="reglages" [size]="19" /> Ajuster le seuil de confiance IA</h2>
              <p class="discret">
                En dessous de ce seuil, l'IA demande automatiquement une vérification humaine (relais agent).
              </p>
              <div style="display: flex; align-items: center; gap: 14px; margin: 14px 0">
                <input
                  type="range"
                  min="0.25"
                  max="0.90"
                  step="0.05"
                  [ngModel]="seuilIa()"
                  (ngModelChange)="seuilIa.set(+$event)"
                />
                <strong style="min-width: 58px">{{ Math.round(seuilIa() * 100) }} %</strong>
                <button class="btn sm" type="button" (click)="sauvegarderSeuilIa()" [disabled]="actionEnCours()">
                  Enregistrer
                </button>
              </div>
              <small class="discret">Recommandé : 45 % à 60 % pour équilibrer rapidité et sécurité.</small>
            </section>

            <section class="bloc">
              <h2 class="inline-sticker"><app-sticker name="ia" [size]="19" /> Tester le classifieur ML en direct</h2>
              <form class="ligne" (ngSubmit)="testerIaDirect()">
                <div>
                  <input
                    name="phraseTestIa"
                    placeholder="Ex. Je cherche une aide financière pour mon loyer…"
                    [(ngModel)]="phraseTestIa"
                  />
                </div>
                <button class="btn sm" type="submit" [disabled]="!phraseTestIa.trim()">Tester</button>
              </form>
              @if (resultatTestIa(); as r) {
                <div class="ia-box" style="margin-top: 12px">
                  <div>
                    <strong>Catégorie prédite :</strong> {{ r.categorie || 'Incertaine' }}
                    · <strong>Confiance :</strong> {{ Math.round((r.confiance || 0) * 100) }} %
                  </div>
                  <div class="discret" style="margin-top: 4px">
                    Service : {{ r.serviceCompetent }} ·
                    {{ r.verificationHumaineRequise ? '⚠️ Relais humain déclenché' : '✅ Orientation validée' }}
                  </div>
                </div>
              }
            </section>
          </div>

          <!-- 6.2 ENTRAÎNEMENT MANUEL DU CHATBOT (BASE DE CONNAISSANCES Q&R LIVE) -->
          <section class="bloc">
            <h2 class="inline-sticker"><app-sticker name="chat" [size]="19" /> Enrichir le Chatbot manuellement (Règles Q&R immédiates)</h2>
            <p class="discret">
              Ajoute des mots-clés et une réponse officielle : le chatbot répond instantanément sans redémarrer le serveur.
            </p>
            <form (ngSubmit)="ajouterConnaissance()" style="margin-top: 12px">
              <div class="ligne">
                <div>
                  <label for="cMots">Mots-clés déclencheurs (séparés par virgule)</label>
                  <input
                    id="cMots"
                    name="cMots"
                    placeholder="Ex. bibliothèque, emprunt livre, horaires bu"
                    [(ngModel)]="newConnaissance.motsCles"
                    required
                  />
                </div>
                <div style="flex: 0 1 220px">
                  <label for="cCat">Service / Thème</label>
                  <input
                    id="cCat"
                    name="cCat"
                    placeholder="Ex. Bibliothèque Universitaire"
                    [(ngModel)]="newConnaissance.categorie"
                  />
                </div>
              </div>
              <div style="margin-top: 10px">
                <label for="cRep">Réponse du Chatbot</label>
                <textarea
                  id="cRep"
                  name="cRep"
                  rows="3"
                  placeholder="Ex. La Bibliothèque Universitaire de l'UASZ est ouverte du lundi au samedi de 8h à 19h…"
                  [(ngModel)]="newConnaissance.reponse"
                  required
                ></textarea>
              </div>
              <div style="margin-top: 10px">
                <button class="btn sm" type="submit" [disabled]="actionEnCours()">+ Ajouter au Chatbot</button>
              </div>
            </form>

            @if (connaissancesIa().length > 0) {
              <div class="table-wrap" style="margin-top: 16px">
                <table class="data-table">
                  <thead>
                    <tr>
                      <th>Mots-clés</th>
                      <th>Thème</th>
                      <th>Réponse configurée</th>
                      <th></th>
                    </tr>
                  </thead>
                  <tbody>
                    @for (c of connaissancesIa(); track c.id) {
                      <tr>
                        <td><code>{{ c.motsCles }}</code></td>
                        <td><span class="badge-service">{{ c.categorie }}</span></td>
                        <td style="white-space: pre-line">{{ c.reponse }}</td>
                        <td>
                          <button class="btn secondaire sm" type="button" (click)="supprimerConnaissance(c.id)">
                            Supprimer
                          </button>
                        </td>
                      </tr>
                    }
                  </tbody>
                </table>
              </div>
            }
          </section>

          @if (pilotageIa(); as pil) {
            <!-- 6.3 PRÉVISION DE CHARGE & PICS + ANOMALIES -->
            <div class="stats-grid">
              <section class="bloc">
                <div class="bloc-header">
                  <h2>📈 Prévision de charge & Pics (L+1)</h2>
                  <span [class]="pil.previsionCharge.alertePic ? 'badge-anomalie' : 'badge ACCEPTE'">
                    {{ pil.previsionCharge.alertePic ? '⚠️ Alerte pic' : '✓ Charge normale' }}
                  </span>
                </div>
                <div class="summary-cards summary-cards-3" style="margin-top: 8px; margin-bottom: 12px">
                  <div class="summary-card">
                    <div class="summary-val">{{ pil.previsionCharge.dossiersOuverts }}</div>
                    <div class="summary-lbl">Ouverts</div>
                  </div>
                  <div class="summary-card accent">
                    <div class="summary-val">{{ pil.previsionCharge.previsionDemain }}</div>
                    <div class="summary-lbl">Prév. demain/j</div>
                  </div>
                  <div class="summary-card">
                    <div class="summary-val">{{ pil.previsionCharge.seuilAlertePic }}</div>
                    <div class="summary-lbl">Seuil pic (1,15×)</div>
                  </div>
                </div>
                <div class="table-wrap">
                  <table class="data-table">
                    <thead>
                      <tr>
                        <th>Service</th>
                        <th>Ouverts</th>
                        <th>Délai est. moy.</th>
                        <th>État</th>
                      </tr>
                    </thead>
                    <tbody>
                      @for (cs of pil.previsionCharge.chargeParService; track cs.service) {
                        <tr>
                          <td><strong>{{ cs.service }}</strong></td>
                          <td>{{ cs.dossiersOuverts }}</td>
                          <td>{{ cs.delaiEstimeMoyen }} j</td>
                          <td>
                            <span [class]="cs.surcharge ? 'badge-anomalie' : 'badge-service'">
                              {{ cs.surcharge ? 'Renfort suggéré' : 'Fluide' }}
                            </span>
                          </td>
                        </tr>
                      }
                    </tbody>
                  </table>
                </div>
              </section>

              <section class="bloc">
                <div class="bloc-header">
                  <h2>⚠️ Détection d'anomalies ({{ pil.anomaliesActives.length }})</h2>
                  <span class="discret">File de contrôle prioritaire</span>
                </div>
                @if (pil.anomaliesActives.length === 0) {
                  <p class="vide">Aucune anomalie active détectée sur les dossiers ouverts.</p>
                } @else {
                  <div class="table-wrap">
                    <table class="data-table">
                      <thead>
                        <tr>
                          <th>Dossier</th>
                          <th>Score</th>
                          <th>Signalement IA</th>
                        </tr>
                      </thead>
                      <tbody>
                        @for (a of pil.anomaliesActives; track a.dossierId) {
                          <tr>
                            <td>
                              <strong>#{{ a.dossierId }} · {{ a.libelleDemande }}</strong>
                              <div class="discret">{{ a.serviceCompetent }}</div>
                            </td>
                            <td><span class="badge-anomalie">{{ a.scoreAnomalie }}/100</span></td>
                            <td>{{ a.motifAnomalie }}</td>
                          </tr>
                        }
                      </tbody>
                    </table>
                  </div>
                }
              </section>
            </div>

            <!-- 6.4 AUDIT D'ÉQUITÉ PAR UFR -->
            <section class="bloc">
              <h2>⚖️ Audit d'équité et inclusion par UFR</h2>
              <p class="discret">
                Vérifie que les délais estimés, les taux de validation et les alertes restent homogènes entre les 4 UFR.
              </p>
              <div class="table-wrap" style="margin-top: 10px">
                <table class="data-table">
                  <thead>
                    <tr>
                      <th>UFR</th>
                      <th>Dossiers</th>
                      <th>Taux validé</th>
                      <th>Délai estimé moyen</th>
                      <th>Anomalies détectées</th>
                    </tr>
                  </thead>
                  <tbody>
                    @for (eq of pil.equiteParUfr; track eq.ufr) {
                      <tr>
                        <td><strong>{{ eq.ufr }}</strong></td>
                        <td>{{ eq.totalDossiers }}</td>
                        <td>{{ eq.tauxValidePct }} %</td>
                        <td>{{ eq.delaiEstimeMoyen }} j</td>
                        <td>{{ eq.nbAnomalies }}</td>
                      </tr>
                    }
                  </tbody>
                </table>
              </div>
            </section>

            <!-- 6.5 JOURNAL D'AUDIT IA ANONYMISÉ -->
            <section class="bloc">
              <h2>📝 Journal d'audit IA anonymisé (sans données nominatives)</h2>
              <p class="discret">
                Traçabilité des décisions IA récentes (texte tronqué à 60 caractères, conforme Loi CDP n° 2008-12).
              </p>
              <div class="table-wrap" style="margin-top: 10px">
                <table class="data-table">
                  <thead>
                    <tr>
                      <th>Date</th>
                      <th>Source</th>
                      <th>Extrait anonymisé</th>
                      <th>Prédiction</th>
                      <th>Confiance</th>
                      <th>Décision</th>
                    </tr>
                  </thead>
                  <tbody>
                    @for (j of pil.journalAudit; track j.id) {
                      <tr>
                        <td>{{ j.horodatage | date: 'dd/MM HH:mm' }}</td>
                        <td><span class="badge-service">{{ j.source }}</span></td>
                        <td><code>{{ j.texteTronque }}</code></td>
                        <td>{{ j.categoriePredite }}</td>
                        <td>{{ Math.round(j.confiance * 100) }} %</td>
                        <td>
                          <span [class]="j.decision === 'automatique' ? 'badge ACCEPTE' : 'badge EN_EXAMEN'">
                            {{ j.decision }}
                          </span>
                        </td>
                      </tr>
                    }
                  </tbody>
                </table>
              </div>
            </section>
          }

          @if (metriquesIa(); as ml) {
            <section class="bloc">
              <h2>📊 Comparaison des 3 algorithmes ({{ ml.dataset_lignes }} demandes · 7 démarches · split groupé 80/20)</h2>
              <div class="table-wrap">
                <table class="data-table">
                  <thead>
                    <tr>
                      <th>Modèle</th>
                      <th>CV F1 macro (5-fold)</th>
                      <th>Accuracy test</th>
                      <th>Précision</th>
                      <th>Rappel</th>
                      <th>F1 macro test</th>
                    </tr>
                  </thead>
                  <tbody>
                    @for (m of ml.comparaison; track m.modele) {
                      <tr>
                        <td><strong>{{ m.modele }}</strong></td>
                        <td>{{ m.cv_f1_macro_moy }} ± {{ m.cv_f1_macro_std }}</td>
                        <td>{{ m.test_accuracy }}</td>
                        <td>{{ m.test_precision_macro }}</td>
                        <td>{{ m.test_rappel_macro }}</td>
                        <td><strong>{{ m.test_f1_macro }}</strong></td>
                      </tr>
                    }
                  </tbody>
                </table>
              </div>
            </section>

            <section class="bloc">
              <h2>Limites et contrôle humain</h2>
              <ul class="histo">
                @for (lim of ml.limites; track $index) {
                  <li>{{ lim }}</li>
                }
              </ul>
            </section>
          }
        }
      </main>
    </div>
  `,
})
export class AdminPage implements OnInit {
  auth = inject(AuthService);
  private service = inject(DossierService);

  session = this.auth.session();
  section = signal<SectionAdmin>('APERCU');
  menuMobileOuvert = signal(false);

  stats = signal<StatsResponse | null>(null);
  dossiers = signal<Dossier[]>([]);
  procedures = signal<ProcedureDto[]>([]);
  utilisateurs = signal<UtilisateurAdminDto[]>([]);
  metriquesIa = signal<any>(null);
  pilotageIa = signal<PilotageIaDto | null>(null);

  // Filtres Vue d'ensemble (temporel + UFR)
  periodeApercu = signal<PeriodeFiltre>('MOIS');
  ufrApercu = signal<string>('TOUS');

  // Filtres Recherche multi-critères Dossiers
  rechercheDossier = signal('');
  filtreUfr = signal<string>('TOUS');
  filtreDept = signal<string>('TOUS');
  filtreFiliere = signal<string>('TOUS');
  filtreType = signal<string>('TOUS');
  filtreDossier = signal<'TOUS' | Statut>('TOUS');
  filtrePeriode = signal<PeriodeFiltre>('TOUT');
  filtreRetardSeul = signal(false);
  pageDossier = signal(1);
  readonly taillePage = 15;

  readonly ufrsOfficiels = UASZ_UFRS;

  rechercheEtud = signal('');
  filtreEtudUfr = signal<string>('TOUS');
  filtreEtudDept = signal<string>('TOUS');
  filtreEtudFiliere = signal<string>('TOUS');
  pageEtud = signal(1);
  readonly taillePageEtud = 10;

  rechercheProc = signal('');
  filtreServiceProc = signal<string>('TOUS');
  procOuverte = signal<number | null>(null);
  commandeRapide = signal('');

  resultatsRapides = computed(() => {
    const q = this.commandeRapide().trim().toLowerCase();
    if (q.length < 2) return [];
    const out: { cle: string; badge: string; titre: string; sousTitre: string; type: 'ETUD' | 'DOSSIER' | 'PROC'; ref: string }[] = [];

    for (const u of this.etudiants()) {
      if (
        u.nom.toLowerCase().includes(q) ||
        (u.matricule ?? '').toLowerCase().includes(q) ||
        (u.ufr ?? '').toLowerCase().includes(q) ||
        (u.departement ?? '').toLowerCase().includes(q)
      ) {
        out.push({
          cle: 'et-' + u.id,
          badge: '🎓 Étudiant',
          titre: `${u.nom} (${u.matricule || 'sans carte'})`,
          sousTitre: `${u.ufr || ''} · ${u.departement || ''}`,
          type: 'ETUD',
          ref: u.matricule || u.nom,
        });
      }
      if (out.length >= 4) break;
    }

    for (const d of this.dossiers()) {
      if (
        String(d.id) === q ||
        d.etudiantNom.toLowerCase().includes(q) ||
        d.libelleDemande.toLowerCase().includes(q) ||
        (d.codeVerification ?? '').toLowerCase().includes(q)
      ) {
        out.push({
          cle: 'do-' + d.id,
          badge: '📂 Dossier',
          titre: `#${d.id} · ${d.libelleDemande}`,
          sousTitre: `${d.etudiantNom} · ${libelleStatut(d.statut)}`,
          type: 'DOSSIER',
          ref: String(d.id),
        });
      }
      if (out.length >= 7) break;
    }

    for (const p of this.procedures()) {
      if (p.libelle.toLowerCase().includes(q) || p.serviceCompetent.toLowerCase().includes(q)) {
        out.push({
          cle: 'pr-' + p.id,
          badge: '📋 Démarche',
          titre: p.libelle,
          sousTitre: `${p.serviceCompetent} · ${p.delaiJours} j max`,
          type: 'PROC',
          ref: p.serviceCompetent,
        });
      }
      if (out.length >= 9) break;
    }

    return out;
  });

  executerResultatRapide(item: { type: 'ETUD' | 'DOSSIER' | 'PROC'; ref: string }): void {
    this.commandeRapide.set('');
    if (item.type === 'ETUD') {
      this.reinitialiserFiltres();
      this.rechercheDossier.set(item.ref);
      this.section.set('DOSSIERS');
    } else if (item.type === 'DOSSIER') {
      this.reinitialiserFiltres();
      this.rechercheDossier.set(item.ref);
      this.section.set('DOSSIERS');
    } else {
      this.filtreServiceProc.set(item.ref);
      this.section.set('CATALOGUE');
    }
  }

  formEtudiant = signal(false);
  formStaff = signal(false);
  formProc = signal(false);

  erreur = signal('');
  message = signal('');
  actionEnCours = signal(false);
  importEnCours = signal(false);

  etudiants = computed(() => this.utilisateurs().filter((u) => u.role === 'ETUDIANT'));
  staff = computed(() => this.utilisateurs().filter((u) => u.role !== 'ETUDIANT'));

  ufrsDisponibles = computed(() => {
    const set = new Set<string>(UASZ_UFRS.map((u) => u.nom));
    for (const u of this.etudiants()) if (u.ufr) set.add(u.ufr);
    for (const d of this.dossiers()) if (d.etudiantUfr) set.add(d.etudiantUfr);
    return Array.from(set);
  });

  departementsDisponibles = computed(() => {
    const ufr = this.filtreUfr();
    const set = new Set<string>(departementsOfficiels(ufr));
    for (const d of this.dossiers()) {
      if ((ufr === 'TOUS' || d.etudiantUfr === ufr) && d.etudiantDepartement) {
        set.add(d.etudiantDepartement);
      }
    }
    for (const u of this.etudiants()) {
      if ((ufr === 'TOUS' || u.ufr === ufr) && u.departement) set.add(u.departement);
    }
    return Array.from(set);
  });

  filieresDisponibles = computed(() => {
    const ufr = this.filtreUfr();
    const dept = this.filtreDept();
    const set = new Set<string>(filieresOfficielles(ufr, dept));
    for (const d of this.dossiers()) {
      if (
        (ufr === 'TOUS' || d.etudiantUfr === ufr) &&
        (dept === 'TOUS' || d.etudiantDepartement === dept) &&
        d.etudiantFiliere
      ) {
        set.add(d.etudiantFiliere);
      }
    }
    return Array.from(set);
  });

  departementsEtudDisponibles = computed(() => {
    const ufr = this.filtreEtudUfr();
    const set = new Set<string>(departementsOfficiels(ufr));
    for (const u of this.etudiants()) {
      if ((ufr === 'TOUS' || u.ufr === ufr) && u.departement) set.add(u.departement);
    }
    return Array.from(set);
  });

  filieresEtudDisponibles = computed(() => {
    const ufr = this.filtreEtudUfr();
    const dept = this.filtreEtudDept();
    const set = new Set<string>(filieresOfficielles(ufr, dept));
    for (const u of this.etudiants()) {
      if ((ufr === 'TOUS' || u.ufr === ufr) && (dept === 'TOUS' || u.departement === dept) && u.filiere) {
        set.add(u.filiere);
      }
    }
    return Array.from(set);
  });

  // Analytique dynamique par période (Semaine / Mois / Semestre / Année / Tout)
  dossiersApercu = computed(() => {
    const per = this.periodeApercu();
    const ufr = this.ufrApercu();
    return this.dossiers().filter(
      (d) => this.dansPeriode(d.dateDepot, per) && (ufr === 'TOUS' || d.etudiantUfr === ufr)
    );
  });

  topDemarchesApercu = computed(() => this.compterEtTrier(this.dossiersApercu(), (d) => d.libelleDemande));
  parUfrApercu = computed(() => this.compterEtTrier(this.dossiersApercu(), (d) => d.etudiantUfr || 'Non renseignée'));
  parStatutApercu = computed(() => this.compterEtTrier(this.dossiersApercu(), (d) => d.statut));

  dossiersFiltres = computed(() => {
    const f = this.filtreDossier();
    const t = this.filtreType();
    const ufr = this.filtreUfr();
    const dept = this.filtreDept();
    const fil = this.filtreFiliere();
    const per = this.filtrePeriode();
    const retard = this.filtreRetardSeul();
    const q = this.rechercheDossier().trim().toLowerCase();

    return this.dossiers().filter((d) => {
      if (f !== 'TOUS' && d.statut !== f) return false;
      if (t !== 'TOUS' && d.typeDemande !== t) return false;
      if (ufr !== 'TOUS' && d.etudiantUfr !== ufr) return false;
      if (dept !== 'TOUS' && d.etudiantDepartement !== dept) return false;
      if (fil !== 'TOUS' && d.etudiantFiliere !== fil) return false;
      if (!this.dansPeriode(d.dateDepot, per)) return false;
      if (retard && !d.enRetard) return false;
      if (!q) return true;
      return (
        d.etudiantNom.toLowerCase().includes(q) ||
        (d.etudiantMatricule ?? '').toLowerCase().includes(q) ||
        d.libelleDemande.toLowerCase().includes(q) ||
        (d.codeVerification ?? '').toLowerCase().includes(q) ||
        String(d.id).includes(q)
      );
    });
  });

  totalPagesDossiers = computed(() =>
    Math.max(1, Math.ceil(this.dossiersFiltres().length / this.taillePage))
  );

  dossiersPagines = computed(() => {
    const start = (this.pageDossier() - 1) * this.taillePage;
    return this.dossiersFiltres().slice(start, start + this.taillePage);
  });

  etudiantsFiltres = computed(() => {
    const q = this.rechercheEtud().trim().toLowerCase();
    const ufr = this.filtreEtudUfr();
    const dept = this.filtreEtudDept();
    const fil = this.filtreEtudFiliere();
    return this.etudiants().filter((u) => {
      if (ufr !== 'TOUS' && u.ufr !== ufr) return false;
      if (dept !== 'TOUS' && u.departement !== dept) return false;
      if (fil !== 'TOUS' && u.filiere !== fil) return false;
      if (!q) return true;
      return (
        u.nom.toLowerCase().includes(q) ||
        u.email.toLowerCase().includes(q) ||
        (u.matricule ?? '').toLowerCase().includes(q) ||
        (u.ufr ?? '').toLowerCase().includes(q) ||
        (u.departement ?? '').toLowerCase().includes(q) ||
        (u.filiere ?? '').toLowerCase().includes(q)
      );
    });
  });

  totalPagesEtud = computed(() =>
    Math.max(1, Math.ceil(this.etudiantsFiltres().length / this.taillePageEtud))
  );

  etudiantsPagines = computed(() => {
    const start = (this.pageEtud() - 1) * this.taillePageEtud;
    return this.etudiantsFiltres().slice(start, start + this.taillePageEtud);
  });

  nbProceduresActives = computed(() => this.procedures().filter((p) => p.active).length);

  servicesCatalogue = computed(() => {
    const set = new Set<string>();
    for (const p of this.procedures()) if (p.serviceCompetent) set.add(p.serviceCompetent);
    return Array.from(set).sort();
  });

  delaiMoyenCatalogue = computed(() => {
    const list = this.procedures();
    if (!list.length) return 0;
    const somme = list.reduce((acc, p) => acc + (p.delaiJours || 0), 0);
    return Math.round((somme / list.length) * 10) / 10;
  });

  proceduresFiltrees = computed(() => {
    const q = this.rechercheProc().trim().toLowerCase();
    const srv = this.filtreServiceProc();
    return this.procedures().filter((p) => {
      if (srv !== 'TOUS' && p.serviceCompetent !== srv) return false;
      if (!q) return true;
      return (
        p.libelle.toLowerCase().includes(q) ||
        p.code.toLowerCase().includes(q) ||
        p.serviceCompetent.toLowerCase().includes(q) ||
        (p.description ?? '').toLowerCase().includes(q) ||
        p.piecesRequises.some((pc) => libellePiece(pc).toLowerCase().includes(q))
      );
    });
  });

  groupesCatalogue = computed(() => {
    const map = new Map<string, ProcedureDto[]>();
    for (const p of this.proceduresFiltrees()) {
      const srv = p.serviceCompetent || 'Autres services';
      if (!map.has(srv)) map.set(srv, []);
      map.get(srv)!.push(p);
    }
    return Array.from(map.entries())
      .sort(([a], [b]) => a.localeCompare(b))
      .map(([service, items]) => ({ service, items }));
  });

  nbProceduresService(srv: string): number {
    return this.procedures().filter((p) => p.serviceCompetent === srv).length;
  }

  nbDossiersService(srv: string): number {
    return this.dossiers().filter((d) => d.serviceCompetent === srv).length;
  }

  ouvrirAjoutPourService(srv: string): void {
    this.newProc.serviceCompetent = srv;
    this.formProc.set(true);
  }

  couleurService(srv: string): { accent: string; bg: string } {
    const s = srv.toLowerCase();
    if (s.includes('scolarit')) return { accent: '#1d4ed8', bg: '#dbeafe' };
    if (s.includes('bourse')) return { accent: '#059669', bg: '#d1fae5' };
    if (s.includes('social')) return { accent: '#e11d48', bg: '#ffe4e6' };
    if (s.includes('stage')) return { accent: '#d97706', bg: '#fef3c7' };
    if (s.includes('jury') || s.includes('département')) return { accent: '#7c3aed', bg: '#ede9fe' };
    return { accent: '#0284c7', bg: '#e0f2fe' };
  }

  newProc = {
    code: '',
    libelle: '',
    serviceCompetent: 'Scolarité Centrale',
    description: '',
    piecesTexte: 'CNI, CERTIFICAT_SCOLARITE',
    delaiJours: 3,
  };

  newEtud = {
    matricule: '',
    nom: '',
    email: '',
    ufr: UASZ_UFRS[0].nom,
    departement: UASZ_UFRS[0].departements[0].nom,
    filiere: UASZ_UFRS[0].departements[0].filieres[0],
  };

  newStaff: { nom: string; email: string; motDePasse: string; role: 'AGENT' | 'ADMIN'; serviceAffecte: string } = {
    nom: '',
    email: '',
    motDePasse: '',
    role: 'AGENT',
    serviceAffecte: 'Scolarité Centrale',
  };

  libelleStatut = libelleStatut;
  libellePiece = libellePiece;

  ngOnInit(): void {
    this.chargerTout();
  }

  departementsPourNouvelEtud(): string[] {
    return departementsOfficiels(this.newEtud.ufr);
  }

  filieresPourNouvelEtud(): string[] {
    return filieresOfficielles(this.newEtud.ufr, this.newEtud.departement);
  }

  onNewEtudUfrChange(ufr: string): void {
    const depts = departementsOfficiels(ufr);
    this.newEtud.departement = depts[0] ?? '';
    const fils = filieresOfficielles(ufr, this.newEtud.departement);
    this.newEtud.filiere = fils[0] ?? '';
  }

  onNewEtudDeptChange(dept: string): void {
    const fils = filieresOfficielles(this.newEtud.ufr, dept);
    this.newEtud.filiere = fils[0] ?? '';
  }

  reinitialiserFiltresEtud(): void {
    this.rechercheEtud.set('');
    this.filtreEtudUfr.set('TOUS');
    this.filtreEtudDept.set('TOUS');
    this.filtreEtudFiliere.set('TOUS');
    this.pageEtud.set(1);
  }

  nbDossiersProcedure(code: string): number {
    return this.dossiers().filter((d) => d.typeDemande === code).length;
  }

  voirDemandesProcedure(code: string): void {
    this.reinitialiserFiltres();
    this.filtreType.set(code);
    this.section.set('DOSSIERS');
  }

  iconeDemarche(code: string): string {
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

  libellePeriode(p: PeriodeFiltre): string {
    return p === 'SEMAINE'
      ? '7 derniers jours'
      : p === 'MOIS'
        ? '30 derniers jours'
        : p === 'SEMESTRE'
          ? 'ce semestre'
          : p === 'ANNEE'
            ? 'cette année'
            : 'tout';
  }

  dansPeriode(dateIso: string, p: PeriodeFiltre): boolean {
    if (p === 'TOUT' || !dateIso) return true;
    const d = new Date(dateIso).getTime();
    const now = Date.now();
    const diffJours = (now - d) / (1000 * 60 * 60 * 24);
    if (p === 'SEMAINE') return diffJours <= 7;
    if (p === 'MOIS') return diffJours <= 30;
    if (p === 'SEMESTRE') return diffJours <= 183;
    return diffJours <= 365;
  }

  compterEtTrier(liste: Dossier[], cleFn: (d: Dossier) => string): { cle: string; valeur: number }[] {
    const map = new Map<string, number>();
    for (const d of liste) {
      const k = cleFn(d);
      map.set(k, (map.get(k) ?? 0) + 1);
    }
    return Array.from(map.entries())
      .map(([cle, valeur]) => ({ cle, valeur }))
      .sort((a, b) => b.valeur - a.valeur);
  }

  nbApercuParStatut(s: Statut): number {
    return this.dossiersApercu().filter((d) => d.statut === s).length;
  }

  nbApercuEnRetard(): number {
    return this.dossiersApercu().filter((d) => d.enRetard).length;
  }

  ouvrir(s: SectionAdmin): void {
    this.section.set(s);
    this.menuMobileOuvert.set(false);
    this.message.set('');
    this.erreur.set('');
  }

  reinitialiserFiltres(): void {
    this.rechercheDossier.set('');
    this.filtreUfr.set('TOUS');
    this.filtreDept.set('TOUS');
    this.filtreFiliere.set('TOUS');
    this.filtreType.set('TOUS');
    this.filtreDossier.set('TOUS');
    this.filtrePeriode.set('TOUT');
    this.filtreRetardSeul.set(false);
    this.pageDossier.set(1);
  }

  nbDossiersEtudiant(u: UtilisateurAdminDto): number {
    return this.dossiers().filter(
      (d) => (u.matricule && d.etudiantMatricule === u.matricule) || d.etudiantNom === u.nom
    ).length;
  }

  voirDemandesEtudiant(u: UtilisateurAdminDto): void {
    this.reinitialiserFiltres();
    this.rechercheDossier.set(u.matricule || u.nom);
    this.section.set('DOSSIERS');
  }

  pourcent(val: number, total: number): number {
    if (!total) return 0;
    return Math.min(100, Math.round((val / total) * 100));
  }

  readonly Math = Math;
  seuilIa = signal<number>(0.45);
  connaissancesIa = signal<{ id: number; motsCles: string; reponse: string; categorie: string }[]>([]);
  phraseTestIa = '';
  resultatTestIa = signal<any>(null);
  newConnaissance = { motsCles: '', reponse: '', categorie: 'Information UASZ' };

  chargerTout(): void {
    this.erreur.set('');
    forkJoin({
      stats: this.service.adminStats(),
      dossiers: this.service.adminDossiers(),
      procedures: this.service.adminProcedures(),
      utilisateurs: this.service.adminUtilisateurs(),
      ia: this.service.iaMetriques(),
      seuil: this.service.iaGetSeuil(),
      connaissances: this.service.iaConnaissances(),
      pilotage: this.service.iaPilotage(),
    }).subscribe({
      next: (res) => {
        this.stats.set(res.stats);
        this.dossiers.set(res.dossiers);
        this.procedures.set(res.procedures);
        this.utilisateurs.set(res.utilisateurs);
        this.metriquesIa.set(res.ia);
        this.seuilIa.set(res.seuil?.seuil ?? 0.45);
        this.connaissancesIa.set(res.connaissances ?? []);
        this.pilotageIa.set(res.pilotage ?? null);
      },
      error: (e: HttpErrorResponse) => this.erreur.set(messageErreur(e)),
    });
  }

  sauvegarderSeuilIa(): void {
    this.erreur.set('');
    this.actionEnCours.set(true);
    this.service.iaSetSeuil(this.seuilIa()).subscribe({
      next: (res) => {
        this.actionEnCours.set(false);
        this.seuilIa.set(res.seuil);
        this.message.set(`Seuil de confiance IA mis à jour : ${Math.round(res.seuil * 100)} %.`);
      },
      error: (e: HttpErrorResponse) => {
        this.actionEnCours.set(false);
        this.erreur.set(messageErreur(e));
      },
    });
  }

  testerIaDirect(): void {
    const q = this.phraseTestIa.trim();
    if (!q) return;
    this.service.iaOrienter(q).subscribe({
      next: (r) => this.resultatTestIa.set(r),
      error: (e: HttpErrorResponse) => this.erreur.set(messageErreur(e)),
    });
  }

  ajouterConnaissance(): void {
    if (!this.newConnaissance.motsCles.trim() || !this.newConnaissance.reponse.trim()) return;
    this.erreur.set('');
    this.actionEnCours.set(true);
    this.service.iaAjouterConnaissance(this.newConnaissance).subscribe({
      next: () => {
        this.actionEnCours.set(false);
        this.newConnaissance = { motsCles: '', reponse: '', categorie: 'Information UASZ' };
        this.message.set('Règle ajoutée : le Chatbot répond immédiatement à ces mots-clés !');
        this.chargerTout();
      },
      error: (e: HttpErrorResponse) => {
        this.actionEnCours.set(false);
        this.erreur.set(messageErreur(e));
      },
    });
  }

  supprimerConnaissance(id: number): void {
    this.service.iaSupprimerConnaissance(id).subscribe({
      next: () => {
        this.message.set('Règle supprimée du Chatbot.');
        this.chargerTout();
      },
      error: (e: HttpErrorResponse) => this.erreur.set(messageErreur(e)),
    });
  }

  exporterCsv(): void {
    this.service.adminExportCsv().subscribe({
      next: (blob) => {
        const url = URL.createObjectURL(blob);
        const a = document.createElement('a');
        a.href = url;
        a.download = 'rapport_demarches_uasz.csv';
        a.click();
        setTimeout(() => URL.revokeObjectURL(url), 10000);
      },
      error: (e: HttpErrorResponse) => this.erreur.set(messageErreur(e)),
    });
  }

  exporterCsvFiltre(): void {
    const rows = this.dossiersFiltres();
    const header = 'ID;Reference;Matricule;Etudiant;UFR;Departement;Filiere;Demarche;Service;Statut;DateDepot\n';
    const body = rows
      .map((d) =>
        [
          d.id,
          d.codeVerification ?? '',
          d.etudiantMatricule ?? '',
          d.etudiantNom,
          d.etudiantUfr ?? '',
          d.etudiantDepartement ?? '',
          d.etudiantFiliere ?? '',
          d.libelleDemande,
          d.serviceCompetent,
          d.statut,
          d.dateDepot,
        ]
          .map((v) => `"${String(v).replace(/"/g, '""')}"`)
          .join(';')
      )
      .join('\n');
    const blob = new Blob(['\uFEFF' + header + body], { type: 'text/csv;charset=utf-8;' });
    const url = URL.createObjectURL(blob);
    const a = document.createElement('a');
    a.href = url;
    a.download = 'selection_dossiers_uasz.csv';
    a.click();
    setTimeout(() => URL.revokeObjectURL(url), 10000);
  }

  importerCsv(event: Event): void {
    const input = event.target as HTMLInputElement;
    const fichier = input.files?.[0];
    if (!fichier) return;
    this.erreur.set('');
    this.message.set('');
    this.importEnCours.set(true);
    this.service.adminImporterEtudiantsCsv(fichier).subscribe({
      next: (res) => {
        this.importEnCours.set(false);
        input.value = '';
        this.message.set(`Import CSV : ${res.importes} étudiant(s) ajouté(s), ${res.ignores} déjà présent(s).`);
        this.chargerTout();
      },
      error: (e: HttpErrorResponse) => {
        this.importEnCours.set(false);
        input.value = '';
        this.erreur.set(messageErreur(e));
      },
    });
  }

  creerEtudiant(): void {
    this.erreur.set('');
    this.actionEnCours.set(true);
    this.service
      .adminCreerUtilisateur({
        nom: this.newEtud.nom,
        email: this.newEtud.email,
        role: 'ETUDIANT',
        matricule: this.newEtud.matricule,
        ufr: this.newEtud.ufr,
        departement: this.newEtud.departement,
        filiere: this.newEtud.filiere,
      })
      .subscribe({
        next: (u) => {
          this.actionEnCours.set(false);
          this.formEtudiant.set(false);
          this.message.set(`Étudiant ${u.nom} (${u.matricule}) ajouté au registre.`);
          this.newEtud = {
            matricule: '',
            nom: '',
            email: '',
            ufr: UASZ_UFRS[0].nom,
            departement: UASZ_UFRS[0].departements[0].nom,
            filiere: UASZ_UFRS[0].departements[0].filieres[0],
          };
          this.chargerTout();
        },
        error: (e: HttpErrorResponse) => {
          this.actionEnCours.set(false);
          this.erreur.set(messageErreur(e));
        },
      });
  }

  creerStaff(): void {
    this.erreur.set('');
    this.actionEnCours.set(true);
    this.service
      .adminCreerUtilisateur({
        nom: this.newStaff.nom,
        email: this.newStaff.email,
        motDePasse: this.newStaff.motDePasse,
        role: this.newStaff.role,
        serviceAffecte: this.newStaff.serviceAffecte,
      })
      .subscribe({
        next: (u) => {
          this.actionEnCours.set(false);
          this.formStaff.set(false);
          this.message.set(`Compte ${u.role} créé pour ${u.nom}.`);
          this.newStaff = { nom: '', email: '', motDePasse: '', role: 'AGENT', serviceAffecte: 'Scolarité Centrale' };
          this.chargerTout();
        },
        error: (e: HttpErrorResponse) => {
          this.actionEnCours.set(false);
          this.erreur.set(messageErreur(e));
        },
      });
  }

  creerProcedure(): void {
    this.erreur.set('');
    this.actionEnCours.set(true);
    const pieces = this.newProc.piecesTexte
      .split(',')
      .map((s) => s.trim().toUpperCase())
      .filter((s) => !!s);
    this.service
      .adminCreerProcedure({
        code: this.newProc.code,
        libelle: this.newProc.libelle,
        serviceCompetent: this.newProc.serviceCompetent,
        description: this.newProc.description,
        etapes: ['Dépôt', 'Vérification', 'Validation', 'PDF'],
        piecesRequises: pieces,
        delaiJours: Number(this.newProc.delaiJours) || 3,
        active: true,
      })
      .subscribe({
        next: (p) => {
          this.actionEnCours.set(false);
          this.formProc.set(false);
          this.message.set(`Démarche « ${p.libelle} » ajoutée au catalogue.`);
          this.newProc = {
            code: '',
            libelle: '',
            serviceCompetent: 'Scolarité Centrale',
            description: '',
            piecesTexte: 'CNI, CERTIFICAT_SCOLARITE',
            delaiJours: 3,
          };
          this.chargerTout();
        },
        error: (e: HttpErrorResponse) => {
          this.actionEnCours.set(false);
          this.erreur.set(messageErreur(e));
        },
      });
  }

  basculerProcedure(p: ProcedureDto): void {
    this.service.adminBasculerProcedure(p.id).subscribe({
      next: () => this.chargerTout(),
      error: (e: HttpErrorResponse) => this.erreur.set(messageErreur(e)),
    });
  }

  basculerUtilisateur(u: UtilisateurAdminDto): void {
    this.service.adminModifierUtilisateur(u.id, { actif: !u.actif }).subscribe({
      next: () => this.chargerTout(),
      error: (e: HttpErrorResponse) => this.erreur.set(messageErreur(e)),
    });
  }
}
