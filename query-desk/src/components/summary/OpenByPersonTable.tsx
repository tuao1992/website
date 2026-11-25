export function OpenByPersonTable({ rows }: { rows: { name: string; count: number }[] }) {
  return (
    <div className="mx-4 mb-4 overflow-hidden rounded-2xl border border-border bg-surface shadow-sm">
      <div className="border-b border-border px-4 py-3">
        <h3 className="text-sm font-semibold text-text">Open by person</h3>
      </div>
      <div className="divide-y divide-border">
        {rows.map((row, i) => (
          <div
            key={row.name}
            className={`flex items-center justify-between px-4 py-3 ${i % 2 === 1 ? 'bg-bg' : ''}`}
          >
            <span className="text-sm text-text">{row.name}</span>
            <span className={`text-sm font-semibold ${row.count > 0 ? 'text-open-text' : 'text-subtle'}`}>
              {row.count}
            </span>
          </div>
        ))}
      </div>
    </div>
  )
}
