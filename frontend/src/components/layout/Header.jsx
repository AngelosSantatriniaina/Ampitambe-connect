import { Moon, Sun } from 'lucide-react'
import { useTranslation } from 'react-i18next'
import { Link, NavLink } from 'react-router-dom'
import { useUiStore } from '../../stores/uiStore.js'
import Button from '../ui/Button.jsx'

export default function Header() {
  const { t, i18n } = useTranslation()
  const theme = useUiStore((s) => s.theme)
  const toggleTheme = useUiStore((s) => s.toggleTheme)
  const persistLanguage = useUiStore((s) => s.persistLanguage)

  function changeLanguage(event) {
    const lang = event.target.value
    i18n.changeLanguage(lang)
    persistLanguage(lang)
    document.documentElement.lang = lang === 'mg' ? 'mg' : 'fr'
  }

  const themeLabel = theme === 'dark' ? t('nav.lightMode') : t('nav.darkMode')

  return (
    <header className="sticky top-0 z-10 border-b border-slate-200 bg-white/90 backdrop-blur dark:border-slate-800 dark:bg-slate-950/90">
      <div className="mx-auto flex max-w-6xl items-center justify-between gap-4 px-4 py-3">
        <Link to="/" className="flex items-center gap-2 font-bold tracking-tight">
          <img src="/favicon.svg" alt="" className="h-8 w-8" />
          <span>{t('app.name')}</span>
        </Link>
        <nav className="flex items-center gap-2">
          <NavLink
            to="/"
            end
            className={({ isActive }) =>
              `rounded-lg px-3 py-2 text-sm font-medium ${isActive ? 'text-brand' : 'hover:text-brand'}`
            }
          >
            {t('nav.home')}
          </NavLink>
          <label className="sr-only" htmlFor="lang">
            {t('nav.language')}
          </label>
          <select
            id="lang"
            value={i18n.resolvedLanguage}
            onChange={changeLanguage}
            className="rounded-lg border border-slate-300 bg-white px-2 py-1.5 text-sm dark:border-slate-700 dark:bg-slate-900"
          >
            <option value="fr">Français</option>
            <option value="mg">Malagasy</option>
          </select>
          <Button variant="ghost" onClick={toggleTheme} aria-label={themeLabel} title={themeLabel}>
            {theme === 'dark' ? <Sun className="h-5 w-5" /> : <Moon className="h-5 w-5" />}
          </Button>
        </nav>
      </div>
    </header>
  )
}
