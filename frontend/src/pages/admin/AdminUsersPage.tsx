import { useEffect, useMemo, useState, type FormEvent } from 'react'
import { useQuery } from '@tanstack/react-query'
import { GraduationCap, KeyRound, Pencil, Plus, Search, ShieldCheck, UserCheck, UserX, Users } from 'lucide-react'
import { Alert } from '@/components/ui/alert'
import { Badge } from '@/components/ui/badge'
import { Button } from '@/components/ui/button'
import { Card } from '@/components/ui/card'
import { ConfirmDialog } from '@/components/ui/confirm-dialog'
import { Input } from '@/components/ui/input'
import { Modal } from '@/components/ui/modal'
import { Select } from '@/components/ui/select'
import { Skeleton } from '@/components/ui/skeleton'
import { Table } from '@/components/ui/table'
import { adminUserService, type AdminUser } from '@/services/adminUserService'
import { reservationService } from '@/services/reservationService'
import { useAuth } from '@/hooks/useAuth'
import type { Role } from '@/types'

interface UserForm {
  nom: string
  prenom: string
  email: string
  password: string
  role: Role
  matricule: string
  cne: string
  responsableClasse: boolean
  classeIds: number[]
  clubNom: string
}

const EMPTY_FORM: UserForm = {
  nom: '', prenom: '', email: '', password: '', role: 'ETUDIANT', matricule: '', cne: '', responsableClasse: true, classeIds: [], clubNom: '',
}

export function AdminUsersPage() {
  const { user: currentUser } = useAuth()
  const [users, setUsers] = useState<AdminUser[]>([])
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState<string | null>(null)
  const [search, setSearch] = useState('')
  const [roleFilter, setRoleFilter] = useState<Role | ''>('')
  const [statusFilter, setStatusFilter] = useState<'' | 'actif' | 'inactif'>('')
  const [formOpen, setFormOpen] = useState(false)
  const [editing, setEditing] = useState<AdminUser | null>(null)
  const [form, setForm] = useState<UserForm>(EMPTY_FORM)
  const [saving, setSaving] = useState(false)
  const [statusTarget, setStatusTarget] = useState<AdminUser | null>(null)
  const [statusSaving, setStatusSaving] = useState(false)
  const [resetTarget, setResetTarget] = useState<AdminUser | null>(null)
  const [newPassword, setNewPassword] = useState('')
  const classes = useQuery({ queryKey: ['classes', 'admin-users'], queryFn: reservationService.classes })

  const loadUsers = async () => {
    setLoading(true)
    setError(null)
    try {
      setUsers(await adminUserService.list())
    } catch {
      setError('Impossible de charger les utilisateurs.')
    } finally {
      setLoading(false)
    }
  }

  useEffect(() => {
    // Existing initial-load pattern; state updates happen asynchronously after the request resolves.
    // eslint-disable-next-line react-hooks/set-state-in-effect
    void loadUsers()
  }, [])

  const filteredUsers = useMemo(() => users.filter((user) => {
    const query = search.trim().toLowerCase()
    const matchesSearch = !query || `${user.nom} ${user.prenom} ${user.email}`.toLowerCase().includes(query)
    const matchesRole = !roleFilter || user.role === roleFilter
    const matchesStatus = !statusFilter || (statusFilter === 'actif' ? user.actif : !user.actif)
    return matchesSearch && matchesRole && matchesStatus
  }), [users, search, roleFilter, statusFilter])

  const openCreate = () => {
    setEditing(null)
    setForm(EMPTY_FORM)
    setFormOpen(true)
  }

  const openEdit = (user: AdminUser) => {
    setEditing(user)
    setForm({
      nom: user.nom,
      prenom: user.prenom,
      email: user.email,
      password: '',
      role: user.role,
      matricule: user.matricule ?? '',
      cne: user.cne ?? '',
      responsableClasse: Boolean(user.responsableClasse),
      classeIds: (user.classes ?? []).map((classe) => classe.id),
      clubNom: user.clubNom ?? '',
    })
    setFormOpen(true)
  }

  const submitForm = async (event: FormEvent) => {
    event.preventDefault()
    setSaving(true)
    setError(null)
    try {
      if (editing) {
        await adminUserService.update(editing.id, {
          nom: form.nom,
          prenom: form.prenom,
          email: form.email,
          actif: editing.actif,
          matricule: form.role === 'PROF' ? form.matricule : undefined,
          cne: form.role === 'ETUDIANT' ? form.cne : undefined,
          responsableClasse: form.role === 'ETUDIANT' ? form.responsableClasse : undefined,
          classeIds: form.role === 'ETUDIANT' ? form.classeIds : undefined,
          clubNom: form.role === 'ETUDIANT' && !form.responsableClasse ? form.clubNom.trim() : undefined,
        })
      } else {
        await adminUserService.create({
          nom: form.nom,
          prenom: form.prenom,
          email: form.email,
          password: form.password,
          role: form.role,
          matricule: form.role === 'PROF' ? form.matricule : undefined,
          cne: form.role === 'ETUDIANT' ? form.cne : undefined,
          responsableClasse: form.role === 'ETUDIANT' ? form.responsableClasse : undefined,
          classeIds: form.role === 'ETUDIANT' ? form.classeIds : undefined,
          clubNom: form.role === 'ETUDIANT' && !form.responsableClasse ? form.clubNom.trim() : undefined,
        })
      }
      setFormOpen(false)
      await loadUsers()
    } catch (reason) {
      setError(reason instanceof Error ? reason.message : 'Impossible d’enregistrer l’utilisateur.')
    } finally {
      setSaving(false)
    }
  }

  const changeStatus = async () => {
    if (!statusTarget) return
    setStatusSaving(true)
    setError(null)
    try {
      await adminUserService.setStatus(statusTarget.id, !statusTarget.actif)
      setStatusTarget(null)
      await loadUsers()
    } catch (reason) {
      setError(reason instanceof Error ? reason.message : 'Impossible de modifier le statut.')
    } finally {
      setStatusSaving(false)
    }
  }

  const resetPassword = async () => {
    if (!resetTarget) return
    setSaving(true)
    setError(null)
    try {
      await adminUserService.resetPassword(resetTarget.id, newPassword)
      setResetTarget(null)
      setNewPassword('')
    } catch (reason) {
      setError(reason instanceof Error ? reason.message : 'Impossible de réinitialiser le mot de passe.')
    } finally {
      setSaving(false)
    }
  }

  const stats = {
    total: users.length,
    admin: users.filter((user) => user.role === 'ADMIN').length,
    prof: users.filter((user) => user.role === 'PROF').length,
    etudiant: users.filter((user) => user.role === 'ETUDIANT').length,
  }

  const rows = filteredUsers.map((user) => [
    <div key="name"><p className="font-semibold">{user.prenom} {user.nom}</p><p className="text-xs text-text-secondary">#{user.id}</p></div>,
    user.email,
    <Badge key="role" variant="neutral">{user.role}</Badge>,
    <span key="specific" className="text-text-secondary">
      {user.role === 'PROF'
        ? (user.matricule || '—')
        : user.role === 'ETUDIANT'
          ? `${user.cne || '—'} · ${user.responsableClasse
            ? `Resp. classe${(user.classes?.length ?? 0) > 0 ? ` (${user.classes.map((classe) => classe.nom).join(', ')})` : ''}`
            : `Resp. club${user.clubNom ? ` (${user.clubNom})` : ''}`}`
          : '—'}
    </span>,
    <Badge key="status" variant={user.actif ? 'success' : 'danger'}>{user.actif ? 'Actif' : 'Inactif'}</Badge>,
    <div key="actions" className="flex items-center gap-1">
      <Button size="sm" variant="ghost" onClick={() => openEdit(user)} aria-label="Modifier"><Pencil className="h-4 w-4" /></Button>
      <Button size="sm" variant="ghost" disabled={user.role === 'ADMIN' && user.id !== currentUser?.id}
        title={user.role === 'ADMIN' && user.id !== currentUser?.id ? 'Un administrateur ne peut pas modifier le mot de passe d’un autre administrateur' : undefined}
        onClick={() => setResetTarget(user)} aria-label="Réinitialiser"><KeyRound className="h-4 w-4" /></Button>
      <Button size="sm" variant="ghost" disabled={user.role === 'ADMIN' && user.actif && user.id !== currentUser?.id}
        title={user.role === 'ADMIN' && user.actif && user.id !== currentUser?.id ? 'Un administrateur ne peut pas désactiver un autre administrateur' : undefined}
        onClick={() => setStatusTarget(user)} aria-label={user.actif ? 'Désactiver' : 'Activer'}>
        {user.actif ? <UserX className="h-4 w-4" /> : <UserCheck className="h-4 w-4" />}
      </Button>
    </div>,
  ])

  return (
    <div className="space-y-6">
      <div className="flex flex-col gap-4 sm:flex-row sm:items-end sm:justify-between">
        <div><p className="text-[10px] font-medium uppercase tracking-[0.2em] text-text-secondary">Administration</p><h2 className="mt-2 text-2xl font-extrabold text-text-primary">Gestion des utilisateurs</h2></div>
        <Button onClick={openCreate} leftIcon={<Plus className="h-4 w-4" />}>Ajouter un utilisateur</Button>
      </div>

      {error && <Alert variant="error">{error}</Alert>}

      {loading ? (
        <div className="grid gap-4 sm:grid-cols-2 xl:grid-cols-4">{Array.from({ length: 4 }).map((_, index) => <Skeleton key={index} className="h-24 rounded-2xl" />)}</div>
      ) : (
        <div className="grid gap-4 sm:grid-cols-2 xl:grid-cols-4">
          <Card className="p-4"><div className="flex items-center gap-3"><Users className="h-5 w-5 text-brand-orange" /><div><p className="text-2xl font-bold">{stats.total}</p><p className="text-xs text-text-secondary">Utilisateurs</p></div></div></Card>
          <Card className="p-4"><div className="flex items-center gap-3"><ShieldCheck className="h-5 w-5 text-brand-orange" /><div><p className="text-2xl font-bold">{stats.admin}</p><p className="text-xs text-text-secondary">Administrateurs</p></div></div></Card>
          <Card className="p-4"><div className="flex items-center gap-3"><UserCheck className="h-5 w-5 text-brand-orange" /><div><p className="text-2xl font-bold">{stats.prof}</p><p className="text-xs text-text-secondary">Enseignants</p></div></div></Card>
          <Card className="p-4"><div className="flex items-center gap-3"><GraduationCap className="h-5 w-5 text-brand-orange" /><div><p className="text-2xl font-bold">{stats.etudiant}</p><p className="text-xs text-text-secondary">Étudiants</p></div></div></Card>
        </div>
      )}

      <Card className="p-4">
        <div className="mb-4 grid gap-3 md:grid-cols-[1fr_180px_180px]">
          <div className="relative"><Search className="absolute left-3 top-3 h-4 w-4 text-text-secondary" /><Input className="pl-9" placeholder="Nom ou e-mail" value={search} onChange={(event) => setSearch(event.target.value)} /></div>
          <Select value={roleFilter} onChange={(event) => setRoleFilter(event.target.value as Role | '')}>
            <option value="">Tous les rôles</option><option value="ADMIN">Administrateur</option><option value="PROF">Enseignant</option><option value="ETUDIANT">Étudiant</option>
          </Select>
          <Select value={statusFilter} onChange={(event) => setStatusFilter(event.target.value as '' | 'actif' | 'inactif')}>
            <option value="">Tous les statuts</option><option value="actif">Actif</option><option value="inactif">Inactif</option>
          </Select>
        </div>

        {loading ? <Skeleton className="h-72 rounded-2xl" /> : <Table headers={['Utilisateur', 'Email', 'Rôle', 'Spécifique', 'Statut', 'Actions']} rows={rows} />}
      </Card>

      <Modal isOpen={formOpen} onClose={() => setFormOpen(false)} title={editing ? 'Modifier l’utilisateur' : 'Ajouter un utilisateur'} className="max-w-xl">
        <form onSubmit={submitForm} className="space-y-4">
          <div className="grid gap-4 sm:grid-cols-2">
            <Input label="Prénom" value={form.prenom} onChange={(event) => setForm({ ...form, prenom: event.target.value })} required />
            <Input label="Nom" value={form.nom} onChange={(event) => setForm({ ...form, nom: event.target.value })} required />
          </div>
          <Input label="E-mail" type="email" value={form.email} onChange={(event) => setForm({ ...form, email: event.target.value })} required />
          {!editing && <>
            <Select label="Rôle" value={form.role} onChange={(event) => setForm({ ...form, role: event.target.value as Role })}><option value="ADMIN">Administrateur</option><option value="PROF">Enseignant</option><option value="ETUDIANT">Étudiant</option></Select>
            <Input label="Mot de passe initial" type="password" value={form.password} onChange={(event) => setForm({ ...form, password: event.target.value })} required minLength={8} />
          </>}
          {form.role === 'PROF' && <Input label="Matricule" value={form.matricule} onChange={(event) => setForm({ ...form, matricule: event.target.value })} required />}
          {form.role === 'ETUDIANT' && <>
            <Input label="CNE" value={form.cne} onChange={(event) => setForm({ ...form, cne: event.target.value })} required />
            <Select label="Type de responsable" value={form.responsableClasse ? 'CLASSE' : 'CLUB'} onChange={(event) => setForm({ ...form, responsableClasse: event.target.value === 'CLASSE' })}>
              <option value="CLASSE">Responsable de classe</option>
              <option value="CLUB">Responsable de club</option>
            </Select>
            {!form.responsableClasse && (
              <Input label="Nom du club / association" value={form.clubNom} onChange={(event) => setForm({ ...form, clubNom: event.target.value })} required />
            )}
            <div className="space-y-2">
              <p className="text-[10px] font-medium uppercase tracking-[0.18em] text-text-secondary">{form.responsableClasse ? 'Classes dont il est responsable' : 'Classes de l’étudiant (facultatif)'}</p>
              <div className="flex flex-wrap gap-3">
                {classes.data?.map((classe) => (
                  <label key={classe.id} className="inline-flex items-center gap-2 text-sm text-text-secondary">
                    <input
                      type="checkbox"
                      checked={form.classeIds.includes(classe.id)}
                      onChange={(event) => setForm({
                        ...form,
                        classeIds: event.target.checked
                          ? [...form.classeIds, classe.id]
                          : form.classeIds.filter((id) => id !== classe.id),
                      })}
                    />
                    {classe.nom} · {classe.filiere} {classe.niveau}
                  </label>
                ))}
              </div>
              {classes.isError && <p className="text-xs text-error">Impossible de charger les classes.</p>}
            </div>
          </>}
          <div className="flex justify-end gap-3 pt-2"><Button type="button" variant="secondary" onClick={() => setFormOpen(false)}>Annuler</Button><Button type="submit" loading={saving}>{editing ? 'Enregistrer' : 'Créer l’utilisateur'}</Button></div>
        </form>
      </Modal>

      <ConfirmDialog open={Boolean(statusTarget)} title={statusTarget?.actif ? 'Désactiver ce compte ?' : 'Activer ce compte ?'} description="Cette modification sera appliquée immédiatement." confirmLabel={statusTarget?.actif ? 'Désactiver' : 'Activer'} loading={statusSaving} onCancel={() => setStatusTarget(null)} onConfirm={changeStatus} />

      <Modal isOpen={Boolean(resetTarget)} onClose={() => setResetTarget(null)} title="Réinitialiser le mot de passe">
        <form onSubmit={(event) => { event.preventDefault(); void resetPassword() }} className="space-y-4">
          <Input label="Nouveau mot de passe" type="password" value={newPassword} onChange={(event) => setNewPassword(event.target.value)} required minLength={8} />
          <div className="flex justify-end gap-3"><Button type="button" variant="secondary" onClick={() => setResetTarget(null)}>Annuler</Button><Button type="submit" loading={saving}>Réinitialiser</Button></div>
        </form>
      </Modal>
    </div>
  )
}
