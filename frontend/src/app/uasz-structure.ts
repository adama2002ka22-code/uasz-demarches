export interface DepartementUasz {
  nom: string;
  filieres: string[];
}

export interface UfrUasz {
  nom: string;
  departements: DepartementUasz[];
}

/** Référentiel officiel des 4 UFR, départements et filières de l'UASZ. */
export const UASZ_UFRS: UfrUasz[] = [
  {
    nom: 'UFR-ST (Sciences et Technologies)',
    departements: [
      {
        nom: 'Informatique',
        filieres: [
          'Ingénierie Informatique (L2I)',
          'Systèmes Informatiques et Logiciels (SIL)',
          'Création Multimédia (LPCM)',
          'Master Génie Logiciel',
        ],
      },
      {
        nom: 'Mathématiques',
        filieres: [
          'Mathématiques Fondamentales et Appliquées',
          'Modélisation et Traitement Informatique des Données (MTID)',
          'Master Mathématiques et Applications',
        ],
      },
      {
        nom: 'Physique',
        filieres: [
          'Licence Physique',
          'Physique-Chimie',
          'Master Physique des Matériaux',
          'Master Sciences de l’Atmosphère et de l’Océan',
        ],
      },
      {
        nom: 'Chimie',
        filieres: [
          'Licence Chimie',
          'Master Chimie des Matériaux',
          'Master Synthèse Organique',
        ],
      },
      {
        nom: 'Agroforesterie',
        filieres: [
          'Licence Agroforesterie',
          'Agro-ressources Végétales et Entrepreneuriat',
          'Master AGEDEFA',
        ],
      },
      {
        nom: 'Géographie',
        filieres: [
          'Licence Géographie',
          'Master Espaces, Sociétés et Développement',
        ],
      },
    ],
  },
  {
    nom: 'UFR-SES (Sciences Économiques et Sociales)',
    departements: [
      {
        nom: 'Management Informatisé des Organisations (MIO)',
        filieres: ['Licence MIO', 'Master MIO'],
      },
      {
        nom: 'Droit (Sciences Juridiques)',
        filieres: [
          'Licence Droit des Affaires',
          'Licence Droit Public',
          'Master Droit de l’Entreprise',
        ],
      },
      {
        nom: 'Économie-Gestion',
        filieres: [
          'Analyse et Politiques Économiques (APE)',
          'Gestion des Entreprises',
          'Entrepreneuriat et Gestion de Projet',
          'Master ENDEV',
        ],
      },
      {
        nom: 'Sociologie',
        filieres: ['Licence Sociologie', 'Master Sociologie (2PCD)'],
      },
      {
        nom: 'Tourisme',
        filieres: [
          'Licence Tourisme',
          'Master Management des Activités du Tourisme et Culture (MATC)',
        ],
      },
    ],
  },
  {
    nom: 'UFR-LASHU (Lettres, Arts et Sciences Humaines)',
    departements: [
      {
        nom: 'Lettres Modernes',
        filieres: ['Licence Lettres Modernes', 'Master Lettres Modernes'],
      },
      {
        nom: 'Langues Étrangères Appliquées (LEA)',
        filieres: ['Licence LEA', 'Études Anglophones', 'Études Hispaniques'],
      },
      {
        nom: 'Histoire et Civilisations',
        filieres: ['Licence Histoire et Civilisations', 'Master Histoire'],
      },
    ],
  },
  {
    nom: 'UFR-2S (Sciences de la Santé)',
    departements: [
      {
        nom: 'Médecine et Sciences de la Santé',
        filieres: [
          'Cycle des Études Médicales',
          'Santé Communautaire et Action Humanitaire',
        ],
      },
    ],
  },
];

export function departementsOfficiels(ufr: string): string[] {
  const source = ufr === 'TOUS' ? UASZ_UFRS : UASZ_UFRS.filter((u) => u.nom === ufr);
  return source.flatMap((u) => u.departements.map((d) => d.nom));
}

export function filieresOfficielles(ufr: string, departement: string): string[] {
  const ufrs = ufr === 'TOUS' ? UASZ_UFRS : UASZ_UFRS.filter((u) => u.nom === ufr);
  const depts = ufrs.flatMap((u) =>
    departement === 'TOUS' ? u.departements : u.departements.filter((d) => d.nom === departement)
  );
  return depts.flatMap((d) => d.filieres);
}
