import { useState, useEffect } from 'react';
import { useNavigate } from 'react-router-dom';
import { paths } from '@/app/router/paths';
import { toast } from 'sonner';
import { buildApiUrl } from '@/shared/api/httpClient';
import { Layout } from '@/domains/common/components/Layout';
import { Card } from '@/shared/ui/Card';
import { Button } from '@/shared/ui/Button';
import { Input } from '@/shared/ui/Input';
import { logout } from '@/domains/auth/api/auth.api';
import { clearAuth, getAccessToken, getUserId } from '@/shared/storage/authStorage';
import { getMyReservations } from '@/domains/common/api/ticket.api';
import { getMyPayments, cancelPayment } from '@/domains/performance/api/payment.api';
import {
  User,
  Bell,
  CreditCard,
  ChevronRight,
  Calendar,
  MapPin,
  Edit2,
  Check,
  X,
  RefreshCw,
} from 'lucide-react';

export function ProfilePage() {
  const navigate = useNavigate();
  const [activeSection, setActiveSection] = useState('profile');
  const [isEditing, setIsEditing] = useState(false);
  const [profileName, setProfileName] = useState('');
  const [phoneNumber, setPhoneNumber] = useState('');
  const [userId, setUserId] = useState('');
  const [createdAt, setCreatedAt] = useState('');
  const [role, setRole] = useState('');
  const [emailNotifications, setEmailNotifications] = useState(true);
  const [kakaoNotifications, setKakaoNotifications] = useState(false);

  const handleUnauthorized = () => {
    clearAuth();
    navigate(paths.login, { replace: true });
  };

  const getAuthHeaders = () => {
    const userId = getUserId();
    if (!userId) {
      return null;
    }
    const headers = { 'X-User-Id': userId };
    const accessToken = getAccessToken();
    if (accessToken) {
      headers.Authorization = `Bearer ${accessToken}`;
    }
    return headers;
  };

  useEffect(() => {
    const fetchProfile = async () => {
      try {
        const headers = getAuthHeaders();
        if (!headers) {
          handleUnauthorized();
          return;
        }
        const response = await fetch(buildApiUrl('/users/me'), {
          headers,
        });

        if (response.status === 401) {
          handleUnauthorized();
          return;
        }

        if (!response.ok) {
          throw new Error('Profile fetch failed');
        }

        const data = await response.json();
        setUserId(data.userId || data.user_id || '');
        setCreatedAt(data.createdAt || data.created_at || '');
        setProfileName(data.nickname || data.name || '');
        setPhoneNumber(data.phoneNumber || data.phone_number || '');
        setRole(data.role || '');
      } catch (error) {
        toast.error('프로필 정보를 불러오지 못했습니다.');
      }
    };

    fetchProfile();
  }, []);

  const formatDate = (value) => {
    if (!value) {
      return '-';
    }
    const date = new Date(value);
    if (Number.isNaN(date.getTime())) {
      return value;
    }
    return date.toLocaleString('ko-KR');
  };

  const handleSaveProfile = async () => {
    try {
      const headers = getAuthHeaders();
      if (!headers) {
        handleUnauthorized();
        return;
      }
      headers['Content-Type'] = 'application/json';

      const response = await fetch(buildApiUrl('/users/me'), {
        method: 'PATCH',
        headers,
        body: JSON.stringify({
          nickname: profileName,
        }),
      });

      if (response.status === 401) {
        handleUnauthorized();
        return;
      }

      if (!response.ok) {
        throw new Error('Profile update failed');
      }

      const data = await response.json();
      setProfileName(data.nickname || data.name || profileName);
      setPhoneNumber(data.phoneNumber || data.phone_number || phoneNumber);
      setRole(data.role || role);
      setCreatedAt(data.createdAt || data.created_at || createdAt);
      setUserId(data.userId || data.user_id || userId);
      setIsEditing(false);
      toast.success('프로필이 업데이트되었습니다.');
    } catch (error) {
      toast.error('프로필 업데이트에 실패했습니다.');
    }
  };

  const handleLogout = async () => {
    try {
      await logout();
    } finally {
      clearAuth();
      navigate(paths.login, { replace: true });
    }
  };

  const handleDeleteAccount = async () => {
    const confirmed = window.confirm('정말 탈퇴하시겠습니까?');
    if (!confirmed) {
      return;
    }

    try {
      const headers = getAuthHeaders();
      if (!headers) {
        handleUnauthorized();
        return;
      }

      const response = await fetch(buildApiUrl('/users/me'), {
        method: 'DELETE',
        headers,
      });

      if (response.status === 401) {
        handleUnauthorized();
        return;
      }

      if (!response.ok) {
        throw new Error('Delete failed');
      }

      clearAuth();
      toast.success('회원 탈퇴가 완료되었습니다.');
      navigate(paths.login, { replace: true });
    } catch (error) {
      toast.error('회원 탈퇴에 실패했습니다.');
    }
  };

  const menuItems = [
    { id: 'profile', label: '프로필 관리', icon: User },
    { id: 'bookings', label: '나의 예매 내역', icon: Calendar },
    { id: 'notifications', label: '알림 설정', icon: Bell },
    { id: 'payment', label: '결제 수단', icon: CreditCard },
  ];

  const [bookings, setBookings] = useState([]);
  const [payments, setPayments] = useState([]);
  const [isLoadingBookings, setIsLoadingBookings] = useState(false);
  const [cancelModalOpen, setCancelModalOpen] = useState(false);
  const [selectedBooking, setSelectedBooking] = useState(null);
  const [isCanceling, setIsCanceling] = useState(false);

  const formatBookingDate = (dateString) => {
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

  const loadBookings = async () => {
    setIsLoadingBookings(true);
    try {
      const [reservationsRes, paymentsRes] = await Promise.allSettled([
        getMyReservations({ type: 'ALL', size: 100 }),
        getMyPayments(),
      ]);

      console.log('Reservations response:', reservationsRes);
      console.log('Payments response:', paymentsRes);

      const reservations = reservationsRes.status === 'fulfilled' ? reservationsRes.value : null;
      const paymentsData = paymentsRes.status === 'fulfilled' ? paymentsRes.value : [];

      if (paymentsRes.status === 'rejected') {
        console.error('Failed to load payments:', paymentsRes.reason);
      }

      setPayments(paymentsData || []);

      const reservationsList = reservations?.content || [];
      const mappedBookings = reservationsList.map(r => ({
        id: r.reservationId,
        ticketId: r.ticketId,
        performanceId: r.performanceId,
        performanceOptionId: r.performanceOptionId,
        title: r.performanceTitle || '공연 정보 없음',
        date: formatBookingDate(r.performanceStartAt),
        venue: r.venueName || '공연장 정보 없음',
        seats: r.seatLabel || '',
        bookingNumber: r.reservationNo || '',
        price: r.price || 0,
        status: r.reservationStatus || 'ISSUED',
        seatType: r.seatType,
      }));

      setBookings(mappedBookings);
    } catch (error) {
      console.error('Failed to load bookings:', error);
      toast.error('예매 내역을 불러오지 못했습니다.');
    } finally {
      setIsLoadingBookings(false);
    }
  };

  useEffect(() => {
    if (activeSection === 'bookings') {
      loadBookings();
    }
  }, [activeSection]);

  const handleCancelBooking = (booking) => {
    setSelectedBooking(booking);
    setCancelModalOpen(true);
  };

  const findPaymentForBooking = (booking) => {
    console.log('Finding payment for booking:', booking);
    console.log('Available payments:', payments);

    // 먼저 정확한 매칭 시도
    let payment = payments.find(p =>
      p.performanceId === booking.performanceId &&
      p.optionId === booking.performanceOptionId &&
      p.seatIds?.includes(booking.seats) &&
      p.status === 'SUCCESS'
    );

    // 정확한 매칭이 없으면 performanceId와 status만으로 매칭 시도
    if (!payment) {
      payment = payments.find(p =>
        p.performanceId === booking.performanceId &&
        p.status === 'SUCCESS'
      );
    }

    console.log('Found payment:', payment);
    return payment;
  };

  const confirmCancelBooking = async () => {
    if (!selectedBooking) return;

    const payment = findPaymentForBooking(selectedBooking);
    if (!payment) {
      console.error('Payment not found for booking:', selectedBooking);
      console.error('Available payments:', payments);
      toast.error('결제 정보를 찾을 수 없습니다. 관리자에게 문의해주세요.');
      setCancelModalOpen(false);
      setSelectedBooking(null);
      return;
    }

    setIsCanceling(true);
    try {
      await cancelPayment(payment.paymentId, '사용자 요청에 의한 예매 취소');

      setBookings(prev =>
        prev.map(b =>
          b.id === selectedBooking.id
            ? { ...b, status: 'CANCELLED' }
            : b
        )
      );

      toast.success('예매가 취소되었습니다. 환불은 3~5일 소요됩니다.');
    } catch (error) {
      console.error('Failed to cancel booking:', error);
      toast.error('예매 취소에 실패했습니다.');
    } finally {
      setIsCanceling(false);
      setCancelModalOpen(false);
      setSelectedBooking(null);
    }
  };

  const getStatusBadge = (status) => {
    switch (status) {
      case 'CANCELLED':
        return { bg: 'bg-red-100', text: 'text-red-700', label: '취소됨' };
      case 'USED':
        return { bg: 'bg-gray-100', text: 'text-gray-700', label: '사용완료' };
      case 'EXPIRED':
        return { bg: 'bg-gray-100', text: 'text-gray-500', label: '만료' };
      default:
        return { bg: 'bg-green-100', text: 'text-green-700', label: '예정' };
    }
  };

  const savedCards = [
    {
      id: 1,
      type: '신한카드',
      number: '****1234',
      expiry: '2026.12',
    },
  ];


  return (
    <Layout currentPage="profile">
      <div className="space-y-6">
        {/* Header */}
        <div>
          <h1 className="text-4xl font-bold mb-2">마이페이지</h1>
          <p className="text-muted-foreground">계정 정보 및 설정을 관리하세요</p>
        </div>

        <div className="grid grid-cols-[280px_1fr] gap-6">
          {/* Left Sidebar Menu */}
          <Card padding="sm">
            <nav className="space-y-1">
              {menuItems.map((item) => {
                const Icon = item.icon;
                return (
                  <button
                    key={item.id}
                    onClick={() => setActiveSection(item.id)}
                    className={`w-full flex items-center gap-3 px-4 py-3 rounded-lg transition-colors ${activeSection === item.id
                      ? 'bg-primary text-white'
                      : 'text-foreground hover:bg-secondary'
                      }`}
                  >
                    <Icon className="w-5 h-5" />
                    <span className="flex-1 text-left">{item.label}</span>
                    <ChevronRight className="w-4 h-4" />
                  </button>
                );
              })}

              <div className="pt-4 border-t border-border mt-4">
                <button
                  onClick={handleLogout}
                  className="w-full flex items-center gap-3 px-4 py-3 rounded-lg text-destructive hover:bg-destructive/10 transition-colors"
                >
                  <span className="flex-1 text-left">로그아웃</span>
                </button>
              </div>
            </nav>
          </Card>

          {/* Right Content Panel */}
          <div className="space-y-6">
            {/* Profile Section */}
            {activeSection === 'profile' && (
              <Card>
                <div className="flex items-center justify-between mb-6">
                  <h2 className="text-2xl font-bold">프로필 관리</h2>
                  {!isEditing ? (
                    <Button variant="outline" size="sm" onClick={() => setIsEditing(true)}>
                      <Edit2 className="w-4 h-4" />
                      편집
                    </Button>
                  ) : (
                    <Button size="sm" onClick={handleSaveProfile}>
                      <Check className="w-4 h-4" />
                      저장
                    </Button>
                  )}
                </div>

                <div className="space-y-6">
                  {/* Avatar */}
                  <div className="flex items-center gap-4">
                    <div className="w-20 h-20 rounded-full bg-gradient-to-br from-primary to-[#9BB9FF] flex items-center justify-center text-white text-2xl font-bold">
                      {profileName ? profileName[0] : '?'}
                    </div>
                    {/* {isEditing && (
                      <Button variant="outline" size="sm">
                        사진 변경
                      </Button>
                    )} */}
                  </div>

                  {/* Form */}
                  <div className="space-y-4">
                    <div>
                      <Input
                        label="닉네임"
                        value={profileName}
                        onChange={(e) => setProfileName(e.target.value)}
                        disabled={!isEditing}
                      />
                    </div>
                  </div>

                  <div className="pt-4 border-t border-border">
                    <div className="flex items-center justify-between">
                      <span className="text-sm text-muted-foreground">회원 탈퇴</span>
                      <Button variant="outline" size="sm" className="text-destructive" onClick={handleDeleteAccount}>
                        탈퇴하기
                      </Button>
                    </div>
                  </div>

                  {/* Social Connections */}
                  <div className="pt-4 border-t border-border">
                    <h3 className="font-medium mb-4">소셜 계정 연결</h3>
                    <div className="space-y-3">
                      <div className="flex items-center justify-between p-3 bg-secondary rounded-lg">
                        <div className="flex items-center gap-3">
                          <div className="w-8 h-8 bg-white rounded-full flex items-center justify-center">
                            <svg className="w-5 h-5" viewBox="0 0 24 24">
                              <path
                                fill="currentColor"
                                d="M22.56 12.25c0-.78-.07-1.53-.2-2.25H12v4.26h5.92c-.26 1.37-1.04 2.53-2.21 3.31v2.77h3.57c2.08-1.92 3.28-4.74 3.28-8.09z"
                              />
                              <path
                                fill="currentColor"
                                d="M12 23c2.97 0 5.46-.98 7.28-2.66l-3.57-2.77c-.98.66-2.23 1.06-3.71 1.06-2.86 0-5.29-1.93-6.16-4.53H2.18v2.84C3.99 20.53 7.7 23 12 23z"
                              />
                            </svg>
                          </div>
                          <span>Google</span>
                        </div>
                        <span className="text-sm text-green-600 font-medium">Connected</span>
                      </div>

                      <div className="flex items-center justify-between p-3 bg-secondary rounded-lg">
                        <div className="flex items-center gap-3">
                          <div className="w-8 h-8 bg-black rounded-full flex items-center justify-center">
                            <svg className="w-5 h-5 text-white" viewBox="0 0 24 24" fill="currentColor">
                              <path d="M12 3c-5.523 0-10 3.48-10 7.791 0 2.79 1.884 5.234 4.666 6.522l-1.192 4.364c-.045.166.045.34.209.405.061.024.128.027.191.008l5.18-1.585c.311.03.626.046.946.046 5.523 0 10-3.48 10-7.791S17.523 3 12 3z" />
                            </svg>
                          </div>
                          <span>kakao</span>
                        </div>
                        <Button variant="outline" size="sm">
                          Connect
                        </Button>
                      </div>
                    </div>
                  </div>
                </div>
              </Card>
            )}

            {/* Bookings Section */}
            {activeSection === 'bookings' && (
              <Card>
                <div className="flex items-center justify-between mb-6">
                  <h2 className="text-2xl font-bold">나의 예매 내역</h2>
                  {/* <Button variant="outline" onClick={() => navigate(paths.myTickets)}>
                    전체 보기
                  </Button> */}
                </div>

                <div className="space-y-4">
                  {isLoadingBookings ? (
                    <div className="flex justify-center py-8">
                      <RefreshCw className="w-8 h-8 animate-spin text-primary" />
                    </div>
                  ) : bookings.length > 0 ? (
                    bookings.map((booking) => {
                      const statusBadge = getStatusBadge(booking.status);
                      const isCancellable = booking.status === 'ISSUED';
                      return (
                        <div
                          key={booking.id}
                          className="p-4 border border-border rounded-xl hover:border-primary transition-colors"
                        >
                          <div className="flex items-start justify-between mb-3">
                            <div>
                              <h3 className="font-bold text-lg">{booking.title}</h3>
                              <p className="text-xs text-muted-foreground">예매번호: {booking.bookingNumber}</p>
                            </div>
                            <span className={`px-3 py-1 ${statusBadge.bg} ${statusBadge.text} rounded-full text-xs font-medium`}>
                              {statusBadge.label}
                            </span>
                          </div>
                          <div className="space-y-2">
                            <div className="flex items-center gap-2 text-sm text-muted-foreground">
                              <Calendar className="w-4 h-4" />
                              <span>{booking.date}</span>
                            </div>
                            <div className="flex items-center gap-2 text-sm text-muted-foreground">
                              <MapPin className="w-4 h-4" />
                              <span>{booking.venue}</span>
                            </div>
                            <div className="text-sm">
                              <span className="text-muted-foreground">좌석: </span>
                              <span className="font-medium">{booking.seats}</span>
                            </div>
                            <div className="text-sm">
                              <span className="text-muted-foreground">결제금액: </span>
                              <span className="font-medium">{booking.price.toLocaleString()}원</span>
                            </div>
                          </div>
                          {isCancellable && (
                            <div className="flex justify-end mt-4 pt-3 border-t border-border">
                              <button
                                onClick={() => handleCancelBooking(booking)}
                                className="px-4 py-2 text-sm font-medium text-destructive border border-destructive rounded-full hover:bg-destructive/10 transition-colors"
                              >
                                예매 취소
                              </button>
                            </div>
                          )}
                        </div>
                      );
                    })
                  ) : (
                    <div className="text-center py-8 text-muted-foreground">
                      예매 내역이 없습니다.
                    </div>
                  )}
                </div>
              </Card>
            )}

            {/* Notifications Section */}
            {activeSection === 'notifications' && (
              <Card>
                <h2 className="text-2xl font-bold mb-6">알림 설정</h2>

                <div className="space-y-6">
                  <div className="flex items-center justify-between p-4 bg-secondary rounded-xl">
                    <div className="flex-1">
                      <p className="font-medium mb-1">이메일 알림</p>
                      <p className="text-sm text-muted-foreground">
                        예매 확인, 공연 안내 등의 알림을 이메일로 받습니다(준비 중)
                      </p>
                    </div>
                    <label className="relative inline-flex items-center cursor-pointer">
                      <input
                        type="checkbox"
                        checked={emailNotifications}
                        onChange={(e) => setEmailNotifications(e.target.checked)}
                        className="sr-only peer"
                      />
                      <div className="w-11 h-6 bg-muted rounded-full peer peer-checked:bg-primary transition-colors">
                        <div
                          className={`absolute top-0.5 left-0.5 w-5 h-5 bg-white rounded-full transition-transform ${emailNotifications ? 'translate-x-5' : ''
                            }`}
                        />
                      </div>
                    </label>
                  </div>

                  <div className="flex items-center justify-between p-4 bg-secondary rounded-xl">
                    <div className="flex-1">
                      <p className="font-medium mb-1">카카오톡 알림</p>
                      <p className="text-sm text-muted-foreground">
                        중요한 공지사항을 카카오톡으로 받습니다 (준비 중)
                      </p>
                    </div>
                    <label className="relative inline-flex items-center cursor-pointer">
                      <input
                        type="checkbox"
                        checked={kakaoNotifications}
                        onChange={(e) => setKakaoNotifications(e.target.checked)}
                        disabled
                        className="sr-only peer"
                      />
                      <div className="w-11 h-6 bg-muted rounded-full peer peer-checked:bg-primary transition-colors opacity-50">
                        <div
                          className={`absolute top-0.5 left-0.5 w-5 h-5 bg-white rounded-full transition-transform ${kakaoNotifications ? 'translate-x-5' : ''
                            }`}
                        />
                      </div>
                    </label>
                  </div>

                  <div className="pt-4 border-t border-border">
                    <h3 className="font-medium mb-4">알림 카테고리</h3>
                    <div className="space-y-3">
                      {[
                        '예매 확인 및 티켓 발송',
                        '공연 일정 변경 안내',
                        '교환 요청 알림',
                        '프로모션 및 이벤트',
                      ].map((category) => (
                        <label key={category} className="flex items-center gap-3 cursor-pointer">
                          <input
                            type="checkbox"
                            defaultChecked
                            className="w-4 h-4 rounded border-border accent-primary"
                          />
                          <span className="text-sm">{category}</span>
                        </label>
                      ))}
                    </div>
                  </div>
                </div>
              </Card>
            )}

            {/* Payment Section */}
            {activeSection === 'payment' && (
              <Card>
                <div className="flex items-center justify-between mb-6">
                  <h2 className="text-2xl font-bold">결제 수단</h2>
                  <Button variant="outline" size="sm">
                    <CreditCard className="w-4 h-4" />
                    카드 추가
                  </Button>
                </div>

                <div className="space-y-4">
                  {savedCards.map((card) => (
                    <div
                      key={card.id}
                      className="p-4 border-2 border-primary bg-accent rounded-xl"
                    >
                      <div className="flex items-center justify-between mb-3">
                        <div className="flex items-center gap-3">
                          <div className="w-10 h-10 bg-primary rounded-lg flex items-center justify-center">
                            <CreditCard className="w-5 h-5 text-white" />
                          </div>
                          <div>
                            <p className="font-medium">{card.type}</p>
                            <p className="text-sm text-muted-foreground">{card.number}</p>
                          </div>
                        </div>
                        <span className="px-3 py-1 bg-primary text-white rounded-full text-xs font-medium">
                          기본
                        </span>
                      </div>
                      <div className="flex items-center justify-between pt-3 border-t border-border">
                        <span className="text-sm text-muted-foreground">
                          유효기간: {card.expiry}
                        </span>
                        <div className="flex gap-2">
                          <Button variant="ghost" size="sm">
                            수정
                          </Button>
                          <Button variant="ghost" size="sm" className="text-destructive">
                            삭제
                          </Button>
                        </div>
                      </div>
                    </div>
                  ))}

                  <div className="bg-secondary rounded-xl p-4 text-center text-sm text-muted-foreground">
                    <p>
                      저장된 카드 정보는 안전하게 암호화되어 보관됩니다.
                      <br />
                      PCI DSS 인증을 받은 결제 시스템을 사용합니다.
                    </p>
                  </div>
                </div>
              </Card>
            )}
          </div>
        </div>
      </div>

      {/* Cancel Booking Modal */}
      {
        cancelModalOpen && selectedBooking && (
          <>
            <div
              className="fixed inset-0 bg-black/50 z-40"
              onClick={() => setCancelModalOpen(false)}
            />
            <div className="fixed inset-0 flex items-center justify-center z-50 p-4">
              <div className="bg-white rounded-2xl shadow-xl max-w-md w-full p-6">
                <div className="flex items-center justify-between mb-4">
                  <h3 className="text-xl font-bold">예매 취소</h3>
                  <button
                    onClick={() => setCancelModalOpen(false)}
                    className="p-1 rounded-lg hover:bg-secondary transition-colors"
                  >
                    <X className="w-5 h-5" />
                  </button>
                </div>

                <div className="space-y-4">
                  <p className="text-muted-foreground">
                    다음 예매를 취소하시겠습니까?
                  </p>

                  <div className="p-4 bg-secondary rounded-xl">
                    <h4 className="font-bold mb-2">{selectedBooking.title}</h4>
                    <div className="space-y-1 text-sm text-muted-foreground">
                      <p>예매번호: {selectedBooking.bookingNumber}</p>
                      <p>일시: {selectedBooking.date}</p>
                      <p>좌석: {selectedBooking.seats}</p>
                      <p className="font-medium text-foreground">
                        환불 금액: {selectedBooking.price.toLocaleString()}
                      </p>
                    </div>
                  </div>

                  <div className="p-3 bg-destructive/10 rounded-lg text-sm text-destructive">
                    <p>예매 취소 후에는 복구가 불가능합니다.</p>
                    <p>환불은 결제수단에 따라 3~5일 소요됩니다.</p>
                  </div>

                  <div className="flex gap-3 pt-2">
                    <Button
                      variant="outline"
                      className="flex-1"
                      onClick={() => setCancelModalOpen(false)}
                      disabled={isCanceling}
                    >
                      돌아가기
                    </Button>
                    <Button
                      className="flex-1 bg-destructive hover:bg-destructive/90"
                      onClick={confirmCancelBooking}
                      disabled={isCanceling}
                    >
                      {isCanceling ? (
                        <>
                          <RefreshCw className="w-4 h-4 animate-spin mr-2" />
                          취소 중...
                        </>
                      ) : (
                        '예매 취소'
                      )}
                    </Button>
                  </div>
                </div>
              </div>
            </div>
          </>
        )
      }
    </Layout >
  );
}







