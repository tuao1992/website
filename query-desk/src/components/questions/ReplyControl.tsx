import { useState } from 'react'
import { submitReply, setDueDate } from '../../lib/firebase'
import { useAuth } from '../../contexts/AuthContext'
import type { Question } from '../../types'

function toDateInputValue(ts: import('firebase/firestore').Timestamp | null): string {
  if (!ts) return ''
  const d = ts.toDate()
  return `${d.getFullYear()}-${String(d.getMonth() + 1).padStart(2, '0')}-${String(d.getDate()).padStart(2, '0')}`
}

export function ReplyControl({ question }: { question: Question }) {
  const { userDoc } = useAuth()
  const isEdit = question.status === 'answered'
  const [expanded, setExpanded] = useState(false)
  const [text, setText] = useState(question.replyText ?? '')
  const [dueDateStr, setDueDateStr] = useState(toDateInputValue(question.dueDate))
  const [submitting, setSubmitting] = useState(false)
  const [error, setError] = useState<string | null>(null)

  function parseDueDate(): Date | null {
    if (!dueDateStr) return null
    const d = new Date(dueDateStr + 'T00:00:00')
    return isNaN(d.getTime()) ? null : d
  }

  async function handleSubmit() {
    if (!text.trim()) {
      setError('Reply cannot be empty.')
      return
    }
    if (!userDoc) return
    setSubmitting(true)
    setError(null)
    try {
      await submitReply(question.id, text.trim(), userDoc.displayName, parseDueDate())
      setExpanded(false)
    } catch (err) {
      console.error(err)
      setError('Could not save your reply. Please try again.')
    } finally {
      setSubmitting(false)
    }
  }

  async function handleSetDueDate() {
    setSubmitting(true)
    setError(null)
    try {
      await setDueDate(question.id, parseDueDate())
      setExpanded(false)
    } catch (err) {
      console.error(err)
      setError('Could not update due date. Please try again.')
    } finally {
      setSubmitting(false)
    }
  }

  function handleCancel() {
    setExpanded(false)
    setText(question.replyText ?? '')
    setDueDateStr(toDateInputValue(question.dueDate))
    setError(null)
  }

  if (!expanded) {
    return (
      <div className="mt-3 flex flex-wrap items-center gap-3 border-t border-border pt-3">
        <button
          onClick={() => setExpanded(true)}
          className="text-xs font-semibold text-brand hover:text-brand-mid transition-colors"
        >
          {isEdit ? 'Edit reply' : 'Reply'}
        </button>
        {!isEdit && (
          <button
            onClick={() => setExpanded(true)}
            className="text-xs font-medium text-muted hover:text-brand transition-colors"
          >
            Set due date
          </button>
        )}
      </div>
    )
  }

  return (
    <div className="mt-3 space-y-3 border-t border-border pt-3">
      <textarea
        value={text}
        onChange={(e) => setText(e.target.value)}
        rows={3}
        autoFocus
        disabled={submitting}
        placeholder="Type your reply…"
        className="w-full rounded-xl border border-border bg-bg px-3 py-2 text-sm text-text placeholder:text-subtle transition-colors focus:border-brand focus:bg-surface focus:outline-none"
      />

      <div className="flex flex-wrap items-center gap-2">
        <label className="text-xs font-medium text-muted">Due by</label>
        <input
          type="date"
          value={dueDateStr}
          onChange={(e) => setDueDateStr(e.target.value)}
          disabled={submitting}
          className="rounded-lg border border-border bg-bg px-2 py-1 text-sm text-text focus:border-brand focus:outline-none"
        />
        {dueDateStr && (
          <button
            type="button"
            onClick={() => setDueDateStr('')}
            className="text-xs text-subtle hover:text-danger transition-colors"
          >
            Clear
          </button>
        )}
      </div>

      {error && <p className="text-xs text-danger">{error}</p>}

      <div className="flex flex-wrap gap-2">
        <button
          onClick={handleSubmit}
          disabled={submitting}
          className="rounded-xl bg-brand px-4 py-1.5 text-xs font-semibold text-white hover:bg-brand-mid disabled:opacity-60 transition-colors"
        >
          {submitting ? 'Saving…' : 'Send reply'}
        </button>
        {question.status === 'open' && (
          <button
            onClick={handleSetDueDate}
            disabled={submitting}
            className="rounded-xl border border-border px-4 py-1.5 text-xs font-medium text-muted hover:border-brand hover:text-brand disabled:opacity-60 transition-colors"
          >
            Save due date only
          </button>
        )}
        <button
          onClick={handleCancel}
          disabled={submitting}
          className="px-2 py-1.5 text-xs font-medium text-muted hover:text-text transition-colors"
        >
          Cancel
        </button>
      </div>
    </div>
  )
}
