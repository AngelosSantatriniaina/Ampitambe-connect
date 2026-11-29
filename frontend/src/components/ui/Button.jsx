const styles = {
  primary: 'bg-brand text-white hover:bg-brand-dark focus-visible:outline-brand',
  ghost:
    'bg-transparent text-night hover:bg-slate-200/70 dark:text-slate-100 dark:hover:bg-slate-800 focus-visible:outline-brand',
}

export default function Button({ variant = 'primary', className = '', ...props }) {
  return (
    <button
      type="button"
      className={`inline-flex items-center justify-center gap-2 rounded-lg px-4 py-2 text-sm font-medium transition focus-visible:outline-2 focus-visible:outline-offset-2 disabled:opacity-60 ${styles[variant]} ${className}`}
      {...props}
    />
  )
}
