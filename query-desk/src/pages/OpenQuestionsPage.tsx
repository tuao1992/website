import { useQuestions } from '../hooks/useQuestions'
import { AskQuestionForm } from '../components/questions/AskQuestionForm'
import { QuestionList } from '../components/questions/QuestionList'
import { RefreshButton } from '../components/common/RefreshButton'

export function OpenQuestionsPage() {
  const { questions, loading, error, refresh, refreshing } = useQuestions('open')

  return (
    <div className="flex min-h-0 flex-1 flex-col">
      <div className="flex-1 overflow-y-auto">
        <div className="flex items-center justify-between px-4 pb-2 pt-4">
          <h2 className="text-xs font-semibold uppercase tracking-wide text-muted">
            Open{!loading && ` · ${questions.length}`}
          </h2>
          <RefreshButton onRefresh={refresh} refreshing={refreshing} />
        </div>
        <QuestionList
          questions={questions}
          loading={loading}
          error={error}
          onRetry={refresh}
          emptyMessage="No open questions right now."
        />
      </div>
      <AskQuestionForm />
    </div>
  )
}
