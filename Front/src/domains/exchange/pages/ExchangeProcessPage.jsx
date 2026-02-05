import { useEffect, useMemo, useState } from 'react';
import { useLocation, useParams } from 'react-router-dom';
import { Layout } from '@/domains/common/components/Layout';
import { Card } from '@/shared/ui/Card';
import { Button } from '@/shared/ui/Button';
import { ArrowLeftRight, MapPin, Sparkles, Info, Check, X, Send, Clock } from 'lucide-react';
import {
  acceptSwapRequest,
  cancelSwapRequest,
  createSwapRequest,
  getReceivedRequests,
  getSentRequests,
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

const formatSeatText = (seat) => {
  if (!seat) return '';
  const zone = seat.zone || seat.seatType;
  const row = seat.row || seat.seatLabel;
  const number = seat.number ?? seat.seatNumber;
  const seatLabel = row && number != null ? `${row}-${number}` : row;
  return [zone, seatLabel].filter(Boolean).join(' ');
};

const formatDateTime = (value) => {
  if (!value) return '';
  try {
    const date = new Date(value);
    if (Number.isNaN(date.getTime())) return '';
    return date.toLocaleString('ko-KR');
  } catch (e) {
    return '';
  }
};

const buildSeatKey = (seatType, seatLabel, seatNumber) => {
  const label = seatNumber != null ? `${seatLabel}-${seatNumber}` : seatLabel;
  return [seatType, label].filter(Boolean).join('|');
};

const normalizeSeatKey = (value) => (value || '').replace(/\s+/g, '').toUpperCase();

export function ExchangeProcessPage() {
  const { swapId: swapIdParam } = useParams();
  const location = useLocation();
  const ticket = location.state || {};

  const [mySeats, setMySeats] = useState(() => {
    let seats = [];

    if (Array.isArray(ticket.tickets) && ticket.tickets.length > 0) {
      seats = ticket.tickets
        .map((t) => {
          const parsed = parseSeatString(t.seat);
          return {
            ticketId: t.ticketId ?? t.id ?? null,
            swapId: t.swapId ?? null,
            zone: t.seatType || parsed?.zone || null,
            row: t.seatLabel || parsed?.row || t.seat || null,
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
    const nextSwapId = activeSeat.swapId ?? null;
    if (nextSwapId !== activeSwapId) {
      setActiveSwapId(nextSwapId);
    }
  }, [activeSeat, activeSwapId]);

  useEffect(() => {
    if (!activeSwapId) {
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

        if (exchangeStatusByIndex[activeSeatIndex] === undefined && activeSwapId) {
          setExchangeStatusByIndex((prev) => ({
            ...prev,
            [activeSeatIndex]: true,
          }));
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

  const performanceInfo = {
    title: ticket?.title || '공연명',
    date: ticket?.date || '공연 일정',
    venue: ticket?.venue || '공연장 정보',
  };

  const zones = useMemo(() => {
    const zoneSet = new Set(seatItems.map((seat) => seat.zone).filter(Boolean));
    return Array.from(zoneSet).sort((a, b) => a.localeCompare(b));
  }, [seatItems]);

  const getRowsByZone = (zone) => {
    const rowSet = new Set(
      seatItems
        .filter((seat) => seat.zone === zone)
        .map((seat) => seat.row)
        .filter(Boolean)
    );
    return Array.from(rowSet).sort((a, b) => a.localeCompare(b));
  };

  const getSeatsByZoneAndRow = (zone, row) => {
    return seatItems
      .filter((seat) => seat.zone === zone && seat.row === row)
      .sort((a, b) => (a.number || 0) - (b.number || 0));
  };

  const isMySeat = (seat) => {
    if (seat.status === 'ME') return true;
    return mySeats.some(
      (mySeat) =>
        mySeat.zone === seat.zone &&
        mySeat.row === seat.row &&
        mySeat.number === seat.number
    );
  };

  const isActiveMySeat = (seat) => {
    if (!activeSeat) return false;
    return (
      seat.zone === activeSeat.zone &&
      seat.row === activeSeat.row &&
      seat.number === activeSeat.number
    );
  };

  const getMySeatIndex = (seat) => {
    return mySeats.findIndex(
      (mySeat) =>
        seat.zone === mySeat.zone &&
        seat.row === mySeat.row &&
        seat.number === mySeat.number
    );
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
    const seatKey = normalizeSeatKey(buildSeatKey(seat.zone, seat.row, seat.number));
    return receivedRequests.find((req) => {
      const requestKey = normalizeSeatKey(
        buildSeatKey(req.offerSeatType, req.offerSeatLabel, req.offerSeatNumber)
      );
      return seatKey === requestKey;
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

  const handleRequestSwap = () => {
    setShowRequestModal(true);
  };

  const handleSendRequest = async () => {
    if (!selectedSeat) return;

    const offerTicketId = activeSeat?.ticketId;
    const targetTicketId = selectedSeat.ticketId;

    if (!offerTicketId || !targetTicketId) {
      setErrorMessage('교환 요청에 필요한 좌석 정보가 부족합니다.');
      return;
    }

    try {
      await createSwapRequest({
        targetTicketId,
        offerTicketId,
        message: swapMessage || null,
      });
      setShowRequestModal(false);
      setSwapMessage('');
      setSelectedSeat(null);
      setRefreshKey((prev) => prev + 1);
    } catch (error) {
      console.error('Swap request failed:', error);
      setErrorMessage(error.message || '교환 요청에 실패했습니다.');
    }
  };

  const handleAcceptRequest = async () => {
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
      await acceptSwapRequest({ swapId: activeSwapId, requestId: request.requestId });
      setSelectedSeat(null);
      setIsReceivedRequestMode(false);
      setRefreshKey((prev) => prev + 1);
    } catch (error) {
      console.error('Accept failed:', error);
      setErrorMessage(error.message || '교환 요청 수락에 실패했습니다.');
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

      if (response.swapId) {
        setActiveSwapId(response.swapId);
        setMySeats((prev) =>
          prev.map((seat, idx) => (idx === activeSeatIndex ? { ...seat, swapId: response.swapId } : seat))
        );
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

  const pendingSentRequests = sentRequests.filter((r) => r.requestStatus === 'PENDING');
  const pendingSentCount = pendingSentRequests.length;
  const receivedCount = receivedRequests.length;

  return (
    <Layout currentPage="exchange">
      <div className="space-y-6">
        {/* Header */}
        <div>
          <h1 className="text-4xl font-bold mb-2">좌석 교환</h1>
          <p className="text-muted-foreground">
            보유 좌석을 기준으로 교환 요청을 보내거나 수락할 수 있습니다.
          </p>
          {errorMessage && (
            <p className="mt-2 text-sm text-destructive">{errorMessage}</p>
          )}
        </div>

        {/* My Seat Info */}
        <Card className="bg-gradient-to-r from-accent/50 to-accent/20 border-primary/20">
          <div className="flex items-center justify-between">
            <div className="flex items-center gap-5">
              <div className="w-14 h-14 bg-primary rounded-xl flex items-center justify-center">
                <MapPin className="w-7 h-7 text-white" />
              </div>
              <div>
                <div className="flex items-center gap-2 mb-1">
                  {mySeats.map((seat, idx) => (
                    <button
                      key={`${seat.zone}-${seat.row}-${seat.number}-${idx}`}
                      onClick={() => {
                        setActiveSeatIndex(idx);
                        setSelectedSeat(null);
                        setIsReceivedRequestMode(false);
                      }}
                      className={`px-3 py-1 rounded-full text-sm font-bold transition-all ${
                        idx === activeSeatIndex
                          ? 'bg-primary text-white'
                          : 'bg-white/80 text-primary hover:bg-white'
                      }`}
                    >
                      {formatSeatText(seat)}
                    </button>
                  ))}
                </div>
                <p className="text-sm text-muted-foreground">
                  {performanceInfo.title} · {performanceInfo.date}
                </p>
              </div>
            </div>
            <div className="flex items-center gap-4">
              {pendingSentCount > 0 && (
                <button
                  onClick={() => setShowSentRequestsModal(true)}
                  className="flex items-center gap-2 px-3 py-1.5 bg-green-100 text-green-700 rounded-full text-sm font-medium hover:bg-green-200 transition-colors"
                >
                  <Send className="w-4 h-4" />
                  보낸 요청 {pendingSentCount}
                </button>
              )}
              {receivedCount > 0 && (
                <div className="text-sm text-primary font-medium">
                  받은 요청 {receivedCount}건
                </div>
              )}
              <div className="flex items-center gap-3">
                <span className="text-sm text-muted-foreground">교환 활성화</span>
                <button
                  onClick={handleToggleExchange}
                  className={`relative w-11 h-6 rounded-full transition-colors duration-200 ${
                    exchangeStatusByIndex[activeSeatIndex] ? 'bg-primary' : 'bg-gray-300'
                  }`}
                >
                  <span
                    className={`absolute top-0.5 left-0.5 w-5 h-5 bg-white rounded-full shadow-sm transition-transform duration-200 ease-in-out ${
                      exchangeStatusByIndex[activeSeatIndex] ? 'translate-x-5' : 'translate-x-0'
                    }`}
                  />
                </button>
              </div>
            </div>
          </div>
        </Card>

        <div className="grid grid-cols-[1fr_350px] gap-6">
          {/* Seat Map */}
          <Card>
            <div className="space-y-6">
              {/* Info Banner */}
              <div className="bg-accent/50 rounded-xl p-4 flex items-start gap-3">
                <Info className="w-5 h-5 text-primary mt-0.5 flex-shrink-0" />
                <div className="text-sm">
                  <p className="font-medium mb-1">교환 가능한 좌석을 확인하세요.</p>
                  <p className="text-muted-foreground">
                    같은 조건의 좌석 내에서 교환 요청이 가능합니다. 내 좌석을 선택한 뒤 교환하고 싶은 좌석을 선택하세요.
                  </p>
                </div>
              </div>

              {/* Stage */}
              <div className="bg-gradient-to-r from-primary to-[#9BB9FF] text-white text-center py-4 rounded-xl">
                <p className="font-bold text-lg">무대 (STAGE)</p>
              </div>

              {/* Legend */}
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

              {isLoading && (
                <div className="text-center text-sm text-muted-foreground">좌석 정보를 불러오는 중입니다.</div>
              )}

              {!isLoading && (!activeSwapId || seatItems.length === 0) && (
                <div className="text-center text-sm text-muted-foreground">
                  좌석 정보가 없습니다. 교환 활성화를 먼저 진행해주세요.
                </div>
              )}

              {/* Seat Map by Zone */}
              {zones.map((zone) => (
                <div key={zone} className="space-y-2">
                  <p className="text-sm font-medium text-center text-muted-foreground">{zone} 구역</p>
                  {getRowsByZone(zone).map((row) => (
                    <div key={`${zone}-${row}`} className="flex gap-1 justify-center items-center">
                      <span className="w-6 text-xs text-muted-foreground">{row}</span>
                      {getSeatsByZoneAndRow(zone, row).map((seat) => (
                        <button
                          key={seat.id}
                          onClick={() => handleSeatClick(seat)}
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

          {/* Selection Panel */}
          <div className="space-y-4">
            <Card className="sticky top-6">
              {selectedSeat ? (
                <div className="space-y-4">
                  <div className="flex items-start justify-between">
                    <h3 className="font-bold text-lg">
                      {isReceivedRequestMode ? '받은 교환 요청' : '좌석 교환 요청'}
                    </h3>
                    <button
                      onClick={() => {
                        setSelectedSeat(null);
                        setIsReceivedRequestMode(false);
                      }}
                      className="text-muted-foreground hover:text-foreground"
                    >
                      <X className="w-4 h-4" />
                    </button>
                  </div>

                  {isReceivedRequestMode ? (
                    <>
                      <div className="bg-yellow-50 border-2 border-yellow-300 rounded-xl p-4">
                        <p className="text-sm text-yellow-700 mb-1">요청 좌석</p>
                        <p className="text-2xl font-bold text-yellow-700">
                          {formatSeatText(selectedSeat)}
                        </p>
                      </div>

                      <div className="space-y-2">
                        <p className="text-sm font-medium">교환 정보</p>
                        <div className="flex items-center justify-between text-sm p-3 bg-yellow-50 border border-yellow-200 rounded-lg">
                          <span className="text-yellow-700">상대 좌석</span>
                          <span className="font-medium text-yellow-800">
                            {formatSeatText(selectedSeat)}
                          </span>
                        </div>
                        <div className="flex justify-center py-2">
                          <ArrowLeftRight className="w-5 h-5 text-primary" />
                        </div>
                        <div className="flex items-center justify-between text-sm p-3 bg-primary/10 border border-primary/20 rounded-lg">
                          <span className="text-primary">내 좌석</span>
                          <span className="font-medium text-primary">
                            {formatSeatText(activeSeat)}
                          </span>
                        </div>
                      </div>

                      <div className="bg-accent/50 rounded-lg p-3">
                        <p className="text-xs text-muted-foreground mb-1">요청 메시지</p>
                        <p className="text-sm">
                          "{getReceivedRequestFromSeat(selectedSeat)?.offerMessage || '교환 요청 메시지가 없습니다.'}"
                        </p>
                      </div>

                      <div className="flex gap-3">
                        <Button
                          variant="outline"
                          className="flex-1 border-destructive text-destructive hover:bg-destructive/10"
                          onClick={handleRejectRequest}
                        >
                          <X className="w-4 h-4 mr-1" />
                          거절
                        </Button>
                        <Button
                          className="flex-1 bg-green-600 hover:bg-green-700"
                          onClick={handleAcceptRequest}
                        >
                          <Check className="w-4 h-4 mr-1" />
                          수락
                        </Button>
                      </div>
                    </>
                  ) : (
                    <>
                      <div className="bg-accent/50 rounded-xl p-4">
                        <p className="text-sm text-muted-foreground mb-1">선택 좌석</p>
                        <p className="text-2xl font-bold text-primary">
                          {formatSeatText(selectedSeat)}
                        </p>
                      </div>

                      <div className="space-y-2">
                        <p className="text-sm font-medium">교환 정보</p>
                        <div className="flex items-center justify-between text-sm p-3 bg-secondary rounded-lg">
                          <span className="text-muted-foreground">내 좌석</span>
                          <span className="font-medium">
                            {formatSeatText(activeSeat)}
                          </span>
                        </div>
                        <div className="flex justify-center py-2">
                          <ArrowLeftRight className="w-5 h-5 text-primary" />
                        </div>
                        <div className="flex items-center justify-between text-sm p-3 bg-accent rounded-lg">
                          <span className="text-muted-foreground">상대 좌석</span>
                          <span className="font-medium">
                            {formatSeatText(selectedSeat)}
                          </span>
                        </div>
                      </div>

                      <Button className="w-full" onClick={handleRequestSwap}>
                        <ArrowLeftRight className="w-5 h-5" />
                        교환 요청 보내기
                      </Button>
                    </>
                  )}
                </div>
              ) : (
                <div className="text-center py-8">
                  <MapPin className="w-12 h-12 mx-auto mb-3 text-muted-foreground opacity-50" />
                  <p className="text-muted-foreground">
                    좌석을 선택하면 교환 요청을 보낼 수 있습니다.
                    <br />
                    내 좌석 또는 교환 가능한 좌석을 선택하세요.
                  </p>
                </div>
              )}
            </Card>
          </div>
        </div>
      </div>

      {/* Request Modal */}
      {showRequestModal && selectedSeat && (
        <div className="fixed inset-0 bg-black/50 flex items-center justify-center z-50 p-6">
          <Card className="max-w-md w-full">
            <h2 className="text-2xl font-bold mb-4">교환 요청</h2>

            {/* Visual Confirmation */}
            <div className="bg-accent/50 rounded-xl p-4 mb-4">
              <p className="text-sm text-muted-foreground mb-2">요청 좌석</p>
              <div className="bg-white rounded-lg p-3 text-center">
                <p className="text-3xl font-bold text-primary">
                  {formatSeatText(selectedSeat)}
                </p>
              </div>
            </div>

            <div className="mb-4">
              <label className="block text-sm font-medium mb-2">메시지 (선택)</label>
              <textarea
                value={swapMessage}
                onChange={(e) => setSwapMessage(e.target.value)}
                placeholder="교환 요청 메시지를 입력하세요."
                className="w-full px-4 py-3 rounded-xl border border-border bg-input-background focus:outline-none focus:ring-2 focus:ring-primary/50 resize-none"
                rows={3}
              />
            </div>

            <div className="bg-secondary rounded-lg p-3 mb-6">
              <p className="text-sm font-medium mb-1">내 좌석</p>
              <p className="text-primary font-bold">
                {formatSeatText(activeSeat)}
              </p>
            </div>

            <div className="flex gap-3">
              <Button
                variant="outline"
                className="flex-1"
                onClick={() => setShowRequestModal(false)}
              >
                취소
              </Button>
              <Button className="flex-1" onClick={handleSendRequest}>
                요청 보내기
              </Button>
            </div>
          </Card>
        </div>
      )}

      {/* Sent Requests Modal */}
      {showSentRequestsModal && (
        <div className="fixed inset-0 bg-black/50 flex items-center justify-center z-50 p-6">
          <Card className="max-w-md w-full max-h-[80vh] overflow-hidden flex flex-col">
            <div className="flex items-center justify-between mb-4">
              <h2 className="text-2xl font-bold">보낸 요청</h2>
              <button
                onClick={() => setShowSentRequestsModal(false)}
                className="text-muted-foreground hover:text-foreground"
              >
                <X className="w-4 h-4" />
              </button>
            </div>

            <div className="overflow-y-auto flex-1 space-y-3">
              {pendingSentCount === 0 ? (
                <div className="text-center py-8">
                  <Send className="w-12 h-12 mx-auto mb-3 text-muted-foreground opacity-50" />
                  <p className="text-muted-foreground">보낸 요청이 없습니다.</p>
                </div>
              ) : (
                pendingSentRequests.map((request) => (
                  <div
                    key={request.requestId}
                    className="bg-green-50 border border-green-200 rounded-xl p-4"
                  >
                    <div className="flex items-center justify-between mb-2">
                      <div className="flex items-center gap-2">
                        <div className="w-8 h-8 bg-green-500 rounded-lg flex items-center justify-center">
                          <Send className="w-4 h-4 text-white" />
                        </div>
                        <div>
                          <p className="font-bold text-green-800">
                            {[request.targetSeatType, request.targetSeatLabel]
                              .filter(Boolean)
                              .join(' ')}
                          </p>
                          <div className="flex items-center gap-1 text-xs text-green-600">
                            <Clock className="w-3 h-3" />
                            <span>{formatDateTime(request.swapCreatedAt) || '요청됨'}</span>
                          </div>
                        </div>
                      </div>
                      <span className="px-2 py-1 bg-yellow-100 text-yellow-700 text-xs font-medium rounded-full">
                        대기 중
                      </span>
                    </div>
                    <div className="flex justify-end">
                      <button
                        onClick={() => handleCancelSentRequest(request)}
                        className="text-xs text-destructive hover:underline"
                      >
                        요청 취소
                      </button>
                    </div>
                  </div>
                ))
              )}
            </div>

            <div className="pt-4 mt-4 border-t border-border">
              <Button
                variant="outline"
                className="w-full"
                onClick={() => setShowSentRequestsModal(false)}
              >
                닫기
              </Button>
            </div>
          </Card>
        </div>
      )}
    </Layout>
  );
}
