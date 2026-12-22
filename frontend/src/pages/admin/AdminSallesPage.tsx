import { useEffect, useMemo, useState, type FormEvent } from 'react'
import { Building2, Eye, Pencil, Plus, Search, Trash2 } from 'lucide-react'
import { Alert } from '@/components/ui/alert'
import { Badge } from '@/components/ui/badge'
import { Button } from '@/components/ui/button'
import { Card } from '@/components/ui/card'
import { Checkbox } from '@/components/ui/checkbox'
import { ConfirmDialog } from '@/components/ui/confirm-dialog'
import { Input } from '@/components/ui/input'
import { Modal } from '@/components/ui/modal'
import { Select } from '@/components/ui/select'
import { Skeleton } from '@/components/ui/skeleton'
import { Table } from '@/components/ui/table'
import { adminSalleService, type Equipement, type Salle, type SallePayload } from '@/services/adminSalleService'

interface SalleForm {
  nom: string
  capacite: string
  localisation: string
  disponible: boolean
  equipementIds: number[]
}

const EMPTY_FORM: SalleForm = {
  nom: '',
  capacite: '',
  localisation: '',
  disponible: true,
  equipementIds: [],
}

export function AdminSallesPage() {
  const [salles, setSalles] = useState<Salle[]>([])
  const [equipements, setEquipements] = useState<Equipement[]>([])
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState<string | null>(null)
  const [search, setSearch] = useState('')
  const [capacityFilter, setCapacityFilter] = useState<'' | 'small' | 'medium' | 'large'>('')
  const [statusFilter, setStatusFilter] = useState<'' | 'available' | 'occupied' | 'blocked'>('')
  const [formOpen, setFormOpen] = useState(false)
  const [details, setDetails] = useState<Salle | null>(null)
  const [editing, setEditing] = useState<Salle | null>(null)
  const [form, setForm] = useState<SalleForm>(EMPTY_FORM)
  const [saving, setSaving] = useState(false)
  const [deleteTarget, setDeleteTarget] = useState<Salle | null>(null)

  const loadData = async () => {
    setLoading(true)
    setError(null)
    try {
      const [salleData, equipmentData] = await Promise.all([
        adminSalleService.list(),
        adminSalleService.listEquipements(),
      ])
      setSalles(salleData)
      setEquipements(equipmentData)
    } catch {
      setError('Impossible de charger les salles ou les équipements.')
    } finally {
      setLoading(false)
    }
  }

  useEffect(() => {
    // Existing initial-load pattern; state updates happen asynchronously after the request resolves.
    // eslint-disable-next-line react-hooks/set-state-in-effect
    void loadData()
  }, [])

  const filtered = useMemo(() => salles.filter((salle) => {
    const query = search.trim().toLowerCase()
    const matchesSearch = !query || `${salle.id} ${salle.nom}`.toLowerCase().includes(query)

    const matchesCapacity = !capacityFilter
      || (capacityFilter === 'small' && salle.capacite <= 30)
      || (capacityFilter === 'medium' && salle.capacite > 30 && salle.capacite <= 100)
      || (capacityFilter === 'large' && salle.capacite > 100)

    const matchesStatus = !statusFilter
      || (statusFilter === 'available' && salle.disponible)
      || (statusFilter === 'occupied' && !salle.disponible)
      || (statusFilter === 'blocked' && !salle.administrativelyAvailable)

    return matchesSearch && matchesCapacity && matchesStatus
  }), [salles, search, capacityFilter, statusFilter])

  const stats = {
    total: salles.length,
    available: salles.filter((salle) => salle.disponible).length,
    occupied: salles.filter((salle) => !salle.disponible).length,
    blocked: salles.filter((salle) => !salle.administrativelyAvailable).length,
  }

  const openCreate = () => {
    setEditing(null)
    setForm(EMPTY_FORM)
    setFormOpen(true)
  }

  const openEdit = (salle: Salle) => {
    setEditing(salle)
    setForm({
      nom: salle.nom,
      capacite: String(salle.capacite),
      localisation: salle.localisation ?? '',
      disponible: salle.administrativelyAvailable,
      equipementIds: salle.equipements.map((equipment) => equipment.id),
    })
    setFormOpen(true)
  }

  const submitForm = async (event: FormEvent) => {
    event.preventDefault()
    const capacite = Number(form.capacite)
    if (!Number.isInteger(capacite) || capacite < 1) {
      setError('La capacité doit être un nombre entier supérieur à zéro.')
      return
    }

    setSaving(true)
    setError(null)
    const payload: SallePayload = {
      nom: form.nom,
      capacite,
      localisation: form.localisation,
      disponible: form.disponible,
      equipementIds: form.equipementIds,
    }

    try {
      if (editing) await adminSalleService.update(editing.id, payload)
      else await adminSalleService.create(payload)
      setFormOpen(false)
      await loadData()
    } catch (reason) {
      setError(reason instanceof Error ? reason.message : 'Impossible d’enregistrer la salle.')
    } finally {
      setSaving(false)
    }
  }

  const deleteSalle = async () => {
    if (!deleteTarget) return
    setSaving(true)
    setError(null)
    try {
      await adminSalleService.delete(deleteTarget.id)
      setDeleteTarget(null)
      await loadData()
    } catch (reason) {
      setError(reason instanceof Error ? reason.message : 'Cette salle ne peut pas être supprimée.')
      setDeleteTarget(null)
    } finally {
      setSaving(false)
    }
  }

  const toggleEquipment = (id: number) => {
    setForm((current) => ({
      ...current,
      equipementIds: current.equipementIds.includes(id)
        ? current.equipementIds.filter((equipmentId) => equipmentId !== id)
        : [...current.equipementIds, id],
    }))
  }

  const rows = filtered.map((salle) => [
    <div key="id"><p className="font-semibold">#{salle.id}</p></div>,
    <div key="name"><p className="font-semibold">{salle.nom}</p><p className="text-xs text-text-secondary">{salle.localisation || 'Localisation non renseignée'}</p></div>,
    <span key="capacity">{salle.capacite} places</span>,
    <span key="equipments">{salle.equipements.length ? salle.equipements.map((equipment) => equipment.nom).join(', ') : 'Aucun'}</span>,
    <Badge key="status" variant={salle.disponible ? 'success' : 'danger'}>{salle.disponible ? 'Disponible' : 'Indisponible'}</Badge>,
    <div key="actions" className="flex items-center gap-1">
      <Button size="sm" variant="ghost" onClick={() => setDetails(salle)} aria-label="Voir les détails"><Eye className="h-4 w-4" /></Button>
      <Button size="sm" variant="ghost" onClick={() => openEdit(salle)} aria-label="Modifier"><Pencil className="h-4 w-4" /></Button>
      <Button size="sm" variant="ghost" onClick={() => setDeleteTarget(salle)} aria-label="Supprimer"><Trash2 className="h-4 w-4" /></Button>
    </div>,
  ])

  return (
    <div className="space-y-6">
      <div className="flex flex-col gap-4 sm:flex-row sm:items-end sm:justify-between">
        <div>
          <p className="text-[10px] font-medium uppercase tracking-[0.2em] text-text-secondary">Administration</p>
          <h2 className="mt-2 text-2xl font-extrabold text-text-primary">Gestion des salles</h2>
          <p className="mt-1 text-sm text-text-secondary">Gérez les salles, leurs équipements et leur disponibilité.</p>
        </div>
        <Button onClick={openCreate} leftIcon={<Plus className="h-4 w-4" />}>Ajouter une salle</Button>
      </div>

      {error && <Alert variant="error">{error}</Alert>}

      {loading ? (
        <div className="grid gap-4 sm:grid-cols-2 xl:grid-cols-4">{Array.from({ length: 4 }).map((_, index) => <Skeleton key={index} className="h-24 rounded-2xl" />)}</div>
      ) : (
        <div className="grid gap-4 sm:grid-cols-2 xl:grid-cols-4">
          <Card className="p-4"><div className="flex items-center gap-3"><Building2 className="h-5 w-5 text-brand-orange" /><div><p className="text-2xl font-bold">{stats.total}</p><p className="text-xs text-text-secondary">Salles totales</p></div></div></Card>
          <Card className="p-4"><div><p className="text-2xl font-bold">{stats.available}</p><p className="text-xs text-text-secondary">Disponibles</p></div></Card>
          <Card className="p-4"><div><p className="text-2xl font-bold">{stats.occupied}</p><p className="text-xs text-text-secondary">Occupées / indisponibles</p></div></Card>
          <Card className="p-4"><div><p className="text-2xl font-bold">{stats.blocked}</p><p className="text-xs text-text-secondary">Blocages actifs</p></div></Card>
        </div>
      )}

      <Card className="p-4">
        <div className="mb-4 grid gap-3 md:grid-cols-3">
          <div className="relative"><Search className="absolute left-3 top-3 h-4 w-4 text-text-secondary" /><Input className="pl-9" placeholder="Nom ou identifiant" value={search} onChange={(event) => setSearch(event.target.value)} /></div>
          <Select value={capacityFilter} onChange={(event) => setCapacityFilter(event.target.value as typeof capacityFilter)}>
            <option value="">Toutes les capacités</option><option value="small">Jusqu’à 30 places</option><option value="medium">31 à 100 places</option><option value="large">Plus de 100 places</option>
          </Select>
          <Select value={statusFilter} onChange={(event) => setStatusFilter(event.target.value as typeof statusFilter)}>
            <option value="">Tous les états</option><option value="available">Disponible</option><option value="occupied">Occupée</option><option value="blocked">Bloquée</option>
          </Select>
        </div>

        {loading ? <Skeleton className="h-72 rounded-2xl" /> : filtered.length === 0 ? (
          <div className="rounded-2xl border border-border p-8 text-center text-sm text-text-secondary">Aucune salle trouvée.</div>
        ) : <Table headers={['Identifiant', 'Salle', 'Capacité', 'Équipements', 'État', 'Actions']} rows={rows} />}
      </Card>

      <Modal isOpen={formOpen} onClose={() => setFormOpen(false)} title={editing ? 'Modifier la salle' : 'Ajouter une salle'} className="max-w-xl">
        <form onSubmit={submitForm} className="space-y-4">
          <Input label="Nom" value={form.nom} onChange={(event) => setForm({ ...form, nom: event.target.value })} required />
          <div className="grid gap-4 sm:grid-cols-2">
            <Input label="Capacité" type="number" min="1" value={form.capacite} onChange={(event) => setForm({ ...form, capacite: event.target.value })} required />
            <Input label="Localisation" value={form.localisation} onChange={(event) => setForm({ ...form, localisation: event.target.value })} />
          </div>
          <Checkbox label="Salle disponible" checked={form.disponible} onChange={(event) => setForm({ ...form, disponible: event.target.checked })} />
          <div>
            <p className="mb-2 text-[10px] font-medium uppercase tracking-[0.18em] text-text-secondary">Équipements</p>
            <div className="max-h-44 space-y-2 overflow-y-auto rounded-xl border border-border p-3">
              {equipements.length === 0 ? <p className="text-sm text-text-secondary">Aucun équipement disponible.</p> : equipements.map((equipment) => (
                <Checkbox
                  key={equipment.id}
                  label={`${equipment.nom}${equipment.description ? ` — ${equipment.description}` : ''}`}
                  checked={form.equipementIds.includes(equipment.id)}
                  onChange={() => toggleEquipment(equipment.id)}
                />
              ))}
            </div>
          </div>
          <div className="flex justify-end gap-3"><Button type="button" variant="secondary" onClick={() => setFormOpen(false)}>Annuler</Button><Button type="submit" loading={saving}>{editing ? 'Enregistrer' : 'Créer la salle'}</Button></div>
        </form>
      </Modal>

      <Modal isOpen={Boolean(details)} onClose={() => setDetails(null)} title="Détails de la salle" className="max-w-xl">
        {details && (
          <div className="space-y-4">
            <div className="grid gap-3 sm:grid-cols-2">
              <Card className="p-4"><p className="text-xs text-text-secondary">Identifiant</p><p className="mt-1 font-semibold">#{details.id}</p></Card>
              <Card className="p-4"><p className="text-xs text-text-secondary">Capacité</p><p className="mt-1 font-semibold">{details.capacite} places</p></Card>
            </div>
            <Card className="p-4"><p className="text-xs text-text-secondary">Localisation</p><p className="mt-1">{details.localisation || 'Non renseignée'}</p></Card>
            <Card className="p-4"><p className="text-xs text-text-secondary">Équipements</p><div className="mt-2 flex flex-wrap gap-2">{details.equipements.length ? details.equipements.map((equipment) => <Badge key={equipment.id} variant="neutral">{equipment.nom}</Badge>) : <span className="text-sm text-text-secondary">Aucun équipement</span>}</div></Card>
            <Card className="p-4"><p className="text-xs text-text-secondary">État actuel</p><Badge variant={details.disponible ? 'success' : 'danger'}>{details.disponible ? 'Disponible' : 'Indisponible'}</Badge></Card>
          </div>
        )}
      </Modal>

      <ConfirmDialog open={Boolean(deleteTarget)} title="Supprimer cette salle ?" description="La salle sera supprimée uniquement si aucune réservation active ne lui est associée." confirmLabel="Supprimer" loading={saving} onCancel={() => setDeleteTarget(null)} onConfirm={deleteSalle} />
    </div>
  )
}
