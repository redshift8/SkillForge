import { HTMLAttributes, forwardRef } from 'react';
import { clsx } from 'clsx';

interface ProgressBarProps extends HTMLAttributes<HTMLDivElement> {
  value: number;
  max?: number;
  variant?: 'xp' | 'streak' | 'success';
  size?: 'sm' | 'md' | 'lg';
  showLabel?: boolean;
  label?: string;
}

export const ProgressBar = forwardRef<HTMLDivElement, ProgressBarProps>(
  ({ className, value, max = 100, variant = 'xp', size = 'md', showLabel = false, label, ...props }, ref) => {
    const percentage = Math.min(Math.max((value / max) * 100, 0), 100);
    const variantClasses = {
      xp: 'progress-fill-xp',
      streak: 'progress-fill-streak',
      success: 'progress-fill-success',
    };
    const sizeClasses = {
      sm: 'h-1',
      md: 'h-2',
      lg: 'h-3',
    };

    return (
      <div ref={ref} className={clsx('w-full', className)} {...props}>
        {(showLabel || label) && (
          <div className="flex justify-between text-caption text-muted mb-1.5">
            <span>{label || 'Прогресс'}</span>
            <span className="font-mono font-medium text-foreground">{Math.round(percentage)}%</span>
          </div>
        )}
        <div className={clsx('progress-bar', sizeClasses[size])} role="progressbar" aria-valuenow={percentage} aria-valuemin={0} aria-valuemax={100}>
          <div
            className={clsx('progress-fill', variantClasses[variant])}
            style={{ width: `${percentage}%` }}
          />
        </div>
      </div>
    );
  }
);

ProgressBar.displayName = 'ProgressBar';