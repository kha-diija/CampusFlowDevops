import api from '@/services/api'
import type { Role } from '@/types'

export interface AdminUserClasse {
  id: number
  nom: string
  filiere: string
  niveau: string
}

export interface AdminUserClub { id: number; nom: string; actif: boolean }

export interface AdminUser {
  id: number
  nom: string
  prenom: string
  email: string
  role: Role
  actif: boolean
  matricule: string | null
  cne: string | null
  responsableClasse: boolean | null
  classes: AdminUserClasse[]
  isClassRepresentative: boolean | null
  isClubPresident: boolean | null
  clubs: AdminUserClub[]
}

export interface CreateUserPayload {
  nom: string
  prenom: string
  email: string
  password: string
  role: Role
  matricule?: string
  cne?: string
  responsableClasse?: boolean
  classeIds?: number[]
  isClassRepresentative?: boolean
  isClubPresident?: boolean
  clubIds?: number[]
}

export interface UpdateUserPayload {
  nom: string
  prenom: string
  email: string
  actif: boolean
  matricule?: string
  cne?: string
  responsableClasse?: boolean
  classeIds?: number[]
  isClassRepresentative?: boolean
  isClubPresident?: boolean
  clubIds?: number[]
}

export const adminUserService = {
  async list(): Promise<AdminUser[]> {
    const response = await api.get<AdminUser[]>('/admin/users')
    return response.data
  },
  async create(payload: CreateUserPayload): Promise<AdminUser> {
    const response = await api.post<AdminUser>('/admin/users', payload)
    return response.data
  },
  async update(id: number, payload: UpdateUserPayload): Promise<AdminUser> {
    const response = await api.put<AdminUser>(`/admin/users/${id}`, payload)
    return response.data
  },
  async setStatus(id: number, actif: boolean): Promise<AdminUser> {
    const response = await api.patch<AdminUser>(`/admin/users/${id}/status`, { actif })
    return response.data
  },
  async resetPassword(id: number, newPassword: string): Promise<void> {
    await api.post(`/admin/users/${id}/reset-password`, { newPassword })
  },
}
