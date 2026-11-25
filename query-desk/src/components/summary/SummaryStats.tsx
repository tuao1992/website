export function SummaryStats({ open, answered }: { open: number; answered: number }) {
  const total = open + answered
  const stats = [
    { label: 'Open', value: open, valueClass: 'text-open-text' },
    { label: 'Answered', value: answered, valueClass: 'text-answered-text' },
    { label: 'Total', value: total, valueClass: 'text-brand' },
  ]

  return (
    <div className="grid grid-cols-3 gap-3 p-4">
      {stats.map((s) => (
        <div key={s.label} className="rounded-2xl border border-border bg-surface p-4 text-center shadow-sm">
          <p className={`text-3xl font-bold ${s.valueClass}`}>{s.value}</p>
          <p className="mt-1 text-xs font-medium text-muted">{s.label}</p>
        </div>
      ))}
    </div>
  )
}
