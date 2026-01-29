import { Navigation } from './Navigation';

export function Layout({ children, currentPage, showNav = true }) {
  return (
    <div className="min-h-screen bg-background">
      {showNav && (
        <Navigation currentPage={currentPage} />
      )}
      <main className="max-w-[1200px] mx-auto px-6 py-8">
        {children}
      </main>
    </div>
  );
}