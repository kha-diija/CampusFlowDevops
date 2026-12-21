import api from '@/services/api'

export interface CoursProgramme {
  id: number
  jour: string
  heureDebut: string
  heureFin: string
  matiere: string
  salle: string
  enseignant: string
  classe: string
}

export const emploiService = {
  async mesCours(anneeUniversitaireId?: number): Promise<CoursProgramme[]> {
    return (await api.get<CoursProgramme[]>('/emplois-du-temps/mes', {
      params: { anneeUniversitaireId: anneeUniversitaireId || undefined },
    })).data
  },
  async annees(): Promise<{ id: number; libelle: string; dateDebut: string; dateFin: string }[]> {
    return (await api.get('/annees-universitaires')).data
  },
}
