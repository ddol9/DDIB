import { useEffect, useMemo, useState } from 'react';
import {
  acceptSwapRequest,
  cancelSwapRequest,
  createSwapRequest,
  getReceivedRequests,
  getSentRequests,
  getSwapStatusByTicketId,
  getSwapSeatStatus,
  rejectSwapRequest,
  toggleSwap,
} from '@/domains/exchange/api/swap.api';

const parseSeatString = (seatStr) => {
  if (!seatStr || typeof seatStr !== 'string') return null;
  const trimmed = seatStr.trim();
  if (!trimmed) return null;

  let zone = null;
  let labelPart = trimmed;
  const parts = trimmed.split(' ');
  if (parts.length >= 2) {
    zone = parts[0];
    labelPart = parts.slice(1).join(' ');
  }

  let row = labelPart;
  let number = null;
  if (labelPart.includes('-')) {
    const [label, num] = labelPart.split('-');
    row = label || labelPart;
    const parsed = Number(num);
    number = Number.isFinite(parsed) ? parsed : null;
  } else {
    const match = labelPart.match(/^([A-Za-z]+)\s*(\d+)$/);
    if (match) {
      row = match[1];
      number = Number(match[2]);
    }
  }

  return { zone, row, number };
};

const buildExchangeStatusFromTickets = (tickets) => {
  if (!Array.isArray(tickets)) return {};
  return tickets.reduce((acc, ticket, index) => {
    if (ticket?.swapStatus) {
      acc[index] = ticket.swapStatus === 'OPEN';
    } else if (ticket?.swapId) {
      acc[index] = true;
    }
    return acc;
  }, {});
};

const buildSeatKey = (seatType, seatLabel, seatNumber) => {
  const label = seatNumber != null ? `${seatLabel}-${seatNumber}` : seatLabel;
  return [seatType, label].filter(Boolean).join('|');
};

const normalizeSeatKey = (value) => (value || '').replace(/\s+/g, '').toUpperCase();

const toSeatKey = (seatType, seatLabel, seatNumber) => {
  return normalizeSeatKey(buildSeatKey(seatType, seatLabel, seatNumber)) || null;
};

const toSeatKeyWithoutType = (seatLabel, seatNumber) => {
  return toSeatKey(null, seatLabel, seatNumber);
};

const isSameSeat = (a, b) => {
  if (!a || !b) return false;
  const fullA = toSeatKey(a.zone, a.row, a.number);
  const fullB = toSeatKey(b.zone, b.row, b.number);
  if (fullA && fullB && fullA === fullB) return true;

  const fallbackA = toSeatKeyWithoutType(a.row, a.number);
  const fallbackB = toSeatKeyWithoutType(b.row, b.number);
  return Boolean(fallbackA && fallbackB && fallbackA === fallbackB);
};

const normalizeZone = (value) => (value || '').toString().trim().toUpperCase();

const getZonePriority = (zone) => {
  const normalized = normalizeZone(zone);
  if (normalized === 'VIP') return 0;
  if (normalized === 'R') return 1;
  if (normalized === 'S') return 2;
  return Number.POSITIVE_INFINITY;
};

const compareBySeatZone = (a, b) => {
  const priorityDiff = getZonePriority(a) - getZonePriority(b);
  if (priorityDiff !== 0) return priorityDiff;
  return (a || '').localeCompare(b || '', 'ko-KR', { numeric: true, sensitivity: 'base' });
};

export const formatSeatText = (seat) => {
  if (!seat) return '';
  const zone = seat.zone || seat.seatType;
  const row = seat.row || seat.seatLabel;
  const number = seat.number ?? seat.seatNumber;
  const seatLabel = row && number != null ? `${row}-${number}` : row;
  return [zone, seatLabel].filter(Boolean).join(' ');
};

export const formatDateTime = (value) => {
  if (!value) return '';
  try {
    const date = new Date(value);
    if (Number.isNaN(date.getTime())) return '';
    return date.toLocaleString('ko-KR');
  } catch (e) {
    return '';
  }
};

export function useExchangeProcess({ ticket = {}, swapIdParam = null } = {}) {
  const [mySeats, setMySeats] = useState(() => {
    let seats = [];

    if (Array.isArray(ticket.tickets) && ticket.tickets.length > 0) {
      seats = ticket.tickets
        .map((t) => {
          const seatText = t.seat ?? t.seatPos ?? t.seatLabel ?? null;
          const parsed = parseSeatString(seatText);
          return {
            ticketId: t.ticketId ?? t.id ?? null,
            swapId: t.swapId ?? null,
            zone: t.seatType || parsed?.zone || null,
            row: t.seatLabel || parsed?.row || seatText || null,
            number: t.seatNumber ?? parsed?.number ?? null,
          };
        })
        .filter((seat) => seat.row || seat.zone);
    } else if (Array.isArray(ticket.seats) && ticket.seats.length > 0) {
      seats = ticket.seats
        .map((seatStr) => {
          const parsed = parseSeatString(seatStr);
          if (!parsed) return null;
          return {
            ticketId: null,
            swapId: null,
            zone: parsed.zone,
            row: parsed.row,
            number: parsed.number,
          };
        })
        .filter(Boolean);
    }

    if (ticket.swapId && seats.length > 0 && !seats[0].swapId) {
      seats[0] = { ...seats[0], swapId: ticket.swapId };
    }

    return seats;
  });

  const [activeSeatIndex, setActiveSeatIndex] = useState(0);
  const activeSeat = mySeats[activeSeatIndex];

  const [activeSwapId, setActiveSwapId] = useState(ticket.swapId || swapIdParam || null);
  const [performanceOptionId, setPerformanceOptionId] = useState(ticket.performanceOptionId || null);
  const [seatItems, setSeatItems] = useState([]);

  const [selectedSeat, setSelectedSeat] = useState(null);
  const [showRequestModal, setShowRequestModal] = useState(false);
  const [swapMessage, setSwapMessage] = useState('');
  const [isReceivedRequestMode, setIsReceivedRequestMode] = useState(false);
  const [exchangeStatusByIndex, setExchangeStatusByIndex] = useState({});
  const [showSentRequestsModal, setShowSentRequestsModal] = useState(false);

  const [receivedRequests, setReceivedRequests] = useState([]);
  const [sentRequests, setSentRequests] = useState([]);

  const [isLoading, setIsLoading] = useState(false);
  const [errorMessage, setErrorMessage] = useState('');
  const [refreshKey, setRefreshKey] = useState(0);

  useEffect(() => {
    if (mySeats.length === 0) return;
    if (activeSeatIndex >= mySeats.length) {
      setActiveSeatIndex(0);
    }
  }, [mySeats, activeSeatIndex]);

  useEffect(() => {
    if (!activeSeat) return;
    const isOpen = Boolean(exchangeStatusByIndex[activeSeatIndex]);
    const nextSwapId = isOpen ? activeSeat.swapId ?? null : null;
    if (nextSwapId !== activeSwapId) {
      setActiveSwapId(nextSwapId);
    }
  }, [activeSeat, activeSeatIndex, exchangeStatusByIndex, activeSwapId]);

  useEffect(() => {
    const statusTicketId = activeSeat?.ticketId ?? mySeats?.[activeSeatIndex]?.ticketId ?? null;
    if (!statusTicketId) return;

    let isCancelled = false;

    const fetchStatus = async () => {
      try {
        const statusResponse = await getSwapStatusByTicketId({ ticketId: statusTicketId });
        if (isCancelled) return;
        const isOpen = statusResponse?.status === 'OPEN';
        setExchangeStatusByIndex((prev) => ({
          ...prev,
          [activeSeatIndex]: isOpen,
        }));
        setActiveSwapId(isOpen ? statusResponse?.swapId ?? null : null);
      } catch (statusError) {
        if (exchangeStatusByIndex[activeSeatIndex] === undefined) {
          setExchangeStatusByIndex((prev) => ({
            ...prev,
            [activeSeatIndex]: false,
          }));
        }
      }
    };

    fetchStatus();

    return () => {
      isCancelled = true;
    };
  }, [activeSeatIndex, activeSeat?.ticketId, mySeats]);

  useEffect(() => {
    const isOpen = Boolean(exchangeStatusByIndex[activeSeatIndex]);
    if (!activeSwapId || !isOpen) {
      return;
    }

    let isCancelled = false;

    const fetchAll = async () => {
      setIsLoading(true);
      setErrorMessage('');
      try {
        const [seatStatus, received, sent] = await Promise.all([
          getSwapSeatStatus({ swapId: activeSwapId }),
          getReceivedRequests({ swapId: activeSwapId }),
          getSentRequests(),
        ]);

        if (isCancelled) return;

        const mappedSeats = (seatStatus?.seats || []).map((seat) => ({
          id: seat.seatId ?? `${seat.seatLabel}-${seat.seatNumber}`,
          seatId: seat.seatId,
          zone: seat.seatType,
          row: seat.seatLabel,
          number: seat.seatNumber,
          price: seat.price,
          status: seat.status,
          ticketId: seat.ticketId ?? null,
        }));

        setSeatItems(mappedSeats);
        setReceivedRequests(Array.isArray(received) ? received : []);
        setSentRequests(Array.isArray(sent) ? sent : []);

        if (!performanceOptionId && seatStatus?.performanceOptionId) {
          setPerformanceOptionId(seatStatus.performanceOptionId);
        }

        if (seatStatus?.mySeat) {
          const mySeatData = {
            ticketId: seatStatus.myTicketId ?? activeSeat?.ticketId ?? null,
            swapId: seatStatus.swapId ?? activeSwapId,
            zone: seatStatus.mySeat.seatType,
            row: seatStatus.mySeat.seatLabel,
            number: seatStatus.mySeat.seatNumber,
          };

          setMySeats((prev) => {
            if (!prev || prev.length === 0) {
              return [mySeatData];
            }
            return prev.map((seat, idx) => (idx === activeSeatIndex ? { ...seat, ...mySeatData } : seat));
          });
        }

      } catch (error) {
        console.error('Swap data load failed:', error);
        setErrorMessage(error.message || '데이터를 불러오지 못했습니다.');
      } finally {
        if (!isCancelled) {
          setIsLoading(false);
        }
      }
    };

    fetchAll();

    return () => {
      isCancelled = true;
    };
  }, [activeSwapId, performanceOptionId, refreshKey, activeSeatIndex]);

  const performanceInfo = useMemo(() => {
    return {
      title: ticket?.title || '공연명',
      date: ticket?.date || '공연 일정',
      venue: ticket?.venue || '공연장 정보',
    };
  }, [ticket]);

  const zones = useMemo(() => {
    const zoneSet = new Set(seatItems.map((seat) => seat.zone).filter(Boolean));
    return Array.from(zoneSet).sort(compareBySeatZone);
  }, [seatItems]);

  const getRowsByZone = (zone) => {
    const rowSet = new Set(
      seatItems
        .filter((seat) => seat.zone === zone)
        .map((seat) => seat.row)
        .filter(Boolean)
    );
    return Array.from(rowSet).sort((a, b) =>
      (a || '').localeCompare(b || '', 'ko-KR', { numeric: true, sensitivity: 'base' })
    );
  };

  const getSeatsByZoneAndRow = (zone, row) => {
    return seatItems
      .filter((seat) => seat.zone === zone && seat.row === row)
      .sort((a, b) => (a.number || 0) - (b.number || 0));
  };

  const isMySeat = (seat) => {
    if (seat.status === 'ME') return true;
    return mySeats.some((mySeat) => isSameSeat(mySeat, seat));
  };

  const isActiveMySeat = (seat) => {
    if (!activeSeat) return false;
    return isSameSeat(activeSeat, seat);
  };

  const getMySeatIndex = (seat) => {
    return mySeats.findIndex((mySeat) => isSameSeat(mySeat, seat));
  };

  const isReceivedRequestSeat = (seat) => seat.status === 'RECEIVED';
  const isSentRequestSeat = (seat) => seat.status === 'SENT';
  const isSeatAvailable = (seat) => seat.status === 'AVAILABLE';

  const getSeatStyle = (seat) => {
    if (isMySeat(seat)) {
      if (isActiveMySeat(seat)) {
        return 'bg-primary text-white cursor-default relative ring-2 ring-primary ring-offset-2';
      }
      return 'bg-primary/60 text-white cursor-pointer relative hover:bg-primary/80';
    }
    if (selectedSeat?.id === seat.id) {
      return 'bg-primary/80 text-white';
    }
    if (isReceivedRequestSeat(seat)) {
      return 'bg-yellow-100 border-2 border-yellow-400 text-yellow-700 hover:bg-yellow-200 cursor-pointer animate-pulse';
    }
    if (isSentRequestSeat(seat)) {
      return 'bg-blue-100 border-2 border-green-500 text-blue-700 cursor-not-allowed relative';
    }
    if (isSeatAvailable(seat)) {
      return 'bg-blue-100 border-2 border-blue-300 text-blue-700 hover:bg-blue-200 cursor-pointer relative';
    }

    return 'bg-muted text-muted-foreground cursor-not-allowed opacity-50';
  };

  const getReceivedRequestFromSeat = (seat) => {
    if (!seat) return null;
    const seatKey = toSeatKey(seat.zone, seat.row, seat.number);
    if (!seatKey) return null;
    return receivedRequests.find((req) => {
      const offerParsed = parseSeatString(req?.offerSeatLabel);
      const offerRow = offerParsed?.row || req?.offerSeatLabel;
      const offerNumber = req?.offerSeatNumber ?? offerParsed?.number ?? null;
      const offerKey = toSeatKey(req?.offerSeatType, offerRow, offerNumber);
      if (!offerKey) return false;
      if (seatKey === offerKey) return true;

      const fallbackKey = toSeatKeyWithoutType(offerRow, offerNumber);
      const seatFallbackKey = toSeatKeyWithoutType(seat.row, seat.number);
      return Boolean(fallbackKey && seatFallbackKey && fallbackKey === seatFallbackKey);
    });
  };

  const handleSeatClick = (seat) => {
    if (isMySeat(seat)) {
      const idx = getMySeatIndex(seat);
      if (idx !== -1) {
        setActiveSeatIndex(idx);
        setSelectedSeat(null);
        setIsReceivedRequestMode(false);
      }
      return;
    }
    if (isReceivedRequestSeat(seat)) {
      setSelectedSeat(seat);
      setIsReceivedRequestMode(true);
      return;
    }
    if (isSeatAvailable(seat)) {
      setSelectedSeat(seat);
      setIsReceivedRequestMode(false);
    }
  };

  const handleSelectMySeatIndex = (idx) => {
    setActiveSeatIndex(idx);
    setSelectedSeat(null);
    setIsReceivedRequestMode(false);
  };

  const handleRequestSwap = () => {
    setShowRequestModal(true);
  };

  const handleSendRequest = async () => {
    if (!selectedSeat) return;

    const offerTicketId = activeSeat?.ticketId;
    const targetTicketId = selectedSeat.ticketId;
    const targetSeatId = selectedSeat.seatId ?? selectedSeat.id ?? null;

    if (!offerTicketId || (!targetTicketId && !targetSeatId)) {
      setErrorMessage('교환 요청에 필요한 좌석 정보가 부족합니다.');
      return false;
    }

    try {
      await createSwapRequest({
        targetTicketId,
        targetSeatId,
        offerTicketId,
        message: swapMessage || null,
      });
      setShowRequestModal(false);
      setSwapMessage('');
      setSelectedSeat(null);
      setRefreshKey((prev) => prev + 1);
      return true;
    } catch (error) {
      console.error('Swap request failed:', error);
      setErrorMessage(error.message || '교환 요청에 실패했습니다.');
      return false;
    }
  };

  const handleAcceptRequest = async () => {
    const request = selectedSeat ? getReceivedRequestFromSeat(selectedSeat) : null;
    if (!activeSwapId) {
      setErrorMessage('교환 정보가 없어 요청을 처리할 수 없습니다.');
      return false;
    }
    if (!request) {
      setErrorMessage('선택한 좌석에 대한 요청 정보를 찾을 수 없습니다.');
      return false;
    }

    try {
      await acceptSwapRequest({ swapId: activeSwapId, requestId: request.requestId });
      setSelectedSeat(null);
      setIsReceivedRequestMode(false);
      setExchangeStatusByIndex((prev) => ({
        ...prev,
        [activeSeatIndex]: false,
      }));
      setActiveSwapId(null);
      setSeatItems([]);
      return true;
    } catch (error) {
      console.error('Accept failed:', error);
      setErrorMessage(error.message || '교환 요청 수락에 실패했습니다.');
      return false;
    }
  };

  const handleRejectRequest = async () => {
    const request = selectedSeat ? getReceivedRequestFromSeat(selectedSeat) : null;
    if (!activeSwapId) {
      setErrorMessage('교환 정보가 없어 요청을 처리할 수 없습니다.');
      return;
    }
    if (!request) {
      setErrorMessage('선택한 좌석에 대한 요청 정보를 찾을 수 없습니다.');
      return;
    }

    try {
      await rejectSwapRequest({ swapId: activeSwapId, requestId: request.requestId });
      setSelectedSeat(null);
      setIsReceivedRequestMode(false);
      setRefreshKey((prev) => prev + 1);
    } catch (error) {
      console.error('Reject failed:', error);
      setErrorMessage(error.message || '교환 요청 거절에 실패했습니다.');
    }
  };

  const handleToggleExchange = async () => {
    if (!activeSeat?.ticketId) {
      setErrorMessage('티켓 정보가 없어 교환 상태를 변경할 수 없습니다.');
      return;
    }

    const isEnabled = Boolean(exchangeStatusByIndex[activeSeatIndex]);
    const nextStatus = isEnabled ? 'CLOSED' : 'OPEN';

    try {
      const response = await toggleSwap({ ticketId: activeSeat.ticketId, status: nextStatus });

      setExchangeStatusByIndex((prev) => ({
        ...prev,
        [activeSeatIndex]: response.status === 'OPEN',
      }));

      if (response.status === 'OPEN' && response.swapId) {
        setActiveSwapId(response.swapId);
        setMySeats((prev) =>
          prev.map((seat, idx) => (idx === activeSeatIndex ? { ...seat, swapId: response.swapId } : seat))
        );
      } else if (response.status === 'CLOSED') {
        setActiveSwapId(null);
        setMySeats((prev) =>
          prev.map((seat, idx) => (idx === activeSeatIndex ? { ...seat, swapId: null } : seat))
        );
        setSeatItems([]);
      }
      setRefreshKey((prev) => prev + 1);
    } catch (error) {
      console.error('Toggle failed:', error);
      setErrorMessage(error.message || '교환 활성화 변경에 실패했습니다.');
    }
  };

  const handleCancelSentRequest = async (request) => {
    if (!request) return;

    try {
      await cancelSwapRequest({ swapId: request.swapId, requestId: request.requestId });
      setRefreshKey((prev) => prev + 1);
    } catch (error) {
      console.error('Cancel failed:', error);
      setErrorMessage(error.message || '요청 취소에 실패했습니다.');
    }
  };

  const pendingSentRequests = useMemo(() => sentRequests.filter((r) => r.requestStatus === 'PENDING'), [sentRequests]);
  const pendingSentCount = pendingSentRequests.length;
  const receivedCount = receivedRequests.length;

  return {
    mySeats,
    setMySeats,
    activeSeatIndex,
    activeSeat,
    performanceInfo,
    activeSwapId,
    performanceOptionId,
    seatItems,

    selectedSeat,
    setSelectedSeat,
    showRequestModal,
    setShowRequestModal,
    swapMessage,
    setSwapMessage,
    isReceivedRequestMode,
    setIsReceivedRequestMode,
    exchangeStatusByIndex,
    showSentRequestsModal,
    setShowSentRequestsModal,

    receivedRequests,
    sentRequests,
    isLoading,
    errorMessage,

    zones,
    getRowsByZone,
    getSeatsByZoneAndRow,
    isMySeat,
    isSeatAvailable,
    isReceivedRequestSeat,
    getSeatStyle,
    getReceivedRequestFromSeat,

    handleSeatClick,
    handleSelectMySeatIndex,
    handleRequestSwap,
    handleSendRequest,
    handleAcceptRequest,
    handleRejectRequest,
    handleToggleExchange,
    handleCancelSentRequest,

    pendingSentRequests,
    pendingSentCount,
    receivedCount,
  };
}
