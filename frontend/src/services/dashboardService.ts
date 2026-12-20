import api from '@/services/api'

export interface DashboardEtudiant {
  reservationsEnAttente: number
  reservationsAcceptees: number
  reservationsRefusees: number
  reservationsAnnulees: number
}

export const dashboardService = {
  async etudiant(token?: string): Promise<DashboardEtudiant> {
    return (await api.get<DashboardEtudiant>('/dashboard/etudiant', {
      headers: token ? { Authorization: `Bearer ${token}` } : undefined,
    })).data
  },
}
