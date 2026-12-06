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
import { AdminSallesPage } from '@/pages/admin/AdminSallesPage'
import { AdminEmploisDuTempsPage } from '@/pages/admin/AdminEmploisDuTempsPage'
import { RoleGuard } from '@/routes/RoleGuard'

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

export function AppRoutes() {
  return (
    <Routes>
      <Route path="/login" element={<Auth><LoginPage /></Auth>} />
      <Route path="/forgot-password" element={<Auth><ForgotPasswordPage /></Auth>} />
      <Route path="/reset-password" element={<Auth><ResetPasswordPage /></Auth>} />
      <Route
        path="/dashboard"
        element={
          <ProtectedRoute>
            <MainLayout>
              <RoleGuard role="ADMIN"><AdminDashboardPage /></RoleGuard>
            </MainLayout>
          </ProtectedRoute>
        }
      />
      <Route path="/admin/users"
        element={
          <ProtectedRoute>
            <MainLayout>
              <RoleGuard role="ADMIN"><AdminUsersPage /></RoleGuard>
            </MainLayout>
          </ProtectedRoute>
        }
      />
      <Route
        path="/admin/salles"
        element={
          <ProtectedRoute>
            <MainLayout>
              <RoleGuard role="ADMIN"><AdminSallesPage /></RoleGuard>
            </MainLayout>
          </ProtectedRoute>
        }
      />
      <Route
        path="/admin/emplois-du-temps"
        element={
          <ProtectedRoute>
            <MainLayout>
              <RoleGuard role="ADMIN"><AdminEmploisDuTempsPage /></RoleGuard>
            </MainLayout>
          </ProtectedRoute>
        }
      />
      <Route path="/" element={<Navigate to="/dashboard" replace />} />
      <Route path="*" element={<NotFoundPage />} />
    </Routes>
  )
}