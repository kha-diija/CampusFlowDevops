import type { ReactNode } from 'react'
import { Navigate, Route, Routes } from 'react-router-dom'
import { LoginPage } from '@/pages/auth/LoginPage'
import { ForgotPasswordPage } from '@/pages/auth/ForgotPasswordPage'
import { ResetPasswordPage } from '@/pages/auth/ResetPasswordPage'
import { NotFoundPage } from '@/pages/NotFoundPage'
import { AuthLayout } from '@/components/layout/AuthLayout'
import { MainLayout } from '@/components/layout/MainLayout'
import { useAuth } from '@/hooks/useAuth'
import { AdminDashboardPage } from '@/pages/admin/AdminDashboardPage'
import { AdminUsersPage } from '@/pages/admin/AdminUsersPage'
import { AdminClubsPage } from '@/pages/admin/AdminClubsPage'
import { AdminSallesPage } from '@/pages/admin/AdminSallesPage'
import { AdminEmploisDuTempsPage } from '@/pages/admin/AdminEmploisDuTempsPage'
import { AdminReservationsPage } from '@/pages/admin/AdminReservationsPage'
import { AdminIncidentsPage } from '@/pages/admin/AdminIncidentsPage'
import { AdminAnnoncesPage } from '@/pages/admin/AdminAnnoncesPage'
import { AdminAuditPage } from '@/pages/admin/AdminAuditPage'
import { RoleGuard } from '@/routes/RoleGuard'
import { ReservationsPage } from '@/pages/etudiant/ReservationsPage'
import { SallesPage } from '@/pages/etudiant/SallesPage'
import { SignalementsPage } from '@/pages/etudiant/SignalementsPage'
import { StudentDashboardPage } from '@/pages/etudiant/StudentDashboardPage'
import { PersonnelDashboardPage } from '@/pages/personnel/PersonnelDashboardPage'
import { OccupationsPage } from '@/pages/personnel/OccupationsPage'
import { AnnoncesPage } from '@/pages/annonces/AnnoncesPage'
import { EmploisPage } from '@/pages/EmploisPage'
import { NotificationsPage } from '@/pages/NotificationsPage'
import { ProfilPage } from '@/pages/ProfilPage'

function ProtectedRoute({ children }: { children: ReactNode }) {
  const { isAuthenticated } = useAuth()
  return isAuthenticated ? <>{children}</> : <Navigate to="/login" replace />
}

function PublicOnlyRoute({ children }: { children: ReactNode }) {
  const { isAuthenticated } = useAuth()
  return isAuthenticated ? <Navigate to="/dashboard" replace /> : <>{children}</>
}

function Auth({ children }: { children: ReactNode }) {
  return (
    <PublicOnlyRoute>
      <AuthLayout>{children}</AuthLayout>
    </PublicOnlyRoute>
  )
}

function RoleDashboard() {
  const { user } = useAuth()
  if (user?.role === 'ADMIN') return <AdminDashboardPage />
  if (user?.role === 'PROF') return <PersonnelDashboardPage />
  if (user?.role === 'ETUDIANT') return <StudentDashboardPage />
  return null
}

function Shell({ children, roles, admin }: { children: ReactNode; roles?: ('ADMIN' | 'PROF' | 'ETUDIANT')[]; admin?: boolean }) {
  return (
    <ProtectedRoute>
      <MainLayout>
        {admin ? <RoleGuard role="ADMIN">{children}</RoleGuard>
          : roles ? <RoleGuard roles={roles}>{children}</RoleGuard>
            : <>{children}</>}
      </MainLayout>
    </ProtectedRoute>
  )
}

export function AppRoutes() {
  return (
    <Routes>
      <Route path="/login" element={<Auth><LoginPage /></Auth>} />
      <Route path="/forgot-password" element={<Auth><ForgotPasswordPage /></Auth>} />
      <Route path="/reset-password" element={<Auth><ResetPasswordPage /></Auth>} />
      <Route path="/dashboard" element={<Shell><RoleDashboard /></Shell>} />

      <Route path="/admin/users" element={<Shell admin><AdminUsersPage /></Shell>} />
      <Route path="/admin/clubs" element={<Shell admin><AdminClubsPage /></Shell>} />
      <Route path="/admin/salles" element={<Shell admin><AdminSallesPage /></Shell>} />
      <Route path="/admin/emplois-du-temps" element={<Shell admin><AdminEmploisDuTempsPage /></Shell>} />
      <Route path="/admin/reservations" element={<Shell admin><AdminReservationsPage /></Shell>} />
      <Route path="/admin/incidents" element={<Shell admin><AdminIncidentsPage /></Shell>} />
      <Route path="/admin/annonces" element={<Shell admin><AdminAnnoncesPage /></Shell>} />
      <Route path="/admin/audit" element={<Shell admin><AdminAuditPage /></Shell>} />

      <Route path="/signalements" element={<Shell><SignalementsPage /></Shell>} />
      <Route path="/salles" element={<Shell roles={['ETUDIANT', 'PROF']}><SallesPage /></Shell>} />
      <Route path="/occupations" element={<Shell roles={['ETUDIANT', 'PROF']}><OccupationsPage /></Shell>} />
      <Route path="/emplois" element={<Shell roles={['ETUDIANT', 'PROF']}><EmploisPage /></Shell>} />
      <Route path="/reservations" element={<Shell roles={['ETUDIANT', 'PROF']}><ReservationsPage /></Shell>} />
      <Route path="/reservations/nouvelle" element={<Shell roles={['ETUDIANT', 'PROF']}><ReservationsPage /></Shell>} />
      <Route path="/annonces" element={<Shell roles={['ETUDIANT', 'PROF']}><AnnoncesPage /></Shell>} />
      <Route path="/notifications" element={<Shell><NotificationsPage /></Shell>} />
      <Route path="/profil" element={<Shell><ProfilPage /></Shell>} />

      <Route path="/" element={<Navigate to="/dashboard" replace />} />
      <Route path="*" element={<NotFoundPage />} />
    </Routes>
  )
}
