import { useState, useCallback, type FormEvent } from 'react'
import { useAuth } from '../contexts/AuthContext'

function initials(name: string): string {
  return name
    .split(' ')
    .map((w) => w[0] ?? '')
    .slice(0, 2)
    .join('')
    .toUpperCase()
}

function NotificationSection() {
  const supported = 'Notification' in window
  const [permission, setPermission] = useState<NotificationPermission>(
    supported ? Notification.permission : 'denied',
  )

  const requestPermission = useCallback(async () => {
    const result = await Notification.requestPermission()
    setPermission(result)
  }, [])

  if (!supported) return null

  return (
    <div className="rounded-2xl border border-border bg-surface p-5 shadow-sm">
      <h2 className="mb-3 text-sm font-semibold text-text">Notifications</h2>
      {permission === 'granted' && (
        <div className="flex items-center gap-2 text-sm text-answered-text">
          <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" strokeWidth="2" className="h-4 w-4 shrink-0">
            <circle cx="12" cy="12" r="10" />
            <path d="M9 12l2 2 4-4" strokeLinecap="round" strokeLinejoin="round" />
          </svg>
          <span>Enabled — you'll be notified when your questions are answered.</span>
        </div>
      )}
      {permission === 'default' && (
        <div className="space-y-3">
          <p className="text-sm text-muted">Get notified when your questions are answered.</p>
          <button
            onClick={requestPermission}
            className="rounded-xl bg-brand px-4 py-2 text-sm font-semibold text-white transition-colors hover:bg-brand-mid"
          >
            Enable notifications
          </button>
        </div>
      )}
      {permission === 'denied' && (
        <p className="text-sm text-muted">
          Notifications are blocked. Enable them in your browser settings for this site.
        </p>
      )}
    </div>
  )
}

function friendlyError(code: string): string {
  switch (code) {
    case 'auth/wrong-password':
    case 'auth/invalid-credential':
      return 'Your current password is incorrect.'
    case 'auth/weak-password':
      return 'New password must be at least 6 characters.'
    case 'auth/too-many-requests':
      return 'Too many attempts. Please wait a moment and try again.'
    case 'auth/network-request-failed':
      return 'Network error. Check your connection and try again.'
    default:
      return 'Could not change your password. Please try again.'
  }
}

export function AccountPage() {
  const { userDoc, firebaseUser, changeOwnPassword, logout } = useAuth()
  const [currentPassword, setCurrentPassword] = useState('')
  const [newPassword, setNewPassword] = useState('')
  const [confirmPassword, setConfirmPassword] = useState('')
  const [submitting, setSubmitting] = useState(false)
  const [error, setError] = useState<string | null>(null)
  const [success, setSuccess] = useState(false)

  async function handleSubmit(e: FormEvent) {
    e.preventDefault()
    setSuccess(false)
    if (newPassword.length < 6) {
      setError('New password must be at least 6 characters.')
      return
    }
    if (newPassword !== confirmPassword) {
      setError('New passwords do not match.')
      return
    }
    setSubmitting(true)
    setError(null)
    try {
      await changeOwnPassword(currentPassword, newPassword)
      setSuccess(true)
      setCurrentPassword('')
      setNewPassword('')
      setConfirmPassword('')
    } catch (err) {
      const code = (err as { code?: string }).code ?? ''
      setError(friendlyError(code))
    } finally {
      setSubmitting(false)
    }
  }

  const inputClass =
    'w-full rounded-xl border border-border bg-bg px-3 py-2.5 text-sm text-text placeholder:text-subtle transition-colors focus:border-brand focus:bg-surface focus:outline-none'

  return (
    <div className="flex flex-1 flex-col overflow-y-auto p-4">
      <div className="mx-auto w-full max-w-sm space-y-4">
        {/* Profile card */}
        <div className="rounded-2xl border border-border bg-surface p-5 shadow-sm">
          <div className="flex items-center gap-4">
            <div className="flex h-14 w-14 shrink-0 items-center justify-center rounded-full bg-brand">
              <span className="text-xl font-semibold text-white">
                {userDoc ? initials(userDoc.displayName) : '…'}
              </span>
            </div>
            <div className="min-w-0">
              <p className="truncate font-semibold text-text">{userDoc?.displayName}</p>
              <p className="truncate text-sm text-muted">{firebaseUser?.email}</p>
              {userDoc?.role === 'admin' && (
                <span className="mt-1 inline-block rounded-full bg-brand/10 px-2 py-0.5 text-xs font-semibold text-brand">
                  Admin
                </span>
              )}
            </div>
          </div>
          <button
            onClick={() => logout()}
            className="mt-4 w-full rounded-xl border border-border py-2 text-sm font-medium text-text transition-colors hover:bg-bg"
          >
            Sign out
          </button>
        </div>

        {/* Change password */}
        <div className="rounded-2xl border border-border bg-surface p-5 shadow-sm">
          <h2 className="mb-4 text-sm font-semibold text-text">Change password</h2>
          <form onSubmit={handleSubmit} className="space-y-3">
            <input
              type="password"
              placeholder="Current password"
              autoComplete="current-password"
              value={currentPassword}
              onChange={(e) => setCurrentPassword(e.target.value)}
              disabled={submitting}
              className={inputClass}
            />
            <input
              type="password"
              placeholder="New password"
              autoComplete="new-password"
              value={newPassword}
              onChange={(e) => setNewPassword(e.target.value)}
              disabled={submitting}
              className={inputClass}
            />
            <input
              type="password"
              placeholder="Confirm new password"
              autoComplete="new-password"
              value={confirmPassword}
              onChange={(e) => setConfirmPassword(e.target.value)}
              disabled={submitting}
              className={inputClass}
            />

            {error && <p className="rounded-lg bg-danger-bg px-3 py-2 text-sm text-danger">{error}</p>}
            {success && (
              <p className="rounded-lg bg-answered-bg px-3 py-2 text-sm text-answered-text">
                Password updated.
              </p>
            )}

            <button
              type="submit"
              disabled={submitting}
              className="w-full rounded-xl bg-brand py-2.5 text-sm font-semibold text-white transition-colors hover:bg-brand-mid disabled:opacity-60"
            >
              {submitting ? 'Updating…' : 'Update password'}
            </button>
          </form>
        </div>

        <NotificationSection />

        {userDoc?.role === 'admin' && (
          <p className="px-1 text-xs text-subtle">
            To reset another user's password, run{' '}
            <code className="rounded bg-border px-1 py-0.5">npm run reset-password -- &lt;email&gt;</code> from
            the project.
          </p>
        )}
      </div>
    </div>
  )
}
