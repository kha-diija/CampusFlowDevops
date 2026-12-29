import { useEffect, useMemo, useState } from 'react'
import { CalendarDays, Download, Eye, Plus, Upload } from 'lucide-react'
import { Alert } from '@/components/ui/alert'
import { Badge } from '@/components/ui/badge'
import { Button } from '@/components/ui/button'
import { Card } from '@/components/ui/card'
import { ConfirmDialog } from '@/components/ui/confirm-dialog'
import { Modal } from '@/components/ui/modal'
import { Select } from '@/components/ui/select'
import { Skeleton } from '@/components/ui/skeleton'
import { Table } from '@/components/ui/table'
import {
  emploiDuTempsService,
  type AnneeUniversitaire,
  type CoursProgramme,
  type CsvValidationReport,
  type EmploiDuTemps,
} from '@/services/emploiDuTempsService'

export function AdminEmploisDuTempsPage() {
  const [imports, setImports] = useState<EmploiDuTemps[]>([])
  const [annees, setAnnees] = useState<AnneeUniversitaire[]>([])
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState<string | null>(null)
  const [success, setSuccess] = useState<string | null>(null)
  const [importOpen, setImportOpen] = useState(false)
  const [anneeId, setAnneeId] = useState('')
  const [file, setFile] = useState<File | null>(null)
  const [csvContent, setCsvContent] = useState('')
  const [validating, setValidating] = useState(false)
  const [confirmOpen, setConfirmOpen] = useState(false)
  const [report, setReport] = useState<CsvValidationReport | null>(null)
  const [details, setDetails] = useState<EmploiDuTemps | null>(null)
  const [cours, setCours] = useState<CoursProgramme[]>([])
  const [coursLoading, setCoursLoading] = useState(false)

  const loadData = async () => {
    setLoading(true)
    setError(null)
    try {
      const [importsData, anneesData] = await Promise.all([
        emploiDuTempsService.list(),
        emploiDuTempsService.listAnnees(),
      ])
      setImports(importsData)
      setAnnees(anneesData)
    } catch {
      setError('Impossible de charger les emplois du temps.')
    } finally {
      setLoading(false)
    }
  }

  useEffect(() => {
    // Existing initial-load pattern; state updates happen asynchronously after the request resolves.
    // eslint-disable-next-line react-hooks/set-state-in-effect
    void loadData()
  }, [])

  const stats = useMemo(() => {
    const active = imports.length > 0
      ? imports.reduce((latest, item) => item.version > latest.version ? item : latest, imports[0])
      : null
    return {
      totalImports: imports.length,
      activeYear: active?.anneeUniversitaire ?? '—',
      activeVersion: active?.version ?? 0,
      lastImport: active?.dateImportation
        ? new Date(active.dateImportation).toLocaleString('fr-FR')
        : '—',
      totalCours: imports.reduce((sum, item) => sum + item.nombreCours, 0),
    }
  }, [imports])

  const openImport = () => {
    setAnneeId(annees.length ? String(annees[0].id) : '')
    setFile(null)
    setCsvContent('')
    setReport(null)
    setSuccess(null)
    setImportOpen(true)
  }

  const onFileChange = async (selected: File | null) => {
    setFile(selected)
    setReport(null)
    if (!selected) {
      setCsvContent('')
      return
    }
    setCsvContent(await selected.text())
  }

  const validate = async () => {
    const input = document.querySelector<HTMLInputElement>('input[type="file"]')
    const selectedFile = input?.files?.[0] ?? file

    if (!selectedFile || !anneeId) {
      setError('Sélectionnez une année universitaire et un fichier CSV.')
      return
    }

    setValidating(true)
    setError(null)
    setSuccess(null)
    try {
      const result = await emploiDuTempsService.validate(Number(anneeId), selectedFile)
      setReport(result)
    } catch {
      setError('Le fichier n’a pas pu être validé.')
    } finally {
      setValidating(false)
    }
  }

  const confirmImport = async () => {
    if (!anneeId || !csvContent) return
    setValidating(true)
    setError(null)
    try {
      await emploiDuTempsService.confirm(Number(anneeId), csvContent)
      setConfirmOpen(false)
      setImportOpen(false)
      setReport(null)
      setSuccess('L’emploi du temps a été importé avec succès.')
      await loadData()
    } catch {
      setError('L’importation a été refusée par le serveur.')
    } finally {
      setValidating(false)
    }
  }

  const openDetails = async (emploi: EmploiDuTemps) => {
    setDetails(emploi)
    setCoursLoading(true)
    try {
      setCours(await emploiDuTempsService.listCours(emploi.id))
    } catch {
      setCours([])
      setError('Impossible de charger les cours programmés.')
    } finally {
      setCoursLoading(false)
    }
  }

  const downloadExample = () => {
    const content = 'classe,professeur,matiere,salle,jour,heureDebut,heureFin\nGI2,G2B,Algorithmique,Salle 101,LUNDI,08:00,10:00\n'
    const url = URL.createObjectURL(new Blob([content], { type: 'text/csv;charset=utf-8' }))
    const link = document.createElement('a')
    link.href = url
    link.download = 'exemple-emploi-du-temps.csv'
    link.click()
    URL.revokeObjectURL(url)
  }

  const rows = imports.map((emploi) => [
    <span key="id" className="font-semibold">#{emploi.id}</span>,
    emploi.anneeUniversitaire,
    <Badge key="version" variant="neutral">v{emploi.version}</Badge>,
    emploi.dateImportation ? new Date(emploi.dateImportation).toLocaleString('fr-FR') : '—',
    String(emploi.nombreCours),
    <Button key="detail" size="sm" variant="ghost" onClick={() => void openDetails(emploi)} aria-label="Consulter"><Eye className="h-4 w-4" /></Button>,
  ])

  return (
    <div className="space-y-6">
      <div className="flex flex-col gap-4 sm:flex-row sm:items-end sm:justify-between">
        <div>
          <p className="text-[10px] font-medium uppercase tracking-[0.2em] text-text-secondary">Administration</p>
          <h2 className="mt-2 text-2xl font-extrabold text-text-primary">Gestion des emplois du temps</h2>
          <p className="mt-1 text-sm text-text-secondary">Importez, validez et consultez les versions officielles.</p>
        </div>
        <Button onClick={openImport} leftIcon={<Plus className="h-4 w-4" />}>Importer un emploi du temps</Button>
      </div>

      {error && <Alert variant="error">{error}</Alert>}
      {success && <Alert variant="success">{success}</Alert>}

      {loading ? (
        <div className="grid gap-4 sm:grid-cols-2 xl:grid-cols-5">{Array.from({ length: 5 }).map((_, index) => <Skeleton key={index} className="h-24 rounded-2xl" />)}</div>
      ) : (
        <div className="grid gap-4 sm:grid-cols-2 xl:grid-cols-5">
          <Card className="p-4"><p className="text-2xl font-bold">{stats.totalImports}</p><p className="text-xs text-text-secondary">Importations</p></Card>
          <Card className="p-4"><p className="text-sm font-bold">{stats.activeYear}</p><p className="mt-1 text-xs text-text-secondary">Année active</p></Card>
          <Card className="p-4"><p className="text-2xl font-bold">v{stats.activeVersion}</p><p className="text-xs text-text-secondary">Version active</p></Card>
          <Card className="p-4"><p className="text-sm font-bold">{stats.lastImport}</p><p className="mt-1 text-xs text-text-secondary">Dernier import</p></Card>
          <Card className="p-4"><p className="text-2xl font-bold">{stats.totalCours}</p><p className="text-xs text-text-secondary">Cours programmés</p></Card>
        </div>
      )}

      <Card className="p-4">
        {loading ? <Skeleton className="h-72 rounded-2xl" /> : imports.length === 0 ? (
          <div className="p-8 text-center text-sm text-text-secondary">Aucun emploi du temps importé.</div>
        ) : <Table headers={['Identifiant', 'Année', 'Version', 'Date d’importation', 'Cours', 'Actions']} rows={rows} />}
      </Card>

      <Modal isOpen={importOpen} onClose={() => setImportOpen(false)} title="Importer un emploi du temps" className="max-w-5xl max-h-[92vh] overflow-y-auto">
        <form onSubmit={validate} className="space-y-4">
          <Select label="Année universitaire" value={anneeId} onChange={(event) => setAnneeId(event.target.value)}>
            {annees.map((annee) => <option key={annee.id} value={annee.id}>{annee.libelle}</option>)}
          </Select>

          <div className="flex flex-col gap-3 rounded-2xl border border-border p-4 sm:flex-row sm:items-center sm:justify-between">
            <div><p className="text-sm font-semibold text-text-primary">Fichier CSV</p><p className="text-xs text-text-secondary">Format : classe,professeur,matiere,salle,jour,heureDebut,heureFin</p></div>
            <Button type="button" variant="secondary" size="sm" onClick={downloadExample} leftIcon={<Download className="h-4 w-4" />}>Télécharger l’exemple</Button>
          </div>

          <label className="flex cursor-pointer flex-col items-center rounded-2xl border border-dashed border-border p-6 text-center hover:bg-bg-surfaceAlt">
            <Upload className="h-6 w-6 text-brand-orange" />
            <span className="mt-2 text-sm text-text-primary">{file ? file.name : 'Sélectionner un fichier CSV'}</span>
            <input type="file" accept=".csv,text/csv" className="hidden" onChange={(event) => void onFileChange(event.target.files?.[0] ?? null)} />
          </label>

          {report && (
            <div className="space-y-4">
              <div className="grid gap-3 sm:grid-cols-4">
                <Card className="p-3"><p className="text-xl font-bold">{report.totalLines}</p><p className="text-xs text-text-secondary">Lignes</p></Card>
                <Card className="p-3"><p className="text-xl font-bold text-success">{report.validLines}</p><p className="text-xs text-text-secondary">Valides</p></Card>
                <Card className="p-3"><p className="text-xl font-bold text-error">{report.invalidLines}</p><p className="text-xs text-text-secondary">Invalides</p></Card>
                <Card className="p-3"><p className="text-xl font-bold text-warning">{report.conflictCount}</p><p className="text-xs text-text-secondary">Conflits</p></Card>
              </div>

              {report.errors.length > 0 && (
                <div className="max-h-64 space-y-2 overflow-y-auto pr-2">
                  {report.errors.map((item, index) => (
                    <div key={`${item.line}-${index}`} className="rounded-xl border border-error/30 bg-error/5 p-3 text-sm"><strong>Ligne {item.line}</strong> — {item.column} : {item.message}{item.value ? ` (valeur : ${item.value})` : ''}</div>
                  ))}
                </div>
              )}

              {report.preview.length > 0 && (
                <div className="overflow-x-auto rounded-2xl border border-border">
                  <Table headers={['Ligne', 'Classe', 'Professeur', 'Matière', 'Salle', 'Jour', 'Horaire']} rows={report.preview.map((course) => [
                    String(course.line), course.classe, course.enseignant, course.matiere, course.salle, course.jour, `${course.heureDebut}-${course.heureFin}`,
                  ])} />
                </div>
              )}
            </div>
          )}

          <div className="flex justify-end gap-3">
            <Button type="button" variant="secondary" onClick={() => setImportOpen(false)}>Fermer</Button>
            <Button type="button" loading={validating} leftIcon={<CalendarDays className="h-4 w-4" />} onClick={() => void validate()}>Analyser le CSV</Button>
            {report && report.errors.length === 0 && report.validLines > 0 && (
              <Button type="button" onClick={() => setConfirmOpen(true)}>Confirmer l’import</Button>
            )}
          </div>
        </form>
      </Modal>

      <Modal isOpen={Boolean(details)} onClose={() => setDetails(null)} title="Cours de l’emploi du temps" className="max-w-5xl">
        {coursLoading ? <Skeleton className="h-64 rounded-2xl" /> : cours.length === 0 ? (
          <p className="text-sm text-text-secondary">Aucun cours programmé.</p>
        ) : <Table headers={['Jour', 'Début', 'Fin', 'Matière', 'Salle', 'Enseignant', 'Classe']} rows={cours.map((course) => [
          course.jour, course.heureDebut, course.heureFin, course.matiere, course.salle, course.enseignant, course.classe,
        ])} />}
      </Modal>

      <ConfirmDialog open={confirmOpen} title="Confirmer l’importation ?" description="Les cours seront enregistrés définitivement et une nouvelle version sera créée. Les anciennes versions seront conservées." confirmLabel="Importer" loading={validating} onCancel={() => setConfirmOpen(false)} onConfirm={confirmImport} />
    </div>
  )
}
