import { CheckCircle2, Loader2, WifiOff } from 'lucide-react'
import { useTranslation } from 'react-i18next'
import { useServerStatus } from '../../features/health/useServerStatus.js'
import Button from '../ui/Button.jsx'

export default function ServerStatus() {
  const { t } = useTranslation()
  const { isPending, isError, refetch, isFetching } = useServerStatus()

  return (
    <section
      aria-live="polite"
      className="rounded-2xl border border-slate-200 bg-white p-6 shadow-sm dark:border-slate-800 dark:bg-slate-900"
    >
      <h2 className="text-lg font-semibold">{t('home.statusTitle')}</h2>
      <div className="mt-3 flex items-start gap-3">
        {isPending && (
          <>
            <Loader2 className="mt-0.5 h-5 w-5 animate-spin text-brand" aria-hidden="true" />
            <p>{t('home.checking')}</p>
          </>
        )}
        {!isPending && !isError && (
          <>
            <CheckCircle2 className="mt-0.5 h-5 w-5 text-leaf" aria-hidden="true" />
            <p>{t('home.online')}</p>
          </>
        )}
        {isError && (
          <>
            <WifiOff className="mt-0.5 h-5 w-5 text-red-600" aria-hidden="true" />
            <div className="space-y-3">
              <p>{t('home.offline')}</p>
              <Button onClick={() => refetch()} disabled={isFetching}>
                {t('home.retry')}
              </Button>
            </div>
          </>
        )}
      </div>
    </section>
  )
}
