import { useAuth } from '../../contexts/AuthContext'
import { useQuestions } from '../../hooks/useQuestions'
import { useNotifications } from '../../hooks/useNotifications'

export function NotificationWatcher() {
  const { firebaseUser } = useAuth()
  const { questions } = useQuestions()
  useNotifications(questions, firebaseUser?.uid ?? null)
  return null
}
