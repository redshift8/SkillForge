import axios from 'axios';
import type {
  Assignment,
  AssignmentSummary,
  Submission,
  QuestProgress,
  QuestProgressResponse,
  Badge,
  LeaderboardEntry,
  UserProfile,
  StudentProfileResponse,
  XpTransactionResponse,
  Course,
  DashboardResponse,
  StudentGroupResponse,
  CourseResponse,
  ProfileResponse,
  UserResponse,
  AuthResponse,
} from './types';

const api = axios.create({
  baseURL: '/api',
  headers: { 'Content-Type': 'application/json' },
});

api.interceptors.request.use((config) => {
  const auth = localStorage.getItem('skillforge-auth');
  if (auth) {
    try {
      const { state } = JSON.parse(auth);
      if (state?.tokens?.accessToken) {
        config.headers.Authorization = `Bearer ${state.tokens.accessToken}`;
      }
    } catch {}
  }
  return config;
});

export const assignmentsApi = {
  list: (params?: { courseId?: number; status?: string }) =>
    api.get<AssignmentSummary[]>('/assignments', { params }),

  get: (id: number) =>
    api.get<Assignment>(`/assignments/${id}`),

  create: (data: { title: string; courseId: number; maxXp: number; deadline: string; description?: string; checklist?: string }) =>
    api.post<Assignment>('/assignments', data),
};

export const submissionsApi = {
  submit: (data: { assignmentId: number; studentComment: string; attachments: { artifactType: string; url: string }[] }) =>
    api.post<Submission>('/submissions', data),

  pending: (courseId?: number) =>
    api.get<Submission[]>('/submissions/pending', { params: { courseId } }),

  grade: (id: number, data: { grade: number; xpAwarded: number; status: 'PENDING' | 'GRADED' | 'NEEDS_REVISION'; instructorFeedback?: string }) =>
    api.put<Submission>(`/submissions/${id}/grade`, data),
};

export const questsApi = {
  list: () =>
    api.get<QuestProgressResponse[]>('/quests'),
};

export const leaderboardApi = {
  list: (params?: { groupId?: number; sortBy?: string }) =>
    api.get<LeaderboardEntry[]>('/leaderboard', { params }),
};

export const dashboardApi = {
  student: () =>
    api.get<DashboardResponse>('/dashboard/student'),

  instructor: () =>
    api.get<DashboardResponse>('/dashboard/instructor'),
};

export const profileApi = {
  me: () =>
    api.get<ProfileResponse>('/profile/me'),
};

export const coursesApi = {
  list: () =>
    api.get<CourseResponse[]>('/courses'),

  create: (data: { code: string; title: string; description: string; semester: string }) =>
    api.post<CourseResponse>('/courses', data),
};

export const notificationsApi = {
  list: () =>
    api.get<{ id: number; type: string; title: string; message: string; read: boolean; createdAt: string }[]>('/notifications'),

  readAll: () =>
    api.patch('/notifications/read-all'),
};

export const authApi = {
  login: (email: string, password: string) =>
    api.post<AuthResponse>('/auth/login', { email, password }),

  register: (data: { email: string; password: string; firstName: string; lastName: string; role: 'STUDENT' | 'INSTRUCTOR'; instructorInviteCode?: string }) =>
    api.post<AuthResponse>('/auth/register', data),

  me: () =>
    api.get<UserResponse>('/auth/me'),

  logout: () =>
    api.post('/auth/logout'),
};

export default api;