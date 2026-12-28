import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query'
import { Bell, CheckCheck, Circle } from 'lucide-react'
import { Link } from 'react-router-dom'
import { Alert } from '@/components/ui/alert'
import { Button } from '@/components/ui/button'
import { Card } from '@/components/ui/card'
import { PageHeader } from '@/components/etudiant/PageHeader'
import { useAuth } from '@/hooks/useAuth'
import { getErrorMessage } from '@/lib/apiError'
import { notificationService, type NotificationItem } from '@/services/notificationService'

const TYPE_LABEL: Record<string, string> = {
  RESERVATION_CREEE: 'Réservation',
  RESERVATION_ACCEPTEE: 'Réservation acceptée',
  RESERVATION_REFUSEE: 'Réservation refusée',
  RESERVATION_ANNULEE: 'Réservation annulée',
  RESERVATION_ANNULATION_DEMANDEE: 'Annulation demandée',
  RESERVATION_ANNULATION_ACCEPTEE: 'Annulation acceptée',
  RESERVATION_ANNULATION_REFUSEE: 'Annulation refusée',
  RESERVATION_PEDAGOGIQUE_ACCEPTEE: 'Notification de classe',
  INCIDENT_CREE: 'Incident',
  DISPONIBILITE_MODIFIEE: 'Disponibilité',
}

export function NotificationsPage() {
  const queryClient = useQueryClient()
  const { user } = useAuth()
  const notifications = useQuery({ queryKey: ['notifications'], queryFn: notificationService.list })
  const unread = useQuery({ queryKey: ['notifications', 'non-lues'], queryFn: () => notificationService.unreadCount() })

  const refresh = async () => {
    await Promise.all([
      queryClient.invalidateQueries({ queryKey: ['notifications'] }),
      queryClient.invalidateQueries({ queryKey: ['notifications', 'non-lues'] }),
    ])
  }
  const markRead = useMutation({
    mutationFn: (notification: NotificationItem) => notificationService.markRead(notification.id),
    onSuccess: refresh,
  })
  const markAll = useMutation({
    mutationFn: notificationService.markAllRead,
    onSuccess: refresh,
  })

  const targetFor = (notification: NotificationItem) => {
    if (notification.referenceType === 'INCIDENT') {
      return user?.role === 'ADMIN' ? '/admin/incidents' : '/signalements'
    }
    if (notification.referenceType === 'RESERVATION') {
      return user?.role === 'ADMIN' ? '/admin/reservations' : '/reservations'
    }
    return null
  }

  return (
    <div className="space-y-6">
      <PageHeader eyebrow="Activité" title="Notifications" subtitle="Retrouvez les décisions et événements qui vous concernent." />

      <div className="flex flex-wrap items-center justify-between gap-3">
        <p className="text-sm text-text-secondary">{unread.data ?? 0} notification(s) non lue(s)</p>
        <Button variant="secondary" onClick={() => markAll.mutate()} loading={markAll.isPending} disabled={(unread.data ?? 0) === 0} leftIcon={<CheckCheck className="h-4 w-4" />}>
          Tout marquer comme lu
        </Button>
      </div>

      {notifications.isError && <Alert variant="error">{getErrorMessage(notifications.error)}</Alert>}
      {notifications.isLoading && <p className="text-sm text-text-secondary">Chargement…</p>}
      {!notifications.isLoading && notifications.data?.length === 0 && (
        <div className="rounded-2xl border border-border bg-bg-surfaceAlt p-8 text-center">
          <Bell className="mx-auto h-8 w-8 text-text-muted" />
          <p className="mt-3 text-sm text-text-secondary">Aucune notification pour le moment.</p>
        </div>
      )}

      <div className="space-y-3">
        {notifications.data?.map((notification) => {
          const target = targetFor(notification)
          return (
            <Card key={notification.id} className={`p-5 ${notification.lu ? 'opacity-70' : 'border-brand-orange/40'}`}>
              <div className="flex items-start gap-3">
                <span className={`mt-1 ${notification.lu ? 'text-text-muted' : 'text-brand-orange'}`}>
                  {notification.lu ? <Circle className="h-3 w-3" /> : <span className="block h-2.5 w-2.5 rounded-full bg-brand-orange" />}
                </span>
                <div className="min-w-0 flex-1">
                  <div className="flex flex-wrap items-center gap-2">
                    <h2 className="font-bold text-text-primary">{notification.titre ?? 'CampusFlow'}</h2>
                    {notification.type && (
                      <span className="rounded-full border border-border px-2.5 py-1 text-[10px] uppercase tracking-[0.14em] text-text-secondary">
                        {TYPE_LABEL[notification.type] ?? notification.type.replaceAll('_', ' ')}
                      </span>
                    )}
                  </div>
                  <p className="mt-2 whitespace-pre-line text-sm text-text-secondary">{notification.contenu}</p>
                  <p className="mt-2 text-xs text-text-muted">{new Date(notification.dateEnvoi).toLocaleString('fr-FR')}</p>
                  <div className="mt-3 flex flex-wrap gap-3">
                    {!notification.lu && (
                      <button type="button" className="text-xs font-semibold text-brand-orange" onClick={() => markRead.mutate(notification)}>
                        Marquer comme lue
                      </button>
                    )}
                    {target && <Link to={target} className="text-xs font-semibold text-text-secondary hover:text-text-primary">Ouvrir l’élément concerné →</Link>}
                  </div>
                </div>
              </div>
            </Card>
          )
        })}
      </div>
    </div>
  )
}
