import { Card } from '@/shared/ui/Card';
import { Button } from '@/shared/ui/Button';
import { ChevronRight, X } from 'lucide-react';

export function SelectedSeatsSidebar({
  selectedSeats = [],
  totalPrice = 0,
  onSeatRemove = () => {},
  onProceedToPayment = () => {},
}) {
  return (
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
                    {seat.zone} {seat.seatLabel}
                  </p>
                  <p className="text-sm text-muted-foreground">
                    {(seat.price || 0).toLocaleString()}원
                  </p>
                </div>
                <button
                  onClick={() => onSeatRemove(seat.id)}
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
          onClick={onProceedToPayment}
        >
          결제하기
          <ChevronRight className="w-5 h-5" />
        </Button>
      </Card>
    </div>
  );
}

