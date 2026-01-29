import { paths } from '../paths';
import { LoginPage } from '@/domains/auth/pages/LoginPage';
import { OAuthCallbackPage } from '@/domains/auth/pages/OAuthCallbackPage';

export const authRoutes = [
  { path: paths.login, element: <LoginPage /> },
  { path: paths.oauthCallback(), element: <OAuthCallbackPage /> },
];