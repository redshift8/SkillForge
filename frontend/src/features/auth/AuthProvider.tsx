import { useEffect, ReactNode } from 'react';
import { useAuthStore } from './authStore';
import { authApi } from '@/shared/api/endpoints';

export function AuthProvider({ children }: { children: ReactNode }) {
  const { setAuth, setLoading, isAuthenticated, tokens } = useAuthStore();

  useEffect(() => {
    const initAuth = async () => {
      if (isAuthenticated && tokens?.accessToken) {
        try {
          const response = await authApi.me();
          setAuth(response.data, tokens);
        } catch {
          // If me() fails, try to refresh
          if (tokens.refreshToken) {
            try {
              const refreshResponse = await authApi.refresh(tokens.refreshToken);
              setAuth(refreshResponse.data.user, { 
                accessToken: refreshResponse.data.token, 
                refreshToken: refreshResponse.data.refreshToken 
              });
            } catch {
              useAuthStore.getState().logout();
            }
          } else {
            useAuthStore.getState().logout();
          }
        }
      }
      setLoading(false);
    };

    initAuth();
  }, [isAuthenticated, tokens, setAuth, setLoading]);

  return <>{children}</>;
}