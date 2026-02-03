import { Navigation } from '@/domains/common/components/Navigation';
import { Button } from '@/shared/ui/Button';
import { Star, ChevronRight } from 'lucide-react';
import { useNavigate } from 'react-router-dom';
import { paths } from '@/app/router/paths';
import { useEffect, useMemo, useRef, useState } from 'react';
import Flicking from '@egjs/react-flicking';
import '@egjs/flicking/dist/flicking.css';
import { usePerformanceList } from '@/domains/performance/hooks/usePerformanceList';

const MIN_CAROUSEL_ITEMS = 8;
const AUTO_PLAY_DELAY = 3000;

export function HomePage() {
    const navigate = useNavigate();
    const [activeBannerIndex, setActiveBannerIndex] = useState(0);
    const flickingRef = useRef(null);
    const timerRef = useRef(null);

    const { performances } = usePerformanceList();

    // 종료되지 않은 공연만 필터링
    const featuredShows = useMemo(() => {
        if (!Array.isArray(performances) || performances.length === 0) return [];

        const now = Date.now();
        return performances
            .filter((item) => {
                if (!item || item.status === 'ENDED') return false;
                if (item.bookingEndAt && now > new Date(item.bookingEndAt).getTime()) return false;
                if (item.endDate) {
                    const [y, m, d] = item.endDate.split('-').map(Number);
                    if (y && m && d && now > new Date(y, m - 1, d, 23, 59, 59).getTime()) return false;
                }
                return true;
            })
            .map((item, i) => ({
                id: item.id || item.performanceId || i,
                title: item.title || item.name || '공연명',
                image: item.performanceImg || 'https://images.unsplash.com/photo-1767468889316-a0739e14297b',
                date: item.dateRange || `${item.startDate || ''} - ${item.endDate || ''}`,
                venue: item.venue || item.venueName || '공연장',
            }));
    }, [performances]);

    // 캐러셀용 데이터 (최소 개수 보장)
    const carouselShows = useMemo(() => {
        if (featuredShows.length === 0) return [];
        if (featuredShows.length >= MIN_CAROUSEL_ITEMS) {
            return featuredShows.map((s) => ({ ...s, key: s.id }));
        }
        return Array.from({ length: MIN_CAROUSEL_ITEMS }, (_, i) => {
            const show = featuredShows[i % featuredShows.length];
            return { ...show, key: `${show.id}-${i}` };
        });
    }, [featuredShows]);

    // 자동 재생
    const scheduleNext = () => {
        if (timerRef.current) clearTimeout(timerRef.current);
        timerRef.current = setTimeout(() => {
            flickingRef.current?.next().catch(() => {});
        }, AUTO_PLAY_DELAY);
    };

    useEffect(() => {
        return () => { if (timerRef.current) clearTimeout(timerRef.current); };
    }, []);

    const handleChanged = (e) => {
        setActiveBannerIndex(e.index);
        scheduleNext();
    };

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
                <div className="relative mb-12 w-full home-carousel-shell">
                    <Flicking
                        ref={flickingRef}
                        className="w-full h-full home-carousel-flicking"
                        circular={true}
                        align={{ panel: "prev", camera: 324 }}
                        duration={500}
                        onReady={scheduleNext}
                        onChanged={handleChanged}
                        onHoldStart={() => { if (timerRef.current) clearTimeout(timerRef.current); }}
                    >
                        {carouselShows.map((show, index) => {
                            const isActive = index === activeBannerIndex;
                            return (
                                <div
                                    key={show.key}
                                    className={`home-carousel-panel ${isActive ? 'is-active' : ''}`}
                                    onClick={() => !isActive && flickingRef.current?.moveTo(index).catch(() => {})}
                                >
                                    <div className={`home-carousel-card ${isActive ? 'is-active' : ''}`}>
                                        <img
                                            src={show.image}
                                            alt={show.title}
                                            className="home-carousel-card__bg home-carousel-card__bg--thumb"
                                        />
                                        <img
                                            src={show.image}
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
