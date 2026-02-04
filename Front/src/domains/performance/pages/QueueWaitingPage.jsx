import { useState, useEffect } from 'react';
import { useNavigate, useParams, useLocation } from 'react-router-dom';
import { paths } from '@/app/router/paths';
import { Layout } from '@/domains/common/components/Layout';
import { Card } from '@/shared/ui/Card';
import { Users, AlertCircle, TrendingDown } from 'lucide-react';
import { registerQueue, connectQueueStatusSSE } from '../api/queue.api';
import { removeStorageItem } from '@/shared/storage/localStorage';

export function QueueWaitingPage() {
  const navigate = useNavigate();
  const { id } = useParams();
  const location = useLocation();
  const ticket = location.state;
  const optionId = ticket.optionId;
  const QUEUE_TOKEN_KEY = 'queue_token';
  const SEAT_PAGE_VALID_KEY = 'seat_page_valid';
  const [queueNumber, setQueueNumber] = useState(0);
  const [totalWaiting, setTotalWaiting] = useState(0);
  const [initialRank, setInitialRank] = useState(null);

  useEffect(() => {
    let abortController = null;

    const startQueue = async () => {
      try {
        // always reset queue token to start from queue
        removeStorageItem(QUEUE_TOKEN_KEY);
        sessionStorage.removeItem(SEAT_PAGE_VALID_KEY);

        await registerQueue({ performanceId: id, optionId });

        abortController = connectQueueStatusSSE({
          performanceId: id,
          optionId,
          onMessage: (data) => {
            console.log('Queue Token data: ' + JSON.stringify(data));

            if (data.status === 'WAITING') {
              setQueueNumber(data.rank);
              setTotalWaiting((prev) => Math.max(prev, data.rank));
              setInitialRank((prev) => (prev === null ? data.rank : prev));
            } else if (data.status === 'ISSUED') {
              // replace: true로 history에서 queue 페이지 제거 (뒤로가기 시 queue 페이지로 돌아감 방지)
              // sessionStorage 플래그로 좌석 페이지 진입 허용
              sessionStorage.setItem('seat_page_valid', 'true');
              setTimeout(() => {
                navigate(paths.performanceSeats(id), {
                  state: { ...ticket, queueToken: data.queueToken },
                  replace: true,
                });
              }, 500);
            } else if (data.status === 'REJECT') {
              alert('대기열 진입이 거절되었습니다.');
              navigate(paths.performanceDetail(id), { replace: true });
            }
          },
          onError: (err) => {
            console.error('SSE Error:', err);
          },
        });
      } catch (error) {
        console.error('Failed to register queue:', error);
        alert('대기열 등록에 실패했습니다.');
        navigate(paths.performanceDetail(id));
      }
    };

    startQueue();

    return () => {
      if (abortController) abortController.abort();
    };
  }, [navigate, id, optionId, ticket]);

  const progressPercent = Math.max(
    0,
    Math.min(100, Math.round((1 - queueNumber / (initialRank || 1)) * 100)),
  );

  return (
    <Layout currentPage="performances">
      <div className="max-w-2xl mx-auto space-y-8">
        {/* Header */}
        <div className="text-center">
          <h1 className="text-4xl font-bold mb-4">실시간 대기열</h1>
          <p className="text-xl text-muted-foreground">잠시만 기다려 주세요. 곧 입장합니다.</p>
        </div>

        {/* Main Queue Display */}
        <Card className="text-center" padding="lg">
          <div className="space-y-8">
            {/* Queue Number */}
            <div>
              <p className="text-lg text-muted-foreground mb-2">현재 대기 순서</p>
              <div className="text-7xl font-bold bg-gradient-to-r from-primary to-[#9BB9FF] bg-clip-text text-transparent mb-2">
                {queueNumber.toLocaleString()}번
              </div>
            </div>

            {/* Progress Bar */}
            <div className="max-w-md mx-auto">
              <div className="h-4 bg-muted rounded-full overflow-hidden">
                <div
                  className="h-full bg-gradient-to-r from-primary to-[#9BB9FF] transition-all duration-1000 ease-out rounded-full"
                  style={{
                    width: `${progressPercent}%`,
                  }}
                />
              </div>
              <div className="flex justify-between mt-2 text-sm text-muted-foreground">
                <span>현재 진행률</span>
                <span>{progressPercent}%</span>
              </div>
            </div>

            {/* Stats Grid */}
            <div className="grid grid-cols-1 gap-4 max-w-md mx-auto">
              <div className="bg-accent/50 rounded-xl p-4">
                <div className="flex items-center justify-center gap-2 mb-2">
                  <Users className="w-5 h-5 text-primary" />
                  <span className="text-sm font-medium">총 대기 인원</span>
                </div>
                <p className="text-2xl font-bold">{totalWaiting.toLocaleString()}명</p>
              </div>
            </div>

            {/* Live indicator */}
            <div className="flex items-center justify-center gap-2 text-sm text-muted-foreground">
              <div className="flex items-center gap-2">
                <div className="w-2 h-2 bg-green-500 rounded-full animate-pulse" />
                <span>실시간으로 업데이트 중</span>
              </div>
            </div>
          </div>
        </Card>

        {/* Tips Card */}
        <Card className="border-primary/20 bg-accent/30">
          <h3 className="text-lg font-bold mb-4 flex items-center gap-2">
            <AlertCircle className="w-5 h-5 text-primary" />
            안내 사항
          </h3>
          <ul className="space-y-3 text-sm text-muted-foreground">
            <li className="flex items-start gap-2">
              <span className="text-primary font-bold">1</span>
              <span>이 페이지를 새로고침/종료하지 마세요.</span>
            </li>
            <li className="flex items-start gap-2">
              <span className="text-primary font-bold">2</span>
              <span>순서가 되면 자동으로 좌석선택 페이지로 이동합니다.</span>
            </li>
            <li className="flex items-start gap-2">
              <span className="text-primary font-bold">3</span>
              <span>대기 순서는 실시간으로 자동 갱신됩니다.</span>
            </li>
            <li className="flex items-start gap-2">
              <span className="text-primary font-bold">4</span>
              <span>입장 후 5분 이내에 좌석을 선택해 주세요.</span>
            </li>
          </ul>
        </Card>

        {/* System Status */}
        <div className="flex items-center justify-center gap-6 text-sm">
          <div className="flex items-center gap-2">
            <div className="w-3 h-3 bg-green-500 rounded-full" />
            <span className="text-muted-foreground">시스템 정상</span>
          </div>
          <div className="flex items-center gap-2">
            <TrendingDown className="w-4 h-4 text-green-500" />
            <span className="text-muted-foreground">대기열 감소 중</span>
          </div>
        </div>
      </div>
    </Layout>
  );
}
