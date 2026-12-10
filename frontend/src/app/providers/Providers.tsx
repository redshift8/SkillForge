import { ReactNode } from 'react';
import { ThemeProvider } from '@/shared/hooks/useTheme';
import { AuthProvider } from '@/features/auth/AuthProvider';
import { ToastProviderComponent } from '@/shared/ui/useToast';

export function Providers({ children }: { children: ReactNode }) {
  return (
    <ThemeProvider>
      <AuthProvider>
        <ToastProviderComponent>
          {children}
        </ToastProviderComponent>
      </AuthProvider>
    </ThemeProvider>
  );
}