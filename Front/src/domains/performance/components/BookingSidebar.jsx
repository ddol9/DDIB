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

export function BookingSidebar({ onBooking, ticketStatus, options = [] }) {
    const [selectedDate, setSelectedDate] = useState();
    const [selectedTime, setSelectedTime] = useState(null);
    const [selectedOptionId, setSelectedOptionId] = useState(null);
    const [countdown, setCountdown] = useState(null);
    const [isCountdownComplete, setIsCountdownComplete] = useState(false);

    // 시간 선택 후 예약 만료 카운트다운 시작
    useEffect(() => {
        if (selectedDate && selectedTime && countdown === null) {
            setCountdown(1);
            setIsCountdownComplete(false);
        }
        if (isBefore(date, startBoundary)) {
          return false;
        }
        if (endBoundary && isAfter(date, endBoundary)) {
          return false;
        }
        return true;
      });
  }, [availableDateKeys, startBoundary, endBoundary]);

  const isDateSelectable = (date) => {
    const day = startOfDay(date);
    if (isBefore(day, startBoundary)) {
      return false;
    }
    if (endBoundary && isAfter(day, endBoundary)) {
      return false;
    }
    const key = format(day, 'yyyy-MM-dd');
    return availableDateKeys.has(key);
  };

  useEffect(() => {
    if (selectedDate && !isDateSelectable(selectedDate)) {
      setSelectedDate(undefined);
      setSelectedTime(null);
    }
  }, [selectedDate, availableDateKeys, startBoundary, endBoundary]);

  const bookingStartDateTime = useMemo(() => {
    if (!bookingStartAt) {
      return null;
    }
    const parsed = new Date(bookingStartAt);
    return Number.isNaN(parsed.getTime()) ? null : parsed;
  }, [bookingStartAt]);

  const serverOffsetMs = useMemo(() => {
    if (!serverTime) {
      return 0;
    }
    const parsed = new Date(serverTime);
    if (Number.isNaN(parsed.getTime())) {
      return 0;
    }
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

    const selectedDateKey = selectedDate ? format(selectedDate, 'yyyy-MM-dd') : null;
    const normalizedOptions = Array.isArray(options) ? options : [];
    const hasOptions = normalizedOptions.length > 0;

    const optionSessions = selectedDateKey
        ? normalizedOptions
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
            .filter((session) => session.id && session.dateKey === selectedDateKey && session.time)
        : [];

    const fallbackSessions = selectedDate
        ? [
            { id: '1', time: '14:00', seats: 150 },
            { id: '2', time: '19:00', seats: 200 },
        ]
        : [];

    const sessions = selectedDate
        ? (hasOptions ? optionSessions : fallbackSessions)
        : [];

    const handleBooking = () => {
        if (selectedDate && selectedTime && selectedOptionId) {
            onBooking({ selectedDate, selectedTime, optionId: selectedOptionId });
        }
    };

    const isBookingDisabled = !selectedDate || !selectedTime || !selectedOptionId || ticketStatus !== '예매 가능';

  const selectedDateKey = selectedDate ? format(startOfDay(selectedDate), 'yyyy-MM-dd') : null;

            {/* Calendar Section */}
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
                            setCountdown(null);
                            setIsCountdownComplete(false);
                        }}
                        locale={ko}
                        disabled={{ before: new Date() }}
                        showOutsideDays
                        components={{
                            IconLeft: () => <ChevronLeft className="w-4 h-4" />,
                            IconRight: () => <ChevronRight className="w-4 h-4" />,
                        }}
                    />
                </div>
            </Card>

            {/* Time Selection Section */}
            <Card className="bg-white flex-shrink min-h-0" padding="none">
                <div className="px-3 py-2 border-b border-gray-100">
                    <h3 className="font-bold text-base">회차</h3>
                </div>
                <div className="p-3">
                    {!selectedDate ? (
                        <div className="text-center py-4 text-muted-foreground text-xs">
                            예매 날짜를 먼저 선택해주세요.
                        </div>
                    ) : sessions.length === 0 ? (
                        <div className="text-center py-4 text-muted-foreground text-xs">
                            선택한 날짜에 가능한 회차가 없습니다.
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
                                        setCountdown(null);
                                        setIsCountdownComplete(false);
                                    }}
                                    className={`w-full p-2 rounded-md border text-left transition-all ${selectedTime === session.time
                                        ? 'border-primary bg-primary/5 text-primary ring-1 ring-primary'
                                        : 'border-border hover:border-primary/50 hover:bg-muted/50'
                                        }`}
                                >
                                    <div className="flex items-center justify-between">
                                        <span className="font-medium text-sm">{session.time}</span>
                                        {session.seats !== undefined && session.seats !== null && (
                                            <span className="text-xs text-muted-foreground">잔여석 {session.seats}석</span>
                                        )}
                                    </div>
                                </button>
                            ))}
                        </div>
                    )}
                </div>
            </Card>

  const isBookingOpen = bookingCountdown !== null && bookingCountdown <= 0;
  const isSelectionReady = Boolean(selectedDate && selectedTime);
  const isBookingDisabled = !isBookingOpen || !isSelectionReady || ticketStatus !== '예매 가능';

  return (
    <div className="flex flex-col gap-2 max-h-[90vh]">
      <style>{css}</style>

      {/* Calendar Section */}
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
              setCountdown(null);
              setIsCountdownComplete(false);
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

      {/* Time Selection Section */}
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
            <div className="text-center py-4 text-muted-foreground text-xs">예매 날짜를 먼저 선택해주세요.</div>
          ) : (
            <div className="space-y-1.5">
              {sessions.length === 0 ? (
                <div className="text-center py-4 text-muted-foreground text-xs">
                  해당 날짜에 예약 가능한 회차가 없습니다.
                </div>
              ) : (
                sessions.map((session) => (
                  <button
                    key={session.id}
                    onClick={() => {
                      if (selectedTime === session.time) return;
                      setSelectedTime(session.time);
                      setCountdown(null);
                      setIsCountdownComplete(false);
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
                ))
              )}
            </div>
          )}
        </div>
      </Card>

      {/* Booking Button */}
      <Button
        className="w-full h-11 text-base font-bold shadow-md flex-shrink-0"
        size="lg"
        disabled={isBookingDisabled}
        onClick={handleBooking}
      >
        {bookingStartDateTime && bookingCountdown !== null && bookingCountdown > 0
          ? formatBookingCountdown(bookingCountdown)
          : '예매하기'}
      </Button>
    </div>
  );
}
