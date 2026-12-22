export interface Salle {
  id: number
  nom: string
  batiment: string | null
  capacite: number
  type: string | null
  equipements: string | null
  disponible: boolean | null
}

export interface Annonce {
  id: number
  titre: string
  contenu: string
  datePublication: string
  dateExpiration?: string | null
  auteur?: string
  cible?: 'TOUS' | 'PROF' | 'ETUDIANT'
}

export type StatutReservation =
  | 'EN_ATTENTE'
  | 'ACCEPTEE'
  | 'REFUSEE'
  | 'ANNULEE'
  | 'TERMINEE'
