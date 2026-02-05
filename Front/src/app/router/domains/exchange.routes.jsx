import { Navigate } from 'react-router-dom';
import { paths } from '../paths';
import { ExchangeLoungePage } from '@/domains/exchange/pages/ExchangeLoungePage';
import { ExchangeProcessPage } from '@/domains/exchange/pages/ExchangeProcessPage';
import { ExchangeComparisonPage } from '@/domains/exchange/pages/ExchangeComparisonPage';

function LegacySwapRedirect() {
  return <Navigate to={paths.exchange} replace />;
}

export const exchangeRoutes = [
  { path: paths.exchange, element: <ExchangeLoungePage /> },
  { path: paths.exchangeProcess(), element: <ExchangeProcessPage /> },
  { path: paths.exchangeComparison(), element: <ExchangeComparisonPage /> },
  { path: paths.legacy.swap, element: <Navigate to={paths.exchange} replace /> },
  {
    path: `${paths.legacy.swap}/:eventId`,
    element: <LegacySwapRedirect />,
  },
  {
    path: `${paths.legacy.swap}/:eventId/compare`,
    element: <LegacySwapRedirect />,
  },
];
