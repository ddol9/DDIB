import { useNavigate } from 'react-router-dom';
import { Calendar, MapPin, Ticket, QrCode, RefreshCw } from 'lucide-react';
import { paths } from '@/app/router/paths';
import { Card } from '@/shared/ui/Card';
import { Button } from '@/shared/ui/Button';
import { ImageWithFallback } from '@/shared/ui/ImageWithFallback';

export function TicketGroupList({
    groupedTickets,
    isLoading,
    filter, // 'upcoming' | 'past'
    hasNext,
    onLoadMore,
    exchangeLoadingKey,
    onOpenModal,
    onExchange
}) {
    const navigate = useNavigate();

    return (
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
                                                        {t.seatPos}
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
                                        onClick={() => onOpenModal(group, 0)}
                                    >
                                        <QrCode className="w-4 h-4" />
                                        티켓 보기
                                    </Button>
                                    {filter === 'upcoming' && (
                                        <Button
                                            variant="outline"
                                            size="sm"
                                            disabled={exchangeLoadingKey === group.key}
                                            onClick={() => onExchange(group)}
                                        >
                                            {exchangeLoadingKey === group.key ? (
                                                <>
                                                    <RefreshCw className="w-4 h-4 animate-spin" />
                                                    좌석 교환 준비중
                                                </>
                                            ) : (
                                                '좌석 교환'
                                            )}
                                        </Button>
                                    )}
                                </div>
                            </div>

                            {/* Booking Number & Detail Link */}
                            <div className="text-right flex flex-col justify-between">
                                <div>
                                    <p className="text-xs text-muted-foreground mb-1">예매번호</p>
                                    <p className="text-sm font-mono font-medium">{group.tickets?.[0]?.bookingNumber ?? ''}</p>  
                                </div>
                                <button
                                    onClick={() => navigate(paths.profile, { state:{ section: 'bookings' } })}
                                    className="text-xs text-muted-foreground hover:text-primary transition-colors mt-auto"
                                >
                                    예매 상세
                                </button>
                            </div>
                        </div>
                    </Card>
                </div>
            ))}

            {isLoading && (
                <div className="flex justify-center py-8">
                    <RefreshCw className="w-8 h-8 animate-spin text-primary" />
                </div>
            )}

            {!isLoading && groupedTickets.length === 0 && (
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

            {/* Load More Button */}
            {hasNext && !isLoading && (
                <div className="text-center pt-4">
                    <Button variant="outline" onClick={onLoadMore}>더 보기</Button>
                </div>
            )}
        </div>
    );
}
