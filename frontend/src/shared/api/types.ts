export interface Page<T> {
  content: T[];
  totalElements: number;
  totalPages: number;
  number: number;
  size: number;
  first: boolean;
  last: boolean;
  empty: boolean;
}

export interface Assignment {
  id: number;
  title: string;
  courseName: string;
  courseId: number;
  maxXp: number;
  deadline: string | null;
  description?: string | null;
  checklist?: string | null;
  submissionStatus?: 'PENDING' | 'GRADED' | 'NEEDS_REVISION' | null;
  submissions?: Submission[];
  starterCode?: string | null;
  testCases?: TestCase[] | null;
}

export interface TestCase {
  id: number;
  inputData: string | null;
  expectedOutput: string;
  orderIndex: number;
  isHidden: boolean;
}

export interface JudgeTestResult {
  index: number;
  passed: boolean;
  expected: string | null;
  actual: string | null;
  hidden: boolean;
}

export interface AssignmentSummary {
  id: number;
  title: string;
  courseName: string;
  maxXp: number;
  deadline: string | null;
  description: string | null;
  checklist: string | null;
  submissionStatus: 'PENDING' | 'GRADED' | 'NEEDS_REVISION' | null;
  submissions: Submission[] | null;
}

export interface ChecklistItem {
  id: string;
  text: string;
  order: number;
}

export interface Submission {
  id: number;
  assignmentId: number;
  studentName: string;
  studentComment: string;
  grade?: number;
  xpAwarded?: number;
  status: 'PENDING' | 'GRADED' | 'NEEDS_REVISION';
  attemptNumber: number;
  isLatest: boolean;
  instructorFeedback?: string;
  submittedAt: string;
  attachments?: Attachment[];
  code?: string | null;
  judgePassed?: number | null;
  judgeTotal?: number | null;
  judgeResults?: JudgeTestResult[] | null;
}

export interface Attachment {
  artifactType: string;
  url: string;
}

export interface QuestProgress {
  id: number;
  title: string;
  type: string;
  currentProgress: number;
  targetCount: number;
  rewardXp: number;
  isCompleted: boolean;
}

export interface Badge {
  id: number;
  name: string;
  description: string;
  icon: string;
  isUnlocked: boolean;
}

export interface LeaderboardEntry {
  rank: number;
  studentId: number;
  fullName: string;
  level: number;
  currentXp: number;
  streakDays: number;
  topBadges: string[];
}

export interface UserProfile {
  id: number;
  email: string;
  fullName: string;
  role: 'STUDENT' | 'INSTRUCTOR';
  profile?: StudentProfileResponse;
  badges?: Badge[];
  xpTransactions?: XpTransactionResponse[];
  activityByDay?: Map<string, unknown>[];
}

export interface StudentProfileResponse {
  level: number;
  currentXp: number;
  streakDays: number;
  lastActivityDate?: string;
}

export interface XpTransactionResponse {
  id: number;
  amount: number;
  reason: string;
  source: 'ASSIGNMENT' | 'QUEST' | 'BONUS' | 'STREAK';
  createdAt: string;
}

export interface Course {
  id: number;
  code: string;
  title: string;
  description: string;
  semester: string;
}

export interface DashboardResponse {
  user: UserResponse;
  activeQuests: QuestProgress[];
  assignments: Assignment[];
  recentActivity: Record<string, unknown>[];
  unreadNotificationsCount: number;
  courses: Course[];
  groups: StudentGroupResponse[];
  pendingSubmissionsCount: number;
}

export interface StudentGroupResponse {
  id: number;
  name: string;
  courseId: number;
}

export interface CourseResponse {
  id: number;
  code: string;
  title: string;
  description: string;
  semester: string;
}

export interface ProfileResponse {
  user: UserResponse;
  profile: StudentProfileResponse;
  badges: Badge[];
  xpTransactions: XpTransactionResponse[];
  activityByDay: Record<string, unknown>[];
}

export interface UserResponse {
  id: number;
  email: string;
  fullName: string;
  role: 'STUDENT' | 'INSTRUCTOR';
  profile?: StudentProfileResponse;
}

export interface AuthResponse {
  token: string;
  refreshToken: string;
  user: UserResponse;
}

export interface QuestProgressResponse {
  id: number;
  title: string;
  type: string;
  currentProgress: number;
  targetCount: number;
  rewardXp: number;
  isCompleted: boolean;
}