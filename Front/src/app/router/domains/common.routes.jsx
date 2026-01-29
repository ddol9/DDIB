import { Navigate } from 'react-router-dom';
import { paths } from '../paths';
import { LandingPage } from '@/domains/common/pages/LandingPage';
import { HomePage } from '@/domains/common/pages/HomePage';
import { ProfilePage } from '@/domains/common/pages/ProfilePage';
import { MyTicketsPage } from '@/domains/common/pages/MyTicketsPage';
import { PerformanceDetailPage } from '@/domains/performance/pages/PerformanceDetailPage';
import { AuthGuard } from '@/shared/components/AuthGuard';

export const commonRoutes = [
  { path: paths.root, element: <LandingPage /> },
  { path: paths.home, element: <HomePage /> },
  {
    path: paths.myTickets,
    element: (
      <AuthGuard>
        <MyTicketsPage />
      </AuthGuard>
    ),
  },
  { path: paths.ticketDetail(), element: <PerformanceDetailPage /> },
  {
    path: paths.profile,
    element: (
      <AuthGuard>
        <ProfilePage />
      </AuthGuard>
    ),
  },
  { path: '/mypage', element: <Navigate to={paths.myTickets} replace /> },
  { path: '/my-tickets', element: <Navigate to={paths.myTickets} replace /> },
];