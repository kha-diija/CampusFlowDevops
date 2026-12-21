import api from '@/services/api'

export type IncidentStatus = 'NOUVEAU' | 'EN_COURS' | 'RESOLU'

export interface RoomOption {
  id: number
  nom: string
  batiment: string | null
  capacite: number
  type: string | null
  equipements: string | null
  disponible: boolean | null
}

export interface ReservationImpact {
  id: number
  reference: string
  statut: string
  demandeur: string
  date: string | null
  heureDebut: string | null
  heureFin: string | null
}

export interface Incident {
  id: number
  description: string
  dateSignalement: string
  statut: IncidentStatus
  bloquant: boolean
  utilisateurId: number
  declarant: string
  salleId: number
  salleNom: string
  reservationsAssociees: ReservationImpact[]
}

export interface IncidentHistory {
  id: number
  action: string
  ancienneValeur: string | null
  nouvelleValeur: string | null
  dateAction: string
  utilisateurId: number
  utilisateur: string
}

export interface IncidentStats {
  total: number
  nouveaux: number
  enCours: number
  resolus: number
  sallesBloquees: number
}

export const incidentService = {
  async mes(): Promise<Incident[]> {
    return (await api.get<Incident[]>('/incidents/mes')).data
  },
  async salles(): Promise<RoomOption[]> {
    return (await api.get<RoomOption[]>('/salles')).data
  },
  async signaler(request: { salleId: number; description: string }): Promise<Incident> {
    return (await api.post<Incident>('/incidents', request)).data
  },
  async administration(filters: Record<string, string | number | undefined>): Promise<Incident[]> {
    return (await api.get<Incident[]>('/admin/incidents', { params: filters })).data
  },
  async stats(): Promise<IncidentStats> {
    return (await api.get<IncidentStats>('/admin/incidents/stats')).data
  },
  async detail(id: number): Promise<Incident> {
    return (await api.get<Incident>(`/admin/incidents/${id}`)).data
  },
  async history(id: number): Promise<IncidentHistory[]> {
    return (await api.get<IncidentHistory[]>(`/admin/incidents/${id}/historique`)).data
  },
  async update(id: number, statut: IncidentStatus, bloquant: boolean): Promise<Incident> {
    return (await api.patch<Incident>(`/admin/incidents/${id}/statut`, { statut, bloquant })).data
  },
  async clearBlock(id: number): Promise<Incident> {
    return (await api.post<Incident>(`/admin/incidents/${id}/lever-blocage`)).data
  },
}
