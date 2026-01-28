export function Card({ children, className = '', padding = 'md' }) {
  const paddingClasses = {
    none: 'p-0',
    xs: 'p-2',
    sm: 'p-4',
    md: 'p-6',
    lg: 'p-8',
  };

  return (
    <div className={`bg-card rounded-2xl shadow-sm border border-border ${paddingClasses[padding]} ${className}`}>
      {children}
    </div>
  );
}
