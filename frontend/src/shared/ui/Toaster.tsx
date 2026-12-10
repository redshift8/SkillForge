import { ToastProvider, ToastViewport, Toast, ToastTitle, ToastDescription, ToastClose } from '@radix-ui/react-toast';
import { X, CheckCircle, AlertCircle, Info } from 'lucide-react';
import { clsx } from 'clsx';
import { useToast } from './useToast';

const toastVariants = {
  success: 'toast-success',
  error: 'toast-error',
  info: 'toast-info',
} as const;

const toastIcons = {
  success: CheckCircle,
  error: AlertCircle,
  info: Info,
} as const;

interface ToastRootProps extends React.ComponentProps<typeof Toast> {
  variant?: 'success' | 'error' | 'info';
  title?: string;
  description?: string;
}

function ToastRoot({ variant = 'info', title, description, ...props }: ToastRootProps) {
  const Icon = toastIcons[variant];

  return (
    <Toast
      {...props}
      className={clsx('toast', toastVariants[variant], 'animate-slide-up', props.className)}
    >
      <div className="flex gap-3">
        <Icon className={clsx('h-5 w-5 flex-shrink-0', variant === 'success' && 'text-success', variant === 'error' && 'text-danger', variant === 'info' && 'text-accent-xp')} aria-hidden="true" />
        <div className="flex-1">
          {title && <ToastTitle className="text-body font-medium text-foreground">{title}</ToastTitle>}
          {description && <ToastDescription className="mt-0.5 text-body-sm text-muted">{description}</ToastDescription>}
        </div>
        <ToastClose className="text-muted hover:text-foreground transition-colors">
          <X className="h-4 w-4" aria-hidden="true" />
        </ToastClose>
      </div>
    </Toast>
  );
}

export function Toaster() {
  const { toasts } = useToast();

  return (
    <ToastProvider>
      {toasts.map((toast) => (
        <ToastRoot key={toast.id} variant={toast.variant} title={toast.title} description={toast.description} />
      ))}
      <ToastViewport className="fixed bottom-4 right-4 z-50 w-full max-w-sm space-y-2" />
    </ToastProvider>
  );
}