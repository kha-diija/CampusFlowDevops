import api from '@/services/api'

export interface AnneeUniversitaire {
  id: number
  libelle: string
  dateDebut: string
  dateFin: string
}

export interface EmploiDuTemps {
  id: number
  anneeUniversitaireId: number
  anneeUniversitaire: string
  version: number
  dateImportation: string
  nombreCours: number
}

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

export interface CoursCsvPreview {
  line: number
  classe: string
  enseignant: string
  matiere: string
  salle: string
  jour: string
  heureDebut: string
  heureFin: string
}

export interface CsvValidationError {
  line: number
  column: string
  value: string
  message: string
}

export interface CsvValidationReport {
  totalLines: number
  validLines: number
  invalidLines: number
  conflictCount: number
  errors: CsvValidationError[]
  preview: CoursCsvPreview[]
}

export const emploiDuTempsService = {
  async list(): Promise<EmploiDuTemps[]> {
    const response = await api.get<EmploiDuTemps[]>('/admin/emplois-du-temps')
    return response.data
  },
  async listAnnees(): Promise<AnneeUniversitaire[]> {
    const response = await api.get<AnneeUniversitaire[]>('/admin/emplois-du-temps/annees')
    return response.data
  },
  async validate(anneeUniversitaireId: number, file: File): Promise<CsvValidationReport> {
    const form = new FormData()
    form.append('anneeUniversitaireId', String(anneeUniversitaireId))
    form.append('file', file)
    const response = await api.post<CsvValidationReport>('/admin/emplois-du-temps/validate', form)
    return response.data
  },
  async confirm(anneeUniversitaireId: number, csvContent: string): Promise<EmploiDuTemps> {
    const response = await api.post<EmploiDuTemps>('/admin/emplois-du-temps/confirm', {
      anneeUniversitaireId,
      csvContent,
    })
    return response.data
  },
  async listCours(id: number, params: Record<string, string | number | undefined> = {}): Promise<CoursProgramme[]> {
    const response = await api.get<CoursProgramme[]>(`/admin/emplois-du-temps/${id}/cours`, { params })
    return response.data
  },
}
