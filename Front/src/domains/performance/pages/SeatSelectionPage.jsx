import { useLocation, useNavigate, useParams } from 'react-router-dom';
import { paths } from '@/app/router/paths';
import { Layout } from '@/domains/common/components/Layout';
import { Button } from '@/shared/ui/Button';
import { Loader2 } from 'lucide-react';
import { SeatSelectionHeader } from '../components/seatSelection/SeatSelectionHeader';
import { SeatMap } from '../components/seatSelection/SeatMap';
import { SelectedSeatsSidebar } from '../components/seatSelection/SelectedSeatsSidebar';
import { useSeatSelection } from '../hooks/useSeatSelection';

export function SeatSelectionPage() {
  const navigate = useNavigate();
  const location = useLocation();
  const { id: urlPerformanceId } = useParams();
  const ticket = location.state || {};

  const {
    isLoading,
    error,
    isConnected,
    timeLeft,
    sortedSeatConfig,
    selectedSeats,
    totalPrice,
    handleSeatClick,
    handleProceedToPayment,
    getSeatsByZone,
    getSeatColor,
  } = useSeatSelection({ ticket, urlPerformanceId, navigate });

  if (isLoading) {
    return (
      <Layout currentPage="performances">
        <div className="flex items-center justify-center min-h-[400px]">
          <Loader2 className="w-8 h-8 animate-spin text-primary" />
          <span className="ml-2">좌석 정보를 불러오는 중...</span>
        </div>
      </Layout>
    );
  }

  if (error) {
    return (
      <Layout currentPage="performances">
        <div className="flex flex-col items-center justify-center min-h-[400px]">
          <p className="text-destructive mb-4">{error}</p>
          <Button onClick={() => navigate(paths.performances)}>공연 목록으로</Button>
        </div>
      </Layout>
    );
  }

  return (
    <Layout currentPage="performances">
      <div className="space-y-6">
        <SeatSelectionHeader
          title={ticket?.title || '공연명'}
          isConnected={isConnected}
          timeLeft={timeLeft}
        />

        <div className="grid grid-cols-[1fr_350px] gap-6">
          <SeatMap
            sortedSeatConfig={sortedSeatConfig}
            getSeatsByZone={getSeatsByZone}
            onSeatClick={handleSeatClick}
            getSeatColor={getSeatColor}
          />

          <SelectedSeatsSidebar
            selectedSeats={selectedSeats}
            totalPrice={totalPrice}
            onSeatRemove={handleSeatClick}
            onProceedToPayment={handleProceedToPayment}
          />
        </div>
      </div>
    </Layout>
  );
}
