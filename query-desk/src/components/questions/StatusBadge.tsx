import type { QuestionStatus } from '../../types'

export function StatusBadge({ status }: { status: QuestionStatus }) {
  if (status === 'answered') {
    return (
      <span className="inline-flex items-center rounded-full border border-answered-border bg-answered-bg px-2.5 py-0.5 text-xs font-semibold text-answered-text">
        Answered
      </span>
    )
  }
  return (
    <span className="inline-flex items-center rounded-full border border-open-border bg-open-bg px-2.5 py-0.5 text-xs font-semibold text-open-text">
      Open
    </span>
  )
}
