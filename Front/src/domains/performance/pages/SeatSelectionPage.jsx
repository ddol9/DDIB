import { useState, useEffect, useRef, useCallback } from 'react';
import { useNavigate, useLocation, useParams } from 'react-router-dom';
import { paths } from '@/app/router/paths';
import { Layout } from '@/domains/common/components/Layout';
import { Card } from '@/shared/ui/Card';
import { Button } from '@/shared/ui/Button';
import { Clock, X, ChevronRight, Loader2 } from 'lucide-react';
import { getSeats } from '../api/performance.api';
import { createSeatWebSocket } from '../api/seats.api';
import { removeStorageItem } from '@/shared/storage/localStorage';

const QUEUE_TOKEN_KEY = 'queue_token';
const SEAT_PAGE_VALID_KEY = 'seat_page_valid';
const NAVIGATING_TO_PAYMENT_KEY = 'navigating_to_payment';

export function SeatSelectionPage() {
  const navigate = useNavigate();
  const location = useLocation();
  const { id: urlPerformanceId } = useParams();
  const ticket = location.state || {};
  const { performanceId, optionId, queueToken } = ticket;

  const [seats, setSeats] = useState([]);
  const [seatConfig, setSeatConfig] = useState([]);
  const [selectedSeats, setSelectedSeats] = useState([]);
  const [occupiedSeats, setOccupiedSeats] = useState(new Set());
  const [soldSeats, setSoldSeats] = useState(new Set());
  const [myLockedSeats, setMyLockedSeats] = useState(new Set());
  const [timeLeft, setTimeLeft] = useState(null); // null = 로딩 중
  const [expiresAt, setExpiresAt] = useState(null);
  const [isLoading, setIsLoading] = useState(true);
  const [isConnected, setIsConnected] = useState(false);
  const [error, setError] = useState(null);

  const wsRef = useRef(null);
  const isLeavingRef = useRef(false);
  const goingToPaymentRef = useRef(false); // 결제 페이지로 이동 중인지

  // 새로고침 또는 직접 URL 접근 감지
  // sessionStorage의 플래그를 확인하여 정상 진입인지 판단
  useEffect(() => {
    const isValidAccess = sessionStorage.getItem(SEAT_PAGE_VALID_KEY);
    const fromPayment = sessionStorage.getItem(NAVIGATING_TO_PAYMENT_KEY);

    // 결제 페이지에서 뒤로가기로 돌아온 경우 플래그만 삭제하고 정상 진입 처리
    if (fromPayment) {
      sessionStorage.removeItem(NAVIGATING_TO_PAYMENT_KEY);
      return;
    }

    // 정상 진입이 아니거나 필수 데이터가 없으면 리다이렉트
    if (!isValidAccess || !queueToken || !performanceId || !optionId) {
      // 큐 토큰 삭제
      removeStorageItem(QUEUE_TOKEN_KEY);
      sessionStorage.removeItem(SEAT_PAGE_VALID_KEY);

      const targetId = performanceId || urlPerformanceId;
      if (targetId) {
        navigate(paths.performanceDetail(targetId), { replace: true });
      } else {
        navigate(paths.performances, { replace: true });
      }
    }
  }, []);

  // 뒤로가기 감지 - 결제 페이지에서 돌아온 경우가 아니면 큐 토큰 삭제 후 공연 상세로 이동
  useEffect(() => {
    const handlePopState = () => {
      // 결제 페이지에서 돌아온 경우는 무시 (토큰 유지)
      const fromPayment = sessionStorage.getItem(NAVIGATING_TO_PAYMENT_KEY);
      if (fromPayment) {
        sessionStorage.removeItem(NAVIGATING_TO_PAYMENT_KEY);
        return;
      }

      if (!isLeavingRef.current) {
        isLeavingRef.current = true;
        // 웹소켓 연결 해제
        if (wsRef.current) {
          wsRef.current.disconnect();
        }
        // 큐 토큰 및 플래그 삭제
        removeStorageItem(QUEUE_TOKEN_KEY);
        sessionStorage.removeItem(SEAT_PAGE_VALID_KEY);
        // 공연 상세 페이지로 이동 (replace로 queue 페이지 스킵)
        const targetId = performanceId || urlPerformanceId;
        navigate(paths.performanceDetail(targetId), { replace: true });
      }
    };

    window.addEventListener('popstate', handlePopState);
    return () => {
      window.removeEventListener('popstate', handlePopState);
    };
  }, [navigate, performanceId, urlPerformanceId]);

  // 페이지 떠날 때 (새로고침/탭 닫기) 큐 토큰 및 플래그 삭제
  useEffect(() => {
    const handleBeforeUnload = () => {
      removeStorageItem(QUEUE_TOKEN_KEY);
      sessionStorage.removeItem(SEAT_PAGE_VALID_KEY);
    };

    window.addEventListener('beforeunload', handleBeforeUnload);
    return () => {
      window.removeEventListener('beforeunload', handleBeforeUnload);
    };
  }, []);

  // Fetch seat configuration from Ticketing API
  useEffect(() => {
    if (!performanceId || !optionId) {
      setError('공연 정보가 없습니다.');
      setIsLoading(false);
      return;
    }

    const fetchSeats = async () => {
      try {
        const data = await getSeats(performanceId, optionId);
        setSeatConfig(data.seatConfiguration || []);
        setSeats(data.seats || []);
        setIsLoading(false);
      } catch (err) {
        setError('좌석 정보를 불러오는데 실패했습니다.');
        setIsLoading(false);
      }
    };

    fetchSeats();
  }, [performanceId, optionId]);

  // WebSocket connection
  useEffect(() => {
    if (!performanceId || !optionId || !queueToken) {
      return;
    }

    wsRef.current = createSeatWebSocket({
      performanceId,
      optionId,
      queueToken,
      onConnect: () => {
        setIsConnected(true);
        setError(null);
      },
      onDisconnect: () => {
        setIsConnected(false);
      },
      onError: () => {
        // cleanup 중 에러는 무시 (StrictMode 대응)
      },
      onInitialState: ({ occupiedSeats: occupied, soldSeats: sold, myLockedSeats: myLocked, expiresAt: expires }) => {
        console.log('[Seats] Initial state - occupied:', occupied, 'sold:', sold, 'myLocked:', myLocked);
        setOccupiedSeats(new Set(occupied || []));
        setSoldSeats(new Set(sold || []));
        setMyLockedSeats(new Set(myLocked || []));

        if (expires) {
          setExpiresAt(expires);
          const now = Math.floor(Date.now() / 1000);
          setTimeLeft(Math.max(0, expires - now));
        }
      },
      onSeatLocked: (seatIds) => {
        setOccupiedSeats((prev) => {
          const next = new Set(prev);
          seatIds.forEach((id) => next.add(id));
          return next;
        });
      },
      onSeatReleased: (seatIds) => {
        setOccupiedSeats((prev) => {
          const next = new Set(prev);
          seatIds.forEach((id) => next.delete(id));
          return next;
        });
      },
      onSeatExpired: (seatIds) => {
        // 만료된 좌석 선점 해제
        setOccupiedSeats((prev) => {
          const next = new Set(prev);
          seatIds.forEach((id) => next.delete(id));
          return next;
        });
        setMyLockedSeats((prev) => {
          const next = new Set(prev);
          seatIds.forEach((id) => next.delete(id));
          return next;
        });
        // 선택 목록에서도 제거
        setSelectedSeats((prev) => prev.filter((s) => !seatIds.includes(s.id)));
      },
      onLockSuccess: ({ seatIds, expiresAt: expires }) => {
        setMyLockedSeats((prev) => {
          const next = new Set(prev);
          seatIds.forEach((id) => next.add(id));
          return next;
        });
        if (expires) {
          setExpiresAt(expires);
        }
      },
      onLockFailed: ({ failedSeatIds, reason }) => {
        alert(reason || '좌석 선택에 실패했습니다.');
        // Remove failed seats from selection
        setSelectedSeats((prev) => prev.filter((s) => !failedSeatIds.includes(s.id)));
      },
    });

    return () => {
      // 결제 페이지로 이동 중이면 disconnect 하지 않음 (서버에서 선점 유지)
      if (wsRef.current && !goingToPaymentRef.current) {
        wsRef.current.disconnect();
      }
    };
  }, [performanceId, optionId, queueToken, seats]);

  // Timer countdown - expiresAt 기준으로 계산 (서버 QueueToken TTL과 동기화)
  useEffect(() => {
    if (!expiresAt) return;

    const timer = setInterval(() => {
      const now = Math.floor(Date.now() / 1000);
      const remaining = Math.max(0, expiresAt - now);
      setTimeLeft(remaining);

      if (remaining <= 0) {
        clearInterval(timer);
        alert('선택 시간이 만료되었습니다. 다시 예매를 진행해주세요.');
        // 큐 토큰 및 플래그 삭제
        removeStorageItem(QUEUE_TOKEN_KEY);
        sessionStorage.removeItem(SEAT_PAGE_VALID_KEY);
        // 공연 상세 페이지로 이동
        navigate(paths.performanceDetail(performanceId), { replace: true });
      }
    }, 1000);

    return () => clearInterval(timer);
  }, [expiresAt, navigate, performanceId]);

  const formatTime = (seconds) => {
    if (seconds === null) return '--:--'; // 로딩 중
    const minutes = Math.floor(seconds / 60);
    const secs = seconds % 60;
    return `${String(minutes).padStart(2, '0')}:${String(secs).padStart(2, '0')}`;
  };

  // Get seat info with status
  const getSeatWithStatus = useCallback((seatId) => {
    const seat = seats.find((s) => s.id === seatId);
    if (!seat) return null;

    // label이 바로 row (예: "A"), number가 좌석 번호 (예: 1)
    const row = seat.label;
    const number = seat.number;
    const seatLabel = `${row}${number}`; // "A1" 형식으로 표시용

    // Find zone from seatConfig (매핑 적용)
    const zoneMap = { 'VVIP': 'VIP', 'VIP': 'R', 'R': 'S' };
    let zone = '';
    let price = 0;
    for (const config of seatConfig) {
      if (config.rows.includes(row)) {
        zone = zoneMap[config.seatType] || config.seatType;
        price = config.price;
        break;
      }
    }

    let status = 'available';
    if (soldSeats.has(seatId)) {
      status = 'sold';
    } else if (myLockedSeats.has(seatId)) {
      status = 'mine';
    } else if (occupiedSeats.has(seatId)) {
      status = 'occupied';
    }

    return {
      ...seat,
      row,
      number,
      seatLabel,
      zone,
      price,
      status,
    };
  }, [seats, seatConfig, soldSeats, myLockedSeats, occupiedSeats]);

  // myLockedSeats가 있으면 selectedSeats 복원 (seats 로드 후)
  useEffect(() => {
    if (seats.length > 0 && myLockedSeats.size > 0 && selectedSeats.length === 0) {
      const restored = [...myLockedSeats]
        .map((seatId) => getSeatWithStatus(seatId))
        .filter((s) => s !== null);
      if (restored.length > 0) {
        setSelectedSeats(restored);
      }
    }
  }, [seats, myLockedSeats, getSeatWithStatus, selectedSeats.length]);

  const handleSeatClick = (seatId) => {
    const seat = getSeatWithStatus(seatId);
    if (!seat) return;

    console.log('[Seats] Click seat:', seatId, 'status:', seat.status, 'occupiedSeats:', [...occupiedSeats]);

    // Cannot select sold or occupied seats
    if (seat.status === 'sold' || seat.status === 'occupied') {
      console.log('[Seats] Seat is unavailable, ignoring click');
      return;
    }

    const isSelected = selectedSeats.some((s) => s.id === seatId);

    if (isSelected) {
      // Release seat
      setSelectedSeats(selectedSeats.filter((s) => s.id !== seatId));
      if (wsRef.current && myLockedSeats.has(seatId)) {
        wsRef.current.releaseSeats([seatId]);
        setMyLockedSeats((prev) => {
          const next = new Set(prev);
          next.delete(seatId);
          return next;
        });
      }
    } else {
      // Lock seat
      if (selectedSeats.length >= 4) {
        alert('좌석은 최대 4매까지 선택할 수 있습니다.');
        return;
      }
      setSelectedSeats([...selectedSeats, seat]);
      if (wsRef.current) {
        wsRef.current.lockSeats([seatId]);
      }
    }
  };

  const getSeatsByZone = (mappedZone) => {
    // 매핑된 zone에 해당하는 좌석들 찾기
    return seats
      .map((s) => getSeatWithStatus(s.id))
      .filter((s) => s && s.zone === mappedZone);
  };

  // 백엔드 데이터를 VIP → R → S로 재매핑
  // VVIP → VIP, VIP → R, R → S
  const zoneMapping = { 'VVIP': 'VIP', 'VIP': 'R', 'R': 'S' };
  const mappedSeatConfig = seatConfig.map((config) => ({
    ...config,
    seatType: zoneMapping[config.seatType] || config.seatType,
  }));

  // 좌석 구역 순서 정렬 (VIP → R → S)
  const zoneOrder = ['VIP', 'R', 'S'];
  const sortedSeatConfig = [...mappedSeatConfig].sort((a, b) => {
    const aIndex = zoneOrder.indexOf(a.seatType);
    const bIndex = zoneOrder.indexOf(b.seatType);
    return (aIndex === -1 ? 999 : aIndex) - (bIndex === -1 ? 999 : bIndex);
  });

  const totalPrice = selectedSeats.reduce((sum, seat) => sum + (seat.price || 0), 0);

  const handleProceedToPayment = async () => {
    if (selectedSeats.length === 0) {
      alert('좌석을 선택해주세요.');
      return;
    }
    // 결제 페이지로 이동 플래그 설정 (뒤로가기 시 토큰 유지용)
    sessionStorage.setItem(NAVIGATING_TO_PAYMENT_KEY, 'true');
    goingToPaymentRef.current = true; // cleanup에서 disconnect 방지

    // 서버에 결제 페이지 이동 알림 (선점 유지) - 메시지 도달 후 navigate
    if (wsRef.current) {
      await wsRef.current.goingToPayment();
    }

    navigate(paths.payment, {
      state: {
        ...ticket,
        selectedSeats,
        totalPrice,
      },
    });
  };

  const getSeatColor = (seat) => {
    if (!seat) return 'bg-muted';

    const isSelected = selectedSeats.some((s) => s.id === seat.id);

    // 1. 내가 선택한 좌석 (보라색)
    if (isSelected || seat.status === 'mine') {
      return 'bg-indigo-500 hover:bg-indigo-600 text-white';
    }

    // 2. 선택 불가 (회색) - 판매완료 또는 다른 사람이 선점
    if (seat.status === 'sold' || seat.status === 'occupied') {
      return 'bg-gray-300 text-gray-500 cursor-not-allowed';
    }

    // 3. 좌석 등급별 색상 (VIP=빨강, R=파랑, S=초록)
    if (seat.zone === 'VIP') {
      return 'bg-red-200 hover:bg-red-300 text-red-800';
    }
    if (seat.zone === 'R') {
      return 'bg-blue-200 hover:bg-blue-300 text-blue-800';
    }
    if (seat.zone === 'S') {
      return 'bg-emerald-200 hover:bg-emerald-300 text-emerald-800';
    }
    return 'bg-gray-200 hover:bg-gray-300 text-gray-700';
  };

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
        {/* Header with Timer */}
        <div className="flex items-center justify-between">
          <div>
            <h1 className="text-3xl font-bold mb-1">좌석 선택</h1>
            <p className="text-muted-foreground">{ticket?.title || '공연명'}</p>
            <p className="text-sm text-muted-foreground">
              {isConnected ? (
                <span className="text-green-600">실시간 연결됨</span>
              ) : (
                <span className="text-yellow-600">연결 중...</span>
              )}
            </p>
          </div>

          <Card className={`border-2 ${timeLeft !== null && timeLeft < 60 ? 'border-destructive bg-destructive/5' : 'border-primary bg-accent/50'}`} padding="sm">
            <div className="flex items-center gap-3">
              <Clock className={`w-5 h-5 ${timeLeft !== null && timeLeft < 60 ? 'text-destructive' : 'text-primary'}`} />
              <div>
                <p className="text-sm text-muted-foreground">남은 시간</p>
                <p className={`text-2xl font-bold ${timeLeft !== null && timeLeft < 60 ? 'text-destructive' : ''}`}>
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
              <div className="flex gap-4 justify-center text-sm flex-wrap">
                <div className="flex items-center gap-2">
                  <div className="w-6 h-6 bg-red-200 border border-red-300 rounded" />
                  <span>VIP</span>
                </div>
                <div className="flex items-center gap-2">
                  <div className="w-6 h-6 bg-blue-200 border border-blue-300 rounded" />
                  <span>R</span>
                </div>
                <div className="flex items-center gap-2">
                  <div className="w-6 h-6 bg-emerald-200 border border-emerald-300 rounded" />
                  <span>S</span>
                </div>
                <div className="flex items-center gap-2">
                  <div className="w-6 h-6 bg-indigo-500 border border-indigo-600 rounded" />
                  <span>선택 좌석</span>
                </div>
                <div className="flex items-center gap-2">
                  <div className="w-6 h-6 bg-gray-300 border border-gray-400 rounded" />
                  <span>선택 불가</span>
                </div>
              </div>

              {/* Seats by Zone */}
              {sortedSeatConfig.map((config) => (
                <div key={config.seatType} className="space-y-2 pt-4 border-t border-border first:border-t-0 first:pt-0">
                  <p className="text-sm font-medium text-center text-muted-foreground">
                    {config.seatType} Zone
                  </p>
                  {config.rows.map((row) => (
                    <div key={row} className="flex gap-1 justify-center items-center">
                      <span className="w-6 text-xs text-muted-foreground">{row}</span>
                      {getSeatsByZone(config.seatType)
                        .filter((s) => s.row === row)
                        .sort((a, b) => a.number - b.number)
                        .map((seat) => (
                          <button
                            key={seat.id}
                            onClick={() => handleSeatClick(seat.id)}
                            disabled={seat.status === 'sold' || seat.status === 'occupied'}
                            className={`w-8 h-8 text-xs rounded ${getSeatColor(seat)} transition-colors`}
                            title={`${seat.seatLabel} - ${(seat.price || 0).toLocaleString()}원`}
                          >
                            {seat.number}
                          </button>
                        ))}
                    </div>
                  ))}
                </div>
              ))}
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
                          {seat.zone} {seat.seatLabel}
                        </p>
                        <p className="text-sm text-muted-foreground">
                          {(seat.price || 0).toLocaleString()}원
                        </p>
                      </div>
                      <button
                        onClick={() => handleSeatClick(seat.id)}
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
