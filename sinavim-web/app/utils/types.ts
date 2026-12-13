export interface User {
  id: number
  username: string
  email: string
  displayName: string | null
}

export interface AuthResponse {
  token: string
  user: User
}

export interface TopicView {
  id: number
  code: string
  title: string
  sortOrder: number
  questionCount: number
}

export interface ThemeView {
  order: number
  title: string
  topics: TopicView[]
}

export interface CourseView {
  grade: number
  subject: string
  subjectTitle: string
  themes: ThemeView[]
}

export interface TopicRef {
  id: number
  code: string
  title: string
}

export interface QuestionView {
  position: number
  topicCode: string
  topicTitle: string
  text: string
  svg: string | null
  options: string[]
  selectedIndex: number | null
  timeSpentMs: number
  correctIndex: number | null
  explanation: string | null
}

export interface ResultView {
  correct: number
  wrong: number
  empty: number
  score: number
}

export type ExamStatus = 'IN_PROGRESS' | 'FINISHED'

export interface ExamView {
  id: number
  status: ExamStatus
  grade: number
  subject: string
  fromTopic: TopicRef
  toTopic: TopicRef
  questionCount: number
  durationSeconds: number
  startedAt: string
  endsAt: string
  finishedAt: string | null
  serverTime: string
  questions: QuestionView[]
  result: ResultView | null
}

export interface ExamSummary {
  id: number
  status: ExamStatus
  grade: number
  subject: string
  fromTopic: TopicRef
  toTopic: TopicRef
  questionCount: number
  startedAt: string
  finishedAt: string | null
  result: ResultView | null
}
