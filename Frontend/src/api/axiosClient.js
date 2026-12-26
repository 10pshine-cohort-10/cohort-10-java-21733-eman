import axios from 'axios'
import { clearToken, getToken } from './session'

const isAuthUrl = (url) => url?.startsWith('/auth/')

const axiosClient = axios.create({
  baseURL: import.meta.env.VITE_API_BASE_URL ?? 'http://localhost:8080/api',
  headers: { 'Content-Type': 'application/json' },
})

axiosClient.interceptors.request.use((config) => {
  const token = getToken()
  if (token && !isAuthUrl(config.url)) {
    config.headers.Authorization = `Bearer ${token}`
  }
  return config
})

axiosClient.interceptors.response.use(
  (response) => response,
  (error) => {
    // Only tear down the session that was actually refused, never a newer one.
    const refusedCurrentSession = error.config?.headers?.Authorization === `Bearer ${getToken()}`
    if (error.response?.status === 401 && !isAuthUrl(error.config?.url) && refusedCurrentSession) {
      clearToken()
      window.location.assign('/login')
    }
    return Promise.reject(error)
  },
)

export default axiosClient
