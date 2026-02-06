import { useEffect, useMemo, useState } from 'react';
import { Layout } from '@/domains/common/components/Layout';
import { Card } from '@/shared/ui/Card';
import { Button } from '@/shared/ui/Button';
import { CheckCircle, Download, Share2, Ticket } from 'lucide-react';
import { useNavigate, useLocation, useSearchParams } from 'react-router-dom';
import { paths } from '@/app/router/paths';
import { confirmPayment, getPaymentStatus } from '@/domains/performance/api/payment.api';
import { getStorageItem, removeStorageItem } from '@/shared/storage/localStorage';
import { ImageWithFallback } from '@/shared/ui/ImageWithFallback';

export function PaymentSuccessPage() {
  const navigate = useNavigate();
  const location = useLocation();
  const [searchParams] = useSearchParams();
  const [status, setStatus] = useState('loading');
  const [error, setError] = useState('');
  const [paymentData, setPaymentData] = useState(null);
  const paymentKey = searchParams.get('paymentKey');
  const orderId = searchParams.get('orderId');
  const amountParam = searchParams.get('amount');
  const amount = amountParam ? Number(amountParam) : null;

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
  const selectedSeats = ticket?.selectedSeats || [];
  const totalPrice = paymentData?.amount ?? ticket?.totalPrice ?? 0;
  const bookingNumber = paymentData?.reservationNo
    || paymentData?.bookingNumber
    || paymentData?.orderId
    || orderId
    || '결제 확인 중';
  const paymentNumber = paymentData?.paymentId
    || paymentData?.paymentKey
    || paymentKey
    || '결제 확인 중';

  const formatDateTime = (value) => {
    if (!value) return '';
    const parsed = new Date(value);
    if (Number.isNaN(parsed.getTime())) {
      return String(value);
    }
    return parsed.toLocaleString('ko-KR');
  };

  const performanceTitle = paymentData?.performanceTitle
    || paymentData?.performanceName
    || ticket?.title
    || '공연명';
  const performanceImage = paymentData?.performanceImg
    || paymentData?.performanceImage
    || paymentData?.image
    || ticket?.image
    || 'https://images.unsplash.com/photo-1767468889316-a0739e14297b?crop=entropy&cs=tinysrgb&fit=max&fm=jpg&ixid=M3w3Nzg4Nzd8MHwxfHxtdXNpY2FsJTIwdGhlYXRlciUyMHN0YWdlfGVufDF8fHx8MTc2ODM1MTAyOHww&ixlib=rb-4.1.0&q=80&w=1080';
  const performanceVenue = paymentData?.venueName
    || paymentData?.venue
    || ticket?.venue
    || '장소 미정';
  const performanceDate = formatDateTime(
    paymentData?.performanceStartAt
      || ticket?.date
      || ticket?.dateRange
  ) || '일시 미정';

  useEffect(() => {
    const confirm = async () => {
      if (!paymentKey || !orderId || !amount) {
        setStatus('error');
        setError('결제 승인 정보가 누락되었습니다.');
        return;
      }
      try {
        await confirmPayment({
          paymentKey,
          orderId,
          amount,
        });
        const statusResponse = await getPaymentStatus(orderId);
        setPaymentData(statusResponse);
        removeStorageItem('payment_context');
        setStatus('success');
      } catch (err) {
        setStatus('error');
        setError('결제 승인에 실패했습니다. 고객센터로 문의해주세요.');
      }
    };

    confirm();
  }, [paymentKey, orderId, amount]);

  const normalizeSeatLabel = (label) => {
    const text = String(label || '').trim();
    if (!text) return '';
    if (text.includes('-')) return text;
    const match = text.match(/^(.+?)[\s-]*([0-9]+)$/);
    if (match) {
      const typeText = match[1].trim();
      const numberText = match[2].trim();
      if (typeText && numberText) {
        return `${typeText} - ${numberText}`;
      }
    }
    return text;
  };

  const formatSeatDisplay = (seatType, seatNumber, fallbackLabel) => {
    const typeText = seatType ? String(seatType).trim() : '';
    const numberText = seatNumber !== null && seatNumber !== undefined ? String(seatNumber).trim() : '';
    if (typeText && numberText) {
      return `${typeText} - ${numberText}`;
    }
    if (fallbackLabel) {
      return normalizeSeatLabel(fallbackLabel);
    }
    if (typeText) return typeText;
    if (numberText) return numberText;
    return '';
  };

  const seatLabels = useMemo(() => {
    if (selectedSeats.length > 0) {
      return selectedSeats.map((seat) => ({
        key: seat.id,
        label: formatSeatDisplay(
          seat.zone || seat.seatType,
          seat.number || seat.seatNumber,
          seat.seatLabel || seat.label
        ),
      }));
    }
    if (Array.isArray(paymentData?.seatLabels)) {
      return paymentData.seatLabels.map((label, index) => ({
        key: `${label}-${index}`,
        label: normalizeSeatLabel(label),
      }));
    }
    if (Array.isArray(paymentData?.seatTypes) && Array.isArray(paymentData?.seatNumbers)) {
      return paymentData.seatTypes.map((seatType, index) => ({
        key: `${seatType}-${paymentData.seatNumbers[index]}-${index}`,
        label: formatSeatDisplay(seatType, paymentData.seatNumbers[index]),
      }));
    }
    if (paymentData?.seatLabel) {
      const labels = String(paymentData.seatLabel)
        .split(',')
        .map((label) => label.trim())
        .filter(Boolean);
      if (labels.length > 0) {
        return labels.map((label, index) => ({
          key: `${label}-${index}`,
          label: normalizeSeatLabel(label),
        }));
      }
      return [{ key: 'seat-label', label: normalizeSeatLabel(paymentData.seatLabel) }];
    }
    if (Array.isArray(paymentData?.seatIds)) {
      return paymentData.seatIds.map((seatId, index) => ({
        key: `${seatId}-${index}`,
        label: formatSeatDisplay('좌석', seatId),
      }));
    }
    return [];
  }, [selectedSeats, paymentData]);

  if (status === 'loading') {
    return (
      <Layout currentPage="performances">
        <div className="max-w-2xl mx-auto space-y-6">
          <Card className="text-center" padding="lg">
            <p className="text-lg font-medium">결제 승인 중입니다...</p>
            <p className="text-sm text-muted-foreground mt-2">잠시만 기다려 주세요.</p>
          </Card>
        </div>
      </Layout>
    );
  }

  if (status === 'error') {
    return (
      <Layout currentPage="performances">
        <div className="max-w-2xl mx-auto space-y-6">
          <Card className="text-center" padding="lg">
            <p className="text-lg font-medium text-destructive">결제 승인 실패</p>
            <p className="text-sm text-muted-foreground mt-2">{error}</p>
          </Card>
          <div className="flex gap-3">
            <Button
              variant="outline"
              className="flex-1"
              onClick={() => navigate(paths.performances)}
            >
              공연 목록으로
            </Button>
            <Button
              className="flex-1"
              onClick={() => navigate(paths.payment)}
            >
              결제 다시 시도
            </Button>
          </div>
        </div>
      </Layout>
    );
  }

  return (
    <Layout currentPage="performances">
      <div className="max-w-2xl mx-auto space-y-6">
        {/* Success Message */}
        <Card className="text-center" padding="lg">
          <div className="space-y-6">
            {/* Success Icon */}
            <div className="flex justify-center">
              <div className="relative">
                <div className="absolute inset-0 bg-green-500/20 blur-2xl rounded-full animate-pulse" />
                <CheckCircle className="w-24 h-24 text-green-500 relative" />
              </div>
            </div>

            <div>
              <h1 className="text-4xl font-bold mb-3">예매가 완료되었습니다</h1>
              <p className="text-lg text-muted-foreground">
                모바일 티켓이 발급되었습니다. 마이페이지에서 언제든 확인할 수 있습니다.
              </p>
            </div>
          </div>
        </Card>

        {/* Ticket Preview */}
        <Card>
          <div className="space-y-6">
            <div className="flex items-center justify-between pb-4 border-b border-border">
              <h3 className="text-xl font-bold">모바일 티켓</h3>
              {/* <div className="flex gap-2">
                <Button variant="outline" size="sm">
                  <Download className="w-4 h-4" />
                  다운로드
                </Button>
                <Button variant="outline" size="sm">
                  <Share2 className="w-4 h-4" />
                  공유하기
                </Button>
              </div> */}
            </div>

            <div className="flex items-stretch gap-4 text-left">
              <div className="w-32 self-stretch">
                <ImageWithFallback
                  src={performanceImage}
                  alt={`${performanceTitle} 포스터`}
                  className="w-32 h-full rounded-lg object-cover"
                />
              </div>
              <div className="flex-1 space-y-3">
                <div>
                  <p className="text-sm text-muted-foreground mb-1">공연명</p>
                  <p className="font-bold text-lg">{performanceTitle}</p>
                </div>
                <div className="grid grid-cols-2 gap-4">
                  <div>
                    <p className="text-sm text-muted-foreground mb-1">공연 일시</p>
                    <p className="text-sm">{performanceDate}</p>
                  </div>
                  <div>
                    <p className="text-sm text-muted-foreground mb-1">공연 장소</p>
                    <p className="text-sm">{performanceVenue}</p>
                  </div>
                </div>
                <div>
                  <p className="text-sm text-muted-foreground mb-2">좌석</p>
                  <div className="flex flex-wrap gap-2">
                    {seatLabels.map((seat) => (
                      <span
                        key={seat.key}
                        className="px-3 py-1 bg-primary text-white rounded-full text-sm font-medium"
                      >
                        {seat.label}
                      </span>
                    ))}
                  </div>
                </div>
              </div>
            </div>

            {/* Payment Info */}
            <div className="pt-4 border-t border-border space-y-2">
              <div className="flex justify-between text-sm">
                <span className="text-muted-foreground">결제 금액</span>
                <span className="font-bold">{totalPrice.toLocaleString()}원</span>
              </div>
              <div className="flex justify-between text-sm">
                <span className="text-muted-foreground">결제 수단</span>
                <span>카드 결제</span>
              </div>
              <div className="flex justify-between text-sm">
                <span className="text-muted-foreground">결제 일시</span>
                <span>{paymentData?.approvedAt ? formatDateTime(paymentData.approvedAt) : new Date().toLocaleString('ko-KR')}</span>
              </div>
            </div>
          </div>
        </Card>

        {/* Notice */}
        <Card className="bg-accent/30 border-primary/20">
          <h4 className="font-bold mb-3">유의사항</h4>
          <ul className="space-y-2 text-sm text-muted-foreground">
            <li className="flex items-start gap-2">
              <span className="text-primary">•</span>
              <span>예매 번호는 분실 방지를 위해 캡처해 두세요.</span>
            </li>
            <li className="flex items-start gap-2">
              <span className="text-primary">•</span>
              <span>마이페이지에서 예매 내역과 티켓을 확인할 수 있습니다.</span>
            </li>
            <li className="flex items-start gap-2">
              <span className="text-primary">•</span>
              <span>공연 시작 2시간 전부터 취소/변경이 제한될 수 있습니다.</span>
            </li>
          </ul>
        </Card>

        {/* Action Buttons */}
        <div className="flex gap-3">
          <Button
            variant="outline"
            className="flex-1"
            onClick={() => navigate(paths.myTickets)}
          >
            <Ticket className="w-5 h-5" />
            나의 예매 보기
          </Button>
          <Button
            className="flex-1"
            onClick={() => navigate(paths.performances)}
          >
            공연 더 보기
          </Button>
        </div>
      </div>
    </Layout>
  );
}
