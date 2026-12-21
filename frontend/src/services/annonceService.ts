import api from '@/services/api'

export type CibleAnnonce = 'TOUS' | 'PROF' | 'ETUDIANT'

export interface Annonce {
  id: number
  titre: string
  contenu: string
  datePublication: string
  dateExpiration: string | null
  auteur: string
  cible: CibleAnnonce
}

export interface AnnoncePayload {
  titre: string
  contenu: string
  datePublication?: string | null
  dateExpiration?: string | null
  cible: CibleAnnonce
}

export const annonceService = {
  async list(q?: string): Promise<Annonce[]> {
    return (await api.get<Annonce[]>('/annonces', { params: { q: q || undefined } })).data
  },
  async adminList(): Promise<Annonce[]> {
    return (await api.get<Annonce[]>('/admin/annonces')).data
  },
  async create(payload: AnnoncePayload): Promise<Annonce> {
    return (await api.post<Annonce>('/admin/annonces', payload)).data
  },
  async update(id: number, payload: AnnoncePayload): Promise<Annonce> {
    return (await api.put<Annonce>(`/admin/annonces/${id}`, payload)).data
  },
  async remove(id: number): Promise<void> {
    await api.delete(`/admin/annonces/${id}`)
  },
}
