import { create } from 'zustand';
import { persist } from 'zustand/middleware';
import type { User, AuthTokens, AuthState } from './types';

interface AuthStore extends AuthState {
  setAuth: (user: User, tokens: AuthTokens) => void;
  setUser: (user: Partial<User>) => void;
  updateTokens: (tokens: Partial<AuthTokens>) => void;
  logout: () => void;
  setLoading: (loading: boolean) => void;
}

const initialState: AuthState = {
  user: null,
  tokens: null,
  isAuthenticated: false,
  isLoading: true,
};

export const useAuthStore = create<AuthStore>()(
  persist(
    (set) => ({
      ...initialState,
      setAuth: (user, tokens) =>
        set({ user, tokens, isAuthenticated: true, isLoading: false }),
      setUser: (userData) =>
        set((state) => ({
          user: state.user ? { ...state.user, ...userData } : null,
        })),
      updateTokens: (tokens) =>
        set((state) => ({
          tokens: state.tokens ? { ...state.tokens, ...tokens } : state.tokens,
        })),
      logout: () => set({ ...initialState, isLoading: false }),
      setLoading: (isLoading) => set({ isLoading }),
    }),
    {
      name: 'skillforge-auth',
      partialize: (state) => ({
        user: state.user,
        tokens: state.tokens,
        isAuthenticated: state.isAuthenticated,
      }),
    }
  )
);