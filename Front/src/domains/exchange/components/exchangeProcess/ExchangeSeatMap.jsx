import { Card } from '@/shared/ui/Card';
import { Info, Sparkles } from 'lucide-react';

export function ExchangeSeatMap({
  isLoading = false,
  activeSwapId = null,
  seatItems = [],
  zones = [],
  getRowsByZone = () => [],
  getSeatsByZoneAndRow = () => [],
  onSeatClick = () => {},
  isSeatAvailable = () => false,
  isReceivedRequestSeat = () => false,
  isMySeat = () => false,
  getSeatStyle = () => '',
}) {
  return (
    <Card>
      <div className="space-y-6">
        <div className="bg-accent/50 rounded-xl p-4 flex items-start gap-3">
          <Info className="w-5 h-5 text-primary mt-0.5 flex-shrink-0" />
          <div className="text-sm">
            <p className="font-medium mb-1">교환 가능한 좌석을 확인하세요.</p>
            <p className="text-muted-foreground">
              같은 조건의 좌석 내에서 교환 요청이 가능합니다. 내 좌석을 선택한 뒤 교환하고 싶은 좌석을 선택하세요.
            </p>
          </div>
        </div>

        <div className="bg-gradient-to-r from-primary to-[#9BB9FF] text-white text-center py-4 rounded-xl">
          <p className="font-bold text-lg">무대 (STAGE)</p>
        </div>

        <div className="flex flex-wrap gap-3 justify-center text-sm">
          <div className="flex items-center gap-2">
            <div className="w-6 h-6 bg-primary border border-primary rounded flex items-center justify-center">
              <span className="text-white text-xs">ME</span>
            </div>
            <span>내 좌석</span>
          </div>
          <div className="flex items-center gap-2">
            <div className="w-6 h-6 bg-blue-100 border-2 border-blue-300 rounded relative">
              <Sparkles className="w-3 h-3 text-blue-500 absolute top-0 right-0" />
            </div>
            <span>교환 가능</span>
          </div>
          <div className="flex items-center gap-2">
            <div className="w-6 h-6 bg-blue-100 border-2 border-green-500 rounded" />
            <span>보낸 요청</span>
          </div>
          <div className="flex items-center gap-2">
            <div className="w-6 h-6 bg-yellow-100 border-2 border-yellow-400 rounded" />
            <span>받은 요청</span>
          </div>
          <div className="flex items-center gap-2">
            <div className="w-6 h-6 bg-muted border border-border rounded" />
            <span>비활성</span>
          </div>
        </div>

        {isLoading && <div className="text-center text-sm text-muted-foreground">좌석 정보를 불러오는 중입니다.</div>}

        {!isLoading && (!activeSwapId || seatItems.length === 0) && (
          <div className="text-center text-sm text-muted-foreground">좌석 정보가 없습니다. 교환 활성화를 먼저 진행해주세요.</div>
        )}

        {zones.map((zone) => (
          <div key={zone} className="space-y-2">
            <p className="text-sm font-medium text-center text-muted-foreground">{zone} 구역</p>
            {getRowsByZone(zone).map((row) => (
              <div key={`${zone}-${row}`} className="flex gap-1 justify-center items-center">
                <span className="w-6 text-xs text-muted-foreground">{row}</span>
                {getSeatsByZoneAndRow(zone, row).map((seat) => (
                  <button
                    key={seat.id}
                    onClick={() => onSeatClick(seat)}
                    disabled={!isSeatAvailable(seat) && !isReceivedRequestSeat(seat) && !isMySeat(seat)}
                    className={`w-8 h-8 text-xs rounded transition-all relative ${getSeatStyle(seat)}`}
                    title={`${seat.row}${seat.number ?? ''}`}
                  >
                    {seat.number ?? ''}
                    {isSeatAvailable(seat) && !isMySeat(seat) && (
                      <Sparkles className="w-2 h-2 absolute -top-0.5 -right-0.5 text-blue-400" />
                    )}
                  </button>
                ))}
              </div>
            ))}
          </div>
        ))}
      </div>
    </Card>
  );
}

