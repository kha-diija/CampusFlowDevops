import { useState } from 'react'
import { useQuery } from '@tanstack/react-query'
import { History, RotateCcw } from 'lucide-react'
import { Alert } from '@/components/ui/alert'
import { Button } from '@/components/ui/button'
import { Card } from '@/components/ui/card'
import { Input } from '@/components/ui/input'
import { Field } from '@/components/etudiant/Field'
import { PageHeader } from '@/components/etudiant/PageHeader'
import { useDebounce } from '@/hooks/useDebounce'
import { getErrorMessage } from '@/lib/apiError'
import { fieldClass } from '@/lib/format'
import { auditService } from '@/services/auditService'

const CATEGORIES: { value: string; label: string }[] = [
  { value: '', label: 'Toutes les catégories' },
  { value: 'UTILISATEUR', label: 'Utilisateurs' },
  { value: 'SALLE', label: 'Salles' },
  { value: 'EMPLOI_DU_TEMPS', label: 'Emplois du temps' },
  { value: 'RESERVATION', label: 'Réservations' },
  { value: 'AFFECTATION_ANNUELLE', label: 'Affectations annuelles' },
  { value: 'INCIDENT', label: 'Incidents' },
  { value: 'ANNONCE', label: 'Annonces' },
  { value: 'PROFIL', label: 'Profils' },
]
const CATEGORY_LABEL: Record<string, string> = Object.fromEntries(CATEGORIES.filter((item) => item.value).map((item) => [item.value, item.label]))

export function AdminAuditPage() {
  const [categorie, setCategorie] = useState('')
  const [du, setDu] = useState('')
  const [au, setAu] = useState('')
  const [recherche, setRecherche] = useState('')
  const debouncedSearch = useDebounce(recherche)
  const entry = useQuery({
    queryKey: ['admin-audit', categorie, du, au, debouncedSearch],
    queryFn: () => auditService.list({
      categorie: categorie || undefined,
      du: du || undefined,
      au: au || undefined,
      recherche: debouncedSearch || undefined,
    }),
  })

  const reset = () => {
    setCategorie('')
    setDu('')
    setAu('')
    setRecherche('')
  }

  return (
    <div className="space-y-6">
      <PageHeader eyebrow="Administration" title="Historique et traçabilité" subtitle="Consultez les opérations importantes et leurs anciennes/nouvelles valeurs." />

      <Card className="p-4">
        <div className="grid gap-4 md:grid-cols-2 xl:grid-cols-5">
          <Field label="Catégorie">
            <select className={fieldClass} value={categorie} onChange={(event) => setCategorie(event.target.value)}>
              {CATEGORIES.map((item) => <option key={item.value} value={item.value}>{item.label}</option>)}
            </select>
          </Field>
          <Field label="Du"><input type="date" className={fieldClass} value={du} onChange={(event) => setDu(event.target.value)} /></Field>
          <Field label="Au"><input type="date" className={fieldClass} value={au} onChange={(event) => setAu(event.target.value)} /></Field>
          <Field label="Recherche">
            <Input placeholder="Action, utilisateur, valeur…" value={recherche} onChange={(event) => setRecherche(event.target.value)} />
          </Field>
          <div className="flex items-end">
            <Button type="button" variant="secondary" onClick={reset} leftIcon={<RotateCcw className="h-4 w-4" />}>Réinitialiser</Button>
          </div>
        </div>
      </Card>

      {entry.isError && <Alert variant="error">{getErrorMessage(entry.error)}</Alert>}
      {entry.isLoading && <p className="text-sm text-text-secondary">Chargement…</p>}
      {!entry.isLoading && entry.data?.length === 0 && <p className="text-sm text-text-secondary">Aucune opération ne correspond aux filtres.</p>}

      <div className="space-y-3">
        {entry.data?.map((item) => (
          <Card key={item.id} className="p-5">
            <div className="flex flex-col gap-3 lg:flex-row lg:items-start lg:justify-between">
              <div className="min-w-0">
                <div className="flex flex-wrap items-center gap-2">
                  <span className="flex h-9 w-9 items-center justify-center rounded-lg bg-brand-orange/15 text-brand-orange"><History className="h-4 w-4" /></span>
                  <h2 className="font-bold text-text-primary">{item.action.replaceAll('_', ' ').toLowerCase()}</h2>
                  <span className="rounded-full border border-border px-2.5 py-1 text-[10px] uppercase tracking-[0.14em] text-text-secondary">
                    {CATEGORY_LABEL[item.categorie] ?? item.categorie}
                  </span>
                </div>
                <p className="mt-2 text-xs text-text-secondary">
                  {item.utilisateur} ({item.utilisateurEmail}) · {new Date(item.dateAction).toLocaleString('fr-FR')}
                </p>
              </div>
              <span className="shrink-0 text-xs text-text-muted">#{item.id}</span>
            </div>
            {(item.ancienneValeur || item.nouvelleValeur) && (
              <div className="mt-4 grid gap-3 border-t border-border pt-4 md:grid-cols-2">
                <div className="rounded-xl border border-border bg-bg-surfaceAlt p-3">
                  <p className="mb-1 text-[10px] uppercase tracking-[0.16em] text-text-secondary">Ancienne valeur</p>
                  <p className="whitespace-pre-wrap break-words text-xs text-text-secondary">{item.ancienneValeur ?? '—'}</p>
                </div>
                <div className="rounded-xl border border-border bg-bg-surfaceAlt p-3">
                  <p className="mb-1 text-[10px] uppercase tracking-[0.16em] text-text-secondary">Nouvelle valeur</p>
                  <p className="whitespace-pre-wrap break-words text-xs text-text-secondary">{item.nouvelleValeur ?? '—'}</p>
                </div>
              </div>
            )}
          </Card>
        ))}
      </div>
    </div>
  )
}
