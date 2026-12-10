import { HTMLAttributes, forwardRef } from 'react';
import { clsx } from 'clsx';

interface BadgeProps extends HTMLAttributes<HTMLSpanElement> {
  variant?: 'xp' | 'streak' | 'success' | 'danger' | 'warning' | 'neutral';
  size?: 'sm' | 'md';
}

export const Badge = forwardRef<HTMLSpanElement, BadgeProps>(
  ({ className, variant = 'neutral', size = 'md', children, ...props }, ref) => {
    const variantClasses = {
      xp: 'badge-xp',
      streak: 'badge-streak',
      success: 'badge-success',
      danger: 'badge-danger',
      warning: 'badge-warning',
      neutral: 'badge-neutral',
    };
    const sizeClasses = {
      sm: 'px-2 py-0.5 text-[0.625rem]',
      md: '',
    };

    return (
      <span
        ref={ref}
        className={clsx('badge', variantClasses[variant], sizeClasses[size], className)}
        {...props}
      >
        {children}
      </span>
    );
  }
);

Badge.displayName = 'Badge';