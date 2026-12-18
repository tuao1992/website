import type { Timestamp } from 'firebase/firestore'

const formatter = new Intl.DateTimeFormat(undefined, {
  dateStyle: 'medium',
  timeStyle: 'short',
})

const dayFormatter = new Intl.DateTimeFormat(undefined, { dateStyle: 'medium' })

export function formatDay(timestamp: Timestamp): string {
  return dayFormatter.format(timestamp.toDate())
}

export function formatDate(timestamp: Timestamp | null): string {
  if (!timestamp) return 'Just now'
  return formatter.format(timestamp.toDate())
}
