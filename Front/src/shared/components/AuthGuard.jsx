import { useEffect, useState } from 'react';
import { Navigate, useLocation } from 'react-router-dom';
import { fetchAuthMe } from '@/domains/auth/api/auth.api';
import { paths } from '@/app/router/paths';

export function AuthGuard({ children }) {
  const location = useLocation();
  const [status, setStatus] = useState('loading');

  useEffect(() => {
    let isMounted = true;

    const checkAuth = async () => {
      try {
        const response = await fetchAuthMe();
        if (!isMounted) {
          return;
        }
        setStatus(response.ok ? 'authorized' : 'unauthorized');
      } catch (error) {
        if (isMounted) {
          setStatus('unauthorized');
        }
      }
    };

    checkAuth();

    return () => {
      isMounted = false;
    };
  }, []);

  if (status === 'loading') {
    return (
      <div className="min-h-screen bg-background flex items-center justify-center px-6">
        <div className="text-center">
          <p className="text-base font-medium">로그인 상태 확인 중입니다.</p>
          <p className="text-sm text-muted-foreground mt-2">잠시만 기다려 주세요.</p>
        </div>
      </div>
    );
  }

  if (status === 'unauthorized') {
    return <Navigate to={paths.login} replace state={{ from: location.pathname }} />;
  }

  return children;
}