import { useMemo, useState, useEffect } from 'react';
import { useNavigate, useParams, useLocation } from 'react-router-dom';
import { paths } from '@/app/router/paths';
import { usePerformanceDetail } from '@/domains/performance/hooks/usePerformanceDetail';
import { fetchAuthMe } from '@/domains/auth/api/auth.api';
import { Layout } from '@/domains/common/components/Layout';
import { Card } from '@/shared/ui/Card';
import { Calendar, MapPin, Clock, Users } from 'lucide-react';
import { ImageWithFallback } from '@/shared/ui/ImageWithFallback';
import { BookingSidebar } from '@/domains/performance/components/BookingSidebar';

export function PerformanceDetailPage() {
  const navigate = useNavigate();
  const { id, ticketId } = useParams();
  const location = useLocation();
  const [activeTab, setActiveTab] = useState('info');
  const [isAuthenticated, setIsAuthenticated] = useState(false);
  const [isAuthChecked, setIsAuthChecked] = useState(false);
  const { performance } = usePerformanceDetail(id || ticketId);

  // 인증 상태 확인
  useEffect(() => {
    let isMounted = true;

    const checkAuth = async () => {
      try {
        const response = await fetchAuthMe();
        if (isMounted) {
          setIsAuthenticated(response.ok);
        }
      } catch {
        if (isMounted) {
          setIsAuthenticated(false);
        }
      } finally {
        if (isMounted) {
          setIsAuthChecked(true);
        }
      }
    };

    checkAuth();

    return () => {
      isMounted = false;
    };
  }, []);

  // develop 브랜치의 예매 상태 계산 로직
  const getLocalDateEnd = (dateString) => {
    if (!dateString || typeof dateString !== 'string') {
      return null;
    }
    const [year, month, day] = dateString.split('-').map((value) => Number(value));
    if (!year || !month || !day) {
      return null;
    }
    return new Date(year, month - 1, day, 23, 59, 59, 999);
  };

  const getBookingStatus = (bookingStartAt, bookingEndAt, endDate) => {
    const bookingEnd = bookingEndAt ? new Date(bookingEndAt) : null;
    if (bookingEnd && !Number.isNaN(bookingEnd.getTime()) && Date.now() > bookingEnd.getTime()) {
      return '종료';
    }

    const endOfPerformance = getLocalDateEnd(endDate);
    if (endOfPerformance && Date.now() > endOfPerformance.getTime()) {
      return '종료';
    }

    if (!bookingStartAt) {
      return '예매 가능';
    }
    const bookingStart = new Date(bookingStartAt);
    if (Number.isNaN(bookingStart.getTime())) {
      return '예매 가능';
    }
    return Date.now() >= bookingStart.getTime() ? '예매 가능' : '예매 예정';
  };

  const bookingStatus = useMemo(
    () => (performance
      ? getBookingStatus(performance.bookingStartAt, performance.bookingEndAt, performance.endDate)
      : '예매 가능'),
    [performance],
  );

  const fetchedTicket = useMemo(() => {
    if (!performance) {
      return null;
    }
    return {
      id: performance.performanceId || performance.id,
      title: performance.title || performance.name,
      venue: performance.venueName || performance.venue || '공연장 정보 없음',
      dateRange: `${performance.startDate || ''} - ${performance.endDate || ''}`,
      image:
        performance.performanceImg ||
        performance.image ||
        'https://images.unsplash.com/photo-1767468889316-a0739e14297b?crop=entropy&cs=tinysrgb&fit=max&fm=jpg&ixid=M3w3Nzg4Nzd8MHwxfHNlYXJjaHwxfHxtdXNpY2FsJTIwdGhlYXRlciUyMHN0YWdlfGVufDF8fHx8MTc2ODM1MTAyOHww&ixlib=rb-4.1.0&q=80&w=1080',
      status: bookingStatus,
      description: performance.description,
    };
  }, [performance, bookingStatus]);

  // Use fetched ticket if available, otherwise location state, otherwise default
  const ticket = fetchedTicket || location.state;
  const currentTicket = ticket || {
    id: 1,
    title: '레미제라블',
    venue: '서울 예술의전당 오페라극장',
    dateRange: '2024.01.15 - 2024.04.30',
    image: 'https://images.unsplash.com/photo-1767468889316-a0739e14297b?crop=entropy&cs=tinysrgb&fit=max&fm=jpg&ixid=M3w3Nzg4Nzd8MHwxfHxtdXNpY2FsJTIwdGhlYXRlciUyMHN0YWdlfGVufDF8fHx8MTc2ODM1MTAyOHww&ixlib=rb-4.1.0&q=80&w=1080',
    status: '예매 가능',
    description:
      '빅터 위고의 동명 소설을 원작으로 한 뮤지컬로, 웅장한 합창과 깊은 감동을 선사합니다.',
  };

  const descriptionBlocks = currentTicket?.description
    ? [currentTicket.description]
    : [
        '빅터 위고의 동명 소설을 원작으로 한 뮤지컬로, 프랑스 혁명기의 격동을 배경으로 인간의 사랑과 희생을 그립니다.',
        '대표 넘버로는 "I Dreamed a Dream", "On My Own", "Do You Hear the People Sing" 등이 있으며, 탄탄한 서사와 웅장한 음악으로 큰 사랑을 받고 있습니다.',
        '공연 러닝타임은 약 150분(인터미션 포함)이며, 만 7세 이상 관람가입니다.',
      ];

  const tabs = [
    { id: 'info', label: '공연 정보' },
    { id: 'seats', label: '좌석 안내' },
    { id: 'notice', label: '예매 안내' },
  ];

  const handleBooking = (bookingInfo = {}) => {
    const performanceId = id || ticketId || currentTicket.id;
    const queuePath = bookingInfo?.optionId
      ? `${paths.performanceQueue(performanceId)}?optionId=${bookingInfo.optionId}`
      : paths.performanceQueue(performanceId);
    navigate(queuePath, {
      state: { ...currentTicket, performanceId, ...bookingInfo },
    });
  };

  return (
    <Layout currentPage="performances">
      <div className="space-y-8">
        <div className="grid grid-cols-[1fr_380px] gap-8 items-start">
          {/* Left Column */}
          <div className="space-y-12">
            {/* Header Section (Poster + Info) */}
            <div className="grid grid-cols-[300px_1fr] gap-8">
              {/* Poster */}
              <div className="relative aspect-[3/4] rounded-2xl overflow-hidden bg-muted shadow-lg">
                <ImageWithFallback
                  src={currentTicket.image}
                  alt={currentTicket.title}
                  className="w-full h-full object-cover"
                />
              </div>

              {/* Info */}
              <div className="space-y-8">
                <div>
                  <div className="flex items-center gap-3 mb-4">
                    <span
                      className={`px-4 py-2 rounded-full text-sm font-medium ${currentTicket.status === '예매 가능'
                        ? 'bg-primary text-white'
                        : currentTicket.status === '예매 예정'
                          ? 'bg-accent text-primary'
                          : 'bg-muted text-muted-foreground'
                        }`}
                    >
                      {currentTicket.status}
                    </span>
                    <span className="px-4 py-2 rounded-full text-sm font-medium bg-green-100 text-green-700">
                      공식 예매처
                    </span>
                  </div>

                  <h1 className="text-4xl font-bold mb-6 leading-tight">{currentTicket.title}</h1>

                  <div className="space-y-4">
                    <div className="flex items-center gap-3 text-muted-foreground">
                      <Calendar className="w-5 h-5 flex-shrink-0" />
                      <span className="text-lg">{currentTicket.dateRange}</span>
                    </div>
                    <div className="flex items-center gap-3 text-muted-foreground">
                      <MapPin className="w-5 h-5 flex-shrink-0" />
                      <span className="text-lg">{currentTicket.venue}</span>
                    </div>
                    <div className="flex items-center gap-3 text-muted-foreground">
                      <Clock className="w-5 h-5 flex-shrink-0" />
                      <span className="text-lg">평일 14:00, 19:00 / 주말 14:00</span>
                    </div>
                    <div className="flex items-center gap-3 text-muted-foreground">
                      <Users className="w-5 h-5 flex-shrink-0" />
                      <span className="text-lg">관람 시간 150분 (인터미션 포함)</span>
                    </div>
                  </div>
                </div>

                <Card className="bg-accent/50 border-primary/20">
                  <div>
                    <p className="text-sm text-muted-foreground mb-1">좌석별 가격</p>
                    <p className="text-xl font-bold text-foreground/90">
                      VIP 150,000원<br />
                      R석 120,000원<br />
                      S석 90,000원
                    </p>
                  </div>
                </Card>
              </div>
            </div>

            {/* Tabs Section */}
            <div>
              <div className="flex gap-2 border-b border-border mb-6">
                {tabs.map((tab) => (
                  <button
                    key={tab.id}
                    onClick={() => setActiveTab(tab.id)}
                    className={`px-6 py-3 font-medium transition-colors relative ${activeTab === tab.id
                      ? 'text-primary'
                      : 'text-muted-foreground hover:text-foreground'
                      }`}
                  >
                    {tab.label}
                    {activeTab === tab.id && (
                      <div className="absolute bottom-0 left-0 right-0 h-0.5 bg-primary" />
                    )}
                  </button>
                ))}
              </div>

              {activeTab === 'info' && (
                <div className="space-y-4">
                  <h3 className="text-xl font-bold">공연 소개</h3>
                  <div className="prose max-w-none text-muted-foreground leading-relaxed">
                    {descriptionBlocks.map((text, idx) => (
                      <p key={idx} className={idx > 0 ? 'mt-4' : ''}>
                        {text}
                      </p>
                    ))}
                  </div>
                </div>
              )}

              {activeTab === 'seats' && (
                <div className="space-y-4">
                  <h3 className="text-xl font-bold">좌석 안내</h3>
                  <div className="bg-muted rounded-xl p-8">
                    <div className="max-w-md mx-auto space-y-6">
                      <div className="bg-gradient-to-r from-primary to-[#9BB9FF] text-white text-center py-3 rounded-lg">
                        무대 (STAGE)
                      </div>
                      <div className="space-y-3">
                        <div className="flex gap-2 justify-center">
                          <div className="bg-red-500 text-white px-6 py-4 rounded-lg text-center flex-1">VIP</div>
                        </div>
                        <div className="flex gap-2 justify-center">
                          <div className="bg-blue-500 text-white px-6 py-4 rounded-lg text-center flex-1">R석</div>
                        </div>
                        <div className="flex gap-2 justify-center">
                          <div className="bg-green-500 text-white px-6 py-4 rounded-lg text-center flex-1">S석</div>
                        </div>
                      </div>
                    </div>
                  </div>
                </div>
              )}

              {activeTab === 'notice' && (
                <div className="space-y-4">
                  <h3 className="text-xl font-bold">예매 안내</h3>
                  <div className="space-y-4">
                    <div className="border-b border-border pb-4">
                      <p className="font-medium mb-1">예매 오픈 일정</p>
                      <p className="text-sm text-muted-foreground">2024년 1월 15일(월) 14:00 오픈</p>
                    </div>
                    <div className="border-b border-border pb-4">
                      <p className="font-medium mb-1">취소/환불 규정</p>
                      <p className="text-sm text-muted-foreground">공연 3일 전까지 취소 가능하며, 이후에는 취소 수수료가 발생합니다.</p>
                    </div>
                    <div className="pb-4">
                      <p className="font-medium mb-1">할인 안내</p>
                      <p className="text-sm text-muted-foreground">학생 할인 10% / 경로 우대 할인 15% (증빙 서류 지참)</p>
                    </div>
                  </div>
                </div>
              )}
            </div>
          </div>

          {/* Right Column: Booking Sidebar */}
          <div className="sticky top-24">
            <BookingSidebar
              onBooking={handleBooking}
              ticketStatus={currentTicket.status}
              options={performance?.options}
              bookingStartAt={performance?.bookingStartAt}
              serverTime={performance?.serverTime}
              startDate={performance?.startDate}
              endDate={performance?.endDate}
              isAuthenticated={isAuthenticated}
              isAuthChecked={isAuthChecked}
            />
          </div>
        </div>
      </div>
    </Layout>
  );
}
