import axios, { type AxiosError, type InternalAxiosRequestConfig } from 'axios'

const baseURL = import.meta.env.VITE_API_URL || '/api'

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
  async (error: AxiosError<{ message?: string }>) => {
    const requestUrl = error.config?.url ?? ''
    const isLoginRequest = requestUrl.includes('/auth/login')
    const isImportRequest = requestUrl.includes('/emplois-du-temps/validate') || requestUrl.includes('/emplois-du-temps/confirm')
    const isCurrentUserRequest = requestUrl.includes('/auth/me')

    if (error.response?.status === 401 && !isLoginRequest && !isImportRequest && !isCurrentUserRequest) {
      const token = getStoredToken()
      let sessionInvalid = !token

      if (token) {
        try {
          // A route may reject the operation while the signed-in session is still valid.
          // Verify the token separately before clearing local auth or redirecting.
          await axios.get(`${baseURL}/auth/me`, { headers: { Authorization: `Bearer ${token}` } })
        } catch (verificationError) {
          const verificationStatus = (verificationError as AxiosError).response?.status
          sessionInvalid = verificationStatus === 401 || verificationStatus === 403
        }
      }

      if (sessionInvalid) {
        clearStoredAuth()
        window.location.assign('/login')
      }
    }

    return Promise.reject(error)
  },
)

export default api
