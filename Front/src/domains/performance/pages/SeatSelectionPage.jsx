import { useState, useEffect } from 'react';
import { useNavigate, useLocation } from 'react-router-dom';
import { paths } from '@/app/router/paths';
import { Layout } from '@/domains/common/components/Layout';
import { Card } from '@/shared/ui/Card';
import { Button } from '@/shared/ui/Button';
import { Clock, X, ChevronRight } from 'lucide-react';

export function SeatSelectionPage() {
  const navigate = useNavigate();

  const location = useLocation();
  const ticket = location.state;
  const [selectedSeats, setSelectedSeats] = useState([]);
  const [timeLeft, setTimeLeft] = useState(300); // 5 minutes

  // Generate mock seats
  const generateSeats = () => {
    const seats = [];
    const zones = [
      { zone: 'VIP', rows: ['A', 'B'], seatsPerRow: 10, price: 150000 },
      { zone: 'R', rows: ['C', 'D', 'E'], seatsPerRow: 12, price: 120000 },
      { zone: 'S', rows: ['F', 'G', 'H'], seatsPerRow: 14, price: 90000 },
    ];

    zones.forEach(({ zone, rows, seatsPerRow, price }) => {
      rows.forEach((row) => {
        for (let num = 1; num <= seatsPerRow; num++) {
          // Randomly mark some seats as taken
          const isTaken = Math.random() > 0.7;
          seats.push({
            id: `${zone}-${row}-${num}`,
            row,
            number: num,
            zone,
            price,
            status: isTaken ? 'taken' : 'available',
          });
        }
      });
    });

    return seats;
  };

  const [seats] = useState(generateSeats());

  useEffect(() => {
    const timer = setInterval(() => {
      setTimeLeft((prev) => {
        if (prev <= 1) {
          alert('선택 시간이 만료되었습니다. 다시 예매를 진행해주세요.');
          navigate(paths.performances);
          return 0;
        }
        return prev - 1;
      });
    }, 1000);

    return () => clearInterval(timer);
  }, [navigate]);

  const formatTime = (seconds) => {
    const minutes = Math.floor(seconds / 60);
    const secs = seconds % 60;
    return `${String(minutes).padStart(2, '0')}:${String(secs).padStart(2, '0')}`;
  };

  const handleSeatClick = (seat) => {
    if (seat.status === 'taken') return;

    const isSelected = selectedSeats.some((s) => s.id === seat.id);

    if (isSelected) {
      setSelectedSeats(selectedSeats.filter((s) => s.id !== seat.id));
    } else {
      if (selectedSeats.length >= 4) {
        alert('좌석은 최대 4매까지 선택할 수 있습니다.');
        return;
      }
      setSelectedSeats([...selectedSeats, seat]);
    }
  };

  const getSeatsByZone = (zone) => {
    return seats.filter((s) => s.zone === zone);
  };

  const totalPrice = selectedSeats.reduce((sum, seat) => sum + seat.price, 0);

  const handleProceedToPayment = () => {
    if (selectedSeats.length === 0) {
      alert('좌석을 선택해주세요.');
      return;
    }
    navigate(paths.payment, { state: { ...ticket, selectedSeats, totalPrice } });
  };

  const getSeatColor = (seat) => {
    const isSelected = selectedSeats.some((s) => s.id === seat.id);
    if (isSelected) return 'bg-primary text-white';
    if (seat.status === 'taken') return 'bg-muted text-muted-foreground cursor-not-allowed';

    if (seat.zone === 'VIP') return 'bg-red-100 hover:bg-red-200 text-red-700';
    if (seat.zone === 'R') return 'bg-blue-100 hover:bg-blue-200 text-blue-700';
    return 'bg-green-100 hover:bg-green-200 text-green-700';
  };

  return (
    <Layout currentPage="performances">
      <div className="space-y-6">
        {/* Header with Timer */}
        <div className="flex items-center justify-between">
          <div>
            <h1 className="text-3xl font-bold mb-1">좌석 선택</h1>
            <p className="text-muted-foreground">{ticket?.title || '공연명'}</p>
          </div>

          <Card className={`border-2 ${timeLeft < 60 ? 'border-destructive bg-destructive/5' : 'border-primary bg-accent/50'}`} padding="sm">
            <div className="flex items-center gap-3">
              <Clock className={`w-5 h-5 ${timeLeft < 60 ? 'text-destructive' : 'text-primary'}`} />
              <div>
                <p className="text-sm text-muted-foreground">남은 시간</p>
                <p className={`text-2xl font-bold ${timeLeft < 60 ? 'text-destructive' : ''}`}>
                  {formatTime(timeLeft)}
                </p>
              </div>
            </div>
          </Card>
        </div>

        <div className="grid grid-cols-[1fr_350px] gap-6">
          {/* Seat Map */}
          <Card>
            <div className="space-y-6">
              {/* Stage */}
              <div className="bg-gradient-to-r from-primary to-[#9BB9FF] text-white text-center py-4 rounded-xl">
                <p className="font-bold text-lg">무대 (STAGE)</p>
              </div>

              {/* Legend */}
              <div className="flex gap-4 justify-center text-sm">
                <div className="flex items-center gap-2">
                  <div className="w-6 h-6 bg-red-100 border border-red-300 rounded" />
                  <span>VIP석</span>
                </div>
                <div className="flex items-center gap-2">
                  <div className="w-6 h-6 bg-blue-100 border border-blue-300 rounded" />
                  <span>R석</span>
                </div>
                <div className="flex items-center gap-2">
                  <div className="w-6 h-6 bg-green-100 border border-green-300 rounded" />
                  <span>S석</span>
                </div>
                <div className="flex items-center gap-2">
                  <div className="w-6 h-6 bg-muted border border-border rounded" />
                  <span>판매 완료</span>
                </div>
                <div className="flex items-center gap-2">
                  <div className="w-6 h-6 bg-primary border border-primary rounded" />
                  <span>선택 좌석</span>
                </div>
              </div>

              {/* Seats - VIP */}
              <div className="space-y-2">
                <p className="text-sm font-medium text-center text-muted-foreground">VIP 구역</p>
                {['A', 'B'].map((row) => (
                  <div key={row} className="flex gap-1 justify-center items-center">
                    <span className="w-6 text-xs text-muted-foreground">{row}</span>
                    {getSeatsByZone('VIP')
                      .filter((s) => s.row === row)
                      .map((seat) => (
                        <button
                          key={seat.id}
                          onClick={() => handleSeatClick(seat)}
                          disabled={seat.status === 'taken'}
                          className={`w-8 h-8 text-xs rounded ${getSeatColor(seat)} transition-colors`}
                          title={`${seat.row}${seat.number} - ${seat.price.toLocaleString()}원`}
                        >
                          {seat.number}
                        </button>
                      ))}
                  </div>
                ))}
              </div>

              {/* Seats - R */}
              <div className="space-y-2 pt-4 border-t border-border">
                <p className="text-sm font-medium text-center text-muted-foreground">R 구역</p>
                {['C', 'D', 'E'].map((row) => (
                  <div key={row} className="flex gap-1 justify-center items-center">
                    <span className="w-6 text-xs text-muted-foreground">{row}</span>
                    {getSeatsByZone('R')
                      .filter((s) => s.row === row)
                      .map((seat) => (
                        <button
                          key={seat.id}
                          onClick={() => handleSeatClick(seat)}
                          disabled={seat.status === 'taken'}
                          className={`w-8 h-8 text-xs rounded ${getSeatColor(seat)} transition-colors`}
                          title={`${seat.row}${seat.number} - ${seat.price.toLocaleString()}원`}
                        >
                          {seat.number}
                        </button>
                      ))}
                  </div>
                ))}
              </div>

              {/* Seats - S */}
              <div className="space-y-2 pt-4 border-t border-border">
                <p className="text-sm font-medium text-center text-muted-foreground">S 구역</p>
                {['F', 'G', 'H'].map((row) => (
                  <div key={row} className="flex gap-1 justify-center items-center">
                    <span className="w-6 text-xs text-muted-foreground">{row}</span>
                    {getSeatsByZone('S')
                      .filter((s) => s.row === row)
                      .map((seat) => (
                        <button
                          key={seat.id}
                          onClick={() => handleSeatClick(seat)}
                          disabled={seat.status === 'taken'}
                          className={`w-8 h-8 text-xs rounded ${getSeatColor(seat)} transition-colors`}
                          title={`${seat.row}${seat.number} - ${seat.price.toLocaleString()}원`}
                        >
                          {seat.number}
                        </button>
                      ))}
                  </div>
                ))}
              </div>
            </div>
          </Card>

          {/* Selection Summary */}
          <div className="space-y-4">
            <Card className="sticky top-6">
              <h3 className="font-bold text-lg mb-4">선택 좌석</h3>

              {selectedSeats.length === 0 ? (
                <div className="py-8 text-center text-muted-foreground">
                  <p className="text-sm">선택한 좌석이 없습니다.</p>
                  <p className="text-xs mt-1">최대 4매까지 선택할 수 있습니다.</p>
                </div>
              ) : (
                <div className="space-y-3 mb-6">
                  {selectedSeats.map((seat) => (
                    <div
                      key={seat.id}
                      className="flex items-center justify-between p-3 bg-accent rounded-lg"
                    >
                      <div>
                        <p className="font-medium">
                          {seat.zone} {seat.row}{seat.number}
                        </p>
                        <p className="text-sm text-muted-foreground">
                          {seat.price.toLocaleString()}원
                        </p>
                      </div>
                      <button
                        onClick={() => handleSeatClick(seat)}
                        className="p-1 hover:bg-destructive/10 rounded-full transition-colors"
                      >
                        <X className="w-4 h-4 text-muted-foreground hover:text-destructive" />
                      </button>
                    </div>
                  ))}
                </div>
              )}

              <div className="pt-4 border-t border-border space-y-3">
                <div className="flex justify-between text-sm">
                  <span className="text-muted-foreground">선택 좌석 수</span>
                  <span className="font-medium">{selectedSeats.length}매</span>
                </div>
                <div className="flex justify-between items-end">
                  <span className="text-muted-foreground">총 결제 금액</span>
                  <span className="text-2xl font-bold text-primary">
                    {totalPrice.toLocaleString()}원
                  </span>
                </div>
              </div>

              <Button
                className="w-full mt-6"
                disabled={selectedSeats.length === 0}
                onClick={handleProceedToPayment}
              >
                결제하기
                <ChevronRight className="w-5 h-5" />
              </Button>
            </Card>
          </div>
        </div>
      </div>
    </Layout>
  );
}