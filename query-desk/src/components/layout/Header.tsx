import { useAuth } from '../../contexts/AuthContext'

function initials(name: string): string {
  return name
    .split(' ')
    .map((w) => w[0] ?? '')
    .slice(0, 2)
    .join('')
    .toUpperCase()
}

export function Header({ onAccountClick }: { onAccountClick: () => void }) {
  const { userDoc } = useAuth()

  return (
    <header className="shrink-0 border-b border-border bg-surface">
      <div className="mx-auto flex h-14 max-w-2xl items-center justify-between px-4">
        <div className="flex items-center gap-2.5">
          <div className="flex h-8 w-8 shrink-0 items-center justify-center rounded-lg bg-brand">
            <span className="text-xs font-bold text-white">WQ</span>
          </div>
          <span className="font-semibold text-text">Query Desk</span>
        </div>

        <button
          onClick={onAccountClick}
          aria-label="Account"
          className="flex h-8 w-8 items-center justify-center rounded-full bg-brand transition-opacity hover:opacity-80"
        >
          <span className="text-xs font-semibold text-white">
            {userDoc ? initials(userDoc.displayName) : '…'}
          </span>
        </button>
      </div>
    </header>
  )
}
