import { useState } from 'react'
import { useQuery } from '@tanstack/react-query'
import { Megaphone, Search } from 'lucide-react'
import { Alert } from '@/components/ui/alert'
import { Card } from '@/components/ui/card'
import { Input } from '@/components/ui/input'
import { PageHeader } from '@/components/etudiant/PageHeader'
import { useDebounce } from '@/hooks/useDebounce'
import { getErrorMessage } from '@/lib/apiError'
import { annonceService } from '@/services/annonceService'

export function AnnoncesPage() {
  const [recherche, setRecherche] = useState('')
  const query = useDebounce(recherche)
  const annonces = useQuery({ queryKey: ['annonces', query], queryFn: () => annonceService.list(query) })

  return (
    <div className="space-y-6">
      <PageHeader eyebrow="Actualités" title="Annonces" subtitle="Consultez les informations publiées par l’administration." />

      <div className="max-w-xl">
        <Input
          label="Rechercher une annonce"
          placeholder="Titre ou contenu…"
          value={recherche}
          onChange={(event) => setRecherche(event.target.value)}
          icon={<Search className="h-4 w-4" />}
        />
      </div>

      {annonces.isError && <Alert variant="error">{getErrorMessage(annonces.error)}</Alert>}
      {annonces.isLoading && <p className="text-sm text-text-secondary">Chargement…</p>}
      {!annonces.isLoading && annonces.data?.length === 0 && (
        <p className="text-sm text-text-secondary">Aucune annonce publiée pour le moment.</p>
      )}

      <div className="grid gap-4">
        {annonces.data?.map((annonce) => (
          <Card key={annonce.id} className="p-5">
            <div className="flex items-start gap-4">
              <span className="flex h-10 w-10 shrink-0 items-center justify-center rounded-xl bg-brand-orange/15 text-brand-orange">
                <Megaphone className="h-5 w-5" />
              </span>
              <div className="min-w-0 flex-1">
                <div className="flex flex-wrap items-center gap-2">
                  <h2 className="text-lg font-bold text-text-primary">{annonce.titre}</h2>
                  {annonce.cible !== 'TOUS' && (
                    <span className="rounded-full border border-border px-2.5 py-1 text-[10px] uppercase tracking-[0.14em] text-text-secondary">
                      {annonce.cible === 'PROF' ? 'Enseignants' : 'Étudiants'}
                    </span>
                  )}
                </div>
                <p className="mt-1 text-xs text-text-secondary">
                  {annonce.auteur} · {new Date(annonce.datePublication).toLocaleString('fr-FR')}
                  {annonce.dateExpiration ? ` · valable jusqu’au ${new Date(annonce.dateExpiration).toLocaleString('fr-FR')}` : ''}
                </p>
                <p className="mt-3 whitespace-pre-line text-sm leading-relaxed text-text-secondary">{annonce.contenu}</p>
              </div>
            </div>
          </Card>
        ))}
      </div>
    </div>
  )
}
