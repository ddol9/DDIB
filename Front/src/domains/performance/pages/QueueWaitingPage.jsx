import { useState, useEffect } from 'react';
import { useNavigate, useParams, useLocation } from 'react-router-dom';
import { paths } from '@/app/router/paths';
import { Layout } from '@/domains/common/components/Layout';
import { Card } from '@/shared/ui/Card';
import { Users, Clock, AlertCircle, TrendingDown } from 'lucide-react';
import { registerQueue, connectQueueStatusSSE } from '../api/queue.api';

export function QueueWaitingPage() {
  const navigate = useNavigate();
  const { id } = useParams();
  const location = useLocation();
  const ticket = location.state || {};
  const optionIdFromQuery = new URLSearchParams(location.search).get('optionId');
  const rawPerformanceId = id || ticket.performanceId || ticket.id;
  const rawOptionId = ticket.optionId || optionIdFromQuery;
  const performanceId = rawPerformanceId ? Number(rawPerformanceId) : null;
  const optionId = rawOptionId ? Number(rawOptionId) : null;
  const [queueNumber, setQueueNumber] = useState(null);
  const [estimatedWait, setEstimatedWait] = useState(null);
  const [totalWaiting, setTotalWaiting] = useState(null);
  const [initialRank, setInitialRank] = useState(null);
  const [status, setStatus] = useState('CONNECTING');
  const [errorMessage, setErrorMessage] = useState('');
  const [queueToken, setQueueToken] = useState(null);

  useEffect(() => {
    setErrorMessage('');
    setStatus('CONNECTING');

    if (!performanceId || !optionId) {
      setStatus('ERROR');
      setErrorMessage('회차 정보를 확인할 수 없습니다. 날짜/회차를 선택하고 다시 시도해주세요.');
      return;
    }

    let stream = null;
    let cancelled = false;

    const handleQueueEvent = ({ event, data }) => {
      if (event && event !== 'queue-status' && event !== 'message') {
        return;
      }
      let payload = null;
      try {
        payload = JSON.parse(data);
      } catch {
        return;
      }

      const nextStatus = payload?.status || 'WAITING';
      setStatus(nextStatus);

      if (nextStatus === 'REJECT' || payload?.rank === -1) {
        setErrorMessage('대기열 진입에 실패했습니다.');
        return;
      }

      if (nextStatus === 'ISSUED' || payload?.queueToken) {
        setQueueToken(payload?.queueToken);
        return;
      }

      const rankValue = Number(payload?.rank);
      if (Number.isFinite(rankValue) && rankValue >= 0) {
        setQueueNumber(rankValue);
        setEstimatedWait(Math.max(0, rankValue * 3));
        setInitialRank((prev) => (prev === null ? rankValue : prev));
        setTotalWaiting((prev) => (prev === null ? rankValue : prev));
      }
    };

    const handleQueueError = () => {
      setStatus('ERROR');
      setErrorMessage('실시간 대기열 연결에 실패했습니다.');
      if (stream) {
        stream.close();
      }
    };

    const startQueue = async () => {
      try {
        const registered = await registerQueue({ performanceId, optionId });
        if (!registered) {
          throw new Error('Queue registration failed');
        }
        if (cancelled) {
          return;
        }
        stream = connectQueueStatusSSE({
          performanceId,
          optionId,
          onEvent: handleQueueEvent,
          onError: handleQueueError,
        });
      } catch {
        setStatus('ERROR');
        setErrorMessage('대기열 등록에 실패했습니다.');
      }
    };

    startQueue();

    return () => {
      cancelled = true;
      if (stream) {
        stream.close();
      }
    };
  }, [performanceId, optionId]);

  // ISSUED 상태가 되면 좌석 선택 페이지로 이동
  useEffect(() => {
    if (status === 'ISSUED' && queueToken) {
      const nextState = {
        ...ticket,
        performanceId,
        optionId,
        queueToken,
      };
      navigate(paths.performanceSeats(performanceId), { state: nextState, replace: true });
    }
  }, [status, queueToken, navigate, ticket, performanceId, optionId]);

  const formatTime = (seconds) => {
    if (seconds === null || seconds === undefined || Number.isNaN(seconds)) {
      return '-';
    }
    const minutes = Math.floor(seconds / 60);
    const secs = seconds % 60;
    return `${minutes}분 ${secs}초`;
  };

  const safeQueueNumber = typeof queueNumber === 'number' ? queueNumber : 0;
  const safeInitialRank = typeof initialRank === 'number' ? initialRank : 0;
  const progress = safeInitialRank > 0
    ? Math.max(0, 100 - (safeQueueNumber / safeInitialRank) * 100)
    : 0;
  const queueDisplay = typeof queueNumber === 'number' ? queueNumber.toLocaleString() : '-';
  const totalDisplay = typeof totalWaiting === 'number' ? totalWaiting.toLocaleString() : '-';
  const progressDisplay = Math.round(progress);
  const liveIndicatorText = errorMessage
    ? errorMessage
    : status === 'CONNECTING'
      ? '대기열 연결 중'
      : '실시간으로 업데이트 중';
  const liveIndicatorColor = errorMessage ? 'bg-red-500' : 'bg-green-500';

  return (
    <Layout currentPage="performances">
      <div className="max-w-2xl mx-auto space-y-8">
        {/* Header */}
        <div className="text-center">
          <h1 className="text-4xl font-bold mb-4">예매 대기열</h1>
          <p className="text-xl text-muted-foreground">좌석 선택을 위해 대기 중입니다.</p>
        </div>

        {/* Main Queue Display */}
        <Card className="text-center" padding="lg">
          <div className="space-y-8">
            {/* Queue Number */}
            <div>
              <p className="text-lg text-muted-foreground mb-2">나의 대기 번호</p>
              <div className="text-7xl font-bold bg-gradient-to-r from-primary to-[#9BB9FF] bg-clip-text text-transparent mb-2">
                {queueDisplay}번
              </div>
              <p className="text-sm text-muted-foreground">현재 대기 번호 중 {totalDisplay}번째</p>
            </div>

            {/* Progress Bar */}
            <div className="max-w-md mx-auto">
              <div className="h-4 bg-muted rounded-full overflow-hidden">
                <div
                  className="h-full bg-gradient-to-r from-primary to-[#9BB9FF] transition-all duration-1000 ease-out rounded-full"
                  style={{ width: `${progress}%` }}
                />
              </div>
              <div className="flex justify-between mt-2 text-sm text-muted-foreground">
                <span>진행률</span>
                <span>{progressDisplay}%</span>
              </div>
            </div>

            {/* Stats Grid */}
            <div className="grid grid-cols-2 gap-4 max-w-md mx-auto">
              <div className="bg-accent/50 rounded-xl p-4">
                <div className="flex items-center justify-center gap-2 mb-2">
                  <Clock className="w-5 h-5 text-primary" />
                  <span className="text-sm font-medium">예상 대기 시간</span>
                </div>
                <p className="text-2xl font-bold">{formatTime(estimatedWait)}</p>
              </div>

              <div className="bg-accent/50 rounded-xl p-4">
                <div className="flex items-center justify-center gap-2 mb-2">
                  <Users className="w-5 h-5 text-primary" />
                  <span className="text-sm font-medium">대기 중인 인원</span>
                </div>
                <p className="text-2xl font-bold">{totalDisplay}명</p>
              </div>
            </div>

            {/* Live indicator */}
            <div className="flex items-center justify-center gap-2 text-sm text-muted-foreground">
              <div className="flex items-center gap-2">
                <div className={`w-2 h-2 ${liveIndicatorColor} rounded-full animate-pulse`} />
                <span>{liveIndicatorText}</span>
              </div>
            </div>
          </div>
        </Card>

        {/* Tips Card */}
        <Card className="border-primary/20 bg-accent/30">
          <h3 className="text-lg font-bold mb-4 flex items-center gap-2">
            <AlertCircle className="w-5 h-5 text-primary" />
            대기 안내
          </h3>
          <ul className="space-y-3 text-sm text-muted-foreground">
            <li className="flex items-start gap-2">
              <span className="text-primary font-bold">•</span>
              <span>대기 중 새로고침을 하시면 순번이 변경될 수 있습니다.</span>
            </li>
            <li className="flex items-start gap-2">
              <span className="text-primary font-bold">•</span>
              <span>여러 기기에서 동시에 접속하면 순서가 지연될 수 있습니다.</span>
            </li>
            <li className="flex items-start gap-2">
              <span className="text-primary font-bold">•</span>
              <span>대기 시간이 변동될 수 있으니 참고해주세요.</span>
            </li>
            <li className="flex items-start gap-2">
              <span className="text-primary font-bold">•</span>
              <span>입장 후 5분 내 좌석을 선택해야 합니다.</span>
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
