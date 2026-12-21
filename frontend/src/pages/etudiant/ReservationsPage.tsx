import { useMemo, useState } from 'react'
import { useQuery, useMutation, useQueryClient } from '@tanstack/react-query'
import { useSearchParams } from 'react-router-dom'
import { CalendarPlus, RefreshCw } from 'lucide-react'
import { Alert } from '@/components/ui/alert'
import { Button } from '@/components/ui/button'
import { Card } from '@/components/ui/card'
import { Modal } from '@/components/ui/modal'
import { Field } from '@/components/etudiant/Field'
import { PageHeader } from '@/components/etudiant/PageHeader'
import { useAuth } from '@/hooks/useAuth'
import { getErrorMessage } from '@/lib/apiError'
import { fieldClass } from '@/lib/format'
import {
  reservationService,
  type ActivityType,
  type PorteeAnnulation,
  type Reservation,
  type ReservationRequest,
  type ReservationType,
} from '@/services/reservationService'

const PROF_ACTIVITIES: { value: ActivityType; label: string }[] = [
  { value: 'COURS_RATTRAPAGE', label: 'Cours de rattrapage' },
  { value: 'EXAMEN', label: 'Examen' },
  { value: 'SEANCE_REMPLACEMENT', label: 'Séance de remplacement' },
  { value: 'REUNION_PEDAGOGIQUE', label: 'Réunion pédagogique' },
  { value: 'AUTRE', label: 'Autre activité pédagogique' },
]
const STUDENT_ACTIVITIES: { value: ActivityType; label: string }[] = [
  { value: 'REUNION', label: 'Réunion' },
  { value: 'EVENEMENT', label: 'Événement' },
  { value: 'ACTIVITE_CLUB', label: 'Activité de club' },
  { value: 'AUTRE', label: 'Autre activité universitaire' },
]
const ACTIVITY_LABEL: Record<string, string> = {
  COURS_RATTRAPAGE: 'Cours de rattrapage',
  EXAMEN: 'Examen',
  SEANCE_REMPLACEMENT: 'Séance de remplacement',
  REUNION_PEDAGOGIQUE: 'Réunion pédagogique',
  REUNION: 'Réunion',
  EVENEMENT: 'Événement',
  ACTIVITE_CLUB: 'Activité de club',
  AUTRE: 'Autre',
}
const DAYS = [
  ['MONDAY', 'Lundi'], ['TUESDAY', 'Mardi'], ['WEDNESDAY', 'Mercredi'], ['THURSDAY', 'Jeudi'],
  ['FRIDAY', 'Vendredi'], ['SATURDAY', 'Samedi'], ['SUNDAY', 'Dimanche'],
]
const statusLabel: Record<string, string> = {
  EN_ATTENTE: 'En attente', ACCEPTEE: 'Acceptée', REFUSEE: 'Refusée', ANNULEE: 'Annulée', TERMINEE: 'Terminée',
}
const plusJours = (n: number) => {
  const date = new Date()
  date.setDate(date.getDate() + n)
  return date.toISOString().slice(0, 10)
}

export function ReservationsPage() {
  const queryClient = useQueryClient()
  const { user } = useAuth()
  const isStudent = user?.role === 'ETUDIANT'
  const isTeacher = user?.role === 'PROF'
  const activities = isTeacher ? PROF_ACTIVITIES : STUDENT_ACTIVITIES
  const [searchParams] = useSearchParams()
  const [reservationType, setReservationType] = useState<ReservationType>('PONCTUELLE')
  const [date, setDate] = useState(searchParams.get('date') ?? plusJours(3))
  const [dateFin, setDateFin] = useState(plusJours(31))
  const [heureDebut, setHeureDebut] = useState(searchParams.get('debut') ?? '10:00')
  const [heureFin, setHeureFin] = useState(searchParams.get('fin') ?? '11:00')
  const [nombreParticipants, setNombreParticipants] = useState('1')
  const [salleId, setSalleId] = useState(searchParams.get('salleId') ?? '')
  const [motif, setMotif] = useState('')
  const [typeActivite, setTypeActivite] = useState<ActivityType>(isTeacher ? 'EXAMEN' : 'REUNION')
  const effectiveTypeActivite: ActivityType = activities.some((activity) => activity.value === typeActivite)
    ? typeActivite : (isTeacher ? 'EXAMEN' : 'REUNION')
  const [equipementIds, setEquipementIds] = useState<number[]>([])
  const [jours, setJours] = useState<string[]>(['MONDAY'])
  const [anneeId, setAnneeId] = useState('')
  const [frequence, setFrequence] = useState('HEBDOMADAIRE')
  const [clubId, setClubId] = useState('')
  const [classeIds, setClasseIds] = useState<number[]>([])
  const [errorMessage, setErrorMessage] = useState<string | null>(null)
  const [notice, setNotice] = useState<string | null>(null)
  const [cancelTarget, setCancelTarget] = useState<Reservation | null>(null)
  const [cancelPortee, setCancelPortee] = useState<PorteeAnnulation>('TOUTES')
  const [cancelOccurrenceId, setCancelOccurrenceId] = useState<string>('')
  const [cancelError, setCancelError] = useState<string | null>(null)

  const bookings = useQuery({ queryKey: ['reservations', 'mes'], queryFn: reservationService.mes })
  const equipments = useQuery({ queryKey: ['reservation-equipements'], queryFn: reservationService.equipements })
  const years = useQuery({ queryKey: ['annees-universitaires'], queryFn: reservationService.annees })
  const clubs = useQuery({ queryKey: ['clubs'], queryFn: reservationService.clubs })
  const classes = useQuery({ queryKey: ['classes'], queryFn: reservationService.classes })
  const roomsQuery = useQuery({
    queryKey: ['reservation-salles', date, heureDebut, heureFin, nombreParticipants, equipementIds],
    queryFn: () => reservationService.salles({
      date, debut: heureDebut, fin: heureFin, seulementLibres: 'true',
      nombreParticipants: Number(nombreParticipants) || 1, equipementIds,
    }),
    enabled: Boolean(date && heureDebut && heureFin && Number(nombreParticipants) > 0),
  })
  const rooms = useMemo(() => roomsQuery.data ?? [], [roomsQuery.data])

  const create = useMutation({
    mutationFn: (request: ReservationRequest) => reservationService.creer(request),
    onSuccess: async () => {
      setErrorMessage(null)
      setNotice('Votre demande a été envoyée à l’administration. Elle reste en attente de décision.')
      setMotif('')
      await queryClient.invalidateQueries({ queryKey: ['reservations', 'mes'] })
      await queryClient.invalidateQueries({ queryKey: ['reservation-salles'] })
    },
    onError: (error) => { setErrorMessage(getErrorMessage(error)); setNotice(null) },
  })
  const cancel = useMutation({
    mutationFn: ({ id, occurrenceId, portee }: { id: number; occurrenceId?: number; portee: PorteeAnnulation }) =>
      reservationService.annuler(id, { occurrenceId, portee }),
    onSuccess: async (_, variables) => {
      const current = bookings.data?.find((item) => item.id === variables.id)
      setCancelTarget(null)
      setCancelError(null)
      setNotice(current?.statut === 'ACCEPTEE'
        ? 'Votre demande d’annulation a été transmise à l’administration.'
        : 'L’annulation a été enregistrée pour la portée choisie.')
      await queryClient.invalidateQueries({ queryKey: ['reservations', 'mes'] })
    },
    onError: (error) => setCancelError(getErrorMessage(error)),
  })

  const handleSubmit = (event: React.FormEvent<HTMLFormElement>) => {
    event.preventDefault()
    setErrorMessage(null)
    setNotice(null)
    if (!salleId) { setErrorMessage('Choisissez une salle disponible.'); return }
    if (!motif.trim()) { setErrorMessage('Le motif est obligatoire.'); return }
    if (isStudent && effectiveTypeActivite === 'ACTIVITE_CLUB' && !clubId) {
      setErrorMessage('Sélectionnez le club au nom duquel la demande est effectuée.')
      return
    }
    if (isStudent && effectiveTypeActivite !== 'ACTIVITE_CLUB' && clubId) {
      setErrorMessage('Le club ne peut être associé qu’à une activité de club.')
      return
    }
    if (isTeacher && (effectiveTypeActivite === 'EXAMEN' || effectiveTypeActivite === 'COURS_RATTRAPAGE') && classeIds.length === 0) {
      setErrorMessage('Sélectionnez au moins une classe pour un examen ou un cours de rattrapage.')
      return
    }
    const effectiveType: ReservationType = isStudent ? reservationType : 'PONCTUELLE'
    const request: ReservationRequest = {
      salleId: Number(salleId), typeReservation: effectiveType,
      ...(effectiveType === 'PONCTUELLE' ? { date } : {
        dateDebut: date, dateFin, frequence, jours,
        anneeUniversitaireId: Number(anneeId),
      }),
      heureDebut, heureFin, nombreParticipants: Number(nombreParticipants), motif: motif.trim(),
      typeActivite: effectiveTypeActivite, equipementIds, classeIds,
      ...(isStudent && clubId ? { clubId: Number(clubId) } : {}),
    }
    create.mutate(request)
  }

  const openCancel = (booking: Reservation) => {
    setCancelTarget(booking)
    setCancelPortee('TOUTES')
    setCancelOccurrenceId('')
    setCancelError(null)
  }

  const submitCancel = (event: React.FormEvent<HTMLFormElement>) => {
    event.preventDefault()
    if (!cancelTarget) return
    if (cancelPortee !== 'TOUTES' && !cancelOccurrenceId) {
      setCancelError('Sélectionnez l’occurrence concernée.')
      return
    }
    cancel.mutate({
      id: cancelTarget.id,
      portee: cancelPortee,
      occurrenceId: cancelPortee === 'TOUTES' ? undefined : Number(cancelOccurrenceId),
    })
  }

  const activeOccurrences = (cancelTarget?.occurrences ?? []).filter(
    (occurrence) => occurrence.statut === 'EN_ATTENTE' || occurrence.statut === 'ACCEPTEE',
  )

  return (
    <div className="space-y-8">
      <PageHeader eyebrow="Réservations" title="Mes réservations" subtitle="Recherchez une salle, envoyez une demande et suivez son traitement." />

      <Card>
        <div className="mb-5 flex items-center gap-3">
          <span className="flex h-10 w-10 items-center justify-center rounded-xl bg-brand-orange/15 text-brand-orange"><CalendarPlus className="h-5 w-5" /></span>
          <div>
            <h2 className="text-lg font-bold text-text-primary">Nouvelle demande</h2>
            <p className="text-sm text-text-secondary">
              {isTeacher ? 'Demandes pédagogiques contrôlées puis décidées par l’administration.' : 'Les demandes sont contrôlées puis décidées par l’administration.'}
            </p>
          </div>
        </div>
        {errorMessage && <Alert variant="error" className="mb-4">{errorMessage}</Alert>}
        {notice && <Alert variant="success" className="mb-4">{notice}</Alert>}
        <form className="space-y-5" onSubmit={handleSubmit}>
          {isStudent && (
            <div className="flex flex-wrap gap-2">
              {(['PONCTUELLE', 'RECURRENTE'] as const).map((value) => (
                <Button key={value} type="button" variant={reservationType === value ? 'primary' : 'secondary'} size="sm"
                  onClick={() => setReservationType(value)}>{value === 'PONCTUELLE' ? 'Ponctuelle' : 'Récurrente'}</Button>
              ))}
            </div>
          )}
          <div className="grid gap-4 md:grid-cols-2 xl:grid-cols-4">
            <Field label={reservationType === 'PONCTUELLE' || !isStudent ? 'Date' : 'Date de début'}>
              <input required type="date" min={plusJours(2)} className={fieldClass} value={date} onChange={(e) => setDate(e.target.value)} />
            </Field>
            {isStudent && reservationType === 'RECURRENTE' && <Field label="Date de fin">
              <input required type="date" min={date} className={fieldClass} value={dateFin} onChange={(e) => setDateFin(e.target.value)} />
            </Field>}
            {isStudent && reservationType === 'RECURRENTE' && <Field label="Fréquence"><select className={fieldClass} value={frequence} onChange={(e) => setFrequence(e.target.value)}><option value="HEBDOMADAIRE">Chaque semaine</option><option value="BIHEBDOMADAIRE">Une semaine sur deux</option><option value="QUOTIDIENNE">Chaque jour</option></select></Field>}
            <Field label="Heure de début"><input required type="time" min="08:00" max="17:59" className={fieldClass} value={heureDebut} onChange={(e) => setHeureDebut(e.target.value)} /></Field>
            <Field label="Heure de fin"><input required type="time" min="08:01" max="18:00" className={fieldClass} value={heureFin} onChange={(e) => setHeureFin(e.target.value)} /></Field>
            <Field label="Participants"><input required type="number" min="1" className={fieldClass} value={nombreParticipants} onChange={(e) => setNombreParticipants(e.target.value)} /></Field>
            <Field label="Type d’activité"><select className={fieldClass} value={effectiveTypeActivite} onChange={(e) => { const activity = e.target.value as ActivityType; setTypeActivite(activity); if (activity !== 'ACTIVITE_CLUB') setClubId('') }}>
              {activities.map((activity) => <option key={activity.value} value={activity.value}>{activity.label}</option>)}
            </select></Field>
            {isStudent && reservationType === 'RECURRENTE' && <Field label="Année universitaire"><select required className={fieldClass} value={anneeId} onChange={(e) => setAnneeId(e.target.value)}>
              <option value="">Sélectionner…</option>{years.data?.map((year) => <option key={year.id} value={year.id}>{year.libelle}</option>)}
            </select></Field>}
          </div>
          {isStudent && reservationType === 'RECURRENTE' && <div className="space-y-2">
            <p className="text-sm font-medium text-text-secondary">Jours concernés</p>
            <div className="flex flex-wrap gap-3">{DAYS.map(([value, label]) => <label key={value} className="inline-flex items-center gap-2 text-sm text-text-secondary">
              <input type="checkbox" checked={jours.includes(value)} onChange={(e) => setJours((prev) => e.target.checked ? [...prev, value] : prev.filter((day) => day !== value))} />{label}
            </label>)}</div>
          </div>}
          {isStudent && effectiveTypeActivite === 'ACTIVITE_CLUB' && <Field label="Club / association (obligatoire)"><select required className={fieldClass} value={clubId} onChange={(e) => setClubId(e.target.value)}><option value="">Sélectionner un club actif…</option>{clubs.data?.map((club) => <option key={club.id} value={club.id}>{club.nom}</option>)}</select>{clubs.data?.length === 0 && <span className="text-xs text-error">Aucun club actif ne vous est attribué comme président.</span>}</Field>}
          {classes.data && classes.data.length > 0 && <div className="space-y-2">
            <p className="text-sm font-medium text-text-secondary">
              Classes concernées{isTeacher && (effectiveTypeActivite === 'EXAMEN' || effectiveTypeActivite === 'COURS_RATTRAPAGE') ? ' (obligatoire)' : ' (facultatif)'}
            </p>
            <div className="flex flex-wrap gap-3">{classes.data.map((classe) => <label key={classe.id} className="inline-flex items-center gap-2 text-sm text-text-secondary">
              <input type="checkbox" checked={classeIds.includes(classe.id)} onChange={(e) => setClasseIds((prev) => e.target.checked ? [...prev, classe.id] : prev.filter((id) => id !== classe.id))} />{classe.nom} · {classe.filiere} {classe.niveau}
            </label>)}</div>
          </div>}
          <div className="space-y-2">
            <p className="text-sm font-medium text-text-secondary">Équipements demandés</p>
            <div className="flex flex-wrap gap-3">{equipments.data?.map((equipment) => <label key={equipment.id} className="inline-flex items-center gap-2 text-sm text-text-secondary">
              <input type="checkbox" checked={equipementIds.includes(equipment.id)} onChange={(e) => setEquipementIds((prev) => e.target.checked ? [...prev, equipment.id] : prev.filter((id) => id !== equipment.id))} />{equipment.nom}
            </label>)}</div>
          </div>
          <Field label="Motif obligatoire"><textarea required minLength={3} maxLength={2000} className={fieldClass} rows={3} value={motif} onChange={(e) => setMotif(e.target.value)} placeholder="Décrivez l’objet de la réservation…" /></Field>
          <Field label="Salle disponible sur le premier créneau">
            <select required className={fieldClass} value={salleId} onChange={(e) => setSalleId(e.target.value)}>
              <option value="">Choisir une salle…</option>{rooms.map((room) => <option key={room.id} value={room.id}>{room.nom} · {room.capacite} places · {room.batiment ?? 'Localisation non renseignée'}</option>)}
            </select>
          </Field>
          {roomsQuery.isLoading && <p className="text-sm text-text-secondary">Recherche des salles…</p>}
          {roomsQuery.isError && <Alert variant="error">{getErrorMessage(roomsQuery.error)}</Alert>}
          {roomsQuery.data && rooms.length === 0 && <p className="text-sm text-text-secondary">Aucune salle disponible ne correspond à ces critères.</p>}
          <div className="flex items-center gap-3"><Button type="submit" loading={create.isPending}>Envoyer la demande</Button><span className="text-xs text-text-secondary">Délai minimum : 48 heures.</span></div>
        </form>
      </Card>

      <section>
        <div className="mb-4 flex items-center justify-between"><h2 className="text-lg font-bold text-text-primary">Historique de mes demandes</h2><Button variant="ghost" size="sm" onClick={() => void bookings.refetch()}><RefreshCw className="h-4 w-4" /> Actualiser</Button></div>
        {bookings.isError && <Alert variant="error">{getErrorMessage(bookings.error)}</Alert>}
        {bookings.isLoading && <p className="text-sm text-text-secondary">Chargement…</p>}
        {!bookings.isLoading && (bookings.data?.length ?? 0) === 0 && <p className="text-sm text-text-secondary">Aucune demande pour le moment.</p>}
        <div className="grid gap-4 lg:grid-cols-2">{bookings.data?.map((booking) => <Card key={booking.id} className="p-4">
          <div className="flex items-start justify-between gap-3"><div><h3 className="font-bold text-text-primary">{booking.salleNom}</h3><p className="mt-1 text-sm text-text-secondary">{booking.typeReservation === 'PONCTUELLE' ? booking.date : `${booking.dateDebut} → ${booking.dateFin}`} · {booking.heureDebut}–{booking.heureFin}</p></div>
            <span className="rounded-full border border-border px-3 py-1 text-xs font-semibold text-text-primary">{statusLabel[booking.statut]}</span></div>
          <p className="mt-2 text-xs uppercase tracking-[0.14em] text-text-secondary">{booking.typeActivite ? ACTIVITY_LABEL[booking.typeActivite] ?? booking.typeActivite : 'Activité'}</p>
          {booking.clubNom && <p className="mt-1 text-xs font-semibold text-brand-orange">Réservation au nom du club : {booking.clubNom}</p>}
          <p className="mt-3 text-sm text-text-secondary">{booking.motif}</p>
          {booking.motifRefus && <p className="mt-2 rounded-lg bg-red-500/10 p-3 text-sm text-red-300">Motif du refus : {booking.motifRefus}</p>}
          {booking.typeReservation === 'RECURRENTE' && <p className="mt-2 text-xs text-text-secondary">{booking.occurrences.length} occurrence(s) · {booking.frequence}</p>}
          {booking.typeReservation === 'RECURRENTE' && booking.occurrences.length > 0 && <details className="mt-2 text-xs text-text-secondary">
            <summary className="cursor-pointer font-medium text-text-primary">Voir les occurrences</summary>
            <ul className="mt-2 space-y-1">{booking.occurrences.map((occurrence) => <li key={occurrence.id ?? `${occurrence.date}-${occurrence.heureDebut}`}>{occurrence.date} · {occurrence.heureDebut}–{occurrence.heureFin} · {statusLabel[occurrence.statut]}</li>)}</ul>
          </details>}
          {(booking.statut === 'EN_ATTENTE' || booking.statut === 'ACCEPTEE') && <Button className="mt-4" variant="secondary" size="sm" onClick={() => openCancel(booking)}>
            {booking.statut === 'EN_ATTENTE' ? 'Annuler la demande' : 'Demander une annulation'}
          </Button>}
        </Card>)}</div>
      </section>

      <Modal isOpen={Boolean(cancelTarget)} onClose={() => setCancelTarget(null)} title={cancelTarget?.statut === 'ACCEPTEE' ? 'Demander une annulation' : 'Annuler la demande'}>
        <form className="space-y-4" onSubmit={submitCancel}>
          <p className="text-sm text-text-secondary">
            {cancelTarget?.salleNom} · {cancelTarget?.date ?? `${cancelTarget?.dateDebut} → ${cancelTarget?.dateFin}`}
          </p>
          {cancelTarget?.typeReservation === 'RECURRENTE' && activeOccurrences.length > 0 && (
            <>
              <Field label="Portée de l’annulation">
                <select className={fieldClass} value={cancelPortee} onChange={(event) => setCancelPortee(event.target.value as PorteeAnnulation)}>
                  <option value="TOUTES">Toutes les occurrences</option>
                  <option value="UNIQUE">Une seule occurrence</option>
                  <option value="FUTURES">Cette occurrence et les suivantes</option>
                </select>
              </Field>
              {cancelPortee !== 'TOUTES' && (
                <Field label="Occurrence concernée">
                  <select className={fieldClass} value={cancelOccurrenceId} onChange={(event) => setCancelOccurrenceId(event.target.value)}>
                    <option value="">Choisir une occurrence…</option>
                    {activeOccurrences.map((occurrence) => (
                      <option key={occurrence.id} value={occurrence.id ?? ''}>{occurrence.date} · {occurrence.heureDebut}–{occurrence.heureFin}</option>
                    ))}
                  </select>
                </Field>
              )}
            </>
          )}
          {cancelTarget?.statut === 'ACCEPTEE' && <p className="text-xs text-text-secondary">Une réservation confirmée n’est jamais supprimée : l’administration traite votre demande.</p>}
          {cancelError && <Alert variant="error">{cancelError}</Alert>}
          <div className="flex justify-end gap-3">
            <Button type="button" variant="secondary" onClick={() => setCancelTarget(null)}>Fermer</Button>
            <Button type="submit" variant="danger" loading={cancel.isPending}>Confirmer</Button>
          </div>
        </form>
      </Modal>
    </div>
  )
}
