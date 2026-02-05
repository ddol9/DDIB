import { Button } from '@/shared/ui/Button';
import { Card } from '@/shared/ui/Card';
import { useNavigate } from 'react-router-dom';
import { paths } from '@/app/router/paths';
import { getOAuthLoginUrl } from '@/domains/auth/api/auth.api';

export function LoginPage() {
  const navigate = useNavigate();
  return (
    <div className="min-h-screen bg-background flex items-center justify-center px-6">
      <div className="w-full max-w-md">
        {/* Logo */}
        <div className="text-center mb-8">
          <button
            onClick={() => navigate(paths.root)}
            className="inline-flex items-center gap-2 group mb-4"
          >
            <img src="/icon.png" alt="DDIB Logo" className="w-24 h-24 object-contain mb-4" />
          </button>
          <h1 className="text-3xl font-bold mb-2">간편하게 시작하기</h1>
          <p className="text-muted-foreground">DDIB의 모든 기능을 이용해보세요</p>
        </div>

        <Card className="p-8">
          <div className="space-y-4">
            <Button
              variant="outline"
              className="w-full py-6 text-base relative hover:bg-gray-50 transition-colors"
              onClick={async () => {
                const url = await getOAuthLoginUrl('google');
                window.location.href = url;
              }}
            >
              <svg className="w-5 h-5 absolute left-6" viewBox="0 0 24 24">
                <path fill="currentColor" d="M22.56 12.25c0-.78-.07-1.53-.2-2.25H12v4.26h5.92c-.26 1.37-1.04 2.53-2.21 3.31v2.77h3.57c2.08-1.92 3.28-4.74 3.28-8.09z" />
                <path fill="currentColor" d="M12 23c2.97 0 5.46-.98 7.28-2.66l-3.57-2.77c-.98.66-2.23 1.06-3.71 1.06-2.86 0-5.29-1.93-6.16-4.53H2.18v2.84C3.99 20.53 7.7 23 12 23z" />
                <path fill="currentColor" d="M5.84 14.09c-.22-.66-.35-1.36-.35-2.09s.13-1.43.35-2.09V7.07H2.18C1.43 8.55 1 10.22 1 12s.43 3.45 1.18 4.93l2.85-2.22.81-.62z" />
                <path fill="currentColor" d="M12 5.38c1.62 0 3.06.56 4.21 1.64l3.15-3.15C17.45 2.09 14.97 1 12 1 7.7 1 3.99 3.47 2.18 7.07l3.66 2.84c.87-2.6 3.3-4.53 6.16-4.53z" />
              </svg>
              Google로 계속하기
            </Button>

            <Button
              variant="outline"
              className="w-full py-6 text-base relative hover:bg-gray-50 transition-colors"
              onClick={async () => {
                const res = await getOAuthLoginUrl('kakao');
                window.location.href = res.url;
              }}
            >
              <svg className="w-5 h-5 absolute left-6" viewBox="0 0 24 24" xmlns="http://www.w3.org/2000/svg">
                <path
                  fill="currentColor"
                  d="M12 3c-5.523 0-10 3.48-10 7.791 0 2.79 1.884 5.234 4.666 6.522l-1.192 4.364c-.045.166.045.34.209.405.061.024.128.027.191.008l5.18-1.585c.311.03.626.046.946.046 5.523 0 10-3.48 10-7.791S17.523 3 12 3z"
                />
              </svg>
              카카오로 계속하기
            </Button>

            <Button
              variant="outline"
              className="w-full py-6 text-base relative hover:bg-gray-50 transition-colors"
              onClick={() => navigate(paths.guestLogin)}
            >
              <svg className="w-5 h-5 absolute left-6" viewBox="0 0 24 24" fill="none" stroke="currentColor" strokeWidth="2">
                <path d="M20 21v-2a4 4 0 0 0-4-4H8a4 4 0 0 0-4 4v2" />
                <circle cx="12" cy="7" r="4" />
              </svg>
              게스트 로그인
            </Button>
          </div>

          <p className="mt-8 text-center text-xs text-muted-foreground leading-relaxed">
            로그인하면 DDIB의{' '}
            <span className="underline cursor-pointer hover:text-foreground">서비스 약관</span>
            과{' '}
            <span className="underline cursor-pointer hover:text-foreground">개인정보 처리방침</span>
            에 동의하는 것으로 간주합니다.
          </p>
        </Card>
      </div>
    </div>
  );
}

