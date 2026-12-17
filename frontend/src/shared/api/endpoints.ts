import axios, { AxiosError, InternalAxiosRequestConfig } from 'axios';
import type {
  Assignment,
  AssignmentSummary,
  Page,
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
import { useAuthStore } from '@/features/auth/authStore';

const api = axios.create({
  baseURL: import.meta.env.VITE_API_URL || '/api',
  headers: { 'Content-Type': 'application/json' },
  withCredentials: true,
});

let isRefreshing = false;
let failedQueue: Array<{
  resolve: (token: string) => void;
  reject: (error: Error) => void;
}> = [];

const processQueue = (error: Error | null, token: string | null = null) => {
  failedQueue.forEach((prom) => {
    if (error) {
      prom.reject(error);
    } else {
      prom.resolve(token!);
    }
  });
  failedQueue = [];
};

api.interceptors.request.use((config: InternalAxiosRequestConfig) => {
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

api.interceptors.response.use(
  (response) => response,
  async (error: AxiosError) => {
    const originalRequest = error.config as InternalAxiosRequestConfig & { _retry?: boolean };

    if (error.response?.status === 401 && originalRequest && !originalRequest._retry) {
      if (isRefreshing) {
        return new Promise((resolve, reject) => {
          failedQueue.push({ resolve, reject });
        })
          .then((token) => {
            originalRequest.headers.Authorization = `Bearer ${token}`;
            return api(originalRequest);
          })
          .catch((err) => Promise.reject(err));
      }

      originalRequest._retry = true;
      isRefreshing = true;

      try {
        // Бэкенд принимает refreshToken только в теле запроса (cookie не используется)
        const refreshToken = useAuthStore.getState().tokens?.refreshToken;
        if (!refreshToken) {
          throw new Error('Нет refresh-токена');
        }
        const response = await axios.post<{ token: string; refreshToken: string }>(
          '/api/auth/refresh',
          { refreshToken },
          { headers: { 'Content-Type': 'application/json' } }
        );
        const newAccessToken = response.data.token;
        useAuthStore.getState().updateTokens({
          accessToken: newAccessToken,
          refreshToken: response.data.refreshToken ?? refreshToken,
        });

        processQueue(null, newAccessToken);
        originalRequest.headers.Authorization = `Bearer ${newAccessToken}`;
        return api(originalRequest);
      } catch (refreshError) {
        processQueue(refreshError as Error, null);
        useAuthStore.getState().logout();
        if (typeof window !== 'undefined') {
          window.location.href = '/login';
        }
        return Promise.reject(refreshError);
      } finally {
        isRefreshing = false;
      }
    }

    return Promise.reject(error);
  }
);

export const assignmentsApi = {
  list: (params?: { courseId?: number; status?: string; page?: number; size?: number }) =>
    api.get<Page<AssignmentSummary>>('/assignments', { params }),

  get: (id: number) =>
    api.get<Assignment>(`/assignments/${id}`),

  create: (data: { title: string; courseId: number; maxXp: number; deadline: string; description?: string; checklist?: string }) =>
    api.post<Assignment>('/assignments', data),

  updateJudgeConfig: (id: number, data: { starterCode: string | null; testCases: { inputData: string | null; expectedOutput: string; orderIndex?: number; isHidden: boolean }[] }) =>
    api.put<Assignment>(`/assignments/${id}/tests`, data),
};

export const submissionsApi = {
  submit: (data: { assignmentId: number; studentComment: string; code?: string | null; attachments: { artifactType: string; url: string }[] }) =>
    api.post<Submission>('/submissions', data),

  pending: (courseId?: number) =>
    api.get<Page<Submission>>('/submissions/pending', { params: { courseId } }),

  grade: (id: number, data: { grade: number; xpAwarded: number; status: 'PENDING' | 'GRADED' | 'NEEDS_REVISION'; instructorFeedback?: string }) =>
    api.put<Submission>(`/submissions/${id}/grade`, data),
};

export const questsApi = {
  list: () =>
    api.get<Page<QuestProgressResponse>>('/quests'),
};

export const leaderboardApi = {
  list: (params?: { groupId?: number; sortBy?: string; page?: number; size?: number }) =>
    api.get<Page<LeaderboardEntry>>('/leaderboard', { params }),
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

export const enrollmentApi = {
  students: (courseId: number) =>
    api.get<UserResponse[]>(`/courses/${courseId}/students`),

  search: (courseId: number, q: string) =>
    api.get<UserResponse[]>(`/courses/${courseId}/students/search`, { params: { q } }),

  enroll: (courseId: number, studentId: number) =>
    api.put(`/courses/${courseId}/students/${studentId}`),

  unenroll: (courseId: number, studentId: number) =>
    api.delete(`/courses/${courseId}/students/${studentId}`),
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

  register: (data: { email: string; password: string; firstName: string; lastName: string; role: 'STUDENT' | 'INSTRUCTOR' | 'ADMIN'; instructorInviteCode?: string }) =>
    api.post<AuthResponse>('/auth/register', data),

  refresh: (refreshToken: string) =>
    api.post<AuthResponse>('/auth/refresh', { refreshToken }),

  me: () =>
    api.get<UserResponse>('/auth/me'),

  logout: () =>
    api.post('/auth/logout'),
};

export interface AdminUserUpdate { role: 'STUDENT' | 'INSTRUCTOR' | 'ADMIN'; }
export interface AdminSubmissionUpdate { grade?: number; xpAwarded?: number; status?: 'PENDING' | 'GRADED' | 'NEEDS_REVISION'; instructorFeedback?: string; }
export interface AdminQuest { id: number; title: string; type: string; targetCount: number; rewardXp: number; }

export const adminApi = {
  stats: () => api.get<AdminStats>('/admin/stats'),
  listUsers: () => api.get<UserResponse[]>('/admin/users'),
  createUser: (data: { email: string; password: string; firstName: string; lastName: string; role: 'STUDENT' | 'INSTRUCTOR' | 'ADMIN' }) =>
    api.post<UserResponse>('/admin/users', data),
  changeRole: (id: number, data: AdminUserUpdate) =>
    api.put<UserResponse>(`/admin/users/${id}/role`, data),
  deleteUser: (id: number) => api.delete<void>(`/admin/users/${id}`),
  listCourses: () => api.get<CourseResponse[]>('/admin/courses'),
  updateCourse: (id: number, data: { code?: string; title?: string; description?: string; semester?: string }) =>
    api.put<CourseResponse>(`/admin/courses/${id}`, data),
  deleteCourse: (id: number) => api.delete<void>(`/admin/courses/${id}`),
  listAssignments: () => api.get<AssignmentSummary[]>('/admin/assignments'),
  updateAssignment: (id: number, data: { title?: string; description?: string; checklist?: string; maxXp?: number; deadline?: string | null }) =>
    api.put<AssignmentSummary>(`/admin/assignments/${id}`, data),
  deleteAssignment: (id: number) => api.delete<void>(`/admin/assignments/${id}`),
  listSubmissions: () => api.get<Submission[]>('/admin/submissions'),
  overrideSubmission: (id: number, data: AdminSubmissionUpdate) =>
    api.put<Submission>(`/admin/submissions/${id}/grade`, data),
  listQuests: () => api.get<AdminQuest[]>('/admin/quests'),
  createQuest: (data: { title: string; type: string; targetCount: number; rewardXp: number }) =>
    api.post<AdminQuest>('/admin/quests', data),
  updateQuest: (id: number, data: Partial<{ title: string; type: string; targetCount: number; rewardXp: number }>) =>
    api.put<AdminQuest>(`/admin/quests/${id}`, data),
  deleteQuest: (id: number) => api.delete<void>(`/admin/quests/${id}`),
};

export interface AdminStats {
  users: number; students: number; instructors: number; admins: number;
  courses: number; assignments: number; submissions: number;
  pendingSubmissions: number; gradedSubmissions: number; totalXpAwarded: number;
}

export default api;