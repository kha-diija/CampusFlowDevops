import { useMemo, useState, type FormEvent } from 'react'
import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query'
import { Megaphone, Pencil, Plus, Trash2 } from 'lucide-react'
import { Alert } from '@/components/ui/alert'
import { Button } from '@/components/ui/button'
import { Card } from '@/components/ui/card'
import { ConfirmDialog } from '@/components/ui/confirm-dialog'
import { Field } from '@/components/etudiant/Field'
import { Input } from '@/components/ui/input'
import { Modal } from '@/components/ui/modal'
import { PageHeader } from '@/components/etudiant/PageHeader'
import { getErrorMessage } from '@/lib/apiError'
import { fieldClass } from '@/lib/format'
import { annonceService, type Annonce, type AnnoncePayload, type CibleAnnonce } from '@/services/annonceService'

interface AnnonceForm {
  titre: string
  contenu: string
  datePublication: string
  dateExpiration: string
  cible: CibleAnnonce
}

const EMPTY_FORM: AnnonceForm = { titre: '', contenu: '', datePublication: '', dateExpiration: '', cible: 'TOUS' }
const CIBLE_LABEL: Record<CibleAnnonce, string> = { TOUS: 'Tous les utilisateurs', PROF: 'Enseignants', ETUDIANT: 'Étudiants' }

const toInputDate = (value: string | null | undefined) => value ? value.slice(0, 16) : ''

export function AdminAnnoncesPage() {
  const queryClient = useQueryClient()
  const annonces = useQuery({ queryKey: ['admin-annonces'], queryFn: annonceService.adminList })
  const [formOpen, setFormOpen] = useState(false)
  const [editing, setEditing] = useState<Annonce | null>(null)
  const [form, setForm] = useState<AnnonceForm>(EMPTY_FORM)
  const [error, setError] = useState<string | null>(null)
  const [notice, setNotice] = useState<string | null>(null)
  const [deleteTarget, setDeleteTarget] = useState<Annonce | null>(null)

  const save = useMutation({
    mutationFn: ({ id, payload }: { id?: number; payload: AnnoncePayload }) =>
      id ? annonceService.update(id, payload) : annonceService.create(payload),
    onSuccess: async () => {
      setError(null)
      setNotice(editing ? 'L’annonce a été modifiée.' : 'L’annonce a été enregistrée.')
      setFormOpen(false)
      setEditing(null)
      await queryClient.invalidateQueries({ queryKey: ['admin-annonces'] })
    },
    onError: (reason) => setError(getErrorMessage(reason)),
  })
  const remove = useMutation({
    mutationFn: (id: number) => annonceService.remove(id),
    onSuccess: async () => {
      setDeleteTarget(null)
      setNotice('L’annonce a été supprimée.')
      await queryClient.invalidateQueries({ queryKey: ['admin-annonces'] })
    },
    onError: (reason) => setError(getErrorMessage(reason)),
  })

  const sorted = useMemo(
    () => [...(annonces.data ?? [])].sort((a, b) => b.datePublication.localeCompare(a.datePublication)),
    [annonces.data],
  )

  const openCreate = () => {
    setEditing(null)
    setForm(EMPTY_FORM)
    setError(null)
    setFormOpen(true)
  }

  const openEdit = (annonce: Annonce) => {
    setEditing(annonce)
    setForm({
      titre: annonce.titre,
      contenu: annonce.contenu,
      datePublication: toInputDate(annonce.datePublication),
      dateExpiration: toInputDate(annonce.dateExpiration),
      cible: annonce.cible,
    })
    setError(null)
    setFormOpen(true)
  }

  const submit = (event: FormEvent) => {
    event.preventDefault()
    setError(null)
    save.mutate({
      id: editing?.id,
      payload: {
        titre: form.titre.trim(),
        contenu: form.contenu.trim(),
        datePublication: form.datePublication || null,
        dateExpiration: form.dateExpiration || null,
        cible: form.cible,
      },
    })
  }

  return (
    <div className="space-y-6">
      <PageHeader eyebrow="Administration" title="Gestion des annonces" subtitle="Publiez et ciblez les informations destinées aux enseignants et aux étudiants." />

      <div className="flex justify-end">
        <Button onClick={openCreate} leftIcon={<Plus className="h-4 w-4" />}>Nouvelle annonce</Button>
      </div>

      {error && <Alert variant="error">{error}</Alert>}
      {notice && <Alert variant="success">{notice}</Alert>}
      {annonces.isError && <Alert variant="error">{getErrorMessage(annonces.error)}</Alert>}
      {annonces.isLoading && <p className="text-sm text-text-secondary">Chargement…</p>}
      {!annonces.isLoading && sorted.length === 0 && <p className="text-sm text-text-secondary">Aucune annonce enregistrée.</p>}

      <div className="grid gap-4">
        {sorted.map((annonce) => {
          return (
            <Card key={annonce.id} className="p-5">
              <div className="flex flex-col gap-4 sm:flex-row sm:items-start sm:justify-between">
                <div className="min-w-0">
                  <div className="flex flex-wrap items-center gap-2">
                    <span className="flex h-9 w-9 items-center justify-center rounded-lg bg-brand-orange/15 text-brand-orange"><Megaphone className="h-4 w-4" /></span>
                    <h2 className="text-lg font-bold text-text-primary">{annonce.titre}</h2>
                    <span className="rounded-full border border-border px-2.5 py-1 text-[10px] uppercase tracking-[0.14em] text-text-secondary">{CIBLE_LABEL[annonce.cible] ?? annonce.cible}</span>
                  </div>
                  <p className="mt-2 text-xs text-text-secondary">
                    {annonce.auteur} · publication {new Date(annonce.datePublication).toLocaleString('fr-FR')}
                    {annonce.dateExpiration ? ` · expiration ${new Date(annonce.dateExpiration).toLocaleString('fr-FR')}` : ''}
                  </p>
                  <p className="mt-2 line-clamp-3 whitespace-pre-line text-sm text-text-secondary">{annonce.contenu}</p>
                </div>
                <div className="flex shrink-0 gap-2">
                  <Button size="sm" variant="secondary" onClick={() => openEdit(annonce)} leftIcon={<Pencil className="h-4 w-4" />}>Modifier</Button>
                  <Button size="sm" variant="danger" onClick={() => setDeleteTarget(annonce)} leftIcon={<Trash2 className="h-4 w-4" />}>Supprimer</Button>
                </div>
              </div>
            </Card>
          )
        })}
      </div>

      <Modal isOpen={formOpen} onClose={() => setFormOpen(false)} title={editing ? 'Modifier l’annonce' : 'Nouvelle annonce'} className="max-w-2xl">
        <form className="space-y-4" onSubmit={submit}>
          {error && <Alert variant="error">{error}</Alert>}
          <Input label="Titre" value={form.titre} onChange={(event) => setForm({ ...form, titre: event.target.value })} required maxLength={255} />
          <div className="grid gap-4 sm:grid-cols-3">
            <Field label="Date de publication">
              <input type="datetime-local" className={fieldClass} value={form.datePublication} onChange={(event) => setForm({ ...form, datePublication: event.target.value })} />
            </Field>
            <Field label="Date d’expiration">
              <input type="datetime-local" className={fieldClass} value={form.dateExpiration} onChange={(event) => setForm({ ...form, dateExpiration: event.target.value })} />
            </Field>
            <Field label="Destinataires">
              <select className={fieldClass} value={form.cible} onChange={(event) => setForm({ ...form, cible: event.target.value as CibleAnnonce })}>
                <option value="TOUS">Tous</option>
                <option value="PROF">Enseignants</option>
                <option value="ETUDIANT">Étudiants</option>
              </select>
            </Field>
          </div>
          <Field label="Contenu">
            <textarea className={fieldClass} rows={7} value={form.contenu} onChange={(event) => setForm({ ...form, contenu: event.target.value })} required maxLength={5000} />
          </Field>
          <div className="flex justify-end gap-3">
            <Button type="button" variant="secondary" onClick={() => setFormOpen(false)}>Annuler</Button>
            <Button type="submit" loading={save.isPending}>{editing ? 'Enregistrer' : 'Publier l’annonce'}</Button>
          </div>
        </form>
      </Modal>

      <ConfirmDialog
        open={Boolean(deleteTarget)}
        title="Supprimer cette annonce ?"
        description="L’annonce ne sera plus visible par les utilisateurs concernés."
        confirmLabel="Supprimer"
        loading={remove.isPending}
        onCancel={() => setDeleteTarget(null)}
        onConfirm={() => deleteTarget && remove.mutate(deleteTarget.id)}
      />
    </div>
  )
}
