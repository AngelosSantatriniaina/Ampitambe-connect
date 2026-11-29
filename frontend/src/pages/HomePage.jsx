import { useTranslation } from 'react-i18next'
import ServerStatus from '../components/shared/ServerStatus.jsx'

export default function HomePage() {
  const { t } = useTranslation()
  return (
    <div className="space-y-8">
      <section className="rounded-3xl bg-night px-6 py-14 text-white sm:px-12">
        <h1 className="max-w-2xl text-3xl font-bold leading-tight sm:text-5xl">{t('app.tagline')}</h1>
        <p className="mt-4 max-w-xl text-slate-200">{t('home.intro')}</p>
      </section>
      <ServerStatus />
    </div>
  )
}
