export function Input({ label, error, className = '', ...props }) {
  return (
    <div className="w-full">
      {label && (
        <label className="block mb-2 text-sm text-foreground">
          {label}
        </label>
      )}
      <input
        className={`w-full px-4 py-3 rounded-xl border border-border bg-input-background
          focus:outline-none focus:ring-2 focus:ring-primary/50 focus:border-primary
          transition-all ${error ? 'border-destructive' : ''} ${className}`}
        {...props}
      />
      {error && (
        <p className="mt-1 text-sm text-destructive">{error}</p>
      )}
    </div>
  );
}
