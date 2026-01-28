import { useState } from 'react';
import { useNavigate } from 'react-router-dom';
import { paths } from '@/app/router/paths';
import { Layout } from '@/domains/common/components/Layout';
import { Card } from '@/shared/ui/Card';
import { Button } from '@/shared/ui/Button';
import { Calendar, MapPin, Ticket, QrCode, X, ChevronLeft, ChevronRight } from 'lucide-react';
import { ImageWithFallback } from '@/shared/ui/ImageWithFallback';

// 원본 예매 데이터 (좌석이 여러 개인 경우 있음)
const mockBookings = [
  {
    id: 1,
    title: '레미제라블',
    venue: '블루스퀘어 신한카드홀',
    date: '2024.02.15 (목) 19:00',
    image: 'https://images.unsplash.com/photo-1767468889316-a0739e14297b?crop=entropy&cs=tinysrgb&fit=max&fm=jpg&ixid=M3w3Nzg4Nzd8MHwxfHNlYXJjaHwxfHxtdXNpY2FsJTIwdGhlYXRlciUyMHN0YWdlfGVufDF8fHx8MTc2ODM1MTAyOHww&ixlib=rb-4.1.0&q=80&w=1080',
    seats: ['VIP A-5', 'VIP A-6'],
    bookingNumber: 'BK12345678',
    status: 'upcoming',
  },
  {
    id: 2,
    title: '백조의 호수',
    venue: 'LG아트센터',
    date: '2024.02.20 (화) 14:00',
    image: 'https://images.unsplash.com/photo-1508807526345-15e9b5f4eaff?crop=entropy&cs=tinysrgb&fit=max&fm=jpg&ixid=M3w3Nzg4Nzd8MHwxfHNlYXJjaHwxfHxiYWxsZXQlMjBwZXJmb3JtYW5jZXxlbnwxfHx8fDE3NjgzNTEwMjh8MA&ixlib=rb-4.1.0&q=80&w=1080',
    seats: ['R C-12'],
    bookingNumber: 'BK87654321',
    status: 'upcoming',
  },
  {
    id: 3,
    title: '오페라의 유령',
    venue: '샤롯데씨어터',
    date: '2023.12.10 (일) 19:00',
    image: 'https://images.unsplash.com/photo-1566735355837-2269c24e644e?crop=entropy&cs=tinysrgb&fit=max&fm=jpg&ixid=M3w3Nzg4Nzd8MHwxfHNlYXJjaHwxfHxjb25jZXJ0JTIwcGVyZm9ybWFuY2V8ZW58MXx8fHwxNzY4Mjc5MzA2fDA&ixlib=rb-4.1.0&q=80&w=1080',
    seats: ['S F-8', 'S F-9'],
    bookingNumber: 'BK11223344',
    status: 'past',
  },
];

// 좌석별로 개별 티켓으로 변환
const mockMyTickets = mockBookings.flatMap((booking) =>
  booking.seats.map((seat, index) => ({
    id: `${booking.id}-${index}`,
    title: booking.title,
    venue: booking.venue,
    date: booking.date,
    image: booking.image,
    seat: seat,
    bookingNumber: `${booking.bookingNumber}-${index + 1}`,
    status: booking.status,
    originalBookingId: booking.id,
  }))
);

// 같은 공연(title + date)으로 티켓 그룹화
const groupTicketsByPerformance = (tickets) => {
  const groups = {};
  tickets.forEach((ticket) => {
    const key = `${ticket.title}-${ticket.date}`;
    if (!groups[key]) {
      groups[key] = {
        key,
        title: ticket.title,
        venue: ticket.venue,
        date: ticket.date,
        image: ticket.image,
        status: ticket.status,
        tickets: [],
      };
    }
    groups[key].tickets.push(ticket);
  });
  return Object.values(groups);
};

export function MyTicketsPage() {
  const navigate = useNavigate();
  const [filter, setFilter] = useState('upcoming');
  const [selectedGroup, setSelectedGroup] = useState(null);
  const [currentTicketIndex, setCurrentTicketIndex] = useState(0);

  const filteredTickets = mockMyTickets.filter((t) => t.status === filter);
  const groupedTickets = groupTicketsByPerformance(filteredTickets);

  const handleOpenTicketModal = (group, index = 0) => {
    setSelectedGroup(group);
    setCurrentTicketIndex(index);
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
            예정된 공연 ({mockMyTickets.filter((t) => t.status === 'upcoming').length})
          </button>
          <button
            onClick={() => setFilter('past')}
            className={`px-6 py-3 rounded-xl transition-all font-medium ${filter === 'past'
              ? 'bg-primary text-white'
              : 'bg-secondary text-foreground hover:bg-muted'
              }`}
          >
            지난 공연 ({mockMyTickets.filter((t) => t.status === 'past').length})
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
                          onClick={() => navigate(paths.exchangeProcess(group.performanceId || 1), { state: { ...group, seats: group.tickets.map(t => t.seat) } })}
                        >
                          좌석 교환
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

          {groupedTickets.length === 0 && (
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
                    className={`w-2 h-2 rounded-full transition-all ${
                      idx === currentTicketIndex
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
                  <div className="w-48 h-48 mx-auto bg-white rounded-xl flex items-center justify-center border-4 border-white shadow-lg">
                    <div className="grid grid-cols-6 gap-1">
                      {Array.from({ length: 36 }).map((_, i) => (
                        <div
                          key={`${currentTicketIndex}-${i}`}
                          className={`w-2 h-2 ${((i + currentTicketIndex) % 3 === 0 || (i * (currentTicketIndex + 1)) % 5 === 0) ? 'bg-black' : 'bg-white'}`}
                        />
                      ))}
                    </div>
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
                  <span className="font-medium text-primary font-bold">
                    {selectedGroup.tickets[currentTicketIndex].seat}
                  </span>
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

