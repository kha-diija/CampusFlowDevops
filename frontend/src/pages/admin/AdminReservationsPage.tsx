import { useMemo, useState } from 'react'
import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query'
import { CalendarCheck, CalendarClock, CalendarX, CircleX } from 'lucide-react'
import { Alert } from '@/components/ui/alert'
import { Button } from '@/components/ui/button'
import { Card } from '@/components/ui/card'
import { Field } from '@/components/etudiant/Field'
import { PageHeader } from '@/components/etudiant/PageHeader'
import { getErrorMessage } from '@/lib/apiError'
import { fieldClass } from '@/lib/format'
import { reservationService } from '@/services/reservationService'
import { adminClubService } from '@/services/adminClubService'

const statusLabel: Record<string, string> = {
  EN_ATTENTE: 'En attente', ACCEPTEE: 'Acceptée', REFUSEE: 'Refusée', ANNULEE: 'Annulée', TERMINEE: 'Terminée',
}
const days = [
  ['MONDAY', 'Lundi'], ['TUESDAY', 'Mardi'], ['WEDNESDAY', 'Mercredi'], ['THURSDAY', 'Jeudi'],
  ['FRIDAY', 'Vendredi'], ['SATURDAY', 'Samedi'], ['SUNDAY', 'Dimanche'],
]

export function AdminReservationsPage() {
  const queryClient = useQueryClient()
  const [status, setStatus] = useState('')
  const [type, setType] = useState('')
  const [from, setFrom] = useState('')
  const [to, setTo] = useState('')
  const [requesterId, setRequesterId] = useState('')
  const [filterRoomId, setFilterRoomId] = useState('')
  const [refusalId, setRefusalId] = useState<number | null>(null)
  const [refusalReason, setRefusalReason] = useState('')
  const [cancelReasonId, setCancelReasonId] = useState<number | null>(null)
  const [cancelReason, setCancelReason] = useState('')
  const [feedback, setFeedback] = useState<string | null>(null)
  const [failure, setFailure] = useState<string | null>(null)
  const [historyId, setHistoryId] = useState<number | null>(null)
  const [roomId, setRoomId] = useState('')
  const [clubId, setClubId] = useState('')
  const [yearId, setYearId] = useState('')
  const [weekday, setWeekday] = useState('MONDAY')
  const [assignmentStart, setAssignmentStart] = useState('')
  const [assignmentEnd, setAssignmentEnd] = useState('')
  const [assignmentFromTime, setAssignmentFromTime] = useState('17:00')
  const [assignmentToTime, setAssignmentToTime] = useState('18:00')

  const queryKey = ['admin-reservations', status, type, from, to, requesterId, filterRoomId]
  const reservations = useQuery({
    queryKey,
    queryFn: () => reservationService.admin({ statut: status || undefined, type: type || undefined, du: from || undefined, au: to || undefined, demandeurId: requesterId ? Number(requesterId) : undefined, salleId: filterRoomId ? Number(filterRoomId) : undefined }),
  })
  const stats = useQuery({ queryKey: ['admin-reservation-stats'], queryFn: reservationService.stats })
  const cancellations = useQuery({ queryKey: ['admin-cancellations'], queryFn: reservationService.annulationsDetail })
  const rooms = useQuery({ queryKey: ['admin-booking-rooms'], queryFn: reservationService.sallesAdmin })
  const clubs = useQuery({ queryKey: ['admin-booking-clubs'], queryFn: adminClubService.listActive })
  const years = useQuery({ queryKey: ['annees-universitaires'], queryFn: reservationService.annees })
  const assignments = useQuery({ queryKey: ['annual-assignments'], queryFn: reservationService.affectations })
  const history = useQuery({
    queryKey: ['reservation-history', historyId],
    queryFn: () => reservationService.historique(historyId as number),
    enabled: historyId !== null,
  })

  const refresh = async () => {
    setFailure(null)
    await Promise.all([
      queryClient.invalidateQueries({ queryKey: ['admin-reservations'] }),
      queryClient.invalidateQueries({ queryKey: ['admin-reservation-stats'] }),
      queryClient.invalidateQueries({ queryKey: ['admin-cancellations'] }),
      queryClient.invalidateQueries({ queryKey: ['annual-assignments'] }),
    ])
  }
  const decide = useMutation({
    mutationFn: ({ id, choice, reason }: { id: number; choice: 'accept' | 'reject'; reason?: string }) =>
      choice === 'accept' ? reservationService.accepter(id) : reservationService.refuser(id, reason ?? ''),
    onSuccess: async () => { setFeedback('La décision a été enregistrée.'); setRefusalId(null); setRefusalReason(''); await refresh() },
    onError: (error) => setFailure(getErrorMessage(error)),
  })
  const decideCancellation = useMutation({
    mutationFn: ({ id, accept, reason }: { id: number; accept: boolean; reason?: string }) => reservationService.traiterAnnulation(id, accept, reason),
    onSuccess: async () => { setFeedback('La demande d’annulation a été traitée.'); setCancelReasonId(null); setCancelReason(''); await refresh() },
    onError: (error) => setFailure(getErrorMessage(error)),
  })
  const createAssignment = useMutation({
    mutationFn: reservationService.creerAffectation,
    onSuccess: async () => { setFeedback('Affectation annuelle enregistrée.'); await refresh() },
    onError: (error) => setFailure(getErrorMessage(error)),
  })
  const deleteAssignment = useMutation({
    mutationFn: reservationService.supprimerAffectation,
    onSuccess: async () => { setFeedback('Affectation annuelle supprimée et décision historisée.'); await refresh() },
    onError: (error) => setFailure(getErrorMessage(error)),
  })
  const assignmentYear = useMemo(() => years.data?.find((year) => String(year.id) === yearId), [years.data, yearId])

  const statsItems = [
    { label: 'En attente', value: stats.data?.enAttente ?? 0, icon: CalendarClock },
    { label: 'Acceptées', value: stats.data?.acceptees ?? 0, icon: CalendarCheck },
    { label: 'Refusées', value: stats.data?.refusees ?? 0, icon: CircleX },
    { label: 'Annulées', value: stats.data?.annulees ?? 0, icon: CalendarX },
  ]

  return (
    <div className="space-y-8">
      <PageHeader eyebrow="Administration" title="Gestion des réservations" subtitle="Examinez les demandes, les annulations et les affectations annuelles." />
      {failure && <Alert variant="error">{failure}</Alert>}{feedback && <Alert variant="success">{feedback}</Alert>}

      <section className="grid gap-4 sm:grid-cols-2 xl:grid-cols-4">
        {statsItems.map(({ label, value, icon: Icon }) => <Card key={label} className="p-4"><div className="flex items-center justify-between">
          <div><p className="text-sm text-text-secondary">{label}</p><p className="mt-2 text-3xl font-extrabold text-text-primary">{stats.isLoading ? '…' : value}</p></div>
          <Icon className="h-5 w-5 text-brand-orange" />
        </div></Card>)}
      </section>

      <section>
        <div className="mb-4 flex flex-wrap items-end gap-4">
          <h2 className="mr-auto text-lg font-bold text-text-primary">Demandes</h2>
          <Field label="Statut"><select className={fieldClass} value={status} onChange={(e) => setStatus(e.target.value)}><option value="">Tous</option>{Object.entries(statusLabel).map(([v, label]) => <option key={v} value={v}>{label}</option>)}</select></Field>
          <Field label="Type"><select className={fieldClass} value={type} onChange={(e) => setType(e.target.value)}><option value="">Tous</option><option value="PONCTUELLE">Ponctuelle</option><option value="RECURRENTE">Récurrente</option></select></Field>
          <Field label="Du"><input type="date" className={fieldClass} value={from} onChange={(e) => setFrom(e.target.value)} /></Field>
          <Field label="Au"><input type="date" className={fieldClass} value={to} onChange={(e) => setTo(e.target.value)} /></Field>
          <Field label="Demandeur"><select className={fieldClass} value={requesterId} onChange={(e) => setRequesterId(e.target.value)}><option value="">Tous</option>{[...new Map((reservations.data ?? []).map((r) => [r.utilisateurId, r.demandeur])).entries()].map(([id, name]) => <option key={id} value={id}>{name}</option>)}</select></Field>
          <Field label="Salle"><select className={fieldClass} value={filterRoomId} onChange={(e) => setFilterRoomId(e.target.value)}><option value="">Toutes</option>{rooms.data?.map((room) => <option key={room.id} value={room.id}>{room.nom}</option>)}</select></Field>
        </div>
        {reservations.isLoading && <p className="text-sm text-text-secondary">Chargement…</p>}
        {reservations.isError && <Alert variant="error">{getErrorMessage(reservations.error)}</Alert>}
        <div className="space-y-3">{reservations.data?.map((reservation) => <Card key={reservation.id} className="p-4">
          <div className="flex flex-col gap-4 xl:flex-row xl:items-start">
            <div className="min-w-0 flex-1">
              <div className="flex flex-wrap items-center gap-2"><h3 className="font-bold text-text-primary">{reservation.salleNom}</h3><span className="rounded-full border border-border px-2.5 py-1 text-xs">{statusLabel[reservation.statut]}</span><span className="text-xs text-text-secondary">{reservation.typeReservation === 'PONCTUELLE' ? 'Ponctuelle' : 'Récurrente'}</span></div>
              <p className="mt-1 text-sm text-text-secondary">{reservation.demandeur} · {reservation.typeActivite ?? 'Activité'} · {reservation.nombreParticipants} participant(s)</p>
              {reservation.clubNom && <p className="mt-1 text-sm font-semibold text-brand-orange">Au nom du club : {reservation.clubNom}</p>}
              <p className="mt-1 text-sm text-text-secondary">{reservation.typeReservation === 'PONCTUELLE' ? reservation.date : `${reservation.dateDebut} → ${reservation.dateFin}`} · {reservation.heureDebut}–{reservation.heureFin}</p>
              <p className="mt-2 text-sm text-text-primary">{reservation.motif}</p>
              {reservation.motifRefus && <p className="mt-2 text-sm text-red-300">Refus : {reservation.motifRefus}</p>}
              {reservation.typeReservation === 'RECURRENTE' && <p className="mt-1 text-xs text-text-secondary">{reservation.occurrences.length} occurrences vérifiées · {reservation.frequence}</p>}
              <button type="button" className="mt-2 text-xs font-semibold text-brand-orange" onClick={() => setHistoryId(historyId === reservation.id ? null : reservation.id)}>
                {historyId === reservation.id ? 'Masquer l’historique' : 'Consulter l’historique'}
              </button>
            </div>
            {reservation.statut === 'EN_ATTENTE' && <div className="flex shrink-0 flex-wrap gap-2">
              <Button size="sm" loading={decide.isPending} onClick={() => decide.mutate({ id: reservation.id, choice: 'accept' })}>Accepter</Button>
              <Button size="sm" variant="danger" onClick={() => { setRefusalId(reservation.id); setRefusalReason('') }}>Refuser</Button>
            </div>}
          </div>
          {historyId === reservation.id && <div className="mt-4 border-t border-border pt-3">
            <h4 className="mb-2 text-sm font-semibold text-text-primary">Historique des décisions</h4>
            {history.isLoading && <p className="text-xs text-text-secondary">Chargement…</p>}
            {history.data?.length === 0 && <p className="text-xs text-text-secondary">Aucune décision enregistrée.</p>}
            {history.data?.map((entry) => <p key={entry.id} className="border-t border-border py-2 text-xs text-text-secondary">
              {new Date(entry.dateAction).toLocaleString('fr-FR')} · {entry.utilisateur} · {entry.action.replaceAll('_', ' ').toLowerCase()} · {entry.nouvelleValeur}
            </p>)}
          </div>}
          {refusalId === reservation.id && <div className="mt-4 flex flex-col gap-3 sm:flex-row sm:items-end">
            <Field label="Motif obligatoire"><textarea className={fieldClass} rows={2} maxLength={2000} value={refusalReason} onChange={(e) => setRefusalReason(e.target.value)} /></Field>
            <Button size="sm" variant="danger" disabled={!refusalReason.trim()} loading={decide.isPending} onClick={() => decide.mutate({ id: reservation.id, choice: 'reject', reason: refusalReason.trim() })}>Confirmer le refus</Button>
            <Button size="sm" variant="ghost" onClick={() => setRefusalId(null)}>Fermer</Button>
          </div>}
        </Card>)}</div>
        {!reservations.isLoading && !reservations.data?.length && <p className="mt-3 text-sm text-text-secondary">Aucune demande correspondant aux filtres.</p>}
      </section>

      <section>
        <h2 className="mb-4 text-lg font-bold text-text-primary">Demandes d’annulation</h2>
        {cancellations.isError && <Alert variant="error">{getErrorMessage(cancellations.error)}</Alert>}
        <div className="space-y-3">{cancellations.data?.map((cancellation) => {
          const reservation = cancellation.reservation
          const portee = cancellation.portee === 'UNIQUE' ? 'Une occurrence'
            : cancellation.portee === 'FUTURES' ? 'Cette occurrence et les suivantes' : 'Toutes les occurrences'
          return <Card key={cancellation.demandeId} className="flex flex-wrap items-center justify-between gap-4 p-4">
            <div>
              <h3 className="font-bold text-text-primary">{reservation.salleNom} · {cancellation.demandeur}</h3>
              <p className="text-sm text-text-secondary">{reservation.date ?? `${reservation.dateDebut} → ${reservation.dateFin}`} · {reservation.heureDebut}–{reservation.heureFin}</p>
              <p className="mt-1 text-xs text-brand-orange">{portee}{cancellation.occurrenceDate ? ` · ${cancellation.occurrenceDate} ${cancellation.occurrenceDebut}–${cancellation.occurrenceFin}` : ''}</p>
            </div>
            <div className="flex flex-wrap gap-2"><Button size="sm" onClick={() => decideCancellation.mutate({ id: reservation.id, accept: true })}>Accepter l’annulation</Button><Button size="sm" variant="danger" onClick={() => { setCancelReasonId(reservation.id); setCancelReason('') }}>Refuser</Button></div>
            {cancelReasonId === reservation.id && <div className="flex w-full flex-wrap items-end gap-3"><Field label="Motif obligatoire"><textarea className={fieldClass} rows={2} value={cancelReason} onChange={(e) => setCancelReason(e.target.value)} /></Field><Button size="sm" variant="danger" disabled={!cancelReason.trim()} onClick={() => decideCancellation.mutate({ id: reservation.id, accept: false, reason: cancelReason.trim() })}>Confirmer le refus</Button><Button size="sm" variant="ghost" onClick={() => setCancelReasonId(null)}>Fermer</Button></div>}
          </Card>
        })}</div>
        {!cancellations.isLoading && !cancellations.data?.length && <p className="text-sm text-text-secondary">Aucune demande d’annulation en attente.</p>}
      </section>

      <section>
        <h2 className="mb-4 text-lg font-bold text-text-primary">Affectations annuelles des clubs</h2>
        <Card className="mb-4">
          <form className="grid gap-4 md:grid-cols-2 xl:grid-cols-4" onSubmit={(event) => {
            event.preventDefault()
            if (!assignmentYear || !roomId || !clubId || !assignmentStart || !assignmentEnd) return
            createAssignment.mutate({ salleId: Number(roomId), clubId: Number(clubId), anneeUniversitaireId: Number(yearId), jourSemaine: weekday, dateDebut: assignmentStart, dateFin: assignmentEnd, heureDebut: assignmentFromTime, heureFin: assignmentToTime })
          }}>
            <Field label="Salle"><select required className={fieldClass} value={roomId} onChange={(e) => setRoomId(e.target.value)}><option value="">Choisir…</option>{rooms.data?.map((r) => <option key={r.id} value={r.id}>{r.nom}</option>)}</select></Field>
            <Field label="Club / association"><select required className={fieldClass} value={clubId} onChange={(e) => setClubId(e.target.value)}><option value="">Choisir…</option>{clubs.data?.map((c) => <option key={c.id} value={c.id}>{c.nom}</option>)}</select></Field>
            <Field label="Année universitaire"><select required className={fieldClass} value={yearId} onChange={(e) => { setYearId(e.target.value); const selected = years.data?.find((y) => String(y.id) === e.target.value); setAssignmentStart(selected?.dateDebut ?? ''); setAssignmentEnd(selected?.dateFin ?? '') }}><option value="">Choisir…</option>{years.data?.map((y) => <option key={y.id} value={y.id}>{y.libelle}</option>)}</select></Field>
            <Field label="Jour fixe"><select className={fieldClass} value={weekday} onChange={(e) => setWeekday(e.target.value)}>{days.map(([v, label]) => <option key={v} value={v}>{label}</option>)}</select></Field>
            <Field label="Date de début"><input required type="date" className={fieldClass} value={assignmentStart} onChange={(e) => setAssignmentStart(e.target.value)} /></Field>
            <Field label="Date de fin"><input required type="date" className={fieldClass} value={assignmentEnd} onChange={(e) => setAssignmentEnd(e.target.value)} /></Field>
            <Field label="Heure de début"><input required type="time" min="08:00" max="17:59" className={fieldClass} value={assignmentFromTime} onChange={(e) => setAssignmentFromTime(e.target.value)} /></Field>
            <Field label="Heure de fin"><input required type="time" min="08:01" max="18:00" className={fieldClass} value={assignmentToTime} onChange={(e) => setAssignmentToTime(e.target.value)} /></Field>
            <div className="xl:col-span-4"><Button type="submit" loading={createAssignment.isPending}>Créer l’affectation annuelle</Button></div>
          </form>
        </Card>
        <div className="grid gap-3 md:grid-cols-2">{assignments.data?.map((assignment) => <Card key={assignment.id} className="flex items-start justify-between gap-3 p-4"><div><h3 className="font-bold text-text-primary">{assignment.salleNom} · {assignment.clubNom}</h3><p className="mt-1 text-sm text-text-secondary">{assignment.anneeUniversitaire} · {assignment.jourSemaine} · {assignment.heureDebut}–{assignment.heureFin}</p><p className="text-xs text-text-secondary">{assignment.dateDebut} → {assignment.dateFin}</p></div><Button variant="danger" size="sm" loading={deleteAssignment.isPending} onClick={() => {
          if (window.confirm(`Supprimer l’affectation ${assignment.salleNom} · ${assignment.clubNom} ?`)) deleteAssignment.mutate(assignment.id)
        }}>Supprimer</Button></Card>)}</div>
        {!assignments.isLoading && !assignments.data?.length && <p className="text-sm text-text-secondary">Aucune affectation annuelle existante.</p>}
      </section>
    </div>
  )
}
