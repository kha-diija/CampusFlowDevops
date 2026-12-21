import { useState } from 'react'
import { useQuery, useMutation, useQueryClient } from '@tanstack/react-query'
import { Alert } from '@/components/ui/alert'
import { Button } from '@/components/ui/button'
import { Card } from '@/components/ui/card'
import { Field } from '@/components/etudiant/Field'
import { PageHeader } from '@/components/etudiant/PageHeader'
import { getErrorMessage } from '@/lib/apiError'
import { fieldClass } from '@/lib/format'
import { incidentService, type IncidentStatus } from '@/services/incidentService'
import { useSearchParams } from 'react-router-dom'

const labels: Record<IncidentStatus, string> = { NOUVEAU: 'Nouveau', EN_COURS: 'En cours', RESOLU: 'Résolu' }

export function SignalementsPage() {
  const queryClient = useQueryClient()
  const [params] = useSearchParams()
  const [salleId, setSalleId] = useState(params.get('salleId') ?? '')
  const [description, setDescription] = useState('')
  const [message, setMessage] = useState<string | null>(null)
  const [errorMessage, setErrorMessage] = useState<string | null>(null)
  const rooms = useQuery({ queryKey: ['incident-rooms'], queryFn: incidentService.salles })
  const incidents = useQuery({ queryKey: ['incidents-mes'], queryFn: incidentService.mes })
  const create = useMutation({
    mutationFn: incidentService.signaler,
    onSuccess: async () => {
      setMessage('Votre signalement a été enregistré. Il est transmis à l’administration.')
      setErrorMessage(null)
      setDescription('')
      await queryClient.invalidateQueries({ queryKey: ['incidents-mes'] })
      await queryClient.invalidateQueries({ queryKey: ['admin-dashboard'] })
    },
    onError: (error) => { setErrorMessage(getErrorMessage(error)); setMessage(null) },
  })

  const submit = (event: React.FormEvent<HTMLFormElement>) => {
    event.preventDefault()
    setMessage(null)
    setErrorMessage(null)
    if (!salleId) { setErrorMessage('Sélectionnez une salle.'); return }
    if (!description.trim()) { setErrorMessage('La description est obligatoire.'); return }
    create.mutate({ salleId: Number(salleId), description: description.trim() })
  }

  return (
    <div className="space-y-8">
      <PageHeader eyebrow="Incidents" title="Mes signalements" subtitle="Signalez un problème dans une salle et suivez son traitement par l’administration." />
      <Card>
        <h2 className="mb-4 text-lg font-bold text-text-primary">Signaler un incident</h2>
        {message && <Alert variant="success" className="mb-4">{message}</Alert>}
        {errorMessage && <Alert variant="error" className="mb-4">{errorMessage}</Alert>}
        {rooms.isError && <Alert variant="error" className="mb-4">{getErrorMessage(rooms.error)}</Alert>}
        <form className="space-y-4" onSubmit={submit}>
          <Field label="Salle concernée"><select required className={fieldClass} value={salleId} onChange={(event) => setSalleId(event.target.value)}>
            <option value="">Sélectionner une salle…</option>
            {rooms.data?.map((room) => <option key={room.id} value={room.id}>{room.nom} · {room.batiment ?? 'Localisation non renseignée'}</option>)}
          </select></Field>
          <Field label="Description précise"><textarea required minLength={3} maxLength={2000} rows={4} className={fieldClass} value={description} onChange={(event) => setDescription(event.target.value)} placeholder="Décrivez le problème observé et les circonstances…" /></Field>
          <p className="text-xs text-text-secondary">Le statut initial est défini automatiquement à « Nouveau ». L’administration déterminera si le problème nécessite un blocage de la salle.</p>
          <Button type="submit" loading={create.isPending}>Envoyer le signalement</Button>
        </form>
      </Card>

      <section>
        <h2 className="mb-4 text-lg font-bold text-text-primary">Historique de mes signalements</h2>
        {incidents.isLoading && <p className="text-sm text-text-secondary">Chargement…</p>}
        {incidents.isError && <Alert variant="error">{getErrorMessage(incidents.error)}</Alert>}
        {!incidents.isLoading && incidents.data?.length === 0 && <p className="text-sm text-text-secondary">Aucun signalement pour le moment.</p>}
        <div className="grid gap-4 lg:grid-cols-2">{incidents.data?.map((incident) => <Card key={incident.id} className="p-4">
          <div className="flex items-start justify-between gap-3"><div><h3 className="font-bold text-text-primary">{incident.salleNom}</h3><p className="text-xs text-text-secondary">Signalé le {new Date(incident.dateSignalement).toLocaleString('fr-FR')}</p></div><span className="rounded-full border border-border px-3 py-1 text-xs font-semibold">{labels[incident.statut]}</span></div>
          <p className="mt-3 whitespace-pre-wrap text-sm text-text-secondary">{incident.description}</p>
          {incident.bloquant && <p className="mt-3 rounded-lg bg-red-500/10 p-2 text-xs text-red-300">La salle est temporairement bloquée. La levée nécessite une vérification administrative.</p>}
        </Card>)}</div>
      </section>
    </div>
  )
}
