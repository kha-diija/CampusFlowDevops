// src/pages/ProfilPage.tsx
import { useState, type FormEvent } from 'react'
import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query'
import { useNavigate } from 'react-router-dom'
import { KeyRound, Save, UserRound } from 'lucide-react'
import { Alert } from '@/components/ui/alert'
import { Avatar } from '@/components/ui/avatar'
import { Button } from '@/components/ui/button'
import { Card } from '@/components/ui/card'
import { Input } from '@/components/ui/input'
import { Modal } from '@/components/ui/modal'
import { PageHeader } from '@/components/etudiant/PageHeader'
import { useAuth } from '@/hooks/useAuth'
import { getErrorMessage } from '@/lib/apiError'
import { ROLE_LABEL } from '@/lib/format'
import { profilService, type ProfilUpdatePayload } from '@/services/profilService'

export function ProfilPage() {
  const queryClient = useQueryClient()
  const navigate = useNavigate()
  const { logout, refreshUser } = useAuth()
  const profile = useQuery({ queryKey: ['profil'], queryFn: profilService.get })
  const [form, setForm] = useState<ProfilUpdatePayload | null>(null)
  const [notice, setNotice] = useState<string | null>(null)
  const [error, setError] = useState<string | null>(null)
  const [passwordOpen, setPasswordOpen] = useState(false)
  const [currentPassword, setCurrentPassword] = useState('')
  const [newPassword, setNewPassword] = useState('')
  const [confirmPassword, setConfirmPassword] = useState('')

  const currentForm: ProfilUpdatePayload | null = form ?? (profile.data ? {
    nom: profile.data.nom,
    prenom: profile.data.prenom,
    email: profile.data.email,
  } : null)

  const update = useMutation({
    mutationFn: (payload: ProfilUpdatePayload) => profilService.update(payload),
    onSuccess: async (updated) => {
      setError(null)
      setNotice('Vos informations ont été enregistrées.')
      const emailChanged = profile.data?.email && profile.data.email !== updated.email
      await queryClient.invalidateQueries({ queryKey: ['profil'] })
      if (emailChanged) {
        setNotice('Votre adresse e-mail a été modifiée. Reconnexion nécessaire…')
        window.setTimeout(() => {
          logout()
          navigate('/login?emailChanged=1', { replace: true })
        }, 1200)
        return
      }
      setForm({ nom: updated.nom, prenom: updated.prenom, email: updated.email })
      await refreshUser()
    },
    onError: (reason) => setError(getErrorMessage(reason)),
  })

  const changePassword = useMutation({
    mutationFn: () => profilService.changePassword({
      currentPassword,
      newPassword,
    }),
    onSuccess: () => {
      setPasswordOpen(false)
      setCurrentPassword('')
      setNewPassword('')
      setConfirmPassword('')
      setError(null)
      setNotice('Votre mot de passe a été modifié.')
    },
    onError: (reason) => setError(getErrorMessage(reason)),
  })

  const submit = (event: FormEvent) => {
    event.preventDefault()
    if (!currentForm || !currentForm.nom.trim() || !currentForm.prenom.trim() || !currentForm.email.trim()) {
      setError('Les champs nom, prénom et e-mail sont obligatoires.')
      return
    }
    setNotice(null)
    update.mutate(currentForm)
  }

  const submitPassword = (event: FormEvent) => {
    event.preventDefault()
    if (newPassword.length < 8) {
      setError('Le nouveau mot de passe doit contenir au moins 8 caractères.')
      return
    }
    if (newPassword !== confirmPassword) {
      setError('Les deux mots de passe ne correspondent pas.')
      return
    }
    setError(null)
    changePassword.mutate()
  }

  return (
    <div className="space-y-6">
      <PageHeader eyebrow="Mon espace" title="Mon compte" subtitle="Consultez et mettez à jour vos informations personnelles." />

      {error && <Alert variant="error">{error}</Alert>}
      {notice && <Alert variant="success">{notice}</Alert>}
      {profile.isError && <Alert variant="error">{getErrorMessage(profile.error)}</Alert>}
      {profile.isLoading && <p className="text-sm text-text-secondary">Chargement…</p>}

      {profile.data && (
        <div className="grid gap-6 xl:grid-cols-[1.4fr_1fr]">
          <Card className="p-6">
            <div className="mb-5 flex items-center gap-4">
              <Avatar name={`${profile.data.prenom} ${profile.data.nom}`} />
              <div>
                <p className="text-lg font-bold text-text-primary">{profile.data.prenom} {profile.data.nom}</p>
                <p className="text-sm text-text-secondary">{ROLE_LABEL[profile.data.role] ?? profile.data.role}</p>
              </div>
            </div>
            <form className="space-y-4" onSubmit={submit}>
              <div className="grid gap-4 sm:grid-cols-2">
                <Input label="Prénom" value={currentForm!.prenom} onChange={(event) => setForm({ ...currentForm!, prenom: event.target.value })} required />
                <Input label="Nom" value={currentForm!.nom} onChange={(event) => setForm({ ...currentForm!, nom: event.target.value })} required />
              </div>
              <Input label="Adresse e-mail" type="email" value={currentForm!.email} onChange={(event) => setForm({ ...currentForm!, email: event.target.value })} required />
              <p className="text-xs text-text-secondary">
                Une modification de l’adresse e-mail nécessite une nouvelle connexion.
              </p>
              <div className="flex flex-wrap gap-3">
                <Button type="submit" loading={update.isPending} leftIcon={<Save className="h-4 w-4" />}>Enregistrer</Button>
                <Button type="button" variant="secondary" leftIcon={<KeyRound className="h-4 w-4" />} onClick={() => { setError(null); setPasswordOpen(true) }}>
                  Modifier le mot de passe
                </Button>
              </div>
            </form>
          </Card>

          <Card className="h-fit p-6">
            <div className="mb-4 flex items-center gap-2">
              <UserRound className="h-5 w-5 text-brand-orange" />
              <h2 className="text-lg font-bold text-text-primary">Informations du compte</h2>
            </div>
            <dl>
              {[
                ['Rôle', ROLE_LABEL[profile.data.role] ?? profile.data.role],
                ['Statut du compte', profile.data.actif ? 'Actif' : 'Inactif'],
                ...(profile.data.matricule ? [['Matricule', profile.data.matricule]] : []),
                ...(profile.data.cne ? [['CNE', profile.data.cne]] : []),
                ...(profile.data.role === 'ETUDIANT'
                  ? [['Type de responsable', profile.data.responsableClasse ? 'Responsable de classe' : 'Responsable de club']]
                  : []),
              ].map(([label, value]) => (
                <div key={label} className="flex justify-between gap-4 border-t border-border py-3 text-sm first:border-t-0">
                  <dt className="text-text-secondary">{label}</dt>
                  <dd className="font-medium text-text-primary">{value}</dd>
                </div>
              ))}
            </dl>
            {profile.data.classes.length > 0 && (
              <div className="mt-4 border-t border-border pt-4">
                <p className="mb-2 text-xs uppercase tracking-[0.16em] text-text-secondary">Classes</p>
                <div className="flex flex-wrap gap-2">
                  {profile.data.classes.map((classe) => (
                    <span key={classe.id} className="rounded-full border border-border px-3 py-1 text-xs text-text-primary">
                      {classe.nom} · {classe.filiere}
                    </span>
                  ))}
                </div>
              </div>
            )}
          </Card>
        </div>
      )}

      <Modal isOpen={passwordOpen} onClose={() => setPasswordOpen(false)} title="Modifier le mot de passe">
        <form className="space-y-4" onSubmit={submitPassword}>
          {error && <Alert variant="error">{error}</Alert>}
          <Input label="Mot de passe actuel" type="password" value={currentPassword} onChange={(event) => setCurrentPassword(event.target.value)} required />
          <Input label="Nouveau mot de passe" type="password" value={newPassword} onChange={(event) => setNewPassword(event.target.value)} required minLength={8} />
          <Input label="Confirmer le nouveau mot de passe" type="password" value={confirmPassword} onChange={(event) => setConfirmPassword(event.target.value)} required minLength={8} />
          <div className="flex justify-end gap-3 pt-2">
            <Button type="button" variant="secondary" onClick={() => setPasswordOpen(false)}>Annuler</Button>
            <Button type="submit" loading={changePassword.isPending}>Enregistrer</Button>
          </div>
        </form>
      </Modal>
    </div>
  )
}
