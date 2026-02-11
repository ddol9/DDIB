import { useMemo, useState } from 'react';
import { useNavigate } from 'react-router-dom';
import { paths } from '@/app/router/paths';
import { usePerformanceList } from '@/domains/performance/hooks/usePerformanceList';
import { Layout } from '@/domains/common/components/Layout';
import { Card } from '@/shared/ui/Card';
import { Button } from '@/shared/ui/Button';
import { Search, Calendar, MapPin } from 'lucide-react';
import { ImageWithFallback } from '@/shared/ui/ImageWithFallback';

const mockTickets = [
  // ... existing mock data can remain as fallback or reference
];

const normalizeCategory = (category) => {
  if (!category) {
    return null;
  }

  if (typeof category !== 'string') {
    return null;
  }

  const trimmed = category.trim();
  if (!trimmed) {
    return null;
  }

  const upper = trimmed.toUpperCase();
  if (upper === 'MUSICAL' || upper === 'CONCERT') {
    return upper;
  }

  if (trimmed === '뮤지컬') {
    return 'MUSICAL';
  }

  if (trimmed === '콘서트') {
    return 'CONCERT';
  }

  return upper;
};

export function PerformanceListPage() {
  const navigate = useNavigate();
  const [activeTab, setActiveTab] = useState('all');
  const [searchQuery, setSearchQuery] = useState('');
  const [selectedCategory, setSelectedCategory] = useState('all');
  const { performances } = usePerformanceList();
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

  const getBookingStatus = (item) => {
    if (!item) {
      return '예매 가능';
    }
    if (item.status === 'ENDED') {
      return '종료';
    }
    const bookingEnd = item.bookingEndAt ? new Date(item.bookingEndAt) : null;
    if (bookingEnd && !Number.isNaN(bookingEnd.getTime()) && Date.now() > bookingEnd.getTime()) {
      return '종료';
    }
    const endOfPerformance = getLocalDateEnd(item.endDate);
    if (endOfPerformance && Date.now() > endOfPerformance.getTime()) {
      return '종료';
    }
    if (!item.bookingStartAt) {
      return item.status ? item.status : '예매 가능';
    }
    const bookingStart = new Date(item.bookingStartAt);
    if (Number.isNaN(bookingStart.getTime())) {
      return item.status ? item.status : '예매 가능';
    }
    return Date.now() >= bookingStart.getTime() ? '예매 가능' : '예매 예정';
  };
  const tickets = useMemo(() => {
    if (!Array.isArray(performances)) {
      return [];
    }
    const statusMap = {
      BOOKING_AVAILABLE: '예매 가능',
      UPCOMING: '예매 예정',
      ENDED: '종료',
    };
    return performances.map((item, index) => ({
      id: item.id || item.performanceId || index,
      title: item.title || item.name || '공연명',
      venue: item.venue || item.venueName || '공연장',
      dateRange: item.dateRange || `${item.startDate || ''} - ${item.endDate || ''}`,
      image: item.performanceImg || 'https://images.unsplash.com/photo-1767468889316-a0739e14297b?crop=entropy&cs=tinysrgb&fit=max&fm=jpg&ixid=M3w3Nzg4Nzd8MHwxfHNlYXJjaHwxfHxtdXNpY2FsJTIwdGhlYXRlciUyMHN0YWdlfGVufDF8fHx8MTc2ODM1MTAyOHww&ixlib=rb-4.1.0&q=80&w=1080',
      status: statusMap[item.status] || getBookingStatus(item),
      category: normalizeCategory(item.category) || 'MUSICAL',
    }));
  }, [performances]);

  const categories = [
    { value: 'all', label: '전체' },
    { value: 'CONCERT', label: '콘서트' },
    { value: 'MUSICAL', label: '뮤지컬' },
  ];
  const tabs = [
    { id: 'all', label: '전체' },
    { id: 'upcoming', label: '예매 예정' },
    { id: 'ended', label: '종료' },
  ];

  const filteredTickets = tickets.length > 0 ? tickets.filter((ticket) => {
    const matchesSearch = ticket.title.toLowerCase().includes(searchQuery.toLowerCase());
    const matchesCategory = selectedCategory === 'all' || ticket.category === selectedCategory;
    const matchesTab =
      activeTab === 'all'
        ? true
        : activeTab === 'upcoming'
          ? ticket.status === '예매 예정'
          : ticket.status === '종료';

    return matchesSearch && matchesCategory && matchesTab;
  }) : [];

  return (
    <Layout currentPage="performances">
      <div className="space-y-8">
        {/* Header */}
        <div className="flex items-center justify-between">
          <div>
            <h1 className="text-4xl font-bold mb-2">공연 둘러보기</h1>
            <p className="text-muted-foreground">인기 공연을 한눈에 확인하고 예매하세요.</p>
          </div>
        </div>

        {/* Filters */}
        <div className="flex items-center gap-4">
          {/* Category Filter */}
          <div className="flex gap-2">
            {categories.map((cat) => (
              <button
                key={cat.value}
                onClick={() => setSelectedCategory(cat.value)}
                className={`px-4 py-2 rounded-full transition-colors ${selectedCategory === cat.value
                  ? 'bg-primary text-white'
                  : 'bg-secondary text-foreground hover:bg-muted'
                  }`}
              >
                {cat.label}
              </button>
            ))}
          </div>

          {/* Search */}
          <div className="flex-1 max-w-md ml-auto">
            <div className="relative">
              <Search className="absolute left-4 top-1/2 -translate-y-1/2 w-5 h-5 text-muted-foreground" />
              <input
                type="text"
                placeholder="공연명을 검색해보세요"
                value={searchQuery}
                onChange={(e) => setSearchQuery(e.target.value)}
                className="w-full pl-12 pr-4 py-3 rounded-xl border border-border bg-input-background focus:outline-none focus:ring-2 focus:ring-primary/50"
              />
            </div>
          </div>
        </div>

        {/* Tabs */}
        <div className="flex gap-2 border-b border-border">
          {tabs.map((tab) => (
            <button
              key={tab.id}
              onClick={() => setActiveTab(tab.id)}
              className={`px-6 py-3 font-medium transition-colors relative ${activeTab === tab.id
                ? 'text-primary'
                : 'text-muted-foreground hover:text-foreground'
                }`}
            >
              {tab.label}
              {activeTab === tab.id && (
                <div className="absolute bottom-0 left-0 right-0 h-0.5 bg-primary" />
              )}
            </button>
          ))}
        </div>

        {/* Ticket Grid */}
        <div className="grid grid-cols-3 gap-6">
          {filteredTickets.map((ticket) => (
            <Card key={ticket.id} padding="sm" className="group cursor-pointer hover:shadow-lg transition-shadow">
              <div
                onClick={() => navigate(paths.performanceDetail(ticket.id), { state: ticket })}
                className="space-y-4"
              >
                {/* Poster */}
                <div className="relative aspect-[3/4] rounded-xl overflow-hidden bg-muted">
                  <ImageWithFallback
                    src={ticket.image}
                    alt={ticket.title}
                    className="w-full h-full object-cover group-hover:scale-105 transition-transform duration-300"
                  />
                  {/* Status Badge */}
                  <div className="absolute top-3 right-3">
                    <span
                      className={`px-3 py-1 rounded-full text-sm font-medium ${ticket.status === '예매 가능'
                        ? 'bg-primary text-white'
                        : ticket.status === '예매 예정'
                          ? 'bg-accent text-primary'
                          : 'bg-muted text-muted-foreground'
                        }`}
                    >
                      {ticket.status}
                    </span>
                  </div>
                </div>

                {/* Info */}
                <div className="space-y-2">
                  <h3 className="font-bold text-lg">{ticket.title}</h3>
                  <div className="space-y-1">
                    <div className="flex items-center gap-2 text-sm text-muted-foreground">
                      <Calendar className="w-4 h-4" />
                      <span>{ticket.dateRange}</span>
                    </div>
                    <div className="flex items-center gap-2 text-sm text-muted-foreground">
                      <MapPin className="w-4 h-4" />
                      <span>{ticket.venue}</span>
                    </div>
                  </div>
                </div>

                <Button
                  variant="outline"
                  className="w-full"
                  onClick={(e) => {
                    e.stopPropagation();
                    navigate(paths.performanceDetail(ticket.id), { state: ticket });
                  }}
                >
                  상세 보기
                </Button>
              </div>
            </Card>
          ))}
        </div>

        {filteredTickets.length === 0 && (
          <div className="text-center py-16">
            <p className="text-muted-foreground">검색 결과가 없습니다. 다른 키워드로 다시 검색해보세요.</p>
          </div>
        )}
      </div>
    </Layout>
  );
}
