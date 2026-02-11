import { Card } from '@/shared/ui/Card';
import { Clock } from 'lucide-react';
import { formatTime } from '../../utils/seatSelection.utils';

export function SeatSelectionHeader({ title = '공연명', isConnected = false, timeLeft }) {
  const isUrgent = timeLeft !== null && timeLeft < 60;

  return (
    <div className="flex items-center justify-between">
      <div>
        <h1 className="text-3xl font-bold mb-1">좌석 선택</h1>
        <p className="text-muted-foreground">{title || '공연명'}</p>
        <p className="text-sm text-muted-foreground">
          {isConnected ? (
            <span className="text-green-600">실시간 연결됨</span>
          ) : (
            <span className="text-yellow-600">연결 중...</span>
          )}
        </p>
      </div>

      <Card
        className={`border-2 ${isUrgent ? 'border-destructive bg-destructive/5' : 'border-primary bg-accent/50'}`}
        padding="sm"
      >
        <div className="flex items-center gap-3">
          <Clock className={`w-5 h-5 ${isUrgent ? 'text-destructive' : 'text-primary'}`} />
          <div>
            <p className="text-sm text-muted-foreground">남은 시간</p>
            <p className={`text-2xl font-bold ${isUrgent ? 'text-destructive' : ''}`}>
              {formatTime(timeLeft)}
            </p>
          </div>
        </div>
      </Card>
    </div>
  );
}

