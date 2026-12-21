import { useCallback, useState } from 'react'
import { useQueryClient } from '@tanstack/react-query'
import { Bell, X } from 'lucide-react'
import { useAuth } from '@/hooks/useAuth'
import { useNotificationStream } from '@/hooks/useNotificationStream'
import type { NotificationItem } from '@/services/notificationService'

/** Ouvre le flux temps réel, rafraîchit la cloche et affiche une alerte à chaque notification. */
export function RealtimeNotifications() {
  const { token, isAuthenticated } = useAuth()
  const queryClient = useQueryClient()
  const [toasts, setToasts] = useState<NotificationItem[]>([])

  const dismiss = useCallback((id: number) => setToasts((current) => current.filter((t) => t.id !== id)), [])

  const onNotification = useCallback((notification: NotificationItem) => {
    void queryClient.invalidateQueries({ queryKey: ['notifications'] })
    setToasts((current) => [notification, ...current.filter((t) => t.id !== notification.id)].slice(0, 4))
    setTimeout(() => dismiss(notification.id), 8000)
  }, [queryClient, dismiss])

  useNotificationStream(isAuthenticated ? token : null, onNotification)

  if (toasts.length === 0) return null
  return (
    <div className="pointer-events-none fixed right-4 top-4 z-50 flex w-[340px] max-w-[92vw] flex-col gap-3">
      {toasts.map((toast) => (
        <div key={toast.id} className="pointer-events-auto flex items-start gap-3 rounded-2xl border border-brand-orange/40 bg-bg-surface p-4 shadow-xl">
          <Bell className="mt-0.5 h-4 w-4 shrink-0 text-brand-orange" />
          <div className="min-w-0 flex-1">
            <p className="text-sm font-bold text-text-primary">{toast.titre ?? 'CampusFlow'}</p>
            <p className="mt-1 line-clamp-3 text-xs text-text-secondary">{toast.contenu}</p>
          </div>
          <button type="button" aria-label="Fermer" className="text-text-muted hover:text-text-primary" onClick={() => dismiss(toast.id)}>
            <X className="h-4 w-4" />
          </button>
        </div>
      ))}
    </div>
  )
}
