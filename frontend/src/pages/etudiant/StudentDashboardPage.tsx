import { useQuery } from '@tanstack/react-query'
import { Link } from 'react-router-dom'
import { Bell, CalendarCheck, CalendarClock, CalendarX, CircleX, Plus } from 'lucide-react'
import { Alert } from '@/components/ui/alert'
import { Spinner } from '@/components/ui/spinner'
import { useAuth } from '@/hooks/useAuth'
import { annonceService } from '@/services/annonceService'
import { dashboardService } from '@/services/dashboardService'
import { reservationService } from '@/services/reservationService'
import { getErrorMessage } from '@/lib/apiError'

const STATUS_LABEL: Record<string, string> = {
  EN_ATTENTE: 'En attente',
  ACCEPTEE: 'Acceptée',
  REFUSEE: 'Refusée',
  ANNULEE: 'Annulée',
  TERMINEE: 'Terminée',
}

export function StudentDashboardPage() {
  const { user, token, isAuthenticated } = useAuth()
  const dashboard = useQuery({
    queryKey: ['dashboard-etudiant', user?.id],
    queryFn: () => dashboardService.etudiant(token as string),
    enabled: isAuthenticated && Boolean(token) && user?.role === 'ETUDIANT',
  })
  const reservations = useQuery({ queryKey: ['reservations', 'mes'], queryFn: reservationService.mes })
  const annonces = useQuery({ queryKey: ['annonces', 'dashboard'], queryFn: () => annonceService.list() })

  const upcoming = (reservations.data ?? [])
    .filter((reservation) => reservation.statut === 'ACCEPTEE' || reservation.statut === 'EN_ATTENTE')
    .slice(0, 5)

  const stats = dashboard.data && [
    { label: 'En attente', value: dashboard.data.reservationsEnAttente, icon: CalendarClock, to: '/reservations' },
    { label: 'Acceptées', value: dashboard.data.reservationsAcceptees, icon: CalendarCheck, to: '/reservations' },
    { label: 'Refusées', value: dashboard.data.reservationsRefusees, icon: CircleX, to: '/reservations' },
    { label: 'Annulées', value: dashboard.data.reservationsAnnulees, icon: CalendarX, to: '/reservations' },
  ]

  return (
    <div className="space-y-6">
      <div className="rounded-3xl border border-border bg-brand-gradient p-6 shadow-soft">
        <p className="text-[10px] uppercase tracking-[0.2em] text-brand-ink/80">Espace étudiant</p>
        <h2 className="mt-2 text-3xl font-extrabold text-brand-ink">Bonjour {user?.prenom}</h2>
        <p className="mt-1 text-sm text-brand-ink/80">Suivez vos demandes de salle, consultez les annonces et l’emploi du temps.</p>
      </div>

      {dashboard.error && <Alert variant="error">{getErrorMessage(dashboard.error)}</Alert>}
      {dashboard.isLoading && <Spinner />}

      {stats && (
        <div className="grid gap-4 md:grid-cols-2 xl:grid-cols-4">
          {stats.map(({ label, value, icon: Icon, to }) => (
            <Link key={label} to={to} className="rounded-2xl border border-border bg-bg-surfaceAlt p-5 transition-colors hover:border-brand-orange/50">
              <div className="flex h-10 w-10 items-center justify-center rounded-xl bg-brand-orange/10 text-brand-orange"><Icon className="h-5 w-5" /></div>
              <p className="mt-4 text-[10px] uppercase tracking-[0.2em] text-text-secondary">{label}</p>
              <p className="mt-1 text-4xl font-extrabold text-brand-orange">{value}</p>
            </Link>
          ))}
        </div>
      )}

      <div className="grid gap-6 xl:grid-cols-[1.45fr_1fr]">
        <section className="rounded-2xl border border-border bg-bg-surfaceAlt p-5">
          <div className="mb-3 flex items-center justify-between">
            <div>
              <h3 className="text-lg font-bold text-text-primary">Mes prochaines demandes</h3>
              <p className="text-xs text-text-secondary">Réservations en attente ou confirmées</p>
            </div>
            <Link to="/reservations" className="text-sm text-brand-orange hover:text-brand-orange">Gérer mes réservations →</Link>
          </div>
          {reservations.error && <Alert variant="error">{getErrorMessage(reservations.error)}</Alert>}
          {!reservations.isLoading && upcoming.length === 0 && <p className="text-sm text-text-secondary">Aucune demande active.</p>}
          {upcoming.map((reservation) => (
            <article key={reservation.id} className="border-t border-border py-3 first:border-t-0">
              <div className="flex items-center justify-between gap-3">
                <h4 className="font-semibold text-text-primary">{reservation.salleNom}</h4>
                <span className="rounded-full border border-border px-2.5 py-1 text-xs text-text-secondary">{STATUS_LABEL[reservation.statut]}</span>
              </div>
              <p className="mt-1 text-sm text-text-secondary">
                {reservation.typeReservation === 'PONCTUELLE' ? reservation.date : `${reservation.dateDebut} → ${reservation.dateFin}`}
                {' '}· {reservation.heureDebut}–{reservation.heureFin}
              </p>
            </article>
          ))}
          <Link to="/reservations" className="mt-3 inline-flex items-center gap-2 text-sm font-medium text-brand-orange">
            <Plus className="h-4 w-4" /> Nouvelle demande
          </Link>
        </section>

        <section className="rounded-2xl border border-border bg-bg-surfaceAlt p-5">
          <div className="mb-3 flex items-center justify-between">
            <div>
              <h3 className="text-lg font-bold text-text-primary">Annonces</h3>
              <p className="text-xs text-text-secondary">Dernières informations publiées</p>
            </div>
            <Link to="/annonces" className="text-sm text-brand-orange hover:text-brand-orange">Tout voir →</Link>
          </div>
          {annonces.data?.length === 0 && <p className="text-sm text-text-secondary">Aucune annonce publiée.</p>}
          {annonces.data?.slice(0, 3).map((annonce) => (
            <article key={annonce.id} className="border-t border-border py-3 first:border-t-0">
              <p className="text-[10px] uppercase tracking-[0.2em] text-text-secondary">{annonce.datePublication?.slice(0, 10)} · {annonce.auteur}</p>
              <h4 className="mt-1 font-semibold text-text-primary">{annonce.titre}</h4>
              <p className="mt-1 line-clamp-2 text-sm text-text-secondary">{annonce.contenu}</p>
            </article>
          ))}
          <Link to="/notifications" className="mt-3 inline-flex items-center gap-2 text-sm text-text-secondary hover:text-text-primary">
            <Bell className="h-4 w-4 text-brand-orange" /> Voir mes notifications
          </Link>
        </section>
      </div>
    </div>
  )
}
