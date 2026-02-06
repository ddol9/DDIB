import { useState, useEffect } from 'react';
import { toast } from 'sonner';
import { RefreshCw, Calendar, MapPin, X } from 'lucide-react';
import { Card } from '@/shared/ui/Card';
import { Button } from '@/shared/ui/Button';
import { getMyReservations } from '@/domains/common/api/ticket.api';
import { getMyPayments, cancelPayment } from '@/domains/performance/api/payment.api';

export function MyReservations() {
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

    const loadBookings = async () => {
        setIsLoadingBookings(true);
        try {
            const [reservationsRes, paymentsRes] = await Promise.allSettled([
                getMyReservations({ type: 'ALL', size: 100 }),
                getMyPayments(),
            ]);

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
                seats: r.seatPos || '',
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
        loadBookings();
    }, []);

    const handleCancelBooking = (booking) => {
        setSelectedBooking(booking);
        setCancelModalOpen(true);
    };

    const findPaymentForBooking = (booking) => {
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

        return payment;
    };

    const confirmCancelBooking = async () => {
        if (!selectedBooking) return;

        const payment = findPaymentForBooking(selectedBooking);
        if (!payment) {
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

    return (
        <>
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

            {/* Cancel Booking Modal */}
            {cancelModalOpen && selectedBooking && (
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
            )}
        </>
    );
}
