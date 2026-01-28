import { Navigate, useParams } from 'react-router-dom';
import { paths } from '../paths';
import { ExchangeLoungePage } from '@/domains/exchange/pages/ExchangeLoungePage';
import { ExchangeProcessPage } from '@/domains/exchange/pages/ExchangeProcessPage';
import { ExchangeComparisonPage } from '@/domains/exchange/pages/ExchangeComparisonPage';

function LegacySwapRedirect({ buildPath }) {
  const { eventId } = useParams();
  return <Navigate to={buildPath(eventId)} replace />;
}

export const exchangeRoutes = [
  { path: paths.exchange, element: <ExchangeLoungePage /> },
  { path: paths.exchangeProcess(), element: <ExchangeProcessPage /> },
  { path: paths.exchangeComparison(), element: <ExchangeComparisonPage /> },
  { path: paths.legacy.swap, element: <Navigate to={paths.exchange} replace /> },
  {
    path: `${paths.legacy.swap}/:eventId`,
    element: <LegacySwapRedirect buildPath={paths.exchangeProcess} />,
  },
  {
    path: `${paths.legacy.swap}/:eventId/compare`,
    element: <LegacySwapRedirect buildPath={paths.exchangeComparison} />,
  },
];