import { Component, ReactNode } from 'react';
import { AlertTriangle, RefreshCw, Home } from 'lucide-react';
import { Button } from './Button';
import { Card, CardContent } from './Card';

interface Props {
  children: ReactNode;
  fallback?: ReactNode;
}

interface State {
  hasError: boolean;
  error: Error | null;
}

export class ErrorBoundary extends Component<Props, State> {
  state: State = { hasError: false, error: null };

  static getDerivedStateFromError(error: Error): State {
    return { hasError: true, error };
  }

  componentDidCatch(error: Error, errorInfo: React.ErrorInfo) {
    console.error('ErrorBoundary caught:', error, errorInfo);
  }

  render() {
    if (this.state.hasError) {
      if (this.props.fallback) {
        return this.props.fallback;
      }

      return (
        <div className="min-h-screen flex items-center justify-center bg-background px-4">
          <Card variant="hover" className="max-w-md w-full">
            <CardContent className="p-6 text-center">
              <AlertTriangle className="mx-auto mb-4 h-12 w-12 text-danger" />
              <h2 className="text-heading-md mb-2">Что-то пошло не так</h2>
              <p className="text-body text-muted mb-4">
                {this.state.error?.message || 'Произошла непредвиденная ошибка'}
              </p>
              <div className="flex flex-col gap-2">
                <Button onClick={() => this.setState({ hasError: false, error: null })} size="lg">
                  <RefreshCw className="mr-2 h-4 w-4" /> Попробовать снова
                </Button>
                <Button variant="ghost" asChild size="lg">
                  <a href="/"><Home className="mr-2 h-4 w-4" /> На главную</a>
                </Button>
              </div>
              {import.meta.env.DEV && this.state.error && (
                <details className="mt-6 text-left text-xs text-muted">
                  <summary className="cursor-pointer mb-2">Детали ошибки (dev)</summary>
                  <pre className="whitespace-pre-wrap break-words bg-muted p-3 rounded">{this.state.error.stack}</pre>
                </details>
              )}
            </CardContent>
          </Card>
        </div>
      );
    }

    return this.props.children;
  }
}

export function withErrorBoundary<P extends object>(Component: React.ComponentType<P>, fallback?: ReactNode) {
  return function WithErrorBoundary(props: P) {
    return (
      <ErrorBoundary fallback={fallback}>
        <Component {...props} />
      </ErrorBoundary>
    );
  };
}