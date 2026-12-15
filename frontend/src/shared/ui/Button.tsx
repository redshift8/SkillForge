import { ButtonHTMLAttributes, cloneElement, forwardRef, isValidElement, ReactNode, Children } from 'react';
import { clsx } from 'clsx';
import { Slot } from '@radix-ui/react-slot';

interface ButtonProps extends ButtonHTMLAttributes<HTMLButtonElement> {
  variant?: 'primary' | 'secondary' | 'ghost' | 'danger' | 'success' | 'outline';
  size?: 'sm' | 'md' | 'lg' | 'icon';
  loading?: boolean;
  asChild?: boolean;
}

export const Button = forwardRef<HTMLButtonElement, ButtonProps>(
  ({ className, variant = 'primary', size = 'md', loading, disabled, children, asChild, ...props }, ref) => {
    const baseClasses = 'btn';
    const variantClasses = {
      primary: 'btn-primary',
      secondary: 'btn-secondary',
      ghost: 'btn-ghost',
      danger: 'btn-danger',
      success: 'btn-success',
      outline: 'btn-outline',
    };
    const sizeClasses = {
      sm: 'btn-sm',
      md: '',
      lg: 'btn-lg',
      icon: 'btn-icon',
    };

    const Comp = asChild ? Slot : 'button';

    // Radix Slot requires exactly one element child. When loading we inject a spinner,
    // so clone the single child and prepend the spinner inside it; if there is no single
    // element child, fall back to a plain button so we never pass multiple children to Slot.
    const elementChildren = Children.toArray(children).filter((c): c is React.ReactElement => isValidElement(c));

    const spinner = (
      <svg className="animate-spin h-4 w-4" viewBox="0 0 24 24" aria-hidden="true">
        <circle className="opacity-25" cx="12" cy="12" r="10" stroke="currentColor" strokeWidth="3" fill="none" />
        <path className="opacity-75" fill="currentColor" d="M4 12a8 8 0 018-8V0C5.373 0 0 5.373 0 12h4zm2 5.291A7.962 7.962 0 014 12H0c0 3.042 1.135 5.824 3 7.938l3-2.647z" />
      </svg>
    );

    let content: ReactNode = children;
    if (asChild) {
      if (loading) {
        content = elementChildren.length === 1
          ? cloneElement(elementChildren[0], {}, spinner)
          : spinner;
      } else if (elementChildren.length !== 1) {
        // Slot cannot handle 0 or 2+ element children; degrade to a normal button.
        return (
          <button
            ref={ref}
            className={clsx(baseClasses, variantClasses[variant], sizeClasses[size], 'btn', className)}
            disabled={disabled}
            aria-busy={loading}
            {...props}
          >
            {children}
          </button>
        );
      }
      content = elementChildren[0];
    }

    return (
      <Comp
        ref={ref}
        className={clsx(baseClasses, variantClasses[variant], sizeClasses[size], className)}
        disabled={disabled || loading}
        aria-busy={loading}
        {...props}
      >
        {content}
      </Comp>
    );
  }
);

Button.displayName = 'Button';