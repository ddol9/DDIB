import { useState } from 'react';
import { useNavigate, useLocation } from 'react-router-dom';
import { paths } from '@/app/router/paths';
import { Layout } from '@/domains/common/components/Layout';
import { Card } from '@/shared/ui/Card';
import { Button } from '@/shared/ui/Button';
import { Input } from '@/shared/ui/Input';
import { CreditCard, Lock, Calendar, MapPin } from 'lucide-react';

export function PaymentPage() {
  const navigate = useNavigate();
  const location = useLocation();
  const ticket = location.state;
  const [paymentMethod, setPaymentMethod] = useState('card');
  const [savePayment, setSavePayment] = useState(false);
  const [cardNumber, setCardNumber] = useState('');
  const [expiryDate, setExpiryDate] = useState('');
  const [cvv, setCvv] = useState('');
  const [cardholderName, setCardholderName] = useState('');

  const selectedSeats = ticket?.selectedSeats || [];
  const totalPrice = ticket?.totalPrice || 0;

  const handlePayment = (e) => {
    e.preventDefault();
    // Mock payment - navigate to success page
    setTimeout(() => {
      navigate(paths.paymentSuccess, { state: ticket });
    }, 1500);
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
                  <form onSubmit={handlePayment} className="space-y-4 pt-4">
                    <Input
                      label="카드 번호"
                      placeholder="1234 5678 9012 3456"
                      value={cardNumber}
                      onChange={(e) => setCardNumber(e.target.value)}
                      required
                      maxLength={19}
                    />

                    <div className="grid grid-cols-2 gap-4">
                      <Input
                        label="유효기간"
                        placeholder="MM/YY"
                        value={expiryDate}
                        onChange={(e) => setExpiryDate(e.target.value)}
                        required
                        maxLength={5}
                      />
                      <Input
                        label="CVV"
                        placeholder="123"
                        type="password"
                        value={cvv}
                        onChange={(e) => setCvv(e.target.value)}
                        required
                        maxLength={3}
                      />
                    </div>

                    <Input
                      label="카드 소유자 이름"
                      placeholder="홍길동"
                      value={cardholderName}
                      onChange={(e) => setCardholderName(e.target.value)}
                      required
                    />

                    <label className="flex items-center gap-2 cursor-pointer">
                      <input
                        type="checkbox"
                        checked={savePayment}
                        onChange={(e) => setSavePayment(e.target.checked)}
                        className="w-4 h-4 rounded border-border accent-primary"
                      />
                      <span className="text-sm">결제 수단을 저장합니다(다음 결제에 사용)</span>
                    </label>
                  </form>
                )}

                {paymentMethod === 'stored' && (
                  <div className="pt-4 space-y-3">
                    <button className="w-full p-4 border-2 border-primary bg-accent rounded-xl text-left hover:bg-accent/70 transition-colors">
                      <div className="flex items-center justify-between">
                        <div className="flex items-center gap-3">
                          <CreditCard className="w-5 h-5 text-primary" />
                          <div>
                            <p className="font-medium">국민카드 ****1234</p>
                            <p className="text-sm text-muted-foreground">2026년 12월 만료</p>
                          </div>
                        </div>
                        <div className="w-4 h-4 rounded-full border-2 border-primary bg-primary" />
                      </div>
                    </button>
                    <p className="text-xs text-muted-foreground text-center">
                      저장된 카드로 빠르게 결제할 수 있습니다.
                    </p>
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
                >
                  <Lock className="w-4 h-4" />
                  {totalPrice.toLocaleString()}원 결제하기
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
          </div>
        </div>
      </div>
    </Layout>
  );
}