import { Navigate, useParams } from 'react-router-dom';
import { paths } from '../paths';
import { PerformanceListPage } from '@/domains/performance/pages/PerformanceListPage';
import { PerformanceDetailPage } from '@/domains/performance/pages/PerformanceDetailPage';
import { QueueWaitingPage } from '@/domains/performance/pages/QueueWaitingPage';
import { SeatSelectionPage } from '@/domains/performance/pages/SeatSelectionPage';
import { PaymentPage } from '@/domains/performance/pages/PaymentPage';
import { PaymentSuccessPage } from '@/domains/performance/pages/PaymentSuccessPage';
import { PaymentFailPage } from '@/domains/performance/pages/PaymentFailPage';

function LegacyEventRedirect({ buildPath }) {
  const { eventId } = useParams();
  return <Navigate to={buildPath(eventId)} replace />;
}

export const performanceRoutes = [
  { path: paths.performances, element: <PerformanceListPage /> },
  { path: paths.performanceDetail(), element: <PerformanceDetailPage /> },
  { path: paths.performanceQueue(), element: <QueueWaitingPage /> },
  { path: paths.performanceSeats(), element: <SeatSelectionPage /> },
  { path: paths.payment, element: <PaymentPage /> },
  { path: paths.paymentSuccess, element: <PaymentSuccessPage /> },
  { path: paths.paymentFail, element: <PaymentFailPage /> },
  { path: paths.legacy.browse, element: <Navigate to={paths.performances} replace /> },
  { path: paths.legacy.event, element: <Navigate to={paths.performances} replace /> },
  {
    path: `${paths.legacy.event}/:eventId`,
    element: <LegacyEventRedirect buildPath={paths.performanceDetail} />,
  },
  {
    path: `${paths.legacy.event}/:eventId/queue`,
    element: <LegacyEventRedirect buildPath={paths.performanceQueue} />,
  },
  {
    path: `${paths.legacy.event}/:eventId/seats`,
    element: <LegacyEventRedirect buildPath={paths.performanceSeats} />,
  },
];
