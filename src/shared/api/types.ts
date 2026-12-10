export interface Assignment {
  id: string;
  title: string;
  description: string;
  courseId: string;
  courseName: string;
  deadline: string;
  xpReward: number;
  checklist: ChecklistItem[];
  status: 'DRAFT' | 'PUBLISHED' | 'ARCHIVED';
  createdAt: string;
  updatedAt: string;
}

export interface ChecklistItem {
  id: string;
  text: string;
  order: number;
}

export interface Submission {
  id: string;
  assignmentId: string;
  studentId: string;
  studentName: string;
  attemptNumber: number;
  repoUrl: string;
  demoUrl?: string;
  status: 'PENDING' | 'GRADED' | 'NEEDS_REVISION';
  grade?: number;
  feedback?: string;
  submittedAt: string;
  gradedAt?: string;
}

export interface Quest {
  id: string;
  title: string;
  description: string;
  type: 'DAILY' | 'WEEKLY' | 'SPRINT';
  progress: number;
  maxProgress: number;
  xpReward: number;
  completed: boolean;
  expiresAt: string;
}

export interface Badge {
  id: string;
  name: string;
  description: string;
  icon: string;
  rarity: 'COMMON' | 'RARE' | 'EPIC' | 'LEGENDARY';
  earnedAt?: string;
}

export interface LeaderboardEntry {
  rank: number;
  userId: string;
  fullName: string;
  avatarUrl?: string;
  xp: number;
  level: number;
  streak: number;
}

export interface UserProfile {
  id: string;
  email: string;
  fullName: string;
  role: 'STUDENT' | 'INSTRUCTOR';
  avatarUrl?: string;
  xp: number;
  level: number;
  streak: number;
  badges: Badge[];
  xpLog: XpLogEntry[];
}

export interface XpLogEntry {
  id: string;
  amount: number;
  reason: string;
  source: 'ASSIGNMENT' | 'QUEST' | 'BONUS' | 'STREAK';
  createdAt: string;
}

export interface Course {
  id: string;
  name: string;
  description: string;
  instructorId: string;
  groups: Group[];
}

export interface Group {
  id: string;
  name: string;
  courseId: string;
  students: string[];
}