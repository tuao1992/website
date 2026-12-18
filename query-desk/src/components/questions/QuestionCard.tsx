import { useAuth } from '../../contexts/AuthContext'
import { formatDate, formatDay } from '../../lib/formatDate'
import type { Question } from '../../types'
import { StatusBadge } from './StatusBadge'
import { ReplyControl } from './ReplyControl'

export function QuestionCard({ question }: { question: Question }) {
  const { userDoc } = useAuth()
  const isAdmin = userDoc?.role === 'admin'

  return (
    <div className="rounded-2xl border border-border bg-surface p-4 shadow-sm">
      <div className="mb-3 flex items-center justify-between gap-2">
        <StatusBadge status={question.status} />
        {question.dueDate && question.status === 'open' && (
          <span className="shrink-0 rounded-full border border-open-border bg-open-bg px-2.5 py-0.5 text-xs font-medium text-open-text">
            Due {formatDay(question.dueDate)}
          </span>
        )}
      </div>

      <p className="text-sm leading-relaxed text-text">{question.questionText}</p>

      <p className="mt-2 text-xs text-muted">
        Asked by {question.raisedByName} · {formatDate(question.dateRaised)}
      </p>

      {question.status === 'answered' && (
        <div className="mt-3 rounded-xl border border-border bg-bg p-3">
          <p className="whitespace-pre-wrap text-sm text-text">{question.replyText}</p>
          <p className="mt-1.5 text-xs text-muted">
            Answered by {question.replyByName} · {formatDate(question.replyDate)}
          </p>
        </div>
      )}

      {isAdmin && <ReplyControl question={question} />}
    </div>
  )
}
