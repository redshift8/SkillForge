import { useEffect, ReactNode } from 'react';
import { useAuthStore } from './authStore';
import { authApi } from './api';

export function AuthProvider({ children }: { children: ReactNode }) {
  const { setAuth, setLoading } = useAuthStore();

  useEffect(() => {
    const initAuth = async () => {
      const stored = localStorage.getItem('skillforge-auth');
      if (stored) {
        try {
          const { state } = JSON.parse(stored);
          if (state?.isAuthenticated && state?.tokens?.accessToken) {
            const response = await authApi.me();
            setAuth(response.data, state.tokens);
            return;
          }
        } catch {}
      }
      setLoading(false);
    };

    initAuth();
  }, [setAuth, setLoading]);

  return <>{children}</>;
}