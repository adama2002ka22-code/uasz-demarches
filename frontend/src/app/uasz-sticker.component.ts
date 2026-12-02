import { Component, computed, input } from '@angular/core';

export type StickerName =
  | 'attestation'
  | 'certificat'
  | 'releve'
  | 'bourse'
  | 'aide_sociale'
  | 'stage'
  | 'reclamation'
  | 'document'
  | 'delai'
  | 'campus'
  | 'ia'
  | 'qr'
  | 'loupe'
  | 'cdp'
  | 'express'
  | 'guichet'
  | 'chat'
  | 'dossier'
  | 'attente'
  | 'valide'
  | 'alerte'
  | 'trophee'
  | 'notif'
  | 'etudiants'
  | 'equipe'
  | 'catalogue'
  | 'reglages'
  | 'accueil'
  | 'sortie'
  | 'soleil'
  | 'lune'
  | 'profs'
  | 'lmd'
  | 'examen'
  | 'crous'
  | 'bu'
  | 'wifi'
  | 'fusee'
  | 'mic'
  | 'stop'
  | 'son_on'
  | 'son_off';

export function stickerPourDemarche(code: string): StickerName {
  switch (code) {
    case 'ATTESTATION':
      return 'attestation';
    case 'CERTIFICAT_SCOLARITE':
      return 'certificat';
    case 'RELEVE_NOTES':
      return 'releve';
    case 'BOURSE':
      return 'bourse';
    case 'AIDE_SOCIALE':
      return 'aide_sociale';
    case 'CONVENTION_STAGE':
      return 'stage';
    case 'RECLAMATION_NOTE':
      return 'reclamation';
    default:
      return 'document';
  }
}

@Component({
  selector: 'app-sticker',
  standalone: true,
  template: `
    <svg
      class="uasz-svg-sticker"
      [attr.width]="size()"
      [attr.height]="size()"
      viewBox="0 0 32 32"
      fill="none"
      aria-hidden="true"
    >
      @switch (resolvedName()) {
        @case ('attestation') {
          <!-- Parchemin & Sceau Or UASZ -->
          <rect x="6" y="4" width="20" height="24" rx="4" fill="#E6F5EE" stroke="#10B981" stroke-width="1.8" />
          <path d="M10 10h12M10 14h9M10 18h6" stroke="#065F46" stroke-width="1.8" stroke-linecap="round" />
          <circle cx="21" cy="21" r="5" fill="#F59E0B" stroke="#FFFFFF" stroke-width="1.4" />
          <path d="M19.2 21l1.2 1.2 2.4-2.4" stroke="#FFFFFF" stroke-width="1.6" stroke-linecap="round" stroke-linejoin="round" />
        }

        @case ('certificat') {
          <!-- Carte & Cachet Scolarité UASZ -->
          <rect x="3" y="6" width="26" height="20" rx="4.5" fill="#E6F5EE" stroke="#10B981" stroke-width="1.8" />
          <rect x="3" y="6" width="26" height="6" rx="3" fill="#0E6245" />
          <circle cx="10.5" cy="18.5" r="3" fill="#10B981" />
          <path d="M16 17h9M16 20.5h6" stroke="#065F46" stroke-width="1.8" stroke-linecap="round" />
          <circle cx="25" cy="9" r="1.5" fill="#FBBF24" />
        }

        @case ('releve') {
          <!-- Bulletin LMD Barres Émeraude/Lime/Or -->
          <rect x="5" y="4" width="22" height="24" rx="4" fill="#E6F5EE" stroke="#10B981" stroke-width="1.8" />
          <rect x="9.5" y="17" width="3.2" height="6.5" rx="1.2" fill="#0E6245" />
          <rect x="14.4" y="13" width="3.2" height="10.5" rx="1.2" fill="#8EC629" />
          <rect x="19.3" y="9" width="3.2" height="14.5" rx="1.2" fill="#F59E0B" />
          <path d="M9.5 8.5h6" stroke="#065F46" stroke-width="1.6" stroke-linecap="round" />
        }

        @case ('bourse') {
          <!-- Écusson Bourse d'Excellence UASZ -->
          <path d="M16 3.5l10 4v7.5c0 6.5-4.3 11.4-10 13.5C10.3 26.4 6 21.5 6 15V7.5l10-4z" fill="#E6F5EE" stroke="#10B981" stroke-width="1.8" />
          <circle cx="16" cy="15.5" r="6" fill="#F59E0B" />
          <path d="M16 11.5l1.1 2.4 2.6.3-1.9 1.8.5 2.6-2.3-1.3-2.3 1.3.5-2.6-1.9-1.8 2.6-.3z" fill="#FFFFFF" />
        }

        @case ('aide_sociale') {
          <!-- Solidarité Campus Diabir -->
          <circle cx="16" cy="16" r="12" fill="#E6F5EE" stroke="#10B981" stroke-width="1.8" />
          <path d="M16 22.2s-6.5-4.1-6.5-8.2a3.7 3.7 0 0 1 6.5-2.4 3.7 3.7 0 0 1 6.5 2.4c0 4.1-6.5 8.2-6.5 8.2z" fill="#10B981" />
          <circle cx="16" cy="14" r="2" fill="#FBBF24" />
        }

        @case ('stage') {
          <!-- Passeport Entreprise & UFR -->
          <rect x="4" y="10" width="24" height="17" rx="4" fill="#E6F5EE" stroke="#10B981" stroke-width="1.8" />
          <path d="M11.5 10V7.5A2.5 2.5 0 0 1 14 5h4a2.5 2.5 0 0 1 2.5 2.5V10" stroke="#065F46" stroke-width="1.8" />
          <path d="M4 16.5h24" stroke="#10B981" stroke-width="1.6" />
          <rect x="13.5" y="14.2" width="5" height="4.5" rx="1.2" fill="#F59E0B" />
        }

        @case ('reclamation') {
          <!-- Révision Copie & Contrôle -->
          <rect x="5" y="4" width="18" height="24" rx="3.5" fill="#E6F5EE" stroke="#10B981" stroke-width="1.8" />
          <path d="M9 10h10M9 14h8M9 18h5" stroke="#065F46" stroke-width="1.7" stroke-linecap="round" />
          <circle cx="22" cy="21" r="5" fill="#FEF3C7" stroke="#F59E0B" stroke-width="1.8" />
          <path d="M25.5 24.5l3 3" stroke="#D97706" stroke-width="2" stroke-linecap="round" />
        }

        @case ('delai') {
          <!-- Chronomètre UASZ Émeraude & Or -->
          <path d="M13 4h6M16 4v3" stroke="#D97706" stroke-width="2" stroke-linecap="round" />
          <circle cx="16" cy="17" r="10" fill="#FEF3C7" stroke="#D97706" stroke-width="1.9" />
          <path d="M16 11.5v5.8l3.8 2.2" stroke="#0E6245" stroke-width="2" stroke-linecap="round" stroke-linejoin="round" />
        }

        @case ('campus') {
          <!-- Fronton Université Assane Seck -->
          <path d="M4 13L16 5l12 8H4z" fill="#10B981" stroke="#065F46" stroke-width="1.5" stroke-linejoin="round" />
          <path d="M7 13v11M13 13v11M19 13v11M25 13v11" stroke="#0E6245" stroke-width="2.2" stroke-linecap="round" />
          <rect x="4" y="24" width="24" height="3" rx="1.5" fill="#F59E0B" />
          <circle cx="16" cy="9.5" r="1.4" fill="#FBBF24" />
        }

        @case ('ia') {
          <!-- Étoile Assane IA -->
          <path d="M16 3l2.9 8.1L27 14l-8.1 2.9L16 25l-2.9-8.1L5 14l8.1-2.9L16 3z" fill="#10B981" stroke="#065F46" stroke-width="1.4" stroke-linejoin="round" />
          <circle cx="25" cy="7" r="2.2" fill="#F59E0B" />
          <circle cx="7.5" cy="24.5" r="1.7" fill="#8EC629" />
        }

        @case ('qr') {
          <!-- Bouclier QR Anti-Fraude -->
          <path d="M16 3.5l10 3.8v7.7c0 6.4-4.2 11.4-10 13.5-5.8-2.1-10-7.1-10-13.5V7.3l10-3.8z" fill="#0E6245" stroke="#10B981" stroke-width="1.6" />
          <rect x="11" y="10.5" width="4" height="4" rx="0.8" fill="#FFFFFF" />
          <rect x="17" y="10.5" width="4" height="4" rx="0.8" fill="#FBBF24" />
          <rect x="11" y="16.5" width="4" height="4" rx="0.8" fill="#FBBF24" />
          <rect x="17" y="16.5" width="4" height="4" rx="0.8" fill="#FFFFFF" />
        }

        @case ('loupe') {
          <!-- Vérification Document -->
          <circle cx="14" cy="14" r="8.5" fill="#E6F5EE" stroke="#10B981" stroke-width="2" />
          <path d="M11 14l2 2 4-4" stroke="#0E6245" stroke-width="2" stroke-linecap="round" stroke-linejoin="round" />
          <path d="M20.5 20.5l6.5 6.5" stroke="#F59E0B" stroke-width="2.6" stroke-linecap="round" />
        }

        @case ('cdp') {
          <!-- Cadenas Loi CDP Sénégal -->
          <rect x="6.5" y="13" width="19" height="14" rx="4" fill="#E6F5EE" stroke="#10B981" stroke-width="1.9" />
          <path d="M11 13V9.5a5 5 0 0 1 10 0V13" stroke="#0E6245" stroke-width="2" stroke-linecap="round" />
          <circle cx="16" cy="19.5" r="2.2" fill="#F59E0B" />
        }

        @case ('express') {
          <!-- Validation Express Éclair -->
          <circle cx="16" cy="16" r="12" fill="#0E6245" />
          <path d="M17.5 6.5L10 17h6l-1.5 8.5L22 15h-6l1.5-8.5z" fill="#FBBF24" stroke="#FFFFFF" stroke-width="0.9" stroke-linejoin="round" />
        }

        @case ('guichet') {
          <!-- Ticket & Guichet IoT -->
          <rect x="4" y="8" width="24" height="16" rx="3.5" fill="#E6F5EE" stroke="#10B981" stroke-width="1.8" />
          <path d="M11 8v16" stroke="#10B981" stroke-dasharray="2.5 2.5" stroke-width="1.5" />
          <path d="M15 14h9M15 18h6" stroke="#065F46" stroke-width="1.8" stroke-linecap="round" />
          <circle cx="24.5" cy="9.5" r="3" fill="#F59E0B" />
        }

        @case ('chat') {
          <!-- Bulle Assane IA -->
          <path d="M5 7.5A3.5 3.5 0 0 1 8.5 4h15A3.5 3.5 0 0 1 27 7.5v11A3.5 3.5 0 0 1 23.5 22H13l-5.5 5v-5A3.5 3.5 0 0 1 5 18.5v-11z" fill="#10B981" stroke="#065F46" stroke-width="1.4" />
          <circle cx="12" cy="13" r="1.6" fill="#FBBF24" />
          <circle cx="16" cy="13" r="1.6" fill="#FFFFFF" />
          <circle cx="20" cy="13" r="1.6" fill="#FBBF24" />
        }

        @case ('dossier') {
          <path d="M4 9a3 3 0 0 1 3-3h6l2.5 3H25a3 3 0 0 1 3 3v12a3 3 0 0 1-3 3H7a3 3 0 0 1-3-3V9z" fill="#E6F5EE" stroke="#10B981" stroke-width="1.8" />
          <path d="M10 17h12" stroke="#F59E0B" stroke-width="2" stroke-linecap="round" />
        }

        @case ('attente') {
          <circle cx="16" cy="16" r="11.5" fill="#FEF3C7" stroke="#F59E0B" stroke-width="1.8" />
          <path d="M11.5 10h9l-4.5 6 4.5 6h-9l4.5-6-4.5-6z" fill="#F59E0B" />
        }

        @case ('valide') {
          <circle cx="16" cy="16" r="12" fill="#DCFCE7" stroke="#15803D" stroke-width="1.9" />
          <path d="M10.5 16.5l3.6 3.6 7.4-7.6" stroke="#15803D" stroke-width="2.4" stroke-linecap="round" stroke-linejoin="round" />
        }

        @case ('alerte') {
          <path d="M16 4.5L28 26H4L16 4.5z" fill="#FEF3C7" stroke="#D97706" stroke-width="1.8" stroke-linejoin="round" />
          <path d="M16 12v6" stroke="#92400E" stroke-width="2.2" stroke-linecap="round" />
          <circle cx="16" cy="21.5" r="1.3" fill="#92400E" />
        }

        @case ('trophee') {
          <path d="M10 6h12v7a6 6 0 0 1-12 0V6z" fill="#F59E0B" stroke="#B45309" stroke-width="1.5" />
          <path d="M10 8H6.5a2 2 0 0 0-2 2v1.5A3.5 3.5 0 0 0 8 15h2M22 8h3.5a2 2 0 0 1 2 2v1.5A3.5 3.5 0 0 1 24 15h-2" stroke="#D97706" stroke-width="1.6" />
          <path d="M16 19v6M11 25h10" stroke="#B45309" stroke-width="2" stroke-linecap="round" />
        }

        @case ('notif') {
          <path d="M16 5a6 6 0 0 0-6 6v5l-2 3h16l-2-3v-5a6 6 0 0 0-6-6z" fill="#FEF3C7" stroke="#F59E0B" stroke-width="1.8" stroke-linejoin="round" />
          <path d="M13.5 22a2.5 2.5 0 0 0 5 0" stroke="#D97706" stroke-width="1.8" stroke-linecap="round" />
        }

        @case ('etudiants') {
          <path d="M3 13l13-6 13 6-13 6-13-6z" fill="#10B981" stroke="#065F46" stroke-width="1.5" stroke-linejoin="round" />
          <path d="M9 16.5v5.2c0 1.8 3.1 3.3 7 3.3s7-1.5 7-3.3v-5.2" stroke="#0E6245" stroke-width="1.8" />
          <path d="M27 14v7" stroke="#F59E0B" stroke-width="2" stroke-linecap="round" />
        }

        @case ('equipe') {
          <circle cx="16" cy="11" r="4.5" fill="#E6F5EE" stroke="#10B981" stroke-width="1.8" />
          <path d="M6.5 26a9.5 9.5 0 0 1 19 0" fill="#E6F5EE" stroke="#10B981" stroke-width="1.8" stroke-linecap="round" />
          <circle cx="24" cy="22" r="3" fill="#F59E0B" />
        }

        @case ('catalogue') {
          <rect x="6" y="4" width="20" height="24" rx="3.5" fill="#E6F5EE" stroke="#10B981" stroke-width="1.8" />
          <rect x="11" y="2.5" width="10" height="4" rx="1.5" fill="#F59E0B" />
          <path d="M10.5 13h11M10.5 18h11M10.5 23h7" stroke="#065F46" stroke-width="1.8" stroke-linecap="round" />
        }

        @case ('reglages') {
          <circle cx="16" cy="16" r="9" fill="#E6F5EE" stroke="#10B981" stroke-width="2" stroke-dasharray="4 2.4" />
          <circle cx="16" cy="16" r="4" fill="#F59E0B" />
        }

        @case ('accueil') {
          <path d="M4.5 15L16 5l11.5 10v11.5a1.5 1.5 0 0 1-1.5 1.5H6a1.5 1.5 0 0 1-1.5-1.5V15z" fill="#E6F5EE" stroke="#10B981" stroke-width="1.8" stroke-linejoin="round" />
          <rect x="13" y="18" width="6" height="10" rx="1.5" fill="#F59E0B" />
        }

        @case ('sortie') {
          <path d="M14 5H7a2 2 0 0 0-2 2v18a2 2 0 0 0 2 2h7" stroke="#10B981" stroke-width="2" stroke-linecap="round" />
          <path d="M12 16h14M22 11l5 5-5 5" stroke="#F59E0B" stroke-width="2.1" stroke-linecap="round" stroke-linejoin="round" />
        }

        @case ('soleil') {
          <circle cx="16" cy="16" r="6" fill="#F59E0B" />
          <path d="M16 4v3M16 25v3M4 16h3M25 16h3M7.5 7.5l2.2 2.2M22.3 22.3l2.2 2.2M24.5 7.5l-2.2 2.2M9.7 22.3l-2.2 2.2" stroke="#F59E0B" stroke-width="2" stroke-linecap="round" />
        }

        @case ('lune') {
          <path d="M22.5 18.8A8.5 8.5 0 0 1 13.2 9.5a8.5 8.5 0 1 0 9.3 9.3z" fill="#10B981" stroke="#FBBF24" stroke-width="1.6" stroke-linejoin="round" />
        }

        @case ('profs') {
          <circle cx="16" cy="10.5" r="4.5" fill="#E6F5EE" stroke="#0E6245" stroke-width="1.8" />
          <path d="M6.5 26c1.5-4.8 5-7 9.5-7s8 2.2 9.5 7" fill="#10B981" stroke="#065F46" stroke-width="1.6" stroke-linecap="round" />
        }

        @case ('lmd') {
          <path d="M6 25L25 6v19H6z" fill="#E6F5EE" stroke="#10B981" stroke-width="1.8" stroke-linejoin="round" />
          <path d="M13 21h8v-8" stroke="#F59E0B" stroke-width="1.8" stroke-linecap="round" />
        }

        @case ('examen') {
          <rect x="5" y="7" width="22" height="20" rx="3.5" fill="#E6F5EE" stroke="#10B981" stroke-width="1.8" />
          <path d="M5 13h22M11 4v5M21 4v5" stroke="#0E6245" stroke-width="2" stroke-linecap="round" />
          <circle cx="16" cy="20" r="2.5" fill="#F59E0B" />
        }

        @case ('crous') {
          <circle cx="16" cy="16" r="11" fill="#E6F5EE" stroke="#10B981" stroke-width="1.8" />
          <path d="M11 9v14M21 9v7c0 1.5-1 2.5-2 2.5V23" stroke="#D97706" stroke-width="2" stroke-linecap="round" />
        }

        @case ('bu') {
          <path d="M5 7h9a2 2 0 0 1 2 2v17a2 2 0 0 0-2-2H5V7zM27 7h-9a2 2 0 0 0-2 2v17a2 2 0 0 1 2-2h9V7z" fill="#E6F5EE" stroke="#10B981" stroke-width="1.8" stroke-linejoin="round" />
        }

        @case ('wifi') {
          <path d="M5 13a16 16 0 0 1 22 0M9 17.5a10 10 0 0 1 14 0M13 22a4.5 4.5 0 0 1 6 0" stroke="#10B981" stroke-width="2.1" stroke-linecap="round" />
          <circle cx="16" cy="25.5" r="2" fill="#F59E0B" />
        }

        @case ('fusee') {
          <path d="M16 4c5 3.5 7 9.5 6 16l-6 4-6-4c-1-6.5 1-12.5 6-16z" fill="#10B981" stroke="#065F46" stroke-width="1.5" />
          <circle cx="16" cy="13" r="2.5" fill="#FBBF24" />
        }

        @case ('mic') {
          <rect x="12" y="5" width="8" height="14" rx="4" fill="#10B981" />
          <path d="M8.5 15.5a7.5 7.5 0 0 0 15 0M16 23v4.5M12 27.5h8" stroke="#0E6245" stroke-width="2" stroke-linecap="round" />
        }

        @case ('stop') {
          <rect x="8" y="8" width="16" height="16" rx="3" fill="#FFFFFF" />
        }

        @case ('son_on') {
          <path d="M6 13h5l7-5v16l-7-5H6v-6z" fill="#FBBF24" />
          <path d="M22 11.5a6.5 6.5 0 0 1 0 9M25 8.5a10.5 10.5 0 0 1 0 15" stroke="#FFFFFF" stroke-width="2" stroke-linecap="round" />
        }

        @case ('son_off') {
          <path d="M6 13h5l7-5v16l-7-5H6v-6z" fill="rgba(255,255,255,0.65)" />
          <path d="M22 12l6 8M28 12l-6 8" stroke="#FCA5A5" stroke-width="2.1" stroke-linecap="round" />
        }

        @default {
          <rect x="6" y="4" width="20" height="24" rx="4" fill="#E6F5EE" stroke="#10B981" stroke-width="1.8" />
          <path d="M10 11h12M10 16h12M10 21h8" stroke="#065F46" stroke-width="1.8" stroke-linecap="round" />
        }
      }
    </svg>
  `,
  styles: [
    `
      :host {
        display: inline-flex;
        align-items: center;
        justify-content: center;
        line-height: 0;
        flex-shrink: 0;
      }
      .uasz-svg-sticker {
        display: block;
        filter: drop-shadow(0 2px 4px rgba(6, 95, 70, 0.16));
      }
    `,
  ],
})
export class UaszSticker {
  name = input.required<StickerName | string>();
  size = input<number>(22);

  resolvedName = computed<StickerName>(() => {
    const val = this.name();
    if (
      val === 'ATTESTATION' ||
      val === 'CERTIFICAT_SCOLARITE' ||
      val === 'RELEVE_NOTES' ||
      val === 'BOURSE' ||
      val === 'AIDE_SOCIALE' ||
      val === 'CONVENTION_STAGE' ||
      val === 'RECLAMATION_NOTE'
    ) {
      return stickerPourDemarche(val);
    }
    return (val as StickerName) || 'document';
  });
}
