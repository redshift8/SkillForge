import { ReactNode } from 'react';
import { ThemeProvider } from '@/shared/hooks/useTheme';
import { AuthProvider } from '@/features/auth/AuthProvider';
import { ToastProviderComponent } from '@/shared/ui/useToast';
import { ErrorBoundary } from '@/shared/ui';

export function Providers({ children }: { children: ReactNode }) {
  return (
    <ThemeProvider>
      <AuthProvider>
        <ToastProviderComponent>
          <ErrorBoundary>{children}</ErrorBoundary>
        </ToastProviderComponent>
      </AuthProvider>
    </ThemeProvider>
  );
}