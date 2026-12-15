export type UserRole = 'STUDENT' | 'INSTRUCTOR' | 'ADMIN';

export interface StudentProfileResponse {
  level: number;
  currentXp: number;
  streakDays: number;
  lastActivityDate?: string;
}

export interface User {
  id: number;
  email: string;
  fullName: string;
  role: UserRole;
  avatarUrl?: string;
  profile?: StudentProfileResponse;
}

export function getUserXp(user: User): number {
  return user.profile?.currentXp ?? 0;
}

export function getUserLevel(user: User): number {
  return user.profile?.level ?? 1;
}

export function getUserStreak(user: User): number {
  return user.profile?.streakDays ?? 0;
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

// Re-export from shared api types
export type { UserResponse } from '@/shared/api/types';