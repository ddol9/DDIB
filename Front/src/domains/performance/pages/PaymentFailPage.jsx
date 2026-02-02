import { useSearchParams, useNavigate } from 'react-router-dom';
import { Layout } from '@/domains/common/components/Layout';
import { Card } from '@/shared/ui/Card';
import { Button } from '@/shared/ui/Button';
import { AlertTriangle } from 'lucide-react';
import { paths } from '@/app/router/paths';

export function PaymentFailPage() {
  const [searchParams] = useSearchParams();
  const navigate = useNavigate();
  const errorCode = searchParams.get('code');
  const errorMessage = searchParams.get('message');

  return (
    <Layout currentPage="performances">
      <div className="max-w-2xl mx-auto space-y-6">
        <Card className="text-center" padding="lg">
          <div className="space-y-6">
            <div className="flex justify-center">
              <AlertTriangle className="w-20 h-20 text-destructive" />
            </div>
            <div>
              <h1 className="text-3xl font-bold mb-3">결제에 실패했습니다</h1>
              <p className="text-muted-foreground">
                잠시 후 다시 시도해 주세요. 문제가 지속되면 고객센터로 문의해주세요.
              </p>
            </div>

            <div className="bg-muted rounded-xl p-4 text-left space-y-2">
              <div className="text-sm">
                <span className="text-muted-foreground">오류 코드</span>
                <span className="ml-2 font-medium">{errorCode || 'UNKNOWN'}</span>
              </div>
              <div className="text-sm">
                <span className="text-muted-foreground">오류 메시지</span>
                <span className="ml-2 font-medium">{errorMessage || '결제 처리가 중단되었습니다.'}</span>
              </div>
            </div>
          </div>
        </Card>

        <div className="flex gap-3">
          <Button
            variant="outline"
            className="flex-1"
            onClick={() => navigate(paths.performances)}
          >
            공연 목록으로
          </Button>
          <Button
            className="flex-1"
            onClick={() => navigate(paths.payment)}
          >
            결제 다시 시도
          </Button>
        </div>
      </div>
    </Layout>
  );
}
