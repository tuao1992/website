import type { ReactNode } from 'react'
import type { View } from '../../types'
import { Header } from './Header'
import { BottomNav } from './BottomNav'

export function AppShell({
  active,
  onChange,
  onAccountClick,
  children,
}: {
  active: View
  onChange: (v: View) => void
  onAccountClick: () => void
  children: ReactNode
}) {
  return (
    <div className="flex h-full flex-col bg-bg">
      <Header onAccountClick={onAccountClick} />
      <main className="flex min-h-0 flex-1 flex-col overflow-hidden">{children}</main>
      <BottomNav active={active} onChange={onChange} />
    </div>
  )
}
