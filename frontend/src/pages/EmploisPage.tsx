import { useMemo, useState } from 'react'
import { useQuery } from '@tanstack/react-query'
import { CalendarDays, Clock, MapPin } from 'lucide-react'
import { Alert } from '@/components/ui/alert'
import { Card } from '@/components/ui/card'
import { Field } from '@/components/etudiant/Field'
import { PageHeader } from '@/components/etudiant/PageHeader'
import { getErrorMessage } from '@/lib/apiError'
import { fieldClass } from '@/lib/format'
import { emploiService, type CoursProgramme } from '@/services/emploiService'

const DAYS = ['LUNDI', 'MARDI', 'MERCREDI', 'JEUDI', 'VENDREDI', 'SAMEDI', 'DIMANCHE']
const DAY_LABEL: Record<string, string> = {
  LUNDI: 'Lundi', MARDI: 'Mardi', MERCREDI: 'Mercredi', JEUDI: 'Jeudi',
  VENDREDI: 'Vendredi', SAMEDI: 'Samedi', DIMANCHE: 'Dimanche',
}

export function EmploisPage() {
  const [anneeId, setAnneeId] = useState('')
  const annees = useQuery({ queryKey: ['annees-universitaires'], queryFn: emploiService.annees })
  const cours = useQuery({
    queryKey: ['emploi-mes-cours', anneeId],
    queryFn: () => emploiService.mesCours(anneeId ? Number(anneeId) : undefined),
  })

  const grouped = useMemo(() => {
    const result: Record<string, CoursProgramme[]> = {}
    for (const item of cours.data ?? []) {
      result[item.jour] = [...(result[item.jour] ?? []), item]
    }
    for (const day of Object.keys(result)) {
      result[day].sort((a, b) => a.heureDebut.localeCompare(b.heureDebut))
    }
    return result
  }, [cours.data])

  const hasCourses = (cours.data?.length ?? 0) > 0

  return (
    <div className="space-y-6">
      <PageHeader eyebrow="Planification" title="Emploi du temps" subtitle="Cours officiels qui vous concernent pour l’année universitaire sélectionnée." />

      <div className="max-w-md">
        <Field label="Année universitaire">
          <select className={fieldClass} value={anneeId} onChange={(event) => setAnneeId(event.target.value)}>
            <option value="">Année en cours</option>
            {annees.data?.map((annee) => <option key={annee.id} value={annee.id}>{annee.libelle}</option>)}
          </select>
        </Field>
      </div>

      {cours.isError && <Alert variant="error">{getErrorMessage(cours.error)}</Alert>}
      {cours.isLoading && <p className="text-sm text-text-secondary">Chargement…</p>}
      {!cours.isLoading && !hasCourses && (
        <Card className="p-8 text-center">
          <CalendarDays className="mx-auto h-8 w-8 text-text-muted" />
          <p className="mt-3 text-sm text-text-secondary">Aucun cours programmé pour votre profil.</p>
        </Card>
      )}

      <div className="grid gap-4 xl:grid-cols-2">
        {DAYS.filter((day) => grouped[day]?.length).map((day) => {
          const items = grouped[day] ?? []
          return (
          <Card key={day} className="p-5">
            <div className="mb-3 flex items-center justify-between">
              <h2 className="text-lg font-bold text-text-primary">{DAY_LABEL[day]}</h2>
              <span className="text-xs text-text-secondary">{items.length} cours</span>
            </div>
            <div className="space-y-3">
              {items.map((item) => (
                <article key={item.id} className="rounded-xl border border-border bg-bg-surfaceAlt p-3">
                  <div className="flex flex-wrap items-start justify-between gap-2">
                    <h3 className="font-semibold text-text-primary">{item.matiere}</h3>
                    <span className="inline-flex items-center gap-1 text-xs text-brand-orange"><Clock className="h-3 w-3" />{item.heureDebut}–{item.heureFin}</span>
                  </div>
                  <p className="mt-2 text-sm text-text-secondary">{item.classe} · {item.enseignant}</p>
                  <p className="mt-1 inline-flex items-center gap-1 text-xs text-text-secondary"><MapPin className="h-3 w-3" />{item.salle}</p>
                </article>
              ))}
            </div>
          </Card>
          )
        })}
      </div>
    </div>
  )
}
