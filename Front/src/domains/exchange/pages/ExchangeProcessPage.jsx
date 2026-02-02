import { useState } from 'react';
import { useLocation } from 'react-router-dom';
import { Layout } from '@/domains/common/components/Layout';
import { Card } from '@/shared/ui/Card';
import { Button } from '@/shared/ui/Button';
import { ArrowLeftRight, MapPin, Sparkles, Info, Check, X, Send, Clock } from 'lucide-react';

export function ExchangeProcessPage() {
  const location = useLocation();
  const ticket = location.state;

  // Parse all seats from ticket or use dummy data
  const getAllMySeats = () => {
    if (ticket && ticket.seats && ticket.seats.length > 0) {
      return ticket.seats
        .map((seatStr) => {
          // Assuming format "Zone Row-Number" e.g. "VIP A-5"
          const parts = seatStr.split(' ');
          if (parts.length >= 2) {
            const zone = parts[0];
            const [row, number] = parts[1].split('-');
            return { zone, row, number: parseInt(number, 10) };
          }
          return null;
        })
        .filter(Boolean);
    }
    // Fallback seats
    return [
      { zone: 'VIP', row: 'A', number: 5 },
      { zone: 'VIP', row: 'A', number: 6 },
    ];
  };

  const [mySeats] = useState(getAllMySeats());
  const [activeSeatIndex, setActiveSeatIndex] = useState(0);
  const activeSeat = mySeats[activeSeatIndex];

  const [selectedSeat, setSelectedSeat] = useState(null);
  const [showRequestModal, setShowRequestModal] = useState(false);
  const [swapMessage, setSwapMessage] = useState('');
  const [isReceivedRequestMode, setIsReceivedRequestMode] = useState(false);
  const [isExchangeEnabled, setIsExchangeEnabled] = useState({});
  const [showSentRequestsModal, setShowSentRequestsModal] = useState(false);

  // Sent requests
  const [sentRequests, setSentRequests] = useState([
    {
      id: 1,
      fromSeat: { zone: 'VIP', row: 'A', number: 5 },
      targetSeat: { zone: 'VIP', row: 'A', number: 3 },
      status: 'pending',
      sentAt: '10분 전',
    },
    {
      id: 2,
      fromSeat: { zone: 'VIP', row: 'A', number: 6 },
      targetSeat: { zone: 'VIP', row: 'B', number: 7 },
      status: 'pending',
      sentAt: '1시간 전',
    },
  ]);

  // Received requests
  const [receivedRequests] = useState([
    {
      id: 101,
      toSeat: { zone: 'VIP', row: 'A', number: 5 },
      fromSeat: { zone: 'VIP', row: 'B', number: 3 },
      status: 'pending',
      message: 'B열 쪽 좌석입니다. 교환 원해요!',
    },
    {
      id: 102,
      toSeat: { zone: 'VIP', row: 'A', number: 5 },
      fromSeat: { zone: 'VIP', row: 'A', number: 8 },
      status: 'pending',
      message: '같은 A열이지만 번호 교환 가능할까요?',
    },
    {
      id: 103,
      toSeat: { zone: 'VIP', row: 'A', number: 6 },
      fromSeat: { zone: 'VIP', row: 'B', number: 10 },
      status: 'pending',
      message: '무대와 조금 더 가까운 자리로 교환 원합니다.',
    },
  ]);

  const performanceInfo = {
    title: ticket?.title || '공연명',
    date: ticket?.date || '2024.02.15 (목) 19:00',
    venue: ticket?.venue || '서울 예술의전당 콘서트홀',
  };

  const getReceivedRequestsForActiveSeat = () => {
    return receivedRequests.filter(
      (req) =>
        req.toSeat.zone === activeSeat.zone &&
        req.toSeat.row === activeSeat.row &&
        req.toSeat.number === activeSeat.number &&
        req.status === 'pending'
    );
  };

  // Generate seats with some marked as available for swap
  const generateSeats = () => {
    const seats = [];
    const zones = [
      { zone: 'VIP', rows: ['A', 'B'], seatsPerRow: 10 },
      { zone: 'R', rows: ['C', 'D', 'E'], seatsPerRow: 12 },
      { zone: 'S', rows: ['F', 'G', 'H'], seatsPerRow: 14 },
    ];

    zones.forEach(({ zone, rows, seatsPerRow }) => {
      rows.forEach((row) => {
        for (let num = 1; num <= seatsPerRow; num++) {
          const isAvailable = Math.random() > 0.8;
          seats.push({
            id: `${zone}-${row}-${num}`,
            row,
            number: num,
            zone,
            available: isAvailable,
            hasSwapRequest: isAvailable && Math.random() > 0.7,
          });
        }
      });
    });

    return seats;
  };

  const [seats] = useState(generateSeats());

  const getSeatsByZone = (zone) => {
    return seats.filter((s) => s.zone === zone);
  };

  const isMySeat = (seat) => {
    return mySeats.some(
      (mySeat) =>
        seat.zone === mySeat.zone &&
        seat.row === mySeat.row &&
        seat.number === mySeat.number
    );
  };

  const isActiveMySeat = (seat) => {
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

  const isSameZone = (seat) => {
    return seat.zone === activeSeat.zone;
  };

  const isSentRequestSeat = (seat) => {
    return sentRequests.some(
      (req) =>
        req.fromSeat.zone === activeSeat.zone &&
        req.fromSeat.row === activeSeat.row &&
        req.fromSeat.number === activeSeat.number &&
        req.targetSeat.zone === seat.zone &&
        req.targetSeat.row === seat.row &&
        req.targetSeat.number === seat.number &&
        req.status === 'pending'
    );
  };

  const isReceivedRequestSeat = (seat) => {
    return receivedRequests.some(
      (req) =>
        req.toSeat.zone === activeSeat.zone &&
        req.toSeat.row === activeSeat.row &&
        req.toSeat.number === activeSeat.number &&
        req.fromSeat.zone === seat.zone &&
        req.fromSeat.row === seat.row &&
        req.fromSeat.number === seat.number &&
        req.status === 'pending'
    );
  };

  const getReceivedRequestFromSeat = (seat) => {
    return receivedRequests.find(
      (req) =>
        req.toSeat.zone === activeSeat.zone &&
        req.toSeat.row === activeSeat.row &&
        req.toSeat.number === activeSeat.number &&
        req.fromSeat.zone === seat.zone &&
        req.fromSeat.row === seat.row &&
        req.fromSeat.number === seat.number &&
        req.status === 'pending'
    );
  };

  const isAnySentRequestSeat = (seat) => {
    return sentRequests.some(
      (req) =>
        req.targetSeat.zone === seat.zone &&
        req.targetSeat.row === seat.row &&
        req.targetSeat.number === seat.number &&
        req.status === 'pending'
    );
  };

  const isAnyReceivedRequestSeat = (seat) => {
    return receivedRequests.some(
      (req) =>
        req.fromSeat.zone === seat.zone &&
        req.fromSeat.row === seat.row &&
        req.fromSeat.number === seat.number &&
        req.status === 'pending'
    );
  };

  const isSeatAvailable = (seat) => {
    return seat.available || isAnySentRequestSeat(seat) || isAnyReceivedRequestSeat(seat);
  };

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
    if (!isSameZone(seat)) {
      return 'bg-muted text-muted-foreground cursor-not-allowed opacity-50';
    }
    if (isReceivedRequestSeat(seat)) {
      return 'bg-yellow-100 border-2 border-yellow-400 text-yellow-700 hover:bg-yellow-200 cursor-pointer animate-pulse';
    }
    if (isSentRequestSeat(seat)) {
      return 'bg-blue-100 border-2 border-green-500 text-blue-700 cursor-pointer relative';
    }
    if (isSeatAvailable(seat)) {
      return 'bg-blue-100 border-2 border-blue-300 text-blue-700 hover:bg-blue-200 cursor-pointer relative';
    }

    return 'bg-muted text-muted-foreground cursor-not-allowed opacity-50';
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
    if (!isSameZone(seat)) return;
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

  const handleSendRequest = () => {
    if (selectedSeat) {
      const newRequest = {
        id: Date.now(),
        fromSeat: {
          zone: activeSeat.zone,
          row: activeSeat.row,
          number: activeSeat.number,
        },
        targetSeat: {
          zone: selectedSeat.zone,
          row: selectedSeat.row,
          number: selectedSeat.number,
        },
        status: 'pending',
        sentAt: '방금 전',
      };
      setSentRequests((prev) => [...prev, newRequest]);
    }
    setShowRequestModal(false);
    setSwapMessage('');
    setSelectedSeat(null);
  };

  const handleAcceptRequest = () => {
    alert('교환 요청을 수락했습니다. 좌석이 교환되었습니다.');
    setSelectedSeat(null);
    setIsReceivedRequestMode(false);
  };

  const handleRejectRequest = () => {
    alert('교환 요청을 거절했습니다.');
    setSelectedSeat(null);
    setIsReceivedRequestMode(false);
  };

  const pendingSentCount = sentRequests.filter((r) => r.status === 'pending').length;
  const receivedCount = getReceivedRequestsForActiveSeat().length;

  return (
    <Layout currentPage="exchange">
      <div className="space-y-6">
        {/* Header */}
        <div>
          <h1 className="text-4xl font-bold mb-2">좌석 교환</h1>
          <p className="text-muted-foreground">
            보유 좌석을 기준으로 교환 요청을 보내거나 수락할 수 있습니다.
          </p>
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
                      key={idx}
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
                      {seat.zone} {seat.row}-{seat.number}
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
                  onClick={() =>
                    setIsExchangeEnabled((prev) => ({
                      ...prev,
                      [activeSeatIndex]: !prev[activeSeatIndex],
                    }))
                  }
                  className={`relative w-11 h-6 rounded-full transition-colors duration-200 ${
                    isExchangeEnabled[activeSeatIndex] ? 'bg-primary' : 'bg-gray-300'
                  }`}
                >
                  <span
                    className={`absolute top-0.5 left-0.5 w-5 h-5 bg-white rounded-full shadow-sm transition-transform duration-200 ease-in-out ${
                      isExchangeEnabled[activeSeatIndex] ? 'translate-x-5' : 'translate-x-0'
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
                    같은 구역 내에서만 교환 요청이 가능합니다. 내 좌석을 선택한 뒤 교환하고 싶은 좌석을 선택하세요.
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
                          disabled={!isSeatAvailable(seat) && !isMySeat(seat)}
                          className={`w-8 h-8 text-xs rounded transition-all relative ${getSeatStyle(seat)}`}
                          title={`${seat.row}${seat.number}`}
                        >
                          {seat.number}
                          {isSeatAvailable(seat) && !isMySeat(seat) && (
                            <Sparkles className="w-2 h-2 absolute -top-0.5 -right-0.5 text-blue-400" />
                          )}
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
                          disabled={!isSeatAvailable(seat) && !isMySeat(seat)}
                          className={`w-8 h-8 text-xs rounded transition-all relative ${getSeatStyle(seat)}`}
                          title={`${seat.row}${seat.number}`}
                        >
                          {seat.number}
                          {isSeatAvailable(seat) && !isMySeat(seat) && (
                            <Sparkles className="w-2 h-2 absolute -top-0.5 -right-0.5 text-blue-400" />
                          )}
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
                          disabled={!isSeatAvailable(seat) && !isMySeat(seat)}
                          className={`w-8 h-8 text-xs rounded transition-all relative ${getSeatStyle(seat)}`}
                          title={`${seat.row}${seat.number}`}
                        >
                          {seat.number}
                          {isSeatAvailable(seat) && !isMySeat(seat) && (
                            <Sparkles className="w-2 h-2 absolute -top-0.5 -right-0.5 text-blue-400" />
                          )}
                        </button>
                      ))}
                  </div>
                ))}
              </div>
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
                          {selectedSeat.zone} {selectedSeat.row}{selectedSeat.number}
                        </p>
                      </div>

                      <div className="space-y-2">
                        <p className="text-sm font-medium">교환 정보</p>
                        <div className="flex items-center justify-between text-sm p-3 bg-yellow-50 border border-yellow-200 rounded-lg">
                          <span className="text-yellow-700">상대 좌석</span>
                          <span className="font-medium text-yellow-800">
                            {selectedSeat.zone} {selectedSeat.row}{selectedSeat.number}
                          </span>
                        </div>
                        <div className="flex justify-center py-2">
                          <ArrowLeftRight className="w-5 h-5 text-primary" />
                        </div>
                        <div className="flex items-center justify-between text-sm p-3 bg-primary/10 border border-primary/20 rounded-lg">
                          <span className="text-primary">내 좌석</span>
                          <span className="font-medium text-primary">
                            {activeSeat.zone} {activeSeat.row}{activeSeat.number}
                          </span>
                        </div>
                      </div>

                      <div className="bg-accent/50 rounded-lg p-3">
                        <p className="text-xs text-muted-foreground mb-1">요청 메시지</p>
                        <p className="text-sm">
                          "{getReceivedRequestFromSeat(selectedSeat)?.message || '교환 요청 메시지가 없습니다.'}"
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
                          {selectedSeat.zone} {selectedSeat.row}{selectedSeat.number}
                        </p>
                      </div>

                      <div className="space-y-2">
                        <p className="text-sm font-medium">교환 정보</p>
                        <div className="flex items-center justify-between text-sm p-3 bg-secondary rounded-lg">
                          <span className="text-muted-foreground">내 좌석</span>
                          <span className="font-medium">
                            {activeSeat.zone} {activeSeat.row}{activeSeat.number}
                          </span>
                        </div>
                        <div className="flex justify-center py-2">
                          <ArrowLeftRight className="w-5 h-5 text-primary" />
                        </div>
                        <div className="flex items-center justify-between text-sm p-3 bg-accent rounded-lg">
                          <span className="text-muted-foreground">상대 좌석</span>
                          <span className="font-medium">
                            {selectedSeat.zone} {selectedSeat.row}{selectedSeat.number}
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
                  {selectedSeat.zone} {selectedSeat.row}{selectedSeat.number}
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
                {activeSeat.zone} {activeSeat.row}-{activeSeat.number}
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
                sentRequests
                  .filter((r) => r.status === 'pending')
                  .map((request) => (
                    <div
                      key={request.id}
                      className="bg-green-50 border border-green-200 rounded-xl p-4"
                    >
                      <div className="flex items-center justify-between mb-2">
                        <div className="flex items-center gap-2">
                          <div className="w-8 h-8 bg-green-500 rounded-lg flex items-center justify-center">
                            <Send className="w-4 h-4 text-white" />
                          </div>
                          <div>
                            <p className="font-bold text-green-800">
                              {request.targetSeat.zone} {request.targetSeat.row}-{request.targetSeat.number}
                            </p>
                            <div className="flex items-center gap-1 text-xs text-green-600">
                              <Clock className="w-3 h-3" />
                              <span>{request.sentAt}</span>
                            </div>
                          </div>
                        </div>
                        <span className="px-2 py-1 bg-yellow-100 text-yellow-700 text-xs font-medium rounded-full">
                          대기 중
                        </span>
                      </div>
                      <div className="flex justify-end">
                        <button
                          onClick={() => {
                            setSentRequests((prev) => prev.filter((r) => r.id !== request.id));
                          }}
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