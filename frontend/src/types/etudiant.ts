export interface Salle {
  id: number
  nom: string
  batiment: string
  capacite: number
  type: string | null
  equipements: string | null
  disponible: boolean | null
}

export type StatutReservation =
  | 'EN_ATTENTE'
  | 'ACCEPTEE'
  | 'REFUSEE'
  | 'ANNULEE'
  | 'TERMINEE'
