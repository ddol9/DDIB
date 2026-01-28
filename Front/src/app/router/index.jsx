import { BrowserRouter, Navigate, useRoutes } from 'react-router-dom';
import { paths } from './paths';
import { authRoutes } from './domains/auth.routes';
import { commonRoutes } from './domains/common.routes';
import { exchangeRoutes } from './domains/exchange.routes';
import { performanceRoutes } from './domains/performance.routes';

const routes = [
  ...commonRoutes,
  ...authRoutes,
  ...performanceRoutes,
  ...exchangeRoutes,
  { path: '*', element: <Navigate to={paths.root} replace /> },
];

function RouterContent() {
  return useRoutes(routes);
}

export function AppRouter() {
  return (
    <BrowserRouter>
      <RouterContent />
    </BrowserRouter>
  );
}