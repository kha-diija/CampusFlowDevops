import axios, { type AxiosError, type InternalAxiosRequestConfig } from 'axios'

/** Corps d'erreur renvoyé par le backend (voir ApiError.java). */
export interface ApiErrorBody {
  message?: string
  fieldErrors?: Record<string, string>
}

const baseURL = import.meta.env.VITE_API_URL || '/api'
export const API_BASE_URL = baseURL

const api = axios.create({
  baseURL,
  paramsSerializer: { indexes: null },
  headers: {
    'Content-Type': 'application/json',
  },
})

const getStoredToken = () => {
  const localToken = localStorage.getItem('campusflow-token')
  if (localToken) {
    return localToken
  }

  return sessionStorage.getItem('campusflow-token')
}

const clearStoredAuth = () => {
  localStorage.removeItem('campusflow-token')
  localStorage.removeItem('campusflow-user')
  sessionStorage.removeItem('campusflow-token')
  sessionStorage.removeItem('campusflow-user')
}

api.interceptors.request.use((config: InternalAxiosRequestConfig) => {
  const token = getStoredToken()

  if (token && config.headers && !config.headers.Authorization) {
    config.headers.Authorization = `Bearer ${token}`
  }

  if (config.data instanceof FormData && config.headers) {
    config.headers.delete('Content-Type')
  }

  return config
})

api.interceptors.response.use(
  (response) => response,
  (error: AxiosError<ApiErrorBody>) => {
    const requestUrl = error.config?.url ?? ''
    const isLoginRequest = requestUrl.includes('/auth/login')
    const isImportRequest = requestUrl.includes('/emplois-du-temps/validate') || requestUrl.includes('/emplois-du-temps/confirm')

    if (error.response?.status === 401 && !isLoginRequest && !isImportRequest) {
      clearStoredAuth()
      window.location.assign('/login')
    }

    return Promise.reject(error)
  },
)

/**
 * Message à afficher à l'utilisateur. Évite « Request failed with status code 400 » :
 * on affiche le message métier envoyé par le backend, ou un texte clair selon la situation.
 */
export function getApiErrorMessage(error: unknown, fallback = 'Une erreur est survenue. Réessayez.'): string {
  if (axios.isAxiosError<ApiErrorBody>(error)) {
    if (!error.response) return 'Le serveur est injoignable. Vérifiez votre connexion.'
    const message = error.response.data?.message
    if (message) return message
    if (error.response.status === 403) return "Vous n'avez pas le droit d'effectuer cette action."
    if (error.response.status >= 500) return 'Erreur du serveur. Réessayez plus tard.'
  }
  return fallback
}

/** Messages par champ de formulaire (clé = nom du champ envoyé au backend). */
export function getApiFieldErrors(error: unknown): Record<string, string> {
  return axios.isAxiosError<ApiErrorBody>(error) ? (error.response?.data?.fieldErrors ?? {}) : {}
}

export default api

