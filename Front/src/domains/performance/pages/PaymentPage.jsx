import { useState, useMemo } from 'react';
import { useLocation } from 'react-router-dom';
import { paths } from '@/app/router/paths';
import { Layout } from '@/domains/common/components/Layout';
import { Card } from '@/shared/ui/Card';
import { Button } from '@/shared/ui/Button';
import { CreditCard, Lock, Calendar, MapPin } from 'lucide-react';
import { preparePayment } from '@/domains/performance/api/payment.api';
import { getStorageItem, setStorageItem } from '@/shared/storage/localStorage';

export function PaymentPage() {
  const location = useLocation();
  const storedContext = useMemo(() => {
    const raw = getStorageItem('payment_context');
    if (!raw) {
      return null;
    }
    try {
      return JSON.parse(raw);
    } catch (e) {
      return null;
    }
  }, []);
  const ticket = location.state || storedContext;
  const [paymentMethod, setPaymentMethod] = useState('card');
  const [isPaying, setIsPaying] = useState(false);
  const [error, setError] = useState('');

  const selectedSeats = ticket?.selectedSeats || [];
  const totalPrice = ticket?.totalPrice || 0;
  const performanceId = ticket?.performanceId;
  const optionId = ticket?.optionId;
  const queueToken = ticket?.queueToken || getStorageItem('queue_token');

  const seatIds = useMemo(
    () => selectedSeats.map((seat) => String(seat.id)),
    [selectedSeats]
  );

  const successUrl = `${window.location.origin}${paths.paymentSuccess}`;
  const failUrl = `${window.location.origin}${paths.paymentFail}`;

  const loadTossSdk = () => new Promise((resolve, reject) => {
    if (window.TossPayments) {
      resolve(window.TossPayments);
      return;
    }
    const script = document.createElement('script');
    script.src = 'https://js.tosspayments.com/v2/standard';
    script.async = true;
    script.onload = () => resolve(window.TossPayments);
    script.onerror = () => reject(new Error('토스페이먼츠 SDK 로드에 실패했습니다.'));
    document.head.appendChild(script);
  });

  const handlePayment = async () => {
    if (!performanceId || !optionId) {
      setError('공연 정보가 없습니다. 다시 시도해주세요.');
      return;
    }
    if (!queueToken) {
      setError('결제 토큰이 없습니다. 다시 예매를 진행해주세요.');
      return;
    }
    if (seatIds.length === 0) {
      setError('선택한 좌석이 없습니다.');
      return;
    }

    setError('');
    setIsPaying(true);

    try {
      const payload = {
        tokenId: queueToken,
        performanceId,
        optionId,
        amount: totalPrice,
        seatIds,
      };
      const response = await preparePayment(payload);
      const clientKey = import.meta.env.VITE_TOSS_CLIENT_KEY;
      if (!clientKey) {
        throw new Error('결제 환경설정이 필요합니다. 관리자에게 문의해주세요.');
      }

      setStorageItem('payment_context', JSON.stringify({
        ...ticket,
        selectedSeats,
        totalPrice,
      }));

      const TossPayments = await loadTossSdk();
      const tossPayments = TossPayments(clientKey);
      const payment = tossPayments.payment({ customerKey: response.customerKey });

      await payment.requestPayment({
        method: 'CARD',
        amount: { value: response.amount, currency: response.currency || 'KRW' },
        orderId: response.orderId,
        orderName: response.orderName,
        successUrl,
        failUrl,
      });
    } catch (err) {
      setError(err?.message || '결제를 진행할 수 없습니다.');
      setIsPaying(false);
    }
  };

  return (
    <Layout currentPage="performances">
      <div className="max-w-5xl mx-auto space-y-6">
        <div>
          <h1 className="text-3xl font-bold mb-2">결제</h1>
          <p className="text-muted-foreground">선택한 좌석 정보를 확인하고 결제를 진행하세요.</p>
        </div>

        <div className="grid grid-cols-[1fr_400px] gap-6">
          {/* Left - Payment Form */}
          <div className="space-y-6">
            {/* Performance Info */}
            <Card>
              <h3 className="font-bold text-lg mb-4">공연 정보</h3>
              <div className="space-y-3">
                <div>
                  <p className="text-sm text-muted-foreground mb-1">공연명</p>
                  <p className="font-medium">{ticket?.title || '공연명'}</p>
                </div>
                <div className="flex gap-4">
                  <div className="flex-1">
                    <p className="text-sm text-muted-foreground mb-1">공연 일시</p>
                    <div className="flex items-center gap-2">
                      <Calendar className="w-4 h-4 text-muted-foreground" />
                      <p className="text-sm">{ticket?.dateRange || '2024.02.15 14:00'}</p>
                    </div>
                  </div>
                  <div className="flex-1">
                    <p className="text-sm text-muted-foreground mb-1">공연 장소</p>
                    <div className="flex items-center gap-2">
                      <MapPin className="w-4 h-4 text-muted-foreground" />
                      <p className="text-sm">{ticket?.venue || '서울 예술의전당 콘서트홀'}</p>
                    </div>
                  </div>
                </div>
                <div>
                  <p className="text-sm text-muted-foreground mb-2">선택한 좌석</p>
                  <div className="flex flex-wrap gap-2">
                    {selectedSeats.map((seat) => (
                      <span
                        key={seat.id}
                        className="px-3 py-1 bg-accent text-primary rounded-full text-sm font-medium"
                      >
                        {seat.zone} {seat.row}{seat.number}
                      </span>
                    ))}
                  </div>
                </div>
              </div>
            </Card>

            {/* Payment Method */}
            <Card>
              <h3 className="font-bold text-lg mb-4">결제 방법</h3>

              <div className="space-y-4">
                <div className="flex gap-3">
                  <button
                    onClick={() => setPaymentMethod('card')}
                    className={`flex-1 p-4 rounded-xl border-2 transition-all ${
                      paymentMethod === 'card'
                        ? 'border-primary bg-accent'
                        : 'border-border hover:border-muted'
                    }`}
                  >
                    <CreditCard className={`w-6 h-6 mx-auto mb-2 ${paymentMethod === 'card' ? 'text-primary' : 'text-muted-foreground'}`} />
                    <p className="font-medium">신용/체크카드</p>
                  </button>

                  <button
                    onClick={() => setPaymentMethod('stored')}
                    className={`flex-1 p-4 rounded-xl border-2 transition-all ${
                      paymentMethod === 'stored'
                        ? 'border-primary bg-accent'
                        : 'border-border hover:border-muted'
                    }`}
                  >
                    <Lock className={`w-6 h-6 mx-auto mb-2 ${paymentMethod === 'stored' ? 'text-primary' : 'text-muted-foreground'}`} />
                    <p className="font-medium">저장된 카드</p>
                  </button>
                </div>

                {paymentMethod === 'card' && (
                  <div className="pt-4 space-y-3 text-sm text-muted-foreground">
                    <p>카드 정보는 토스페이먼츠 결제창에서 안전하게 입력합니다.</p>
                    <p>결제창으로 이동 후 결제를 완료해 주세요.</p>
                  </div>
                )}

                {paymentMethod === 'stored' && (
                  <div className="pt-4 space-y-3 text-sm text-muted-foreground">
                    <p>저장된 결제수단 기능은 추후 제공 예정입니다.</p>
                  </div>
                )}
              </div>
            </Card>
          </div>

          {/* Right - Order Summary */}
          <div className="space-y-4">
            <Card className="sticky top-6">
              <h3 className="font-bold text-lg mb-4">주문 요약</h3>

              <div className="space-y-3 pb-4 border-b border-border">
                {selectedSeats.map((seat) => (
                  <div key={seat.id} className="flex justify-between text-sm">
                    <span className="text-muted-foreground">
                      {seat.zone} {seat.row}{seat.number}
                    </span>
                    <span className="font-medium">{seat.price.toLocaleString()}원</span>
                  </div>
                ))}
              </div>

              <div className="space-y-2 py-4 border-b border-border">
                <div className="flex justify-between text-sm">
                  <span className="text-muted-foreground">선택 좌석 수</span>
                  <span>{selectedSeats.length}매</span>
                </div>
                <div className="flex justify-between text-sm">
                  <span className="text-muted-foreground">수수료</span>
                  <span>0원</span>
                </div>
              </div>

              <div className="pt-4 pb-6">
                <div className="flex justify-between items-end mb-4">
                  <span className="font-medium">총 결제 금액</span>
                  <span className="text-3xl font-bold text-primary">
                    {totalPrice.toLocaleString()}원
                  </span>
                </div>

                <Button
                  className="w-full"
                  onClick={handlePayment}
                  disabled={isPaying}
                >
                  <Lock className="w-4 h-4" />
                  {isPaying ? '결제창을 준비 중...' : `${totalPrice.toLocaleString()}원 결제하기`}
                </Button>
              </div>

              <div className="pt-4 border-t border-border">
                <div className="flex items-start gap-2 text-xs text-muted-foreground">
                  <Lock className="w-3 h-3 mt-0.5 flex-shrink-0" />
                  <p>
                    결제 정보는 암호화되어 안전하게 처리됩니다. 결제 완료 후에는 예매 내역에서 티켓을 확인할 수 있습니다.
                  </p>
                </div>
              </div>
            </Card>
            {error && (
              <Card className="border-destructive/30 bg-destructive/5">
                <p className="text-sm text-destructive">{error}</p>
              </Card>
            )}
          </div>
        </div>
      </div>
    </Layout>
  );
}
