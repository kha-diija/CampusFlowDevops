import api from '@/services/api'

export interface AuditEntry {
  id: number
  categorie: string
  action: string
  ancienneValeur: string | null
  nouvelleValeur: string | null
  dateAction: string
  utilisateurId: number
  utilisateur: string
  utilisateurEmail: string
}

export const auditService = {
  async list(params?: { categorie?: string; utilisateurId?: number; du?: string; au?: string; recherche?: string }): Promise<AuditEntry[]> {
    return (await api.get<AuditEntry[]>('/admin/historique', { params })).data
  },
}
