export interface Assignment {
  id: number;
  title: string;
  courseName: string;
  maxXp: number;
  deadline: string;
  description?: string;
  checklist?: string;
  submissionStatus?: 'PENDING' | 'GRADED' | 'NEEDS_REVISION';
  submissions?: Submission[];
}

export interface AssignmentSummary {
  id: number;
  title: string;
  courseName: string;
  maxXp: number;
  deadline: string;
  submissionStatus: 'PENDING' | 'GRADED' | 'NEEDS_REVISION';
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
  user: unknown;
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