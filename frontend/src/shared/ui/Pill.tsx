import { HTMLAttributes, forwardRef } from 'react';
import { clsx } from 'clsx';

interface PillProps extends HTMLAttributes<HTMLSpanElement> {
  variant?: 'pending' | 'graded' | 'revision' | 'draft';
}

export const Pill = forwardRef<HTMLSpanElement, PillProps>(
  ({ className, variant = 'pending', children, ...props }, ref) => {
    const variantClasses = {
      pending: 'pill-pending',
      graded: 'pill-graded',
      revision: 'pill-revision',
      draft: 'pill-draft',
    };

    return (
      <span
        ref={ref}
        className={clsx('pill', variantClasses[variant], className)}
        {...props}
      >
        {children}
      </span>
    );
  }
);

Pill.displayName = 'Pill';