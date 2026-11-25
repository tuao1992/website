export function LoadingSpinner({ label = 'Loading…' }: { label?: string }) {
  return (
    <div className="flex flex-1 flex-col items-center justify-center gap-3 py-16 text-muted">
      <div className="h-7 w-7 animate-spin rounded-full border-2 border-border border-t-brand" />
      <p className="text-sm">{label}</p>
    </div>
  )
}
