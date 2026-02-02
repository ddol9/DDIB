import { Navigation } from '@/domains/common/components/Navigation';
import { Button } from '@/shared/ui/Button';
import { Calendar, Star, Ticket, ChevronRight, MapPin, ArrowRight } from 'lucide-react';
import { useNavigate } from 'react-router-dom';
import { paths } from '@/app/router/paths';
import { useEffect, useMemo, useRef, useState } from 'react';
import Flicking from '@egjs/react-flicking';
import '@egjs/flicking/dist/flicking.css';
import { usePerformanceList } from '@/domains/performance/hooks/usePerformanceList';

export function HomePage() {
    const navigate = useNavigate();
    const [activeBannerIndex, setActiveBannerIndex] = useState(0);
    const [isRestoring, setIsRestoring] = useState(false);
    const [minCarouselItems, setMinCarouselItems] = useState(6);
    const [carouselAlign, setCarouselAlign] = useState({ panel: "prev", camera: "center" });
    const flickingRef = useRef(null);
    const nextTimerRef = useRef(null);
    const isRestoringRef = useRef(false);
    const pendingIndexRef = useRef(0);
    const EXPAND_DURATION = 850;
    const HOLD_DURATION = 2000;
    const BASE_PANEL_WIDTH = 300;
    const PANEL_EXPAND = 140;

    const { performances } = usePerformanceList();

    // 종료 여부 판단 함수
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

    const isEnded = (item) => {
        if (!item) return true;
        if (item.status === 'ENDED') return true;
        const bookingEnd = item.bookingEndAt ? new Date(item.bookingEndAt) : null;
        if (bookingEnd && !Number.isNaN(bookingEnd.getTime()) && Date.now() > bookingEnd.getTime()) {
            return true;
        }
        const endOfPerformance = getLocalDateEnd(item.endDate);
        if (endOfPerformance && Date.now() > endOfPerformance.getTime()) {
            return true;
        }
        return false;
    };

    // 종료되지 않은 공연만 필터링하여 사용
    const featuredShows = useMemo(() => {
        if (!Array.isArray(performances) || performances.length === 0) {
            return [];
        }
        return performances
            .filter((item) => !isEnded(item))
            .map((item, index) => ({
                id: item.id || item.performanceId || index,
                title: item.title || item.name || '공연명',
                image: item.performanceImg || 'https://images.unsplash.com/photo-1767468889316-a0739e14297b',
                date: item.dateRange || `${item.startDate || ''} - ${item.endDate || ''}`,
                venue: item.venue || item.venueName || '공연장',
                rating: item.rating || 4.5
            }));
    }, [performances]);

    const clearTimers = () => {
        if (nextTimerRef.current) {
            window.clearTimeout(nextTimerRef.current);
            nextTimerRef.current = null;
        }
    };

    const scheduleNext = () => {
        if (!flickingRef.current) {
            return;
        }
        if (isRestoringRef.current) {
            return;
        }
        clearTimers();
        nextTimerRef.current = window.setTimeout(() => {
            flickingRef.current?.next();
        }, EXPAND_DURATION + HOLD_DURATION);
    };

    const updateLayout = () => {
        // Calculate alignment to match max-w-[1200px] px-6
        // Use clientWidth to exclude scrollbar width, matching CSS margin: 0 auto behavior
        const viewportWidth = document.body.clientWidth;
        // Align the active (wide) card as the second visible item from the viewport's left edge.
        const shell = document.querySelector('.home-carousel-shell');
        const inactivePanel = shell?.querySelector('.home-carousel-panel:not(.is-active)');
        const paddingSource = inactivePanel ?? shell?.querySelector('.home-carousel-panel');
        const cssPanelWidth = shell
            ? parseFloat(getComputedStyle(shell).getPropertyValue('--carousel-panel-width'))
            : Number.NaN;
        const measuredPanelWidth = inactivePanel?.getBoundingClientRect().width ?? Number.NaN;
        const panelPadding = paddingSource
            ? (parseFloat(getComputedStyle(paddingSource).paddingLeft) + parseFloat(getComputedStyle(paddingSource).paddingRight))
            : 24;
        const fallbackPanelWidth = Number.isFinite(cssPanelWidth) && cssPanelWidth > 0
            ? cssPanelWidth + panelPadding
            : BASE_PANEL_WIDTH;
        const panelWidth = Number.isFinite(measuredPanelWidth) && measuredPanelWidth > 0
            ? measuredPanelWidth
            : fallbackPanelWidth;

        const alignPosition = panelWidth;

        setCarouselAlign({ panel: "prev", camera: alignPosition });

        // Update min panels logic
        const effectiveWidth = panelWidth;
        const needed = Math.ceil((viewportWidth + PANEL_EXPAND) / effectiveWidth) + 3;
        setMinCarouselItems(Math.max(8, needed));
    };

    useEffect(() => {
        updateLayout();
        window.addEventListener('resize', updateLayout);
        return () => {
            window.removeEventListener('resize', updateLayout);
            clearTimers();
        };
    }, []);

    useEffect(() => {
        if (activeBannerIndex >= minCarouselItems) {
            setActiveBannerIndex(0);
        }
    }, [activeBannerIndex, minCarouselItems]);

    const handleChanged = (e) => {
        pendingIndexRef.current = e.index;
        if (isRestoringRef.current) {
            return;
        }
        setActiveBannerIndex(e.index);
        scheduleNext();
    };

    const handleWillRestore = () => {
        isRestoringRef.current = true;
        setIsRestoring(true);
        clearTimers();
    };

    const handleRestored = () => {
        isRestoringRef.current = false;
        setIsRestoring(false);
        setActiveBannerIndex(pendingIndexRef.current);
        scheduleNext();
    };

    const handleHoldStart = () => {
        clearTimers();
    };

    const handlePanelClick = (index, isActive) => (event) => {
        if (isActive) {
            return;
        }
        const target = event.target;
        if (target instanceof HTMLElement && target.closest('button')) {
            return;
        }
        clearTimers();
        flickingRef.current?.moveTo(index).catch(() => void 0);
    };

    // TODO: 캐러셀 항목이 부족하면 중복 로직 개선
    const carouselShows = useMemo(() => {
        if (featuredShows.length === 0) {
            return [];
        }
        if (featuredShows.length >= minCarouselItems) {
            return featuredShows.map((show) => ({ ...show, carouselKey: show.id }));
        }
        return Array.from({ length: minCarouselItems }, (_, index) => {
            const baseShow = featuredShows[index % featuredShows.length];
            return { ...baseShow, carouselKey: `${baseShow.id}-dup-${index}` };
        });
    }, [featuredShows, minCarouselItems]);

    return (
        <div className="min-h-screen bg-gray-50/50">
            <Navigation currentPage="home" />
            <main className="w-full pb-8">
                <div className="max-w-[1200px] mx-auto px-6 py-8">
                    {/* Welcome Section */}
                    <h1 className="text-3xl font-bold text-gray-900 mb-2">
                        취향에 맞는 공연을 지금 바로 만나보세요
                    </h1>
                    <p className="text-gray-500">
                        인기 공연과 추천작을 한 곳에서 빠르게 확인할 수 있어요.
                    </p>
                </div>


                {/* Hero / Banner Section */}
                <div className="max-w-[1200px] mx-auto px-6 py-8">
                    <div className="mb-6">
                        <p className="text-sm text-muted-foreground">이번 주 가장 주목받는 공연</p>
                        <h2 className="text-3xl font-bold text-gray-900">놓치면 아쉬운 추천 라인업</h2>
                    </div>

                </div>
                <div className={`relative mb-12 w-full home-carousel-shell ${isRestoring ? 'is-restoring' : ''}`}>
                    <Flicking
                        ref={flickingRef}
                        className="w-full h-full home-carousel-flicking"
                        circular={true}
                        align={carouselAlign}
                        duration={500}
                        observePanelResize={true}
                        renderOnlyVisible={false}
                        onReady={scheduleNext}
                        onChanged={handleChanged}
                        onWillRestore={handleWillRestore}
                        onRestored={handleRestored}
                        onHoldStart={handleHoldStart}
                    >
                        {carouselShows.map((show, index) => {
                            const isActive = index === activeBannerIndex;
                            const wideImage = show.heroImage || show.image;
                            const thumbImage = show.thumbnailImage || show.image;

                            return (
                                <div
                                    key={show.carouselKey ?? show.id}
                                    className={`home-carousel-panel ${isActive ? 'is-active' : ''}`}
                                    onClick={handlePanelClick(index, isActive)}
                                >
                                    <div className={`home-carousel-card ${isActive ? 'is-active' : ''}`}>
                                        <img
                                            src={thumbImage}
                                            alt={show.title}
                                            className="home-carousel-card__bg home-carousel-card__bg--thumb"
                                        />
                                        <img
                                            src={wideImage}
                                            alt={show.title}
                                            className="home-carousel-card__bg home-carousel-card__bg--wide"
                                        />
                                        <div className="home-carousel-card__overlay" />
                                        <div className="home-carousel-card__content">
                                            <div>
                                                <h3 className="home-carousel-card__title">{show.title}</h3>
                                                <p className="home-carousel-card__meta">{show.venue}</p>
                                                <p className="home-carousel-card__meta">{show.date}</p>
                                            </div>
                                            <button
                                                type="button"
                                                onClick={() => navigate(paths.performanceDetail(show.id), { state: show })}
                                                className="home-carousel-card__cta"
                                                disabled={!isActive}
                                            >
                                                자세히 보기
                                            </button>
                                        </div>
                                    </div>
                                </div>
                            );
                        })}
                    </Flicking>
                </div>

                {/* Featured Section */}
                <div className="max-w-[1200px] mx-auto px-6 py-8">
                    <div className="flex items-center justify-between mb-6">
                        <h2 className="text-2xl font-bold text-gray-900 flex items-center gap-2">
                            <Star className="w-6 h-6 text-primary fill-primary" />
                            추천 공연
                        </h2>
                        <button
                            onClick={() => navigate(paths.performances)}
                            className="text-gray-500 hover:text-primary flex items-center gap-1 transition-colors"
                        >
                            전체 보기<ChevronRight className="w-4 h-4" />
                        </button>
                    </div>

                    <div className="grid grid-cols-1 md:grid-cols-3 gap-6 mb-12">
                        {featuredShows.map((show) => (
                            <div
                                key={show.id}
                                onClick={() => navigate(paths.performanceDetail(show.id), { state: show })}
                                className="group cursor-pointer relative h-[450px] rounded-2xl overflow-hidden shadow-md hover:shadow-xl transition-all duration-300"
                            >
                                {/* Background Image */}
                                <img
                                    src={show.image}
                                    alt={show.title}
                                    className="absolute inset-0 w-full h-full object-cover group-hover:scale-110 transition-transform duration-700"
                                />

                                {/* Gradient Overlay */}
                                <div className="absolute inset-0 bg-gradient-to-t from-black/90 via-black/40 to-transparent opacity-80 group-hover:opacity-90 transition-opacity" />

                                {/* Content */}
                                <div className="absolute inset-0 p-6 flex flex-col justify-end text-white">
                                    <h3 className="text-2xl font-bold mb-2 leading-tight">
                                        {show.title}
                                    </h3>
                                    <div className="space-y-1">
                                        <p className="text-sm text-gray-300 font-medium">
                                            {show.venue}
                                        </p>
                                        <p className="text-xs text-gray-400">
                                            {show.date}
                                        </p>
                                    </div>
                                </div>
                            </div>
                        ))}
                    </div>
                </div>

                {/* Call to Action */}
                <div className="max-w-[1200px] mx-auto px-6 py-8">
                    <section className="bg-gradient-to-br from-gray-900 to-gray-800 rounded-2xl p-10 text-white flex items-center justify-between">
                        <div>
                            <h2 className="text-2xl font-bold mb-2">티켓 교환이 필요하신가요?</h2>
                            <p className="text-gray-300">DDIB에서 안전하게 양도/교환을 진행할 수 있어요.</p>
                        </div>
                        <Button
                            onClick={() => navigate(paths.exchange)}
                            className="bg-primary text-white border-none hover:bg-primary/90 px-8 py-4 h-auto"
                        >
                            교환하러 가기
                        </Button>
                    </section>
                </div>
            </main>
        </div>
    );
}
