import { paths } from '../paths';
import { LoginPage } from '@/domains/auth/pages/LoginPage';
import { GuestLoginPage } from '@/domains/auth/components/GuestLoginPage';
import { OAuthCallbackPage } from '@/domains/auth/pages/OAuthCallbackPage';

export const authRoutes = [
  { path: paths.login, element: <LoginPage /> },
  { path: paths.guestLogin, element: <GuestLoginPage /> },
  { path: paths.oauthCallback(), element: <OAuthCallbackPage /> },
];