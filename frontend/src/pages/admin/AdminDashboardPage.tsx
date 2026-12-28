import { useEffect, useState } from 'react'
import { Link } from 'react-router-dom'
import {
  CalendarClock,
  CalendarCheck,
  LayoutDashboard,
  ShieldAlert,
  Users,
  Building2,
} from 'lucide-react'
import { Card } from '@/components/ui/card'
import { Skeleton } from '@/components/ui/skeleton'
import { Alert } from '@/components/ui/alert'
import { adminService, type AdminDashboardStats } from '@/services/adminService'

interface StatCardProps {
  title: string
  value: number
  icon: typeof Users
  accent?: boolean
}

function StatCard({ title, value, icon: Icon, accent = false }: StatCardProps) {
  return (
    <Card className="p-5">
      <div className="flex items-start justify-between gap-4">
        <div>
          <p className="text-sm text-text-secondary">{title}</p>
          <p className="mt-2 text-3xl font-extrabold text-text-primary">{value}</p>
        </div>
        <div className={`flex h-11 w-11 items-center justify-center rounded-xl ${accent ? 'bg-brand-orange/15 text-brand-orange' : 'border border-border bg-bg-surfaceAlt text-text-secondary'}`}>
          <Icon className="h-5 w-5" />
        </div>
      </div>
    </Card>
  )
}

export function AdminDashboardPage() {
  const [stats, setStats] = useState<AdminDashboardStats | null>(null)
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState<string | null>(null)

  const loadStats = async () => {
    setLoading(true)
    setError(null)
    try {
      setStats(await adminService.getDashboardStats())
    } catch {
      setError('Impossible de récupérer les statistiques du tableau de bord.')
    } finally {
      setLoading(false)
    }
  }

  useEffect(() => {
    // Existing initial-load pattern; state updates happen asynchronously after the request resolves.
    // eslint-disable-next-line react-hooks/set-state-in-effect
    void loadStats()
  }, [])

  return (
    <div className="space-y-6">
      <div>
        <p className="text-[10px] font-medium uppercase tracking-[0.2em] text-text-secondary">Administration</p>
        <h2 className="mt-2 text-2xl font-extrabold text-text-primary">Tableau de bord</h2>
      </div>

      {error && <Alert variant="error">{error}</Alert>}

      {loading ? (
        <div className="grid gap-4 sm:grid-cols-2 xl:grid-cols-3">
          {Array.from({ length: 6 }).map((_, index) => <Skeleton key={index} className="h-28 rounded-2xl" />)}
        </div>
      ) : stats ? (
        <>
          <div className="grid gap-4 sm:grid-cols-2 xl:grid-cols-3">
            <StatCard title="Utilisateurs totaux" value={stats.totalUtilisateurs} icon={Users} accent />
            <StatCard title="Salles totales" value={stats.totalSalles} icon={Building2} />
            <StatCard title="Salles disponibles" value={stats.sallesDisponibles} icon={LayoutDashboard} />
            <StatCard title="Réservations en attente" value={stats.reservationsEnAttente} icon={CalendarClock} />
            <StatCard title="Réservations acceptées" value={stats.reservationsAcceptees} icon={CalendarCheck} />
            <StatCard title="Incidents non résolus" value={stats.incidentsNonResolus} icon={ShieldAlert} />
          </div>

          <div className="grid gap-4 lg:grid-cols-2">
            <Card className="p-5">
              <h3 className="text-lg font-bold text-text-primary">Répartition des utilisateurs</h3>
              <div className="mt-5 grid grid-cols-3 gap-3">
                <div className="rounded-xl border border-border p-4 text-center"><p className="text-2xl font-bold">{stats.administrateurs}</p><p className="mt-1 text-xs text-text-secondary">Administrateurs</p></div>
                <div className="rounded-xl border border-border p-4 text-center"><p className="text-2xl font-bold">{stats.enseignants}</p><p className="mt-1 text-xs text-text-secondary">Enseignants</p></div>
                <div className="rounded-xl border border-border p-4 text-center"><p className="text-2xl font-bold">{stats.etudiants}</p><p className="mt-1 text-xs text-text-secondary">Étudiants</p></div>
              </div>
            </Card>

            <Card className="p-5">
              <h3 className="text-lg font-bold text-text-primary">Accès rapides</h3>
              <div className="mt-5 grid gap-2 text-sm">
                <Link to="/admin/reservations" className="rounded-xl border border-border px-3 py-2.5 font-medium text-text-primary transition-colors hover:border-brand-orange/50 hover:bg-bg-surfaceAlt">Traiter les demandes de réservation</Link>
                <Link to="/admin/annonces" className="rounded-xl border border-border px-3 py-2.5 font-medium text-text-primary transition-colors hover:border-brand-orange/50 hover:bg-bg-surfaceAlt">Publier une annonce</Link>
                <Link to="/admin/audit" className="rounded-xl border border-border px-3 py-2.5 font-medium text-text-primary transition-colors hover:border-brand-orange/50 hover:bg-bg-surfaceAlt">Consulter l’historique et l’audit</Link>
              </div>
            </Card>
          </div>
        </>
      ) : null}
    </div>
  )
}
