import axios from 'axios';
import type { LoginCredentials, RegisterData, User, AuthTokens } from './types';

const api = axios.create({
  baseURL: '/api',
  headers: { 'Content-Type': 'application/json' },
});

api.interceptors.request.use((config) => {
  const tokens = localStorage.getItem('skillforge-auth');
  if (tokens) {
    try {
      const { state } = JSON.parse(tokens);
      if (state?.tokens?.accessToken) {
        config.headers.Authorization = `Bearer ${state.tokens.accessToken}`;
      }
    } catch {}
  }
  return config;
});

let isRefreshing = false;
let failedQueue: Array<{
  resolve: (value: string) => void;
  reject: (reason: Error) => void;
}> = [];

const processQueue = (error: Error | null, token: string | null = null) => {
  failedQueue.forEach((prom) => {
    if (error) prom.reject(error);
    else prom.resolve(token!);
  });
  failedQueue = [];
};

api.interceptors.response.use(
  (response) => response,
  async (error) => {
    const originalRequest = error.config;
    if (error.response?.status === 401 && !originalRequest._retry) {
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
        const tokens = localStorage.getItem('skillforge-auth');
        if (tokens) {
          const { state } = JSON.parse(tokens);
          const response = await axios.post('/api/auth/refresh', {
            refreshToken: state.tokens?.refreshToken,
          });
          const { accessToken, refreshToken } = response.data;
          const newState = { ...state, tokens: { accessToken, refreshToken } };
          localStorage.setItem('skillforge-auth', JSON.stringify({ state: newState }));
          api.defaults.headers.Authorization = `Bearer ${accessToken}`;
          originalRequest.headers.Authorization = `Bearer ${accessToken}`;
          processQueue(null, accessToken);
          return api(originalRequest);
        }
      } catch (err) {
        processQueue(err as Error, null);
        localStorage.removeItem('skillforge-auth');
        window.location.href = '/login';
        return Promise.reject(err);
      } finally {
        isRefreshing = false;
      }
    }
    return Promise.reject(error);
  }
);

export const authApi = {
  login: (credentials: LoginCredentials) =>
    api.post<{ token: string; user: User }>('/auth/login', credentials),

  register: (data: RegisterData) =>
    api.post<{ token: string; user: User }>('/auth/register', data),

  refresh: (refreshToken: string) =>
    api.post<{ accessToken: string; refreshToken?: string }>('/auth/refresh', { refreshToken }),

  me: () =>
    api.get<User>('/auth/me'),

  logout: () =>
    api.post('/auth/logout'),
};

export default api;