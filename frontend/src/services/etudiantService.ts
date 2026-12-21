import api from '@/services/api'
import type { Salle } from '@/types/etudiant'

export interface Occupation {
  type: 'COURS' | 'RESERVATION' | 'INCIDENT' | 'INDISPONIBILITE'
  date: string
  heureDebut: string
  heureFin: string
  libelle: string
}

export const etudiantService = {
  async getSalles(params?: { q?: string; batiment?: string; capaciteMin?: number }): Promise<Salle[]> {
    const response = await api.get<Salle[]>('/salles', { params })
    return response.data
  },
  async getOccupations(salleId: number, date: string): Promise<Occupation[]> {
    const response = await api.get<Occupation[]>(`/salles/${salleId}/occupations`, { params: { date } })
    return response.data
  },
}
