import { AlertTriangle, Bell, CalendarClock, CalendarDays, Building2, History, LayoutDashboard, LogOut, Megaphone, UserRound, Users, UsersRound, type LucideIcon } from 'lucide-react'
import { NavLink, useNavigate } from 'react-router-dom'
import type { Role } from '@/types'
import { useAuth } from '@/hooks/useAuth'
import { Avatar } from '@/components/ui/avatar'
import { Button } from '@/components/ui/button'
import { cn } from '@/lib/utils'


interface NavItem {
  label: string
  to: string
  icon: LucideIcon
  end?: boolean
}

const navItems: NavItem[] = [
  { label: 'Tableau de bord', to: '/dashboard', icon: LayoutDashboard, end: true },
  { label: 'Salles', to: '/salles', icon: Building2 },
  { label: 'Emplois du temps', to: '/emplois', icon: CalendarDays },
  { label: 'Mes réservations', to: '/reservations', icon: CalendarClock },
  { label: 'Mes signalements', to: '/signalements', icon: AlertTriangle },
  { label: 'Annonces', to: '/annonces', icon: Megaphone },
  { label: 'Notifications', to: '/notifications', icon: Bell },
]

const adminNavItems: NavItem[] = [
  { label: 'Tableau de bord', to: '/dashboard', icon: LayoutDashboard, end: true },
  { label: 'Gestion des utilisateurs', to: '/admin/users', icon: Users },
  { label: 'Gestion des clubs', to: '/admin/clubs', icon: UsersRound },
  { label: 'Gestion des salles', to: '/admin/salles', icon: Building2 },
  { label: 'Gestion des emplois du temps', to: '/admin/emplois-du-temps', icon: CalendarDays },
  { label: 'Gestion des réservations', to: '/admin/reservations', icon: CalendarClock },
  { label: 'Gestion des incidents', to: '/admin/incidents', icon: AlertTriangle },
  { label: 'Gestion des annonces', to: '/admin/annonces', icon: Megaphone },
  { label: 'Historique et audit', to: '/admin/audit', icon: History },
  { label: 'Notifications', to: '/notifications', icon: Bell },
]

const ROLE_LABEL: Record<Role, string> = {
  ETUDIANT: 'Étudiant',
  PROF: 'Professeur',
  ADMIN: 'Administrateur',
}

export function Sidebar() {
  const navigate = useNavigate()
  const { user, logout } = useAuth()
  const fullName = user ? `${user.prenom} ${user.nom}` : 'Utilisateur'

  return (
    <aside className="sticky top-0 flex h-screen w-[270px] shrink-0 flex-col overflow-y-auto border-r border-border bg-bg-surface p-4">
      <div className="mb-6 flex items-center gap-3 rounded-2xl border border-border bg-bg-surfaceAlt p-3">
        <div className="flex h-10 w-10 items-center justify-center rounded-xl bg-brand-gradient text-lg font-bold text-brand-ink">C</div>
        <div>
          <p className="text-lg font-bold text-text-primary">CampusFlow</p>
          <p className="text-[10px] uppercase tracking-[0.2em] text-text-secondary">ENSA</p>
        </div>
      </div>

      <nav className="space-y-1">
        {(user?.role === 'ADMIN' ? adminNavItems : navItems).map(({ label, to, icon: Icon, end }) => (
          <NavLink
            key={to}
            to={to}
            end={end}
            className={({ isActive }) => cn(
              'flex items-center gap-3 rounded-xl px-3 py-2.5 text-sm font-medium transition-colors',
              isActive ? 'bg-bg-surfaceAlt text-text-primary ring-1 ring-brand-orange/40' : 'text-text-secondary hover:bg-bg-surfaceAlt hover:text-text-primary',
            )}
          >
            {({ isActive }) => (
              <>
                <span className="flex h-8 w-8 items-center justify-center rounded-lg bg-bg-surfaceAlt">
                  <Icon className={cn('h-4 w-4', isActive && 'text-brand-orange')} />
                </span>
                {label}
                {isActive && <span className="ml-auto h-2 w-2 rounded-full bg-brand-orange" />}
              </>
            )}
          </NavLink>
        ))}
      </nav>

      <div className="mt-auto space-y-3 border-t border-border pt-4">
        <Button variant="secondary" className="w-full justify-between rounded-xl" onClick={() => navigate('/profil')}>
          <span className="inline-flex items-center gap-2"><UserRound className="h-4 w-4" /> Mon compte</span>
        </Button>
        <div className="flex items-center gap-3 rounded-2xl border border-border bg-bg-surfaceAlt p-3">
          <Avatar name={fullName} />
          <div className="flex-1 truncate">
            <p className="truncate text-sm font-semibold text-text-primary">{fullName}</p>
            <p className="text-[10px] uppercase tracking-[0.16em] text-text-secondary">{user ? ROLE_LABEL[user.role] : ''}</p>
          </div>
        </div>
        <Button variant="ghost" className="w-full justify-start gap-2 rounded-xl text-text-secondary" onClick={logout}>
          <LogOut className="h-4 w-4" /> Déconnexion
        </Button>
      </div>
    </aside>
  )
}