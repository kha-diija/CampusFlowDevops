import { useMemo, useState } from 'react'
import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query'
import { Alert } from '@/components/ui/alert'
import { Button } from '@/components/ui/button'
import { Card } from '@/components/ui/card'
import { Field } from '@/components/etudiant/Field'
import { PageHeader } from '@/components/etudiant/PageHeader'
import { getErrorMessage } from '@/lib/apiError'
import { fieldClass } from '@/lib/format'
import { incidentService, type Incident, type IncidentStatus } from '@/services/incidentService'

const labels: Record<IncidentStatus, string> = { NOUVEAU: 'Nouveau', EN_COURS: 'En cours', RESOLU: 'Résolu' }
const statusOptions: IncidentStatus[] = ['NOUVEAU', 'EN_COURS', 'RESOLU']

export function AdminIncidentsPage() {
  const queryClient = useQueryClient()
  const [status, setStatus] = useState('')
  const [query, setQuery] = useState('')
  const [roomId, setRoomId] = useState('')
  const [reporterId, setReporterId] = useState('')
  const [from, setFrom] = useState('')
  const [to, setTo] = useState('')
  const [selectedId, setSelectedId] = useState<number | null>(null)
  const [targetStatuses, setTargetStatuses] = useState<Record<number, IncidentStatus>>({})
  const [blocking, setBlocking] = useState<Record<number, boolean>>({})
  const [notice, setNotice] = useState<string | null>(null)
  const [failure, setFailure] = useState<string | null>(null)

  const stats = useQuery({ queryKey: ['incident-stats'], queryFn: incidentService.stats })
  const queryKey = ['admin-incidents', status, query, roomId, reporterId, from, to]
  const list = useQuery({
    queryKey,
    queryFn: () => incidentService.administration({
      statut: status || undefined, q: query.trim() || undefined,
      salleId: roomId ? Number(roomId) : undefined,
      utilisateurId: reporterId ? Number(reporterId) : undefined,
      du: from || undefined, au: to || undefined,
    }),
  })
  const filterOptions = useQuery({
    queryKey: ['admin-incidents-filter-options'],
    queryFn: () => incidentService.administration({}),
  })
  const detail = useQuery({
    queryKey: ['admin-incident', selectedId],
    queryFn: () => incidentService.detail(selectedId as number),
    enabled: selectedId !== null,
  })
  const history = useQuery({
    queryKey: ['admin-incident-history', selectedId],
    queryFn: () => incidentService.history(selectedId as number),
    enabled: selectedId !== null,
  })

  const refresh = async () => {
    await Promise.all([
      queryClient.invalidateQueries({ queryKey: ['admin-incidents'] }),
      queryClient.invalidateQueries({ queryKey: ['incident-stats'] }),
      queryClient.invalidateQueries({ queryKey: ['admin-incident'] }),
      queryClient.invalidateQueries({ queryKey: ['admin-incident-history'] }),
      queryClient.invalidateQueries({ queryKey: ['admin-dashboard'] }),
      queryClient.invalidateQueries({ queryKey: ['salles'] }),
    ])
  }
  const updateStatus = useMutation({
    mutationFn: ({ incident, next, isBlocking }: { incident: Incident; next: IncidentStatus; isBlocking: boolean }) =>
      incidentService.update(incident.id, next, isBlocking),
    onSuccess: async () => { setNotice('Le statut et le blocage ont été enregistrés dans l’historique.'); setFailure(null); setTargetStatuses({}); setBlocking({}); await refresh() },
    onError: (error) => { setFailure(getErrorMessage(error)); setNotice(null) },
  })
  const clearBlock = useMutation({
    mutationFn: incidentService.clearBlock,
    onSuccess: async () => { setNotice('Blocage levé après vérification ; les autres incidents et l’état administratif ont été conservés.'); setFailure(null); setTargetStatuses({}); setBlocking({}); await refresh() },
    onError: (error) => { setFailure(getErrorMessage(error)); setNotice(null) },
  })

  const cards = useMemo(() => [
    { label: 'Incidents total', value: stats.data?.total ?? 0 },
    { label: 'Nouveaux', value: stats.data?.nouveaux ?? 0 },
    { label: 'En cours', value: stats.data?.enCours ?? 0 },
    { label: 'Résolus', value: stats.data?.resolus ?? 0 },
    { label: 'Salles bloquées', value: stats.data?.sallesBloquees ?? 0 },
  ], [stats.data])
  const roomOptions = useMemo(() => [...new Map((filterOptions.data ?? []).map((item) => [item.salleId, item.salleNom])).entries()], [filterOptions.data])
  const reporterOptions = useMemo(() => [...new Map((filterOptions.data ?? []).map((item) => [item.utilisateurId, item.declarant])).entries()], [filterOptions.data])

  return (
    <div className="space-y-7">
      <PageHeader eyebrow="Administration" title="Gestion des incidents" subtitle="Qualifiez les incidents, suivez leur résolution et gérez les blocages de salles avec traçabilité." />
      {notice && <Alert variant="success">{notice}</Alert>}{failure && <Alert variant="error">{failure}</Alert>}

      <section className="grid gap-3 sm:grid-cols-2 xl:grid-cols-5">
        {cards.map((item) => <Card key={item.label} className="p-4"><p className="text-sm text-text-secondary">{item.label}</p><p className="mt-2 text-3xl font-extrabold text-text-primary">{stats.isLoading ? '…' : item.value}</p></Card>)}
      </section>

      <section>
        <div className="mb-4 grid gap-3 md:grid-cols-3 xl:grid-cols-6">
          <Field label="Statut"><select className={fieldClass} value={status} onChange={(event) => setStatus(event.target.value)}><option value="">Tous</option>{statusOptions.map((value) => <option key={value} value={value}>{labels[value]}</option>)}</select></Field>
          <Field label="Salle, déclarant ou description"><input className={fieldClass} value={query} onChange={(event) => setQuery(event.target.value)} placeholder="Rechercher…" /></Field>
          <Field label="Salle"><select className={fieldClass} value={roomId} onChange={(event) => setRoomId(event.target.value)}><option value="">Toutes</option>{roomOptions.map(([id, name]) => <option key={id} value={id}>{name}</option>)}</select></Field>
          <Field label="Déclarant"><select className={fieldClass} value={reporterId} onChange={(event) => setReporterId(event.target.value)}><option value="">Tous</option>{reporterOptions.map(([id, name]) => <option key={id} value={id}>{name}</option>)}</select></Field>
          <Field label="Du"><input type="date" className={fieldClass} value={from} onChange={(event) => setFrom(event.target.value)} /></Field>
          <Field label="Au"><input type="date" className={fieldClass} value={to} onChange={(event) => setTo(event.target.value)} /></Field>
        </div>
        {list.isLoading && <p className="text-sm text-text-secondary">Chargement des incidents…</p>}
        {list.isError && <Alert variant="error">{getErrorMessage(list.error)}</Alert>}
        {!list.isLoading && list.data?.length === 0 && <p className="text-sm text-text-secondary">Aucun incident ne correspond aux filtres.</p>}
        <div className="space-y-3">{list.data?.map((incident) => {
          const nextStatus = targetStatuses[incident.id] ?? incident.statut
          const isBlocking = blocking[incident.id] ?? incident.bloquant
          return <Card key={incident.id} className="p-4">
            <div className="flex flex-col gap-4 xl:flex-row xl:items-start">
              <div className="min-w-0 flex-1">
                <div className="flex flex-wrap items-center gap-2"><h2 className="font-bold text-text-primary">{incident.salleNom}</h2><span className="rounded-full border border-border px-2.5 py-1 text-xs">{labels[incident.statut]}</span>
                  {incident.bloquant && <span className="rounded-full bg-red-500/10 px-2.5 py-1 text-xs font-semibold text-red-300">Salle bloquée</span>}</div>
                <p className="mt-1 text-xs text-text-secondary">{incident.declarant} · {new Date(incident.dateSignalement).toLocaleString('fr-FR')}</p>
                <p className="mt-2 whitespace-pre-wrap text-sm text-text-secondary">{incident.description}</p>
                <button type="button" className="mt-2 text-xs font-semibold text-brand-orange" onClick={() => setSelectedId(selectedId === incident.id ? null : incident.id)}>
                  {selectedId === incident.id ? 'Masquer détails' : 'Détails, réservations et historique'}
                </button>
              </div>
              <div className="grid shrink-0 gap-2 sm:grid-cols-[auto_auto_auto] sm:items-end">
                <Field label="Statut"><select className={fieldClass} value={nextStatus} disabled={incident.statut === 'RESOLU'} onChange={(event) => setTargetStatuses((current) => ({ ...current, [incident.id]: event.target.value as IncidentStatus }))}>
                  {statusOptions.map((value) => <option key={value} value={value} disabled={value === 'NOUVEAU' && incident.statut !== 'NOUVEAU' || value === 'EN_COURS' && incident.statut === 'RESOLU' || value === 'RESOLU' && incident.statut === 'NOUVEAU'}>{labels[value]}</option>)}
                </select></Field>
                <label className="inline-flex items-center gap-2 pb-2 text-xs text-text-secondary"><input type="checkbox" checked={isBlocking} disabled={incident.statut === 'RESOLU' || incident.bloquant} onChange={(event) => setBlocking((current) => ({ ...current, [incident.id]: event.target.checked }))} />Bloque l’utilisation</label>
                {incident.statut !== 'RESOLU' && <Button size="sm" disabled={nextStatus === incident.statut && isBlocking === incident.bloquant} loading={updateStatus.isPending} onClick={() => updateStatus.mutate({ incident, next: nextStatus, isBlocking })}>Enregistrer</Button>}
                {incident.statut === 'RESOLU' && incident.bloquant && <Button size="sm" variant="secondary" loading={clearBlock.isPending} onClick={() => clearBlock.mutate(incident.id)}>Lever le blocage</Button>}
              </div>
            </div>
            {selectedId === incident.id && <IncidentDetails id={incident.id} detail={detail.data} history={history.data} loading={detail.isLoading || history.isLoading} error={detail.error ?? history.error} />}
          </Card>
        })}</div>
      </section>
    </div>
  )
}

function IncidentDetails({
  id, detail, history, loading, error,
}: {
  id: number
  detail: Incident | undefined
  history: { id: number; action: string; ancienneValeur: string | null; nouvelleValeur: string | null; dateAction: string; utilisateur: string }[] | undefined
  loading: boolean
  error: unknown
}) {
  return <div className="mt-4 grid gap-4 border-t border-border pt-4 xl:grid-cols-2">
    {loading && <p className="text-sm text-text-secondary">Chargement des détails…</p>}
    {Boolean(error) && <Alert variant="error">{getErrorMessage(error)}</Alert>}
    <div><h3 className="mb-2 font-semibold text-text-primary">Réservations à examiner · {detail?.reservationsAssociees.length ?? 0}</h3>
      {!loading && detail?.reservationsAssociees.length === 0 && <p className="text-xs text-text-secondary">Aucune demande en attente ou réservation acceptée pour cette salle.</p>}
      {detail?.reservationsAssociees.map((reservation) => <p key={reservation.id} className="border-t border-border py-2 text-xs text-text-secondary">{reservation.reference} · {reservation.statut} · {reservation.demandeur} · {reservation.date ?? 'Récurrente'} {reservation.heureDebut ?? ''}–{reservation.heureFin ?? ''}</p>)}
    </div>
    <div><h3 className="mb-2 font-semibold text-text-primary">Historique · incident #{id}</h3>
      {!loading && history?.length === 0 && <p className="text-xs text-text-secondary">Aucune action historisée.</p>}
      {history?.map((item) => <p key={item.id} className="border-t border-border py-2 text-xs text-text-secondary">{new Date(item.dateAction).toLocaleString('fr-FR')} · {item.utilisateur} · {item.action.replaceAll('_', ' ').toLowerCase()} · {item.ancienneValeur ?? '—'} → {item.nouvelleValeur ?? '—'}</p>)}
    </div>
  </div>
}
