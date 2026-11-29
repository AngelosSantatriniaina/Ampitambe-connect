import { screen, waitFor } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { beforeEach, describe, expect, it, vi } from 'vitest'
import i18n from '../src/i18n'
import AppRoutes from '../src/routes/AppRoutes.jsx'
import { api } from '../src/services/api.js'
import { useAuthStore } from '../src/stores/authStore.js'
import { renderWithProviders } from './renderWithProviders.jsx'

describe('squelette de l’application', () => {
  beforeEach(() => {
    vi.restoreAllMocks()
    i18n.changeLanguage('fr')
    document.documentElement.classList.remove('dark')
    useAuthStore.getState().clearSession()
  })

  it('affiche la devise et un serveur connecté', async () => {
    vi.spyOn(api, 'get').mockResolvedValue({ data: { status: 'ok' } })
    renderWithProviders(<AppRoutes />)
    expect(screen.getByRole('heading', { level: 1 })).toHaveTextContent(
      'Une communauté, un avenir, une seule origine',
    )
    await waitFor(() => expect(screen.getByText('Serveur connecté')).toBeInTheDocument())
  })

  it('propose de réessayer quand le serveur est injoignable', async () => {
    vi.spyOn(api, 'get').mockRejectedValue(new Error('réseau'))
    renderWithProviders(<AppRoutes />)
    await waitFor(
      () => expect(screen.getByRole('button', { name: 'Réessayer' })).toBeInTheDocument(),
      { timeout: 5000 },
    )
  })

  it('bascule en malgache avec le sélecteur de langue', async () => {
    vi.spyOn(api, 'get').mockResolvedValue({ data: { status: 'ok' } })
    renderWithProviders(<AppRoutes />)
    await userEvent.selectOptions(screen.getByLabelText('Langue'), 'mg')
    await waitFor(() => expect(screen.getByText('Fandraisana')).toBeInTheDocument())
  })

  it('bascule le mode sombre', async () => {
    vi.spyOn(api, 'get').mockResolvedValue({ data: { status: 'ok' } })
    renderWithProviders(<AppRoutes />)
    await userEvent.click(screen.getByRole('button', { name: 'Mode sombre' }))
    expect(document.documentElement.classList.contains('dark')).toBe(true)
  })

  it('affiche une page 404 pour une route inconnue', () => {
    renderWithProviders(<AppRoutes />, { route: '/inconnue' })
    expect(screen.getByText('Page introuvable')).toBeInTheDocument()
  })
})

describe('client API', () => {
  it('ajoute le jeton d’accès en mémoire aux requêtes', async () => {
    useAuthStore.getState().setSession({ accessToken: 'jeton-test', user: null })
    const config = await api.interceptors.request.handlers[0].fulfilled({ headers: {} })
    expect(config.headers.Authorization).toBe('Bearer jeton-test')
  })
})
