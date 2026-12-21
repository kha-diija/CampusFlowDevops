import api from '@/services/api'

export interface AdminClubHistory {
  ancienPresidentId: number | null
  ancienPresidentNom: string | null
  nouveauPresidentId: number | null
  nouveauPresidentNom: string | null
  dateChangement: string
}

export interface AdminClub {
  id: number
  nom: string
  description: string | null
  email: string | null
  actif: boolean
  presidentId: number | null
  presidentNom: string | null
  historiquePresidents: AdminClubHistory[]
}

export interface AdminClubPayload {
  nom: string
  description: string
  email?: string
  actif: boolean
  presidentId: number | null
}

export const adminClubService = {
  async list(): Promise<AdminClub[]> {
    return (await api.get<AdminClub[]>('/admin/clubs')).data
  },
  async listActive(): Promise<AdminClub[]> {
    return (await api.get<AdminClub[]>('/admin/clubs/actifs')).data
  },
  async create(payload: AdminClubPayload): Promise<AdminClub> {
    return (await api.post<AdminClub>('/admin/clubs', payload)).data
  },
  async update(id: number, payload: AdminClubPayload): Promise<AdminClub> {
    return (await api.put<AdminClub>(`/admin/clubs/${id}`, payload)).data
  },
  async setStatus(id: number, actif: boolean): Promise<AdminClub> {
    return (await api.patch<AdminClub>(`/admin/clubs/${id}/status`, { actif })).data
  },
  async remove(id: number): Promise<void> {
    await api.delete(`/admin/clubs/${id}`)
  },
}