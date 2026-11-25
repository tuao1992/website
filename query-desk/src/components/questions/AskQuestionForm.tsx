import { useState, type FormEvent } from 'react'
import { createQuestion } from '../../lib/firebase'
import { useAuth } from '../../contexts/AuthContext'

export function AskQuestionForm() {
  const { firebaseUser, userDoc } = useAuth()
  const [text, setText] = useState('')
  const [submitting, setSubmitting] = useState(false)
  const [error, setError] = useState<string | null>(null)

  async function handleSubmit(e: FormEvent) {
    e.preventDefault()
    if (!text.trim()) {
      setError('Type a question before submitting.')
      return
    }
    if (!firebaseUser || !userDoc) return
    setSubmitting(true)
    setError(null)
    try {
      await createQuestion(text.trim(), firebaseUser.uid, userDoc.displayName)
      setText('')
    } catch (err) {
      console.error(err)
      setError('Could not post your question. Please try again.')
    } finally {
      setSubmitting(false)
    }
  }

  return (
    <div className="shrink-0 border-t border-border bg-surface px-4 py-3">
      <form onSubmit={handleSubmit}>
        <div className="flex items-end gap-2">
          <textarea
            value={text}
            onChange={(e) => setText(e.target.value)}
            rows={1}
            disabled={submitting}
            placeholder="Ask a question…"
            className="flex-1 resize-none rounded-xl border border-border bg-bg px-3 py-2 text-sm text-text placeholder:text-subtle transition-colors focus:border-brand focus:bg-surface focus:outline-none"
            style={{ maxHeight: '80px', overflowY: 'auto' }}
            onInput={(e) => {
              const el = e.currentTarget
              el.style.height = 'auto'
              el.style.height = `${Math.min(el.scrollHeight, 80)}px`
            }}
          />
          <button
            type="submit"
            disabled={submitting || !text.trim()}
            className="flex h-9 w-9 shrink-0 items-center justify-center rounded-xl bg-brand text-white transition-opacity hover:opacity-90 disabled:opacity-40"
          >
            <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" strokeWidth="2" className="h-4 w-4">
              <path d="M22 2L11 13M22 2l-7 20-4-9-9-4 20-7z" strokeLinecap="round" strokeLinejoin="round" />
            </svg>
          </button>
        </div>
        {error && <p className="mt-1.5 text-xs text-danger">{error}</p>}
      </form>
    </div>
  )
}
