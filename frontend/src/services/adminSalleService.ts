import api from '@/services/api'

export interface Equipement {
  id: number
  nom: string
  description: string | null
}

export interface Salle {
  id: number
  nom: string
  capacite: number
  localisation: string | null
  disponible: boolean
  administrativelyAvailable: boolean
  equipements: Equipement[]
}

export interface SallePayload {
  nom: string
  capacite: number
  localisation: string
  disponible: boolean
  equipementIds: number[]
}

export const adminSalleService = {
  async list(): Promise<Salle[]> {
    const response = await api.get<Salle[]>('/admin/salles')
    return response.data
  },
  async getById(id: number): Promise<Salle> {
    const response = await api.get<Salle>(`/admin/salles/${id}`)
    return response.data
  },
  async listEquipements(): Promise<Equipement[]> {
    const response = await api.get<Equipement[]>('/admin/salles/equipements/all')
    return response.data
  },
  async create(payload: SallePayload): Promise<Salle> {
    const response = await api.post<Salle>('/admin/salles', payload)
    return response.data
  },
  async update(id: number, payload: SallePayload): Promise<Salle> {
    const response = await api.put<Salle>(`/admin/salles/${id}`, payload)
    return response.data
  },
  async delete(id: number): Promise<void> {
    await api.delete(`/admin/salles/${id}`)
  },
}
