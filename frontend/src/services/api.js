import axios from 'axios'
import { useAuthStore } from '../stores/authStore.js'

export const api = axios.create({
  baseURL: import.meta.env.VITE_API_BASE_URL || '/api/v1',
  withCredentials: true,
  timeout: 30000,
})

api.interceptors.request.use((config) => {
  const token = useAuthStore.getState().accessToken
  if (token) config.headers.Authorization = `Bearer ${token}`
  return config
})

/** Extrait un message lisible d'une erreur ProblemDetail du backend. */
export function errorMessage(error, fallback) {
  return error?.response?.data?.detail || error?.response?.data?.title || fallback
}
