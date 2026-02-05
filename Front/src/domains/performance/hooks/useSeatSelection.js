import { useCallback, useEffect, useMemo, useRef, useState } from 'react';
import { paths } from '@/app/router/paths';
import { getSeats } from '../api/performance.api';
import { createSeatWebSocket } from '../api/seats.api';
import { removeStorageItem } from '@/shared/storage/localStorage';
import { getSeatColorClass, getSortedSeatConfig, mapSeatTypeToZone } from '../utils/seatSelection.utils';

const QUEUE_TOKEN_KEY = 'queue_token';
const SEAT_PAGE_VALID_KEY = 'seat_page_valid';
const NAVIGATING_TO_PAYMENT_KEY = 'navigating_to_payment';

export function useSeatSelection({ ticket = {}, urlPerformanceId, navigate }) {
  const { performanceId, optionId, queueToken } = ticket;

  const [seats, setSeats] = useState([]);
  const [seatConfig, setSeatConfig] = useState([]);
  const [selectedSeats, setSelectedSeats] = useState([]);
  const [occupiedSeats, setOccupiedSeats] = useState(new Set());
  const [soldSeats, setSoldSeats] = useState(new Set());
  const [myLockedSeats, setMyLockedSeats] = useState(new Set());
  const [timeLeft, setTimeLeft] = useState(null);
  const [expiresAt, setExpiresAt] = useState(null);
  const [isLoading, setIsLoading] = useState(true);
  const [isConnected, setIsConnected] = useState(false);
  const [error, setError] = useState(null);

  const wsRef = useRef(null);
  const isLeavingRef = useRef(false);
  const goingToPaymentRef = useRef(false);

  useEffect(() => {
    const isValidAccess = sessionStorage.getItem(SEAT_PAGE_VALID_KEY);
    const fromPayment = sessionStorage.getItem(NAVIGATING_TO_PAYMENT_KEY);

    if (fromPayment) {
      sessionStorage.removeItem(NAVIGATING_TO_PAYMENT_KEY);
      return;
    }

    if (!isValidAccess || !queueToken || !performanceId || !optionId) {
      removeStorageItem(QUEUE_TOKEN_KEY);
      sessionStorage.removeItem(SEAT_PAGE_VALID_KEY);

      const targetId = performanceId || urlPerformanceId;
      if (!navigate) {
        return;
      }
      if (targetId) {
        navigate(paths.performanceDetail(targetId), { replace: true });
      } else {
        navigate(paths.performances, { replace: true });
      }
    }
  }, []);

  useEffect(() => {
    const handlePopState = () => {
      const fromPayment = sessionStorage.getItem(NAVIGATING_TO_PAYMENT_KEY);
      if (fromPayment) {
        sessionStorage.removeItem(NAVIGATING_TO_PAYMENT_KEY);
        return;
      }

      if (!isLeavingRef.current) {
        isLeavingRef.current = true;
        if (wsRef.current) {
          wsRef.current.disconnect();
        }
        removeStorageItem(QUEUE_TOKEN_KEY);
        sessionStorage.removeItem(SEAT_PAGE_VALID_KEY);

        const targetId = performanceId || urlPerformanceId;
        if (navigate && targetId) {
          navigate(paths.performanceDetail(targetId), { replace: true });
        }
      }
    };

    window.addEventListener('popstate', handlePopState);
    return () => {
      window.removeEventListener('popstate', handlePopState);
    };
  }, [navigate, performanceId, urlPerformanceId]);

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
        setSelectedSeats((prev) => prev.filter((s) => !failedSeatIds.includes(s.id)));
      },
    });

    return () => {
      if (wsRef.current && !goingToPaymentRef.current) {
        wsRef.current.disconnect();
      }
    };
  }, [performanceId, optionId, queueToken, seats]);

  useEffect(() => {
    if (!expiresAt) return;

    const timer = setInterval(() => {
      const now = Math.floor(Date.now() / 1000);
      const remaining = Math.max(0, expiresAt - now);
      setTimeLeft(remaining);

      if (remaining <= 0) {
        clearInterval(timer);
        alert('선택 시간이 만료되었습니다. 다시 예매를 진행해주세요.');
        removeStorageItem(QUEUE_TOKEN_KEY);
        sessionStorage.removeItem(SEAT_PAGE_VALID_KEY);
        if (navigate && performanceId) {
          navigate(paths.performanceDetail(performanceId), { replace: true });
        }
      }
    }, 1000);

    return () => clearInterval(timer);
  }, [expiresAt, navigate, performanceId]);

  const getSeatWithStatus = useCallback((seatId) => {
    const seat = seats.find((s) => s.id === seatId);
    if (!seat) return null;

    const row = seat.label;
    const number = seat.number;
    const seatLabel = `${row}${number}`;

    let zone = '';
    let price = 0;
    for (const config of seatConfig) {
      if (config.rows.includes(row)) {
        zone = mapSeatTypeToZone(config.seatType);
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

  useEffect(() => {
    if (seats.length > 0 && myLockedSeats.size > 0 && selectedSeats.length === 0) {
      const restored = [...myLockedSeats]
        .map((seatId) => getSeatWithStatus(seatId))
        .filter((seat) => seat !== null);
      if (restored.length > 0) {
        setSelectedSeats(restored);
      }
    }
  }, [seats, myLockedSeats, getSeatWithStatus, selectedSeats.length]);

  const handleSeatClick = (seatId) => {
    const seat = getSeatWithStatus(seatId);
    if (!seat) return;

    if (seat.status === 'sold' || seat.status === 'occupied') {
      return;
    }

    const isSelected = selectedSeats.some((s) => s.id === seatId);

    if (isSelected) {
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

  const getSeatsByZone = useCallback((mappedZone) => {
    return seats
      .map((seat) => getSeatWithStatus(seat.id))
      .filter((seat) => seat && seat.zone === mappedZone);
  }, [seats, getSeatWithStatus]);

  const sortedSeatConfig = useMemo(() => getSortedSeatConfig(seatConfig), [seatConfig]);

  const totalPrice = useMemo(
    () => selectedSeats.reduce((sum, seat) => sum + (seat.price || 0), 0),
    [selectedSeats]
  );

  const handleProceedToPayment = async () => {
    if (selectedSeats.length === 0) {
      alert('좌석을 선택해주세요.');
      return;
    }

    sessionStorage.setItem(NAVIGATING_TO_PAYMENT_KEY, 'true');
    goingToPaymentRef.current = true;

    if (wsRef.current) {
      await wsRef.current.goingToPayment();
    }

    if (!navigate) {
      return;
    }
    navigate(paths.payment, {
      state: {
        ...ticket,
        selectedSeats,
        totalPrice,
      },
    });
  };

  const getSeatColor = useCallback((seat) => {
    const isSelected = selectedSeats.some((s) => s.id === seat?.id);
    return getSeatColorClass({ seat, isSelected });
  }, [selectedSeats]);

  return {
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
  };
}

