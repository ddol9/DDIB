import { useState, useEffect } from 'react';
import { useNavigate } from 'react-router-dom';
import { paths } from '@/app/router/paths';
import { Layout } from '@/domains/common/components/Layout';
import { Card } from '@/shared/ui/Card';
import { Button } from '@/shared/ui/Button';
import { Calendar, MapPin, Ticket, QrCode, X, ChevronLeft, ChevronRight, RefreshCw } from 'lucide-react';
import { ImageWithFallback } from '@/shared/ui/ImageWithFallback';
import { getMyReservations, getTicketDetail } from '@/domains/common/api/ticket.api';
import { getSwapStatusByTicketId, toggleSwap } from '@/domains/exchange/api/swap.api';
import { QRCodeCanvas } from 'qrcode.react';

// 같은 공연(title + date)으로 티켓 그룹화
const groupTicketsByPerformance = (tickets) => {
  const groups = {};
  tickets.forEach((ticket) => {
    // Group by performanceId instead of title-date to be safer
    const key = `${ticket.performanceId}-${ticket.date}`;

    if (!groups[key]) {
      groups[key] = {
        key,
        title: ticket.title,
        venue: ticket.venue,
        date: ticket.date,
        image: ticket.image,
        performanceId: ticket.performanceId,
        status: ticket.status,
        tickets: [],
      };
    }
    groups[key].tickets.push(ticket);
  });
  return Object.values(groups);
};

const formatDate = (dateString) => {
  if (!dateString) return '';
  const date = new Date(dateString);
  const days = ['일', '월', '화', '수', '목', '금', '토'];

  const yyyy = date.getFullYear();
  const mm = String(date.getMonth() + 1).padStart(2, '0');
  const dd = String(date.getDate()).padStart(2, '0');
  const day = days[date.getDay()];
  const hh = String(date.getHours()).padStart(2, '0');
  const min = String(date.getMinutes()).padStart(2, '0');

  return `${yyyy}.${mm}.${dd} (${day}) ${hh}:${min}`;
};

export function MyTicketsPage() {
  const navigate = useNavigate();
  const [filter, setFilter] = useState('upcoming'); // 'upcoming' | 'past'
  const [selectedGroup, setSelectedGroup] = useState(null);
  const [currentTicketIndex, setCurrentTicketIndex] = useState(0);
  const [currentQrToken, setCurrentQrToken] = useState(null);
  const [exchangeLoadingKey, setExchangeLoadingKey] = useState(null);

  const [tickets, setTickets] = useState([]);
  const [isLoading, setIsLoading] = useState(false);
  const [nextCursor, setNextCursor] = useState(null);
  const [hasNext, setHasNext] = useState(false);

  // Fetch tickets whenever filter changes
  useEffect(() => {
    setTickets([]);
    setNextCursor(null);
    setHasNext(false);
    loadTickets(null, filter);
  }, [filter]);

  // Fetch QR Token when ticket is selected or changed
  useEffect(() => {
    const fetchQrToken = async () => {
      if (!selectedGroup) return;

      const ticket = selectedGroup.tickets[currentTicketIndex];
      if (!ticket) return;

      try {
        const detail = await getTicketDetail(ticket.id); // ticket.id is reservationId
        setCurrentQrToken(detail.qrToken);
      } catch (error) {
        console.error('Failed to fetch ticket detail:', error);
        setCurrentQrToken(null);
      }
    };

    setCurrentQrToken(null); // Reset while fetching
    fetchQrToken();
  }, [selectedGroup, currentTicketIndex]);

  const loadTickets = async (cursor, typeFilter) => {
    if (isLoading) return;
    setIsLoading(true);
    try {
      const type = typeFilter === 'upcoming' ? 'UPCOMING' : 'PAST';
      const response = await getMyReservations({ type, cursor, size: 10 });

      const { content, nextCursor: newCursor, hasNext: newHasNext } = response;

      const newTickets = content.map(r => {
        return {
          id: r.reservationId,
          ticketId: r.ticketId,
          performanceId: r.performanceId,
          performanceOptionId: r.performanceOptionId,
          title: r.performanceTitle || '공연 정보 없음',
          venue: r.venueName || '공연장 정보 없음',
          date: formatDate(r.performanceStartAt),
          image: r.performanceImg || '',
          seat: r.seatLabel,
          seatLabel: r.seatLabel,
          seatNumber: r.seatNumber,
          bookingNumber: r.reservationNo,
          status: typeFilter,
          price: r.price,
          seatType: r.seatType
        };
      });

      const statusResults = await Promise.allSettled(
        newTickets.map((ticket) =>
          ticket.ticketId
            ? getSwapStatusByTicketId({ ticketId: ticket.ticketId })
            : Promise.resolve({ swapId: null, status: 'CLOSED' })
        )
      );

      const mergedTickets = newTickets.map((ticket, index) => {
        const result = statusResults[index];
        if (result?.status === 'fulfilled' && result.value) {
          return {
            ...ticket,
            swapStatus: result.value.status,
            swapId: result.value.swapId ?? ticket.swapId ?? null,
          };
        }
        return {
          ...ticket,
          swapStatus: ticket.swapStatus || 'CLOSED',
          swapId: ticket.swapId ?? null,
        };
      });

      setTickets(prev => cursor ? [...prev, ...mergedTickets] : mergedTickets);
      setNextCursor(newCursor);
      setHasNext(newHasNext);

    } catch (error) {
      console.error('Failed to load tickets:', error);
    } finally {
      setIsLoading(false);
    }
  };

  const handleLoadMore = () => {
    if (hasNext && !isLoading) {
      loadTickets(nextCursor, filter);
    }
  };

  const groupedTickets = groupTicketsByPerformance(tickets);

  const handleOpenTicketModal = (group, index = 0) => {
    setSelectedGroup(group);
    setCurrentTicketIndex(index);
  };

  const handleGoToExchange = async (group) => {
    const groupTickets = Array.isArray(group?.tickets) ? group.tickets : [];
    const activeTicket = groupTickets[0] || null;
    const ticketId = activeTicket?.ticketId;

    if (!ticketId) {
      alert('티켓 정보가 없어 좌석 교환을 시작할 수 없습니다.');
      return;
    }

    setExchangeLoadingKey(group.key);
    try {
      if (activeTicket?.swapStatus === 'OPEN' && activeTicket?.swapId) {
        navigate(paths.exchangeProcess(activeTicket.swapId), {
          state: {
            ...group,
            tickets: groupTickets,
            seats: groupTickets.map((ticket) => ticket.seat),
            swapId: activeTicket.swapId,
            performanceOptionId: activeTicket?.performanceOptionId ?? null,
          },
        });
        return;
      }

      const response = await toggleSwap({ ticketId, status: 'OPEN' });
      const swapId = response?.swapId ?? null;

      const nextTickets = groupTickets.map((ticket, index) =>
        index === 0 ? { ...ticket, swapId, swapStatus: 'OPEN' } : ticket
      );

      navigate(paths.exchangeProcess(swapId), {
        state: {
          ...group,
          tickets: nextTickets,
          seats: groupTickets.map((ticket) => ticket.seat),
          swapId,
          performanceOptionId: activeTicket?.performanceOptionId ?? null,
        },
      });
    } catch (error) {
      console.error('교환 활성화 변경에 실패했습니다:', error);
      alert(error?.message || '좌석 교환을 시작하지 못했습니다. 잠시 후 다시 시도해주세요.');
    } finally {
      setExchangeLoadingKey(null);
    }
  };

  const handlePrevTicket = () => {
    if (currentTicketIndex > 0) {
      setCurrentTicketIndex(currentTicketIndex - 1);
    }
  };

  const handleNextTicket = () => {
    if (selectedGroup && currentTicketIndex < selectedGroup.tickets.length - 1) {
      setCurrentTicketIndex(currentTicketIndex + 1);
    }
  };

  return (
    <Layout currentPage="mypage">
      <div className="space-y-6">
        {/* Header */}
        <div className="flex items-center justify-between">
          <div>
            <h1 className="text-4xl font-bold mb-2">내 티켓</h1>
            <p className="text-muted-foreground">예매한 티켓을 확인하세요</p>
          </div>
        </div>

        {/* Filter Tabs */}
        <div className="flex gap-2">
          <button
            onClick={() => setFilter('upcoming')}
            className={`px-6 py-3 rounded-xl transition-all font-medium ${filter === 'upcoming'
              ? 'bg-primary text-white'
              : 'bg-secondary text-foreground hover:bg-muted'
              }`}
          >
            예정된 공연
          </button>
          <button
            onClick={() => setFilter('past')}
            className={`px-6 py-3 rounded-xl transition-all font-medium ${filter === 'past'
              ? 'bg-primary text-white'
              : 'bg-secondary text-foreground hover:bg-muted'
              }`}
          >
            지난 공연
          </button>
        </div>

        {/* Tickets List - Grouped & Stacked */}
        <div className="space-y-4">
          {groupedTickets.map((group) => (
            <div key={group.key} className="relative">
              {/* 스택 효과 - 티켓이 여러 장일 때 뒤에 겹쳐 보이는 카드들 */}
              {group.tickets.length > 1 && (
                <>
                  <div className="absolute top-2 left-2 right-2 h-full bg-white rounded-2xl border border-border shadow-sm -z-10" />
                  {group.tickets.length > 2 && (
                    <div className="absolute top-4 left-4 right-4 h-full bg-white rounded-2xl border border-border shadow-sm -z-20" />
                  )}
                </>
              )}

              {/* 스택 카드 */}
              <Card className="hover:shadow-lg transition-shadow">
                <div className="flex gap-6">
                  {/* Thumbnail */}
                  <div className="w-32 h-40 rounded-xl overflow-hidden bg-muted flex-shrink-0 relative">
                    <ImageWithFallback
                      src={group.image}
                      alt={group.title}
                      className="w-full h-full object-cover"
                    />
                    {/* 티켓 수 배지 */}
                    {group.tickets.length > 1 && (
                      <div className="absolute top-2 right-2 flex items-center justify-center shadow-lg">
                        <Ticket className="w-8 h-8 text-primary fill-primary" />
                        <span className="absolute text-white text-xs font-bold">{group.tickets.length}</span>
                      </div>
                    )}
                  </div>

                  {/* Info */}
                  <div className="flex-1 flex flex-col justify-between py-1">
                    <div>
                      <h3 className="text-xl font-bold mb-3">{group.title}</h3>
                      <div className="space-y-2">
                        <div className="flex items-center gap-2 text-muted-foreground">
                          <Calendar className="w-4 h-4" />
                          <span>{group.date}</span>
                        </div>
                        <div className="flex items-center gap-2 text-muted-foreground">
                          <MapPin className="w-4 h-4" />
                          <span>{group.venue}</span>
                        </div>
                        <div className="flex items-center gap-2">
                          <Ticket className="w-4 h-4 text-muted-foreground" />
                          <div className="flex gap-1 flex-wrap">
                            {group.tickets.map((t, idx) => (
                              <span
                                key={idx}
                                className="px-3 py-1 bg-accent text-primary rounded-full text-sm font-medium"
                              >
                                {t.seat}
                              </span>
                            ))}
                          </div>
                        </div>
                      </div>
                    </div>

                    <div className="flex gap-2 mt-2">
                      <Button
                        variant="outline"
                        size="sm"
                        onClick={() => handleOpenTicketModal(group, 0)}
                      >
                        <QrCode className="w-4 h-4" />
                        티켓 보기
                      </Button>
                      {filter === 'upcoming' && (
                        <Button
                          variant="outline"
                          size="sm"
                          disabled={exchangeLoadingKey === group.key}
                          onClick={() => handleGoToExchange(group)}
                        >
                          {exchangeLoadingKey === group.key ? (
                            <>
                              <RefreshCw className="w-4 h-4 animate-spin" />
                              좌석 교환 준비중
                            </>
                          ) : (
                            '좌석 교환'
                          )}
                        </Button>
                      )}
                    </div>
                  </div>

                  {/* Booking Number & Detail Link */}
                  <div className="text-right flex flex-col justify-between">
                    <div>
                      <p className="text-xs text-muted-foreground mb-1">예매번호</p>
                      <p className="text-sm font-mono font-medium">{group.tickets[0].bookingNumber.split('-')[0]}</p>
                    </div>
                    <button
                      onClick={() => navigate(paths.profile)}
                      className="text-xs text-muted-foreground hover:text-primary transition-colors mt-auto"
                    >
                      예매 상세
                    </button>
                  </div>
                </div>
              </Card>
            </div>
          ))}

          {isLoading && (
            <div className="flex justify-center py-8">
              <RefreshCw className="w-8 h-8 animate-spin text-primary" />
            </div>
          )}

          {!isLoading && groupedTickets.length === 0 && (
            <Card className="text-center py-16">
              <Ticket className="w-16 h-16 mx-auto mb-4 text-muted-foreground opacity-50" />
              <p className="text-lg font-medium mb-2">
                {filter === 'upcoming' ? '예정된 공연이 없습니다' : '지난 공연이 없습니다'}
              </p>
              <p className="text-sm text-muted-foreground mb-6">
                지금 바로 좋아하는 공연의 티켓을 예매하세요
              </p>
              <Button onClick={() => navigate(paths.performances)}>
                공연 둘러보기
              </Button>
            </Card>
          )}

          {/* Load More Button */}
          {hasNext && !isLoading && (
            <div className="text-center pt-4">
              <Button variant="outline" onClick={handleLoadMore}>더 보기</Button>
            </div>
          )}
        </div>
      </div>

      {/* Ticket Detail Modal - Swipeable */}
      {selectedGroup && (
        <div className="fixed inset-0 bg-black/50 flex items-center justify-center z-50 p-6">
          <Card className="max-w-md w-full relative">
            <button
              onClick={() => {
                setSelectedGroup(null);
                setCurrentTicketIndex(0);
                setCurrentQrToken(null);
              }}
              className="absolute top-4 right-4 p-2 hover:bg-secondary rounded-full transition-colors z-10"
            >
              <X className="w-5 h-5" />
            </button>

            {/* 티켓 인디케이터 (여러 장일 때) */}
            {selectedGroup.tickets.length > 1 && (
              <div className="absolute top-4 left-1/2 -translate-x-1/2 flex items-center gap-2">
                {selectedGroup.tickets.map((_, idx) => (
                  <button
                    key={idx}
                    onClick={() => setCurrentTicketIndex(idx)}
                    className={`w-2 h-2 rounded-full transition-all ${idx === currentTicketIndex
                      ? 'bg-primary w-4'
                      : 'bg-muted-foreground/30'
                      }`}
                  />
                ))}
              </div>
            )}

            <div className="text-center space-y-6 pt-4">
              <div>
                <h2 className="text-2xl font-bold mb-2">{selectedGroup.title}</h2>
                <p className="text-muted-foreground">{selectedGroup.date}</p>
                {selectedGroup.tickets.length > 1 && (
                  <p className="text-xs text-primary font-medium mt-1">
                    {currentTicketIndex + 1} / {selectedGroup.tickets.length}
                  </p>
                )}
              </div>

              {/* QR Code with Navigation */}
              <div className="relative">
                {/* 이전 버튼 */}
                {selectedGroup.tickets.length > 1 && currentTicketIndex > 0 && (
                  <button
                    onClick={handlePrevTicket}
                    className="absolute left-0 top-1/2 -translate-y-1/2 -translate-x-2 w-10 h-10 bg-white rounded-full shadow-lg flex items-center justify-center hover:bg-secondary transition-colors z-10"
                  >
                    <ChevronLeft className="w-5 h-5" />
                  </button>
                )}

                {/* 다음 버튼 */}
                {selectedGroup.tickets.length > 1 && currentTicketIndex < selectedGroup.tickets.length - 1 && (
                  <button
                    onClick={handleNextTicket}
                    className="absolute right-0 top-1/2 -translate-y-1/2 translate-x-2 w-10 h-10 bg-white rounded-full shadow-lg flex items-center justify-center hover:bg-secondary transition-colors z-10"
                  >
                    <ChevronRight className="w-5 h-5" />
                  </button>
                )}

                <div className="bg-gradient-to-br from-primary/10 to-[#9BB9FF]/10 rounded-2xl p-8">
                  <div className="w-48 h-48 mx-auto bg-white rounded-xl flex items-center justify-center border-4 border-white shadow-lg overflow-hidden">
                    {currentQrToken ? (
                      <div className="flex flex-col items-center justify-center h-full w-full p-2">
                        <QRCodeCanvas value={currentQrToken} size={160} />
                      </div>
                    ) : (
                      <div className="flex items-center justify-center h-full text-muted-foreground">
                        <RefreshCw className="w-8 h-8 animate-spin" />
                      </div>
                    )}
                  </div>
                  <p className="text-sm text-muted-foreground mt-4">
                    입장 시 QR 코드를 스캔해주세요
                  </p>
                </div>
              </div>

              {/* Details */}
              <div className="space-y-3 text-left">
                <div className="flex justify-between py-2 border-b border-border">
                  <span className="text-muted-foreground">공연장</span>
                  <span className="font-medium">{selectedGroup.venue}</span>
                </div>
                <div className="flex justify-between py-2 border-b border-border">
                  <span className="text-muted-foreground">좌석</span>
                  <div className="text-right">
                    <span className="font-medium text-primary font-bold block">
                      {selectedGroup.tickets[currentTicketIndex].seat}
                    </span>
                    <span className="text-xs text-muted-foreground">
                      {selectedGroup.tickets[currentTicketIndex].seatType}
                    </span>
                  </div>
                </div>
                <div className="flex justify-between py-2">
                  <span className="text-muted-foreground">예매번호</span>
                  <span className="font-mono font-medium">
                    {selectedGroup.tickets[currentTicketIndex].bookingNumber}
                  </span>
                </div>
              </div>

              <div className="flex gap-2">
                <Button variant="outline" className="flex-1">
                  티켓 저장
                </Button>
                <Button variant="outline" className="flex-1">
                  공유하기
                </Button>
              </div>
            </div>
          </Card>
        </div>
      )}
    </Layout>
  );
}
