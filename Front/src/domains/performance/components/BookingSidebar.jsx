import { useEffect, useMemo, useState } from 'react';
import { DayPicker } from 'react-day-picker';
import { ko } from 'date-fns/locale';
import { format, isAfter, isBefore, startOfDay } from 'date-fns';
import { ChevronLeft, ChevronRight } from 'lucide-react';
import { Card } from '@/shared/ui/Card';
import { Button } from '@/shared/ui/Button';
import 'react-day-picker/dist/style.css';

const css = `
  .rdp {
    --rdp-cell-size: 36px;
    --rdp-caption-font-size: 0.875rem;
    --rdp-accent-color: #0000ff;
    --rdp-background-color: #e6e6ff;
    margin: 0;
    font-size: 0.875rem;
  }
  .rdp-button:hover:not([disabled]):not(.rdp-day_selected) {
    background-color: #f3f4f6;
  }
  .rdp-day_selected {
    background-color: #2563eb !important;
    color: white;
  }
  .rdp-day_selected:hover {
    background-color: #1d4ed8 !important;
  }
  .rdp-day_available:not(.rdp-day_selected):not([disabled]) {
    background-color: #eef2ff;
    color: #1d4ed8;
    font-weight: 600;
  }
  .rdp-head_cell {
    font-size: 0.75rem;
    font-weight: 500;
    color: #6b7280;
  }
  .rdp-nav_button {
    width: 24px;
    height: 24px;
  }
`;

export function BookingSidebar({
  onBooking,
  ticketStatus,
  options = [],
  bookingStartAt,
  serverTime,
  startDate,
  endDate,
  isAuthenticated = false,
  isAuthChecked = false,
}) {
  const [selectedDate, setSelectedDate] = useState();
  const [selectedTime, setSelectedTime] = useState(null);
  const [selectedOptionId, setSelectedOptionId] = useState(null);
  const [bookingCountdown, setBookingCountdown] = useState(null);

  const normalizedOptions = Array.isArray(options) ? options : [];

  const availableDateKeys = useMemo(() => {
    const keys = new Set();
    normalizedOptions.forEach((option) => {
      const dateValue = option?.startDate;
      if (dateValue instanceof Date) {
        keys.add(format(dateValue, 'yyyy-MM-dd'));
      } else if (typeof dateValue === 'string') {
        keys.add(dateValue.slice(0, 10));
      }
    });
    return keys;
  }, [normalizedOptions]);

  const startBoundary = useMemo(() => {
    const today = startOfDay(new Date());
    if (!startDate) return today;
    const parsed = new Date(startDate);
    if (Number.isNaN(parsed.getTime())) return today;
    const start = startOfDay(parsed);
    return isBefore(start, today) ? today : start;
  }, [startDate]);

  const endBoundary = useMemo(() => {
    if (!endDate) return null;
    const parsed = new Date(endDate);
    if (Number.isNaN(parsed.getTime())) return null;
    return startOfDay(parsed);
  }, [endDate]);

  const availableDates = useMemo(() => {
    return Array.from(availableDateKeys).map((key) => {
      const [year, month, day] = key.split('-').map(Number);
      return new Date(year, month - 1, day);
    }).filter((date) => {
      if (isBefore(date, startBoundary)) return false;
      if (endBoundary && isAfter(date, endBoundary)) return false;
      return true;
    });
  }, [availableDateKeys, startBoundary, endBoundary]);

  const isDateSelectable = (date) => {
    const day = startOfDay(date);
    if (isBefore(day, startBoundary)) return false;
    if (endBoundary && isAfter(day, endBoundary)) return false;
    const key = format(day, 'yyyy-MM-dd');
    return availableDateKeys.has(key);
  };

  useEffect(() => {
    if (selectedDate && !isDateSelectable(selectedDate)) {
      setSelectedDate(undefined);
      setSelectedTime(null);
      setSelectedOptionId(null);
    }
  }, [selectedDate, availableDateKeys, startBoundary, endBoundary]);

  const bookingStartDateTime = useMemo(() => {
    if (!bookingStartAt) return null;
    const parsed = new Date(bookingStartAt);
    return Number.isNaN(parsed.getTime()) ? null : parsed;
  }, [bookingStartAt]);

  const serverOffsetMs = useMemo(() => {
    if (!serverTime) return 0;
    const parsed = new Date(serverTime);
    if (Number.isNaN(parsed.getTime())) return 0;
    return parsed.getTime() - Date.now();
  }, [serverTime]);

  useEffect(() => {
    if (!bookingStartDateTime) {
      setBookingCountdown(null);
      return undefined;
    }

    const updateCountdown = () => {
      const now = Date.now() + serverOffsetMs;
      const diffMs = bookingStartDateTime.getTime() - now;
      if (diffMs <= 0) {
        setBookingCountdown(0);
        return;
      }
      setBookingCountdown(Math.ceil(diffMs / 1000));
    };

    updateCountdown();
    const intervalId = setInterval(updateCountdown, 1000);
    return () => clearInterval(intervalId);
  }, [bookingStartDateTime, serverOffsetMs]);

  const formatBookingCountdown = (seconds) => {
    if (seconds > 24 * 3600) {
      const days = Math.floor(seconds / (24 * 3600));
      const remainingSeconds = seconds % (24 * 3600);
      const hrs = Math.floor(remainingSeconds / 3600);
      const mins = Math.floor((remainingSeconds % 3600) / 60);
      const secs = remainingSeconds % 60;
      return `D-${days} ${String(hrs).padStart(2, '0')}:${String(mins).padStart(2, '0')}:${String(secs).padStart(2, '0')}`;
    }
    const hrs = Math.floor(seconds / 3600);
    const mins = Math.floor((seconds % 3600) / 60);
    const secs = seconds % 60;
    return `${String(hrs).padStart(2, '0')}:${String(mins).padStart(2, '0')}:${String(secs).padStart(2, '0')}`;
  };

  const selectedDateKey = selectedDate ? format(startOfDay(selectedDate), 'yyyy-MM-dd') : null;

  const sessions = useMemo(() => {
    if (!selectedDateKey) return [];
    return normalizedOptions
      .map((option) => {
        const dateValue = option?.startDate;
        const dateKey = dateValue instanceof Date
          ? format(dateValue, 'yyyy-MM-dd')
          : typeof dateValue === 'string'
            ? dateValue.slice(0, 10)
            : null;
        const timeValue = option?.startTime;
        const timeLabel = typeof timeValue === 'string'
          ? timeValue.slice(0, 5)
          : timeValue instanceof Date
            ? format(timeValue, 'HH:mm')
            : null;

        return {
          id: option?.performanceOptionId ?? option?.optionId ?? option?.id ?? null,
          dateKey,
          time: timeLabel,
          status: option?.status,
        };
      })
      .filter((session) => session.id && session.dateKey === selectedDateKey && session.time);
  }, [selectedDateKey, normalizedOptions]);

  const handleBooking = () => {
    if (selectedDate && selectedTime && selectedOptionId) {
      onBooking({ selectedDate, selectedTime, optionId: selectedOptionId });
    }
  };

  const isBookingOpen = bookingCountdown === null || bookingCountdown <= 0;
  const isSelectionReady = Boolean(selectedDate && selectedTime && selectedOptionId);
  const isBookingDisabled = !isAuthenticated || !isBookingOpen || !isSelectionReady || ticketStatus !== '예매 가능';

  const getButtonText = () => {
    if (!isAuthChecked) return '확인 중...';
    if (!isAuthenticated) return '로그인 후 예매 가능';
    if (bookingStartDateTime && bookingCountdown !== null && bookingCountdown > 0) {
      return formatBookingCountdown(bookingCountdown);
    }
    return '예매하기';
  };

  return (
    <div className="flex flex-col gap-2 max-h-[90vh]">
      <style>{css}</style>

      <Card className="bg-white overflow-hidden flex-shrink-0" padding="none">
        <div className="px-3 py-2 border-b border-gray-100">
          <h3 className="font-bold text-base">날짜 선택</h3>
        </div>
        <div className="p-3 flex justify-center items-start" style={{ minHeight: '280px', maxHeight: '320px' }}>
          <DayPicker
            mode="single"
            selected={selectedDate}
            onSelect={(date) => {
              setSelectedDate(date);
              setSelectedTime(null);
              setSelectedOptionId(null);
            }}
            locale={ko}
            disabled={(date) => !isDateSelectable(date)}
            showOutsideDays
            modifiers={{ available: availableDates }}
            modifiersClassNames={{ available: 'rdp-day_available' }}
            components={{
              IconLeft: () => <ChevronLeft className="w-4 h-4" />,
              IconRight: () => <ChevronRight className="w-4 h-4" />,
            }}
          />
        </div>
      </Card>

      <Card className="bg-white flex-shrink min-h-0" padding="none">
        <div className="px-3 py-2 border-b border-gray-100">
          <h3 className="font-bold text-base">회차</h3>
        </div>
        <div className="p-3">
          {availableDateKeys.size === 0 ? (
            <div className="text-center py-4 text-muted-foreground text-xs">
              회차 정보가 없어 선택할 수 있는 날짜가 없습니다.
            </div>
          ) : bookingStartDateTime && bookingCountdown !== null && bookingCountdown > 0 ? (
            <div className="text-center py-4 text-muted-foreground text-xs">
              예매 오픈까지 남은 시간: {formatBookingCountdown(bookingCountdown)}
            </div>
          ) : !selectedDate ? (
            <div className="text-center py-4 text-muted-foreground text-xs">
              예매 날짜를 먼저 선택해주세요.
            </div>
          ) : sessions.length === 0 ? (
            <div className="text-center py-4 text-muted-foreground text-xs">
              해당 날짜에 예약 가능한 회차가 없습니다.
            </div>
          ) : (
            <div className="space-y-1.5">
              {sessions.map((session) => (
                <button
                  key={session.id}
                  onClick={() => {
                    if (selectedTime === session.time) return;
                    setSelectedTime(session.time);
                    setSelectedOptionId(session.id);
                  }}
                  className={`w-full p-2 rounded-md border text-left transition-all ${selectedTime === session.time
                    ? 'border-primary bg-primary/5 text-primary ring-1 ring-primary'
                    : 'border-border hover:border-primary/50 hover:bg-muted/50'
                    }`}
                >
                  <div className="flex items-center justify-between">
                    <span className="font-medium text-sm">{session.time}</span>
                    <span className="text-xs text-muted-foreground">예약 가능</span>
                  </div>
                </button>
              ))}
            </div>
          )}
        </div>
      </Card>

      <Button
        className="w-full h-11 text-base font-bold shadow-md flex-shrink-0"
        size="lg"
        disabled={isBookingDisabled}
        onClick={handleBooking}
      >
        {getButtonText()}
      </Button>
    </div>
  );
}
