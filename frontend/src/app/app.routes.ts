import { Routes } from '@angular/router';
import { roleGuard } from './auth.guard';
import { AccueilPage } from './pages/accueil.page';
import { AdminPage } from './pages/admin.page';
import { AgentPage } from './pages/agent.page';
import { AssistantPage } from './pages/assistant.page';
import { DossierPage } from './pages/dossier.page';
import { EtudiantPage } from './pages/etudiant.page';
import { GuichetPage } from './pages/guichet.page';
import { LoginPage } from './pages/login.page';
import { VerifierPage } from './pages/verifier.page';

export const routes: Routes = [
  { path: '', pathMatch: 'full', component: AccueilPage },
  { path: 'accueil', component: AccueilPage },
  { path: 'login', component: LoginPage },
  { path: 'inscription', redirectTo: 'login', pathMatch: 'full' },
  { path: 'verifier', component: VerifierPage },
  { path: 'verifier/:code', component: VerifierPage },
  { path: 'guichet', component: GuichetPage },
  { path: 'assistant', component: AssistantPage },
  { path: 'etudiant', component: EtudiantPage, canActivate: [roleGuard(['ETUDIANT'])] },
  { path: 'etudiant/dossier/:id', component: DossierPage, canActivate: [roleGuard(['ETUDIANT'])] },
  { path: 'agent', component: AgentPage, canActivate: [roleGuard(['AGENT', 'ADMIN'])] },
  { path: 'admin', component: AdminPage, canActivate: [roleGuard(['ADMIN'])] },
  { path: '**', redirectTo: '' },
];
