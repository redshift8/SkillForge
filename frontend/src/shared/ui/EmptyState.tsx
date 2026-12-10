import { HTMLAttributes, forwardRef } from 'react';
import { clsx } from 'clsx';
import { LucideIcon } from 'lucide-react';

interface EmptyStateProps extends HTMLAttributes<HTMLDivElement> {
  icon?: LucideIcon;
  title: string;
  description?: string;
  action?: React.ReactNode;
}

export const EmptyState = forwardRef<HTMLDivElement, EmptyStateProps>(
  ({ className, icon: Icon, title, description, action, ...props }, ref) => (
    <div
      ref={ref}
      className={clsx('empty-state', className)}
      {...props}
    >
      {Icon && <Icon className={clsx('empty-state-icon h-12 w-12', Icon.defaultProps?.size)} aria-hidden="true" />}
      <h3 className="empty-state-title">{title}</h3>
      {description && <p className="empty-state-description">{description}</p>}
      {action && <div className="w-full max-w-xs">{action}</div>}
    </div>
  )
);

EmptyState.displayName = 'EmptyState';