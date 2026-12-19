export interface User {
  id: number
  username: string
  email: string
  displayName: string | null
  role: 'USER' | 'ADMIN'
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

export interface CourseSummary {
  grade: number
  subject: string
  subjectTitle: string
  topicCount: number
  questionCount: number
  available: boolean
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
  passage: string | null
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
  subjectTitle: string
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
  subjectTitle: string
  fromTopic: TopicRef
  toTopic: TopicRef
  questionCount: number
  startedAt: string
  finishedAt: string | null
  result: ResultView | null
}

// ---- Yönetim paneli ----

export interface AdminTotals {
  users: number
  usersLast7d: number
  usersLast30d: number
  googleUsers: number
  activeUsersLast7d: number
  exams: number
  finishedExams: number
  examsLast7d: number
  avgScore: number | null
  answeredQuestions: number
  avgMsPerQuestion: number
}

export interface DailyPoint {
  date: string
  signups: number
  exams: number
}

export interface ScoreBucket {
  label: string
  from: number
  to: number
  count: number
}

export interface TopicStat {
  code: string
  title: string
  grade: number
  subject: string
  subjectTitle: string
  theme: number
  asked: number
  correct: number
  empty: number
  avgMs: number
}

export interface AdminUserRow {
  id: number
  username: string
  email: string
  displayName: string | null
  role: 'USER' | 'ADMIN'
  hasPassword: boolean
  hasGoogle: boolean
  createdAt: string
  lastLoginAt: string | null
  examCount: number
  finishedCount: number
  avgScore: number | null
  bestScore: number | null
  lastExamAt: string | null
  totalTimeMs: number
}

export interface AdminOverview {
  totals: AdminTotals
  daily: DailyPoint[]
  scores: ScoreBucket[]
  topics: TopicStat[]
  recentUsers: AdminUserRow[]
  topUsers: AdminUserRow[]
}

export interface Page<T> {
  items: T[]
  total: number
  page: number
  size: number
}

export interface AdminUserDetail {
  user: AdminUserRow
  exams: ExamSummary[]
  topics: TopicStat[]
}

export interface AdminExamRow {
  id: number
  userId: number
  username: string
  grade: number
  subject: string
  subjectTitle: string
  fromTopicCode: string
  fromTopicTitle: string
  toTopicCode: string
  toTopicTitle: string
  questionCount: number
  startedAt: string
  finishedAt: string | null
  correct: number | null
  wrong: number | null
  empty: number | null
  score: number | null
  totalTimeMs: number
}

export interface AdminExamDetail {
  user: { id: number, username: string, displayName: string | null }
  exam: ExamView
}
