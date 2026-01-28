import { AppRouter } from './router';
import { NotificationProvider } from './providers/NotificationProvider';

export default function App() {
  return (
    <NotificationProvider>
      <div className="w-full min-h-screen">
        <AppRouter />
      </div>
    </NotificationProvider>
  );
}