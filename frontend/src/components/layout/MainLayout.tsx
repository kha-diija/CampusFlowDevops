import type { ReactNode } from 'react'
import { useLocation } from 'react-router-dom'
import { Sidebar } from '@/components/layout/Sidebar'
import { Header } from '@/components/layout/Header'
import { RealtimeNotifications } from '@/components/layout/RealtimeNotifications'

const TITLES: Record<string, string> = {
  '/dashboard': 'Vue d\'ensemble',
  '/salles': 'Salles',
  '/disponibilites': 'Disponibilités',
  '/reservations': 'Mes réservations',
  '/reservations/nouvelle': 'Nouvelle réservation',
  '/annonces': 'Annonces',
  '/occupations': 'Occupation des salles',
  '/profil': 'Mon compte',
  '/gestion/annonces': 'Gestion des annonces',
  '/signalements': 'Signalements',
  '/indisponibilites': 'Indisponibilités',
  '/admin/users': 'Gestion des utilisateurs',
  '/admin/salles': 'Gestion des salles',
  '/admin/emplois-du-temps': 'Gestion des emplois du temps',
  '/admin/reservations': 'Gestion des réservations',
  '/admin/incidents': 'Gestion des incidents',
  '/admin/annonces': 'Gestion des annonces',
  '/admin/audit': 'Historique et audit',
  '/emplois': 'Emploi du temps',
  '/notifications': 'Notifications',
}

export function MainLayout({ children }: { children: ReactNode }) {
  const { pathname } = useLocation()

  return (
    <div className="flex min-h-screen bg-bg text-text-primary">
      <RealtimeNotifications />
      <Sidebar />
      <div className="flex min-w-0 flex-1 flex-col">
        <Header title={TITLES[pathname] ?? 'CampusFlow'} />
        <main className="flex-1 overflow-auto p-6">{children}</main>
      </div>
    </div>
  )
}