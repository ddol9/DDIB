import { useEffect } from 'react';
import { useNavigate, useParams, useSearchParams } from 'react-router-dom';
import { paths } from '@/app/router/paths';
import { exchangeOAuthCode } from '@/domains/auth/api/auth.api';
import { setAuth } from '@/shared/storage/authStorage';

const ALLOWED_PROVIDERS = new Set(['google', 'kakao']);

export function OAuthCallbackPage() {
  const navigate = useNavigate();
  const { provider } = useParams();
  const [searchParams] = useSearchParams();
  const code = searchParams.get('code');
  const error = searchParams.get('error');

  useEffect(() => {
    if (!provider || !ALLOWED_PROVIDERS.has(provider) || !code || error) {
      navigate(paths.login, { replace: true });
      return;
    }

    const exchangeCode = async () => {
      try {
        const data = await exchangeOAuthCode(provider, code);

        console.log(data);
        setAuth({
          accessToken: data?.accessToken,
          refreshToken: data?.refreshToken,
          user: data?.user,
        });
        navigate(paths.home, { replace: true });
      } catch (exchangeError) {
        navigate(paths.login, { replace: true });
      }
    };

    exchangeCode();
  }, [provider, code, error, navigate]);

  return (
    <div className="min-h-screen bg-background flex items-center justify-center px-6">
      <div className="text-center">
        <p className="text-base font-medium">로그인 처리 중입니다.</p>
        <p className="text-sm text-muted-foreground mt-2">잠시만 기다려 주세요.</p>
      </div>
    </div>
  );
}

