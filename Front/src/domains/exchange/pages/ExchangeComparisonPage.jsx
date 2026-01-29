import { useState } from 'react';
import { useNavigate } from 'react-router-dom';
import { paths } from '@/app/router/paths';
import { Layout } from '@/domains/common/components/Layout';
import { Card } from '@/shared/ui/Card';
import { Button } from '@/shared/ui/Button';
import { MapPin, ArrowLeftRight, Check, X } from 'lucide-react';

const mockRequests = [
  {
    id: 1,
    fromUser: '김하나',
    fromSeat: { zone: 'VIP', row: 'B', number: 5 },
    toSeat: { zone: 'VIP', row: 'A', number: 12 },
    message: 'B열 중앙석입니다. 교환 원해요!',
    timestamp: '2분 전',
  },
  {
    id: 2,
    fromUser: '이준호',
    fromSeat: { zone: 'R', row: 'C', number: 8 },
    toSeat: { zone: 'VIP', row: 'A', number: 12 },
    message: 'VIP 좌석 교환 희망합니다.',
    timestamp: '15분 전',
  },
];

export function ExchangeComparisonPage() {
  const navigate = useNavigate();
  const [requests, setRequests] = useState(mockRequests);
  const [selectedRequest, setSelectedRequest] = useState(null);

  const handleAccept = (request) => {
    if (confirm('요청을 수락하시겠습니까? 좌석이 교환됩니다.')) {
      alert('좌석 교환이 완료되었습니다.');
      setRequests(requests.filter((r) => r.id !== request.id));
      setSelectedRequest(null);
    }
  };

  const handleDecline = (request) => {
    if (confirm('요청을 거절하시겠습니까?')) {
      setRequests(requests.filter((r) => r.id !== request.id));
      setSelectedRequest(null);
    }
  };

  return (
    <Layout currentPage="exchange">
      <div className="max-w-4xl mx-auto space-y-6">
        {/* Header */}
        <div>
          <h1 className="text-4xl font-bold mb-2">좌석 교환 요청</h1>
          <p className="text-muted-foreground">다른 사용자와 교환 요청을 비교하고 수락/거절하세요.</p>
        </div>

        {requests.length === 0 ? (
          <Card className="text-center py-16">
            <ArrowLeftRight className="w-16 h-16 mx-auto mb-4 text-muted-foreground opacity-50" />
            <p className="text-lg font-medium mb-2">교환 요청이 없습니다</p>
            <p className="text-sm text-muted-foreground mb-6">
              교환 요청이 오면 이곳에서 확인할 수 있습니다.
            </p>
            <Button onClick={() => navigate(paths.exchange)}>
              교환 요청 보러가기
            </Button>
          </Card>
        ) : (
          <div className="space-y-4">
            {requests.map((request) => (
              <Card
                key={request.id}
                className={`cursor-pointer transition-all ${
                  selectedRequest?.id === request.id
                    ? 'ring-2 ring-primary shadow-lg'
                    : 'hover:shadow-md'
                }`}
                onClick={() => setSelectedRequest(request)}
              >
                <div className="space-y-4">
                  {/* Header */}
                  <div className="flex items-center justify-between">
                    <div className="flex items-center gap-3">
                      <div className="w-10 h-10 rounded-full bg-gradient-to-br from-primary to-[#9BB9FF] flex items-center justify-center text-white font-bold">
                        {request.fromUser[0]}
                      </div>
                      <div>
                        <p className="font-medium">{request.fromUser}</p>
                        <p className="text-sm text-muted-foreground">{request.timestamp}</p>
                      </div>
                    </div>
                  </div>

                  {/* Seat Comparison Map */}
                  <div className="bg-accent/30 rounded-xl p-6">
                    <div className="relative">
                      {/* Mini Stage */}
                      <div className="bg-gradient-to-r from-primary to-[#9BB9FF] text-white text-center py-2 rounded-lg mb-6 text-sm">
                        무대
                      </div>

                      {/* Simplified seat map schematic */}
                      <div className="relative h-32 bg-white rounded-lg p-4 border-2 border-dashed border-border">
                        {/* My Seat (To) */}
                        <div className="absolute top-4 left-1/2 -translate-x-1/2">
                          <div className="flex flex-col items-center">
                            <div className="w-10 h-10 bg-primary rounded-lg flex items-center justify-center mb-1 shadow-lg">
                              <MapPin className="w-5 h-5 text-white" />
                            </div>
                            <div className="bg-white px-2 py-1 rounded border border-primary text-xs font-medium">
                              내 좌석
                            </div>
                            <div className="text-xs font-bold text-primary mt-1">
                              {request.toSeat.zone} {request.toSeat.row}{request.toSeat.number}
                            </div>
                          </div>
                        </div>

                        {/* Offered Seat (From) */}
                        <div className="absolute bottom-4 left-1/2 -translate-x-1/2">
                          <div className="flex flex-col items-center">
                            <div className="text-xs font-bold text-destructive mb-1">
                              {request.fromSeat.zone} {request.fromSeat.row}{request.fromSeat.number}
                            </div>
                            <div className="bg-white px-2 py-1 rounded border border-destructive text-xs font-medium">
                              상대 좌석
                            </div>
                            <div className="w-10 h-10 bg-destructive rounded-lg flex items-center justify-center mt-1 shadow-lg">
                              <MapPin className="w-5 h-5 text-white" />
                            </div>
                          </div>
                        </div>

                        {/* Connection Line */}
                        <div className="absolute top-1/2 left-1/2 -translate-x-1/2 -translate-y-1/2">
                          <div className="border-l-2 border-dashed border-primary h-8" />
                          <ArrowLeftRight className="w-5 h-5 text-primary -mt-2 -ml-2.5" />
                        </div>
                      </div>
                    </div>
                  </div>

                  {/* Comparison Table */}
                  <div className="grid grid-cols-2 gap-4">
                    <div className="space-y-2">
                      <p className="text-sm font-medium text-muted-foreground">내 좌석</p>
                      <div className="bg-blue-50 border border-blue-200 rounded-lg p-3">
                        <p className="font-bold text-blue-700">
                          {request.toSeat.zone} {request.toSeat.row}{request.toSeat.number}
                        </p>
                        <p className="text-xs text-muted-foreground mt-1">{request.toSeat.row}열</p>
                      </div>
                    </div>

                    <div className="space-y-2">
                      <p className="text-sm font-medium text-muted-foreground">상대 좌석</p>
                      <div className="bg-red-50 border border-red-200 rounded-lg p-3">
                        <p className="font-bold text-red-700">
                          {request.fromSeat.zone} {request.fromSeat.row}{request.fromSeat.number}
                        </p>
                        <p className="text-xs text-muted-foreground mt-1">{request.fromSeat.row}열</p>
                      </div>
                    </div>
                  </div>

                  {/* Message */}
                  {request.message && (
                    <div className="bg-secondary rounded-lg p-3">
                      <p className="text-sm text-muted-foreground mb-1">메시지</p>
                      <p className="text-sm">{request.message}</p>
                    </div>
                  )}

                  {/* Action Buttons */}
                  <div className="flex gap-3 pt-2">
                    <Button
                      variant="outline"
                      className="flex-1 border-destructive text-destructive hover:bg-destructive/10"
                      onClick={(e) => {
                        e.stopPropagation();
                        handleDecline(request);
                      }}
                    >
                      <X className="w-4 h-4" />
                      거절
                    </Button>
                    <Button
                      className="flex-1 bg-green-600 hover:bg-green-700"
                      onClick={(e) => {
                        e.stopPropagation();
                        handleAccept(request);
                      }}
                    >
                      <Check className="w-4 h-4" />
                      교환 수락
                    </Button>
                  </div>
                </div>
              </Card>
            ))}
          </div>
        )}
      </div>
    </Layout>
  );
}