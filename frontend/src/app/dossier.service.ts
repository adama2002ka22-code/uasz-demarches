import { Injectable, inject } from '@angular/core';
import { HttpClient, HttpParams } from '@angular/common/http';
import { Observable } from 'rxjs';
import { API } from './auth.service';
import {
  DelaiEstimationDto,
  Dossier,
  ImportCsvResult,
  NotificationsResponse,
  PilotageIaDto,
  ProcedureDto,
  StatsResponse,
  Statut,
  UtilisateurAdminDto,
  VerificationResponse,
} from './dossier.models';

@Injectable({ providedIn: 'root' })
export class DossierService {
  private http = inject(HttpClient);

  // ========== Public : Catalogue & Vérification anti-fraude ==========

  catalogue(): Observable<ProcedureDto[]> {
    return this.http.get<ProcedureDto[]>(`${API}/catalogue`);
  }

  verifierPublic(code: string): Observable<VerificationResponse> {
    return this.http.get<VerificationResponse>(
      `${API}/public/verifier/${encodeURIComponent(code.trim())}`
    );
  }

  // ========== Notifications (tout utilisateur connecté) ==========

  notifications(): Observable<NotificationsResponse> {
    return this.http.get<NotificationsResponse>(`${API}/notifications`);
  }

  marquerNotificationLue(id: number): Observable<unknown> {
    return this.http.post(`${API}/notifications/${id}/lire`, {});
  }

  toutMarquerNotificationsLues(): Observable<unknown> {
    return this.http.post(`${API}/notifications/tout-lire`, {});
  }

  // ========== Espace Étudiant ==========

  types(): Observable<Record<string, string[]>> {
    return this.http.get<Record<string, string[]>>(`${API}/dossiers/types`);
  }

  mesDossiers(): Observable<Dossier[]> {
    return this.http.get<Dossier[]>(`${API}/dossiers`);
  }

  detail(id: number): Observable<Dossier> {
    return this.http.get<Dossier>(`${API}/dossiers/${id}`);
  }

  creer(
    typeDemande: string,
    dateLimite: string | null,
    commentaireEtudiant: string,
    consentementCdp: boolean
  ): Observable<Dossier> {
    return this.http.post<Dossier>(`${API}/dossiers`, {
      typeDemande,
      dateLimite,
      commentaireEtudiant: commentaireEtudiant.trim() || null,
      consentementCdp,
    });
  }

  ajouterPiece(id: number, typePiece: string, fichier: File): Observable<Dossier> {
    const donnees = new FormData();
    donnees.append('typePiece', typePiece);
    donnees.append('fichier', fichier);
    return this.http.post<Dossier>(`${API}/dossiers/${id}/pieces`, donnees);
  }

  telechargerPieceEtudiant(dossierId: number, pieceId: number): Observable<Blob> {
    return this.http.get(`${API}/dossiers/${dossierId}/pieces/${pieceId}/fichier`, {
      responseType: 'blob',
    });
  }

  verifier(id: number): Observable<Dossier> {
    return this.http.post<Dossier>(`${API}/dossiers/${id}/verifier`, {});
  }

  deposerRecours(id: number, motif: string): Observable<Dossier> {
    return this.http.post<Dossier>(`${API}/dossiers/${id}/recours`, { motif: motif.trim() });
  }

  telechargerPdfEtudiant(id: number): Observable<Blob> {
    return this.http.get(`${API}/dossiers/${id}/document-pdf`, { responseType: 'blob' });
  }

  // ========== Espace Agent / Admin ==========

  agentLister(statut: Statut = 'EN_EXAMEN'): Observable<Dossier[]> {
    const params = new HttpParams().set('statut', statut);
    return this.http.get<Dossier[]>(`${API}/agent/dossiers`, { params });
  }

  agentDetail(id: number): Observable<Dossier> {
    return this.http.get<Dossier>(`${API}/agent/dossiers/${id}`);
  }

  agentTelechargerPiece(dossierId: number, pieceId: number): Observable<Blob> {
    return this.http.get(`${API}/agent/dossiers/${dossierId}/pieces/${pieceId}/fichier`, {
      responseType: 'blob',
    });
  }

  agentTelechargerPdf(id: number): Observable<Blob> {
    return this.http.get(`${API}/agent/dossiers/${id}/document-pdf`, { responseType: 'blob' });
  }

  agentDecider(
    id: number,
    decision: 'ACCEPTE' | 'REFUSE' | 'A_COMPLETER',
    motif: string
  ): Observable<Dossier> {
    return this.http.post<Dossier>(`${API}/agent/dossiers/${id}/decision`, {
      decision,
      motif: motif.trim() || null,
    });
  }

  // ========== Espace Administrateur ==========

  adminStats(): Observable<StatsResponse> {
    return this.http.get<StatsResponse>(`${API}/admin/stats`);
  }

  adminDossiers(): Observable<Dossier[]> {
    return this.http.get<Dossier[]>(`${API}/admin/dossiers`);
  }

  adminExportCsv(): Observable<Blob> {
    return this.http.get(`${API}/admin/export-csv`, { responseType: 'blob' });
  }

  adminUtilisateurs(): Observable<UtilisateurAdminDto[]> {
    return this.http.get<UtilisateurAdminDto[]>(`${API}/admin/utilisateurs`);
  }

  adminCreerUtilisateur(payload: {
    nom: string;
    email: string;
    motDePasse?: string;
    role: 'ETUDIANT' | 'AGENT' | 'ADMIN';
    matricule?: string;
    ufr?: string;
    departement?: string;
    filiere?: string;
    niveau?: string;
    serviceAffecte?: string;
  }): Observable<UtilisateurAdminDto> {
    return this.http.post<UtilisateurAdminDto>(`${API}/admin/utilisateurs`, payload);
  }

  adminImporterEtudiantsCsv(fichier: File): Observable<ImportCsvResult> {
    const fd = new FormData();
    fd.append('fichier', fichier);
    return this.http.post<ImportCsvResult>(`${API}/admin/etudiants/import-csv`, fd);
  }

  adminModifierUtilisateur(
    id: number,
    payload: { role?: 'ETUDIANT' | 'AGENT' | 'ADMIN'; serviceAffecte?: string; actif?: boolean }
  ): Observable<UtilisateurAdminDto> {
    return this.http.patch<UtilisateurAdminDto>(`${API}/admin/utilisateurs/${id}`, payload);
  }

  adminProcedures(): Observable<ProcedureDto[]> {
    return this.http.get<ProcedureDto[]>(`${API}/admin/procedures`);
  }

  adminCreerProcedure(payload: {
    code: string;
    libelle: string;
    serviceCompetent: string;
    description: string;
    etapes: string[];
    piecesRequises: string[];
    delaiJours: number;
    active: boolean;
  }): Observable<ProcedureDto> {
    return this.http.post<ProcedureDto>(`${API}/admin/procedures`, payload);
  }

  adminBasculerProcedure(id: number): Observable<ProcedureDto> {
    return this.http.patch<ProcedureDto>(`${API}/admin/procedures/${id}/toggle`, {});
  }

  // ========== IA (Orientation ML & Chatbot) ==========

  iaOrienter(texte: string): Observable<{
    categorie: string | null;
    serviceCompetent: string;
    confiance: number;
    verificationHumaineRequise: boolean;
    alternatives: { categorie: string; service: string; probabilite: number }[];
    source: string;
  }> {
    return this.http.post<any>(`${API}/ia/orienter`, { texte });
  }

  iaChat(message: string, derniereDemarche?: string | null): Observable<{
    reponse: string;
    suggestionDemarche: string | null;
    libelleDemarche: string | null;
    serviceCompetent: string | null;
    confiance: number | null;
    relaisHumain: boolean;
    suggestionsRapides: string[];
  }> {
    return this.http.post<any>(`${API}/ia/chat`, { message, derniereDemarche: derniereDemarche ?? null });
  }

  iaMetriques(): Observable<any> {
    return this.http.get<any>(`${API}/ia/metriques`);
  }

  iaGetSeuil(): Observable<{ seuil: number }> {
    return this.http.get<{ seuil: number }>(`${API}/ia/seuil`);
  }

  iaSetSeuil(seuil: number): Observable<{ seuil: number }> {
    return this.http.post<{ seuil: number }>(`${API}/ia/seuil`, { seuil });
  }

  iaConnaissances(): Observable<{ id: number; motsCles: string; reponse: string; categorie: string; dateCreation: string }[]> {
    return this.http.get<any[]>(`${API}/ia/connaissances`);
  }

  iaAjouterConnaissance(payload: { motsCles: string; reponse: string; categorie?: string }): Observable<any> {
    return this.http.post<any>(`${API}/ia/connaissances`, payload);
  }

  iaSupprimerConnaissance(id: number): Observable<void> {
    return this.http.delete<void>(`${API}/ia/connaissances/${id}`);
  }

  iaEstimerDelai(typeDemande: string): Observable<DelaiEstimationDto> {
    const params = new HttpParams().set('typeDemande', typeDemande);
    return this.http.get<DelaiEstimationDto>(`${API}/ia/estimer-delai`, { params });
  }

  iaPilotage(): Observable<PilotageIaDto> {
    return this.http.get<PilotageIaDto>(`${API}/ia/pilotage`);
  }

  // ========== IoT (Guichet & Archives) ==========

  iotEtat(): Observable<any> {
    return this.http.get<any>(`${API}/iot/etat`);
  }

  iotPrendreTicket(service: string): Observable<any> {
    return this.http.post<any>(`${API}/iot/tickets`, { service });
  }

  iotAppelerSuivant(): Observable<any> {
    return this.http.post<any>(`${API}/iot/tickets/appeler`, {});
  }

  iotSimuler(): Observable<any> {
    return this.http.post<any>(`${API}/iot/simuler`, {});
  }
}
