import api from '@/services/api'

export interface AdminDashboardStats {
  totalUtilisateurs: number
  administrateurs: number
  enseignants: number
  etudiants: number
  totalSalles: number
  sallesDisponibles: number
  reservationsEnAttente: number
  reservationsAcceptees: number
  incidentsNonResolus: number
}

export const adminService = {
  async getDashboardStats(): Promise<AdminDashboardStats> {
    const response = await api.get<AdminDashboardStats>('/admin/dashboard/stats')
    return response.data
  },
}
