export type UserRole = 'STUDENT' | 'INSTRUCTOR';

export interface User {
  id: number;
  email: string;
  fullName: string;
  role: UserRole;
  avatarUrl?: string;
  xp: number;
  level: number;
  streak: number;
  profile?: {
    level: number;
    currentXp: number;
    streakDays: number;
    lastActivityDate?: string;
  };
}

export interface AuthTokens {
  accessToken: string;
  refreshToken?: string;
}

export interface LoginCredentials {
  email: string;
  password: string;
}

export interface RegisterData {
  email: string;
  password: string;
  firstName: string;
  lastName: string;
  role: UserRole;
  instructorInviteCode?: string;
}

export interface AuthState {
  user: User | null;
  tokens: AuthTokens | null;
  isAuthenticated: boolean;
  isLoading: boolean;
}