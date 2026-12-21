import api from '@/services/api'

export type ReservationType = 'PONCTUELLE' | 'RECURRENTE'
export type ReservationStatus = 'EN_ATTENTE' | 'ACCEPTEE' | 'REFUSEE' | 'ANNULEE' | 'TERMINEE'
export type ActivityType =
  | 'COURS_RATTRAPAGE'
  | 'EXAMEN'
  | 'SEANCE_REMPLACEMENT'
  | 'REUNION_PEDAGOGIQUE'
  | 'REUNION'
  | 'EVENEMENT'
  | 'ACTIVITE_CLUB'
  | 'AUTRE'

export interface ReservationOccurrence {
  id: number | null
  date: string
  heureDebut: string
  heureFin: string
  statut: ReservationStatus
}

export interface Reservation {
  id: number
  reference: string
  motif: string
  nombreParticipants: number
  dateCreation: string
  statut: ReservationStatus
  typeActivite: ActivityType | null
  typeReservation: ReservationType
  motifRefus: string | null
  utilisateurId: number
  demandeur: string
  salleId: number
  salleNom: string
  date: string | null
  dateDebut: string | null
  dateFin: string | null
  heureDebut: string
  heureFin: string
  frequence: string | null
  jours: string[]
  clubId: number | null
  clubNom: string | null
  equipementIds: number[]
  classeIds: number[]
  occurrences: ReservationOccurrence[]
}

export interface ReservationRequest {
  salleId: number
  typeReservation: ReservationType
  date?: string
  heureDebut: string
  heureFin: string
  dateDebut?: string
  dateFin?: string
  frequence?: string
  jours?: string[]
  anneeUniversitaireId?: number
  nombreParticipants: number
  motif: string
  typeActivite: ActivityType
  equipementIds: number[]
  classeIds: number[]
  clubId?: number
}

export interface ReservationStats {
  enAttente: number
  acceptees: number
  refusees: number
  annulees: number
}
export interface ReservationHistory {
  id: number; action: string; ancienneValeur: string | null; nouvelleValeur: string | null;
  dateAction: string; utilisateurId: number; utilisateur: string
}

export type PorteeAnnulation = 'TOUTES' | 'UNIQUE' | 'FUTURES'

export interface AnnulationRequest {
  occurrenceId?: number
  portee?: PorteeAnnulation
}

export interface DemandeAnnulation {
  demandeId: number
  reservation: Reservation
  occurrenceId: number | null
  occurrenceDate: string | null
  occurrenceDebut: string | null
  occurrenceFin: string | null
  portee: PorteeAnnulation
  motif: string
  demandeur: string
}

export interface SalleOption {
  id: number
  nom: string
  batiment: string | null
  capacite: number
  type: string | null
  equipements: string | null
  disponible: boolean | null
}

export interface EquipementOption { id: number; nom: string; description: string | null }
export interface AnneeOption { id: number; libelle: string; dateDebut: string; dateFin: string }
export interface ClubOption { id: number; nom: string }
export interface ClasseOption { id: number; nom: string; filiere: string; niveau: string }
export interface AffectationAnnuelle {
  id: number; salleId: number; salleNom: string; clubId: number; clubNom: string;
  anneeUniversitaireId: number; anneeUniversitaire: string; jourSemaine: string;
  dateDebut: string; dateFin: string; heureDebut: string; heureFin: string
}

export const reservationService = {
  async mes(): Promise<Reservation[]> {
    return (await api.get<Reservation[]>('/reservations/mes')).data
  },
  async creer(request: ReservationRequest): Promise<Reservation> {
    return (await api.post<Reservation>('/reservations', request)).data
  },
  async annuler(id: number, request?: AnnulationRequest): Promise<Reservation> {
    return (await api.post<Reservation>(`/reservations/${id}/annulation`, request ?? {})).data
  },
  async detail(id: number): Promise<Reservation> {
    return (await api.get<Reservation>(`/reservations/${id}`)).data
  },
  async salles(params: Record<string, string | number | number[] | undefined>): Promise<SalleOption[]> {
    return (await api.get<SalleOption[]>('/salles', { params })).data
  },
  async equipements(): Promise<EquipementOption[]> {
    return (await api.get<EquipementOption[]>('/salles/equipements')).data
  },
  async annees(): Promise<AnneeOption[]> {
    return (await api.get<AnneeOption[]>('/annees-universitaires')).data
  },
  async classes(): Promise<ClasseOption[]> {
    return (await api.get<ClasseOption[]>('/classes')).data
  },
  async admin(filters: Record<string, string | number | undefined>): Promise<Reservation[]> {
    return (await api.get<Reservation[]>('/admin/reservations', { params: filters })).data
  },
  async stats(): Promise<ReservationStats> {
    return (await api.get<ReservationStats>('/admin/reservations/stats')).data
  },
  async historique(id: number): Promise<ReservationHistory[]> {
    return (await api.get<ReservationHistory[]>(`/admin/reservations/${id}/historique`)).data
  },
  async accepter(id: number): Promise<Reservation> {
    return (await api.post<Reservation>(`/admin/reservations/${id}/accepter`)).data
  },
  async refuser(id: number, motif: string): Promise<Reservation> {
    return (await api.post<Reservation>(`/admin/reservations/${id}/refuser`, { motif })).data
  },
  async annulations(): Promise<Reservation[]> {
    return (await api.get<Reservation[]>('/admin/reservations/annulations')).data
  },
  async annulationsDetail(): Promise<DemandeAnnulation[]> {
    return (await api.get<DemandeAnnulation[]>('/admin/reservations/annulations/detail')).data
  },
  async traiterAnnulation(id: number, accepter: boolean, motif?: string): Promise<Reservation> {
    return (await api.post<Reservation>(`/admin/reservations/${id}/annulation`, { motif }, { params: { accepter } })).data
  },
  async affectations(): Promise<AffectationAnnuelle[]> {
    return (await api.get<AffectationAnnuelle[]>('/admin/affectations-annuelles')).data
  },
  async creerAffectation(request: Omit<AffectationAnnuelle, 'id' | 'salleNom' | 'clubNom' | 'anneeUniversitaire'>): Promise<AffectationAnnuelle> {
    return (await api.post<AffectationAnnuelle>('/admin/affectations-annuelles', request)).data
  },
  async supprimerAffectation(id: number): Promise<void> {
    await api.delete(`/admin/affectations-annuelles/${id}`)
  },
  async clubs(): Promise<ClubOption[]> {
    return (await api.get<ClubOption[]>('/clubs')).data
  },
  async sallesAdmin(): Promise<SalleOption[]> {
    const response = await api.get<{ id: number; nom: string; localisation: string | null; capacite: number; disponible: boolean }[]>('/admin/salles')
    return response.data.map((room) => ({ id: room.id, nom: room.nom, batiment: room.localisation, capacite: room.capacite, type: null, equipements: null, disponible: room.disponible }))
  },
}
