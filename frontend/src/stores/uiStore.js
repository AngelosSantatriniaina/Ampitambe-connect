import { create } from 'zustand'

const THEME_KEY = 'ampitambe.theme'
const LANG_KEY = 'ampitambe.lang'

function read(key) {
  try {
    return localStorage.getItem(key)
  } catch {
    return null
  }
}

function write(key, value) {
  try {
    localStorage.setItem(key, value)
  } catch {
    // Stockage indisponible : la préférence ne sera pas conservée, sans autre conséquence.
  }
}

export function applyTheme(theme) {
  document.documentElement.classList.toggle('dark', theme === 'dark')
}

function initialTheme() {
  const saved = read(THEME_KEY)
  if (saved === 'dark' || saved === 'light') return saved
  return window.matchMedia?.('(prefers-color-scheme: dark)').matches ? 'dark' : 'light'
}

export function initialLanguage() {
  const saved = read(LANG_KEY)
  return saved === 'mg' || saved === 'fr' ? saved : 'fr'
}

export const useUiStore = create((set, get) => ({
  theme: initialTheme(),
  toggleTheme: () => {
    const next = get().theme === 'dark' ? 'light' : 'dark'
    write(THEME_KEY, next)
    applyTheme(next)
    set({ theme: next })
  },
  persistLanguage: (lang) => write(LANG_KEY, lang),
}))
