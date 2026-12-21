import { useState, type FormEvent } from 'react'
import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query'
import { Pencil, Plus, UsersRound } from 'lucide-react'
import { Alert } from '@/components/ui/alert'
import { Badge } from '@/components/ui/badge'
import { Button } from '@/components/ui/button'
import { Card } from '@/components/ui/card'
import { Input } from '@/components/ui/input'
import { Modal } from '@/components/ui/modal'
import { PageHeader } from '@/components/etudiant/PageHeader'
import { getErrorMessage } from '@/lib/apiError'
import { adminClubService, type AdminClub, type AdminClubPayload } from '@/services/adminClubService'
import { adminUserService } from '@/services/adminUserService'

const EMPTY: AdminClubPayload = { nom: '', description: '', email: '', actif: true, presidentId: null }

export function AdminClubsPage() {
  const queryClient = useQueryClient()
  const [editing, setEditing] = useState<AdminClub | null>(null)
  const [formOpen, setFormOpen] = useState(false)
  const [form, setForm] = useState<AdminClubPayload>(EMPTY)
  const [error, setError] = useState<string | null>(null)
  const clubs = useQuery({ queryKey: ['admin-clubs'], queryFn: adminClubService.list })
  const users = useQuery({ queryKey: ['admin-users', 'club-presidents'], queryFn: adminUserService.list })
  const candidates = (users.data ?? []).filter((user) => user.role === 'ETUDIANT' && user.actif)
  const presidentCandidates = candidates.filter((user) => !user.isClubPresident || user.id === editing?.presidentId)
  const save = useMutation({
    mutationFn: () => editing ? adminClubService.update(editing.id, form) : adminClubService.create(form),
    onSuccess: async () => { setEditing(null); setFormOpen(false); setError(null); await queryClient.invalidateQueries({ queryKey: ['admin-clubs'] }); await queryClient.invalidateQueries({ queryKey: ['admin-users'] }) },
    onError: (reason) => setError(getErrorMessage(reason)),
  })
  const status = useMutation({
    mutationFn: ({ club, actif }: { club: AdminClub; actif: boolean }) => adminClubService.setStatus(club.id, actif),
    onSuccess: async () => { setError(null); await queryClient.invalidateQueries({ queryKey: ['admin-clubs'] }); await queryClient.invalidateQueries({ queryKey: ['admin-users'] }) },
    onError: (reason) => setError(getErrorMessage(reason)),
  })
  const remove = useMutation({
    mutationFn: adminClubService.remove,
    onSuccess: async () => { setError(null); await queryClient.invalidateQueries({ queryKey: ['admin-clubs'] }) },
    onError: (reason) => setError(getErrorMessage(reason)),
  })

  const openCreate = () => { setEditing(null); setForm(EMPTY); setError(null); setFormOpen(true) }
  const openEdit = (club: AdminClub) => {
    setEditing(club)
    setForm({ nom: club.nom, description: club.description ?? '', email: club.email ?? '', actif: club.actif, presidentId: club.presidentId })
    setError(null)
    setFormOpen(true)
  }
  const submit = (event: FormEvent) => { event.preventDefault(); save.mutate() }

  return <div className="space-y-6">
    <div className="flex flex-wrap items-end justify-between gap-4">
      <PageHeader eyebrow="Administration" title="Gestion des clubs" subtitle="Créez les clubs, désignez leurs présidents et consultez l’historique des mandats." />
      <Button onClick={openCreate} leftIcon={<Plus className="h-4 w-4" />}>Ajouter un club</Button>
    </div>
    {error && <Alert variant="error">{error}</Alert>}
    {clubs.isError && <Alert variant="error">{getErrorMessage(clubs.error)}</Alert>}
    {clubs.isLoading && <p className="text-sm text-text-secondary">Chargement des clubs…</p>}
    <div className="grid gap-4 xl:grid-cols-2">{clubs.data?.map((club) => <Card key={club.id} className="space-y-4 p-5">
      <div className="flex items-start justify-between gap-3">
        <div className="flex items-start gap-3"><span className="rounded-xl bg-brand-orange/15 p-3 text-brand-orange"><UsersRound className="h-5 w-5" /></span><div><h2 className="font-bold text-text-primary">{club.nom}</h2><p className="mt-1 text-sm text-text-secondary">{club.description || 'Aucune description.'}</p></div></div>
        <Badge variant={club.actif ? 'success' : 'danger'}>{club.actif ? 'Actif' : 'Inactif'}</Badge>
      </div>
      <div className="grid gap-2 text-sm sm:grid-cols-2"><p className="text-text-secondary">Président : <span className="text-text-primary">{club.presidentNom ?? 'Non désigné'}</span></p><p className="text-text-secondary">E-mail : <span className="text-text-primary">{club.email ?? '—'}</span></p></div>
      <div className="flex flex-wrap gap-2"><Button size="sm" variant="secondary" onClick={() => openEdit(club)} leftIcon={<Pencil className="h-4 w-4" />}>Modifier / détails</Button><Button size="sm" variant={club.actif ? 'danger' : 'primary'} loading={status.isPending} onClick={() => status.mutate({ club, actif: !club.actif })}>{club.actif ? 'Désactiver' : 'Activer'}</Button>{club.historiquePresidents.length === 0 && !club.presidentId && <Button size="sm" variant="ghost" loading={remove.isPending} onClick={() => { if (window.confirm(`Supprimer définitivement le club « ${club.nom} » ?`)) remove.mutate(club.id) }}>Supprimer</Button>}</div>
      {club.historiquePresidents.length > 0 && <details className="border-t border-border pt-3"><summary className="cursor-pointer text-sm font-semibold text-text-primary">Historique des présidents ({club.historiquePresidents.length})</summary><ul className="mt-3 space-y-2">{club.historiquePresidents.map((item, index) => <li key={`${item.dateChangement}-${index}`} className="text-xs text-text-secondary">{new Date(item.dateChangement).toLocaleString('fr-FR')} · {item.ancienPresidentNom ?? 'Aucun'} → {item.nouveauPresidentNom ?? 'Aucun'}</li>)}</ul></details>}
    </Card>)}</div>
    {!clubs.isLoading && clubs.data?.length === 0 && <Card className="p-8 text-center text-sm text-text-secondary">Aucun club enregistré.</Card>}

    <Modal isOpen={formOpen} onClose={() => setFormOpen(false)} title={editing ? `Modifier ${editing.nom}` : 'Créer un club'} className="max-w-xl">
      <form className="space-y-4" onSubmit={submit}>
        <Input label="Nom" value={form.nom} onChange={(event) => setForm({ ...form, nom: event.target.value })} required maxLength={255} />
        <label className="block space-y-1.5 text-sm font-medium text-text-primary">Description<textarea className="min-h-24 w-full rounded-xl border border-border bg-bg-surface px-3 py-2 text-sm" value={form.description} onChange={(event) => setForm({ ...form, description: event.target.value })} maxLength={2000} /></label>
        <Input label="E-mail (facultatif)" type="email" value={form.email ?? ''} onChange={(event) => setForm({ ...form, email: event.target.value })} />
        <label className="block space-y-1.5 text-sm font-medium text-text-primary">Président (facultatif)<select className="w-full rounded-xl border border-border bg-bg-surface px-3 py-2" value={form.presidentId ?? ''} onChange={(event) => setForm({ ...form, presidentId: event.target.value ? Number(event.target.value) : null })}><option value="">Aucun président</option>{presidentCandidates.map((student) => <option key={student.id} value={student.id}>{student.prenom} {student.nom} · {student.cne}</option>)}</select></label>
        {editing && <label className="inline-flex items-center gap-2 text-sm text-text-secondary"><input type="checkbox" checked={form.actif} onChange={(event) => setForm({ ...form, actif: event.target.checked })} />Club actif</label>}
        <div className="flex justify-end gap-3"><Button type="button" variant="secondary" onClick={() => setFormOpen(false)}>Annuler</Button><Button type="submit" loading={save.isPending}>{editing ? 'Enregistrer' : 'Créer le club'}</Button></div>
      </form>
    </Modal>
  </div>
}
