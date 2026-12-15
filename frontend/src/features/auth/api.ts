import axios from 'axios';
import type { LoginCredentials, RegisterData, User, AuthTokens } from './types';
import { useAuthStore } from './authStore';

const api = axios.create({
  baseURL: import.meta.env.VITE_API_URL || '/api',
  headers: { 'Content-Type': 'application/json' },
  withCredentials: true,
});

api.interceptors.request.use((config) => {
  const { tokens } = useAuthStore.getState();
  if (tokens?.accessToken) {
    config.headers.Authorization = `Bearer ${tokens.accessToken}`;
  }
  return config;
});

export const authApi = {
  login: (credentials: LoginCredentials) =>
    api.post<{ token: string; refreshToken: string; user: User }>('/auth/login', credentials),

  register: (data: RegisterData) =>
    api.post<{ token: string; refreshToken: string; user: User }>('/auth/register', data),

  refresh: (refreshToken: string) =>
    api.post<{ token: string; refreshToken: string; user: User }>('/auth/refresh', { refreshToken }),

  me: () =>
    api.get<User>('/auth/me'),

  logout: (refreshToken?: string) =>
    api.post('/auth/logout', { refreshToken }),
};

export default api;