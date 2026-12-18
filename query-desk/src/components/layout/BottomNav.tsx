import type { View } from '../../types'

const ITEMS: { key: View; label: string; icon: React.ReactNode }[] = [
  {
    key: 'open',
    label: 'Open',
    icon: (
      <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" strokeWidth="1.75" className="h-5 w-5">
        <path d="M21 15a2 2 0 0 1-2 2H7l-4 4V5a2 2 0 0 1 2-2h14a2 2 0 0 1 2 2z" strokeLinecap="round" strokeLinejoin="round" />
      </svg>
    ),
  },
  {
    key: 'answered',
    label: 'Answered',
    icon: (
      <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" strokeWidth="1.75" className="h-5 w-5">
        <circle cx="12" cy="12" r="10" />
        <path d="M9 12l2 2 4-4" strokeLinecap="round" strokeLinejoin="round" />
      </svg>
    ),
  },
  {
    key: 'summary',
    label: 'Summary',
    icon: (
      <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" strokeWidth="1.75" className="h-5 w-5">
        <path d="M18 20V10M12 20V4M6 20v-6" strokeLinecap="round" strokeLinejoin="round" />
      </svg>
    ),
  },
]

export function BottomNav({ active, onChange }: { active: View; onChange: (v: View) => void }) {
  return (
    <nav className="shrink-0 border-t border-border bg-surface pb-[env(safe-area-inset-bottom)]">
      <div className="mx-auto flex h-16 max-w-2xl">
        {ITEMS.map((item) => {
          const isActive = active === item.key
          return (
            <button
              key={item.key}
              onClick={() => onChange(item.key)}
              className="flex flex-1 flex-col items-center justify-center gap-0.5 py-2"
            >
              <div
                className={`rounded-xl px-3 py-1 transition-colors ${
                  isActive ? 'bg-brand/10 text-brand' : 'text-subtle'
                }`}
              >
                {item.icon}
              </div>
              <span
                className={`text-xs font-medium transition-colors ${
                  isActive ? 'text-brand' : 'text-subtle'
                }`}
              >
                {item.label}
              </span>
            </button>
          )
        })}
      </div>
    </nav>
  )
}
