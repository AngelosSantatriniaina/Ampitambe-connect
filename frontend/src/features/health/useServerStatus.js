import { useQuery } from '@tanstack/react-query'
import { api } from '../../services/api.js'

/** Interroge GET /public/ping pour savoir si le backend répond. */
export function useServerStatus() {
  return useQuery({
    queryKey: ['server-status'],
    queryFn: async () => (await api.get('/public/ping')).data,
    retry: 1,
  })
}
