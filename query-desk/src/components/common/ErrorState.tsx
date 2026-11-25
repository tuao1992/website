export function ErrorState({ message, onRetry }: { message: string; onRetry?: () => void }) {
  return (
    <div className="flex flex-1 flex-col items-center justify-center gap-3 py-16 text-center">
      <p className="text-sm text-danger">{message}</p>
      {onRetry && (
        <button
          onClick={onRetry}
          className="rounded-xl border border-border px-4 py-1.5 text-sm font-medium text-text hover:bg-bg transition-colors"
        >
          Try again
        </button>
      )}
    </div>
  )
}
