import { useState, useEffect } from 'react';
import { DayPicker } from 'react-day-picker';
import { ko } from 'date-fns/locale';
import { format } from 'date-fns';
import { ChevronLeft, ChevronRight, Clock } from 'lucide-react';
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

export function BookingSidebar({ onBooking, ticketStatus }) {
    const [selectedDate, setSelectedDate] = useState();
    const [selectedTime, setSelectedTime] = useState(null);
    const [countdown, setCountdown] = useState(null);
    const [isCountdownComplete, setIsCountdownComplete] = useState(false);

    // 시간 선택 후 예약 만료 카운트다운 시작
    useEffect(() => {
        if (selectedDate && selectedTime && countdown === null) {
            setCountdown(7);
            setIsCountdownComplete(false);
        }
    }, [selectedDate, selectedTime]);

    // 카운트다운 처리
    useEffect(() => {
        if (countdown !== null && countdown > 0) {
            const timer = setTimeout(() => {
                setCountdown(countdown - 1);
            }, 1000);
            return () => clearTimeout(timer);
        } else if (countdown === 0) {
            setIsCountdownComplete(true);
        }
    }, [countdown]);

    // 카운트다운 포맷 (00:00:07 형태)
    const formatCountdown = (seconds) => {
        const hrs = Math.floor(seconds / 3600);
        const mins = Math.floor((seconds % 3600) / 60);
        const secs = seconds % 60;
        return `${String(hrs).padStart(2, '0')}:${String(mins).padStart(2, '0')}:${String(secs).padStart(2, '0')}`;
    };

    // Mock sessions based on date
    const sessions = selectedDate ? [
        { id: '1', time: '14:00', seats: 150 },
        { id: '2', time: '19:00', seats: 200 },
    ] : [];

    const handleBooking = () => {
        if (selectedDate && selectedTime) {
            onBooking(selectedDate, selectedTime);
        }
    };

    const isBookingDisabled = !selectedDate || !selectedTime || ticketStatus !== '예매 가능';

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
                    ) : (
                        <div className="space-y-1.5">
                            {sessions.map((session) => (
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
                                        <span className="text-xs text-muted-foreground">잔여석 {session.seats}석</span>
                                    </div>
                                </button>
                            ))}
                        </div>
                    )}
                </div>
            </Card>

            {/* Booking Button */}
            <Button
                className="w-full h-11 text-base font-bold shadow-md flex-shrink-0"
                size="lg"
                disabled={countdown !== null && !isCountdownComplete ? true : isBookingDisabled}
                onClick={handleBooking}
            >
                {countdown !== null && !isCountdownComplete ? formatCountdown(countdown) : '예매하기'}
            </Button>
        </div>
    );
}

