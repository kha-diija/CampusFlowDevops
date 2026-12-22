import api from '@/services/api'
import type { Role } from '@/types'

export interface ProfilClasse {
  id: number
  nom: string
  filiere: string
  niveau: string
}

export interface Profil {
  id: number
  nom: string
  prenom: string
  email: string
  role: Role
  actif: boolean
  matricule: string | null
  cne: string | null
  responsableClasse: boolean | null
  classes: ProfilClasse[]
}

export interface ProfilUpdatePayload {
  nom: string
  prenom: string
  email: string
}

export interface ChangePasswordPayload {
  currentPassword: string
  newPassword: string
}

export const profilService = {
  async get(): Promise<Profil> {
    return (await api.get<Profil>('/profil')).data
  },
  async update(payload: ProfilUpdatePayload): Promise<Profil> {
    return (await api.put<Profil>('/profil', payload)).data
  },
  async changePassword(payload: ChangePasswordPayload): Promise<void> {
    await api.post('/profil/mot-de-passe', payload)
  },
}
