import axios from 'axios';
import type { Assignment, Submission, Quest, Badge, LeaderboardEntry, UserProfile, Course, Group } from './types';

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
  list: (params?: { courseId?: string; status?: string; search?: string }) =>
    api.get<Assignment[]>('/assignments', { params }),

  get: (id: string) =>
    api.get<Assignment>(`/assignments/${id}`),

  create: (data: Partial<Assignment>) =>
    api.post<Assignment>('/assignments', data),

  update: (id: string, data: Partial<Assignment>) =>
    api.patch<Assignment>(`/assignments/${id}`, data),

  delete: (id: string) =>
    api.delete(`/assignments/${id}`),

  submit: (id: string, data: { repoUrl: string; demoUrl?: string }) =>
    api.post<Submission>(`/assignments/${id}/submit`, data),

  getSubmissions: (id: string) =>
    api.get<Submission[]>(`/assignments/${id}/submissions`),

  grade: (submissionId: string, data: { grade: number; feedback?: string }) =>
    api.post<Submission>(`/submissions/${submissionId}/grade`, data),
};

export const questsApi = {
  list: (type?: 'DAILY' | 'WEEKLY' | 'SPRINT') =>
    api.get<Quest[]>('/quests', { params: { type } }),

  get: (id: string) =>
    api.get<Quest>(`/quests/${id}`),

  claim: (id: string) =>
    api.post<{ xpGained: number }>(`/quests/${id}/claim`),
};

export const leaderboardApi = {
  list: (params?: { groupId?: string; courseId?: string; limit?: number }) =>
    api.get<LeaderboardEntry[]>('/leaderboard', { params }),
};

export const profileApi = {
  me: () =>
    api.get<UserProfile>('/profile/me'),

  update: (data: Partial<UserProfile>) =>
    api.patch<UserProfile>('/profile/me', data),

  getXpLog: () =>
    api.get<UserProfile['xpLog']>('/profile/me/xp-log'),

  getBadges: () =>
    api.get<Badge[]>('/profile/me/badges'),
};

export const coursesApi = {
  list: () =>
    api.get<Course[]>('/courses'),

  get: (id: string) =>
    api.get<Course>(`/courses/${id}`),

  create: (data: Partial<Course>) =>
    api.post<Course>('/courses', data),

  getGroups: (courseId: string) =>
    api.get<Group[]>(`/courses/${courseId}/groups`),
};

export const authApi = {
  login: (email: string, password: string) =>
    api.post<{ user: UserProfile; tokens: { accessToken: string; refreshToken: string } }>('/auth/login', { email, password }),

  register: (data: { email: string; password: string; fullName: string; role: 'STUDENT' | 'INSTRUCTOR' }) =>
    api.post<{ user: UserProfile; tokens: { accessToken: string; refreshToken: string } }>('/auth/register', data),

  refresh: (refreshToken: string) =>
    api.post<{ accessToken: string; refreshToken: string }>('/auth/refresh', { refreshToken }),

  logout: () =>
    api.post('/auth/logout'),

  me: () =>
    api.get<UserProfile>('/auth/me'),
};

export default api;