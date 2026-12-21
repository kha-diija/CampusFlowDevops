import { useQuery } from '@tanstack/react-query'
import { Bell, Moon, SunMedium } from 'lucide-react'
import { useNavigate } from 'react-router-dom'
import { Button } from '@/components/ui/button'
import { SearchInput } from '@/components/ui/input'
import { useTheme } from '@/context/ThemeContext'
import { notificationService } from '@/services/notificationService'
import { useAuth } from '@/hooks/useAuth'

export function Header({ title }: { title: string }) {
  const { theme, toggleTheme } = useTheme()
  const { token, user, isAuthenticated } = useAuth()
  const navigate = useNavigate()
  const { data: unread = 0 } = useQuery({
    queryKey: ['notifications', 'non-lues', user?.id],
    queryFn: () => notificationService.unreadCount(token as string),
    enabled: isAuthenticated && Boolean(token) && Boolean(user),
    // Le temps réel est assuré par le flux SSE ; simple filet de sécurité si le flux est coupé.
    refetchInterval: 60_000, // filet de sécurité si le flux temps réel est coupé
  })

  return (
    <header className="flex items-center justify-between gap-4 border-b border-border bg-bg-surface/90 px-6 py-4 backdrop-blur">
      <div>
        <p className="text-[10px] uppercase tracking-[0.2em] text-text-secondary">CampusFlow</p>
        <h1 className="mt-1 text-2xl font-bold text-text-primary">{title}</h1>
      </div>

      <div className="flex items-center gap-3">
        <div className="w-[320px] max-w-[32vw]">
          <SearchInput placeholder="Rechercher..." />
        </div>
        <Button variant="secondary" size="sm" className="rounded-full px-3" onClick={toggleTheme} aria-label="Changer de thème">
          {theme === 'dark' ? <SunMedium className="h-4 w-4" /> : <Moon className="h-4 w-4" />}
        </Button>
        <Button variant="secondary" size="sm" className="relative rounded-full px-3" aria-label="Notifications" onClick={() => navigate('/notifications')}>
          <Bell className="h-4 w-4" />
          {unread > 0 && (
            <span className="absolute -right-1 -top-1 flex min-w-4 items-center justify-center rounded-full bg-brand-orange px-1 text-[10px] font-bold leading-4 text-white">
              {unread > 99 ? '99+' : unread}
            </span>
          )}
        </Button>
      </div>
    </header>
  )
}
