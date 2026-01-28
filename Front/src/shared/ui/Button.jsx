export function Button({
  variant = 'primary',
  size = 'md',
  children,
  className = '',
  disabled,
  ...props
}) {
  const baseClasses = 'rounded-full transition-all duration-200 font-medium inline-flex items-center justify-center gap-2';

  const variantClasses = {
    primary: disabled
      ? 'bg-muted text-muted-foreground cursor-not-allowed'
      : 'bg-gradient-to-r from-primary to-[#9BB9FF] text-white hover:shadow-lg hover:scale-[1.02] active:scale-[0.98]',
    secondary: disabled
      ? 'bg-muted text-muted-foreground cursor-not-allowed'
      : 'bg-secondary text-secondary-foreground hover:bg-muted',
    outline: disabled
      ? 'border border-muted text-muted-foreground cursor-not-allowed'
      : 'border border-primary text-primary hover:bg-accent',
    ghost: disabled
      ? 'text-muted-foreground cursor-not-allowed'
      : 'text-foreground hover:bg-secondary',
  };

  const sizeClasses = {
    sm: 'px-4 py-2 text-sm h-9',
    md: 'px-6 py-3 h-11',
    lg: 'px-8 py-4 h-14 text-lg',
  };

  return (
    <button
      className={`${baseClasses} ${variantClasses[variant]} ${sizeClasses[size]} ${className}`}
      disabled={disabled}
      {...props}
    >
      {children}
    </button>
  );
}
