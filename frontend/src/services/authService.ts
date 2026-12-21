import api from '@/services/api'
import type { LoginRequest, LoginResponse, RegisterRequest, User } from '@/types'

export const authService = {
  async register(payload: RegisterRequest): Promise<User> {
    const response = await api.post<User>('/auth/register', payload)
    return response.data
  },

  async login(payload: LoginRequest): Promise<LoginResponse> {
    const response = await api.post<LoginResponse>('/auth/login', {
      email: payload.email,
      password: payload.password,
    })

    return response.data
  },

  async getCurrentUser(): Promise<User> {
    const response = await api.get<User>('/auth/me')
    return response.data
  },

  async logout(): Promise<void> {
    try {
      await api.post('/auth/logout')
    } finally {
      localStorage.removeItem('campusflow-token')
      localStorage.removeItem('campusflow-user')
      sessionStorage.removeItem('campusflow-token')
      sessionStorage.removeItem('campusflow-user')
    }
  },
}
