import { HTMLAttributes, forwardRef } from 'react';
import { clsx } from 'clsx';

interface SkeletonProps extends HTMLAttributes<HTMLDivElement> {
  variant?: 'text' | 'title' | 'avatar' | 'card' | 'button' | 'input';
}

export const Skeleton = forwardRef<HTMLDivElement, SkeletonProps>(
  ({ className, variant = 'text', ...props }, ref) => {
    const variantClasses = {
      text: 'skeleton-text',
      title: 'skeleton-title',
      avatar: 'skeleton-avatar h-10 w-10',
      card: 'skeleton-card',
      button: 'skeleton h-10 w-24 rounded-xl',
      input: 'skeleton h-10 w-full rounded-xl',
    };

    return (
      <div
        ref={ref}
        className={clsx('skeleton', variantClasses[variant], className)}
        aria-hidden="true"
        {...props}
      />
    );
  }
);

Skeleton.displayName = 'Skeleton';

export const SkeletonCard = () => (
  <div className="space-y-4">
    <Skeleton variant="title" className="w-1/3" />
    <Skeleton variant="text" className="w-1/2" />
    <Skeleton variant="text" className="w-3/4" />
    <div className="flex gap-2">
      <Skeleton variant="button" />
      <Skeleton variant="button" />
    </div>
  </div>
);

export const SkeletonList = ({ count = 3 }: { count?: number }) => (
  <div className="space-y-4">
    {Array.from({ length: count }).map((_, i) => (
      <SkeletonCard key={i} />
    ))}
  </div>
);

export const SkeletonTable = ({ rows = 5, cols = 4 }: { rows?: number; cols?: number }) => (
  <div className="table-container">
    <table className="table">
      <thead>
        <tr className="table-header">
          {Array.from({ length: cols }).map((_, i) => (
            <th key={i} className="table-head">
              <Skeleton variant="text" className="w-24" />
            </th>
          ))}
        </tr>
      </thead>
      <tbody>
        {Array.from({ length: rows }).map((_, row) => (
          <tr key={row} className="table-row">
            {Array.from({ length: cols }).map((_, col) => (
              <td key={col} className="table-cell">
                <Skeleton variant="text" className="w-20" />
              </td>
            ))}
          </tr>
        ))}
      </tbody>
    </table>
  </div>
);