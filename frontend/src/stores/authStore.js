import { create } from 'zustand'

// Le jeton d'accès reste en mémoire uniquement (jamais dans localStorage).
// Le jeton de rafraîchissement sera un cookie HttpOnly géré par le backend (Phase 3).
export const useAuthStore = create((set) => ({
  accessToken: null,
  user: null,
  setSession: ({ accessToken, user }) => set({ accessToken, user }),
  clearSession: () => set({ accessToken: null, user: null }),
}))
