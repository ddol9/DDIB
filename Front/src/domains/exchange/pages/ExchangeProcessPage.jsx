import { useLocation, useNavigate, useParams } from 'react-router-dom';
import { paths } from '@/app/router/paths';
import { Layout } from '@/domains/common/components/Layout';
import { Card } from '@/shared/ui/Card';
import { Button } from '@/shared/ui/Button';
import { ArrowLeftRight, Check, Clock, MapPin, Send, X } from 'lucide-react';
import { ExchangeSeatMap } from '../components/exchangeProcess/ExchangeSeatMap';
import { formatDateTime, formatSeatText, useExchangeProcess } from '../hooks/useExchangeProcess';

export function ExchangeProcessPage() {
  const { swapId: swapIdParam } = useParams();
  const location = useLocation();
  const navigate = useNavigate();
  const ticket = location.state || {};

  const {
    mySeats,
    activeSeatIndex,
    activeSeat,
    performanceInfo,
    activeSwapId,
    seatItems,
    zones,
    getRowsByZone,
    getSeatsByZoneAndRow,
    selectedSeat,
    showRequestModal,
    swapMessage,
    isReceivedRequestMode,
    exchangeStatusByIndex,
    showSentRequestsModal,
    setSelectedSeat,
    setShowRequestModal,
    setSwapMessage,
    setIsReceivedRequestMode,
    setShowSentRequestsModal,
    isLoading,
    errorMessage,
    getSeatStyle,
    isMySeat,
    isSeatAvailable,
    isReceivedRequestSeat,
    getReceivedRequestFromSeat,
    handleSeatClick,
    handleSelectMySeatIndex,
    handleRequestSwap,
    handleSendRequest,
    handleAcceptRequest,
    handleRejectRequest,
    handleToggleExchange,
    handleCancelSentRequest,
    pendingSentRequests,
    pendingSentCount,
    receivedCount,
  } = useExchangeProcess({ ticket, swapIdParam });

  const handleAcceptAndExit = async () => {
    const ok = await handleAcceptRequest();
    if (ok) {
      navigate(paths.myTickets, { replace: true });
    }
  };

  return (
    <Layout currentPage="exchange">
      <div className="space-y-6">
        <div>
          <h1 className="text-4xl font-bold mb-2">좌석 교환</h1>
          <p className="text-muted-foreground">보유 좌석을 기준으로 교환 요청을 보내거나 수락할 수 있습니다.</p>
          {errorMessage && <p className="mt-2 text-sm text-destructive">{errorMessage}</p>}
        </div>

        <Card className="bg-gradient-to-r from-accent/50 to-accent/20 border-primary/20">
          <div className="flex items-center justify-between">
            <div className="flex items-center gap-5">
              <div className="w-14 h-14 bg-primary rounded-xl flex items-center justify-center">
                <MapPin className="w-7 h-7 text-white" />
              </div>
              <div>
                <div className="flex items-center gap-2 mb-1">
                  {mySeats.map((seat, idx) => (
                    <button
                      key={`${seat.zone}-${seat.row}-${seat.number}-${idx}`}
                      onClick={() => handleSelectMySeatIndex(idx)}
                      className={`px-3 py-1 rounded-full text-sm font-bold transition-all ${
                        idx === activeSeatIndex ? 'bg-primary text-white' : 'bg-white/80 text-primary hover:bg-white'
                      }`}
                    >
                      {formatSeatText(seat)}
                    </button>
                  ))}
                </div>
                <p className="text-sm text-muted-foreground">
                  {performanceInfo.title} · {performanceInfo.date}
                </p>
              </div>
            </div>

            <div className="flex items-center gap-4">
              {pendingSentCount > 0 && (
                <button
                  onClick={() => setShowSentRequestsModal(true)}
                  className="flex items-center gap-2 px-3 py-1.5 bg-green-100 text-green-700 rounded-full text-sm font-medium hover:bg-green-200 transition-colors"
                >
                  <Send className="w-4 h-4" />
                  보낸 요청 {pendingSentCount}
                </button>
              )}
              {receivedCount > 0 && <div className="text-sm text-primary font-medium">받은 요청 {receivedCount}건</div>}
              <div className="flex items-center gap-3">
                <span className="text-sm text-muted-foreground">교환 활성화</span>
                <button
                  onClick={handleToggleExchange}
                  className={`relative w-11 h-6 rounded-full transition-colors duration-200 ${
                    exchangeStatusByIndex[activeSeatIndex] ? 'bg-primary' : 'bg-gray-300'
                  }`}
                >
                  <span
                    className={`absolute top-0.5 left-0.5 w-5 h-5 bg-white rounded-full shadow-sm transition-transform duration-200 ease-in-out ${
                      exchangeStatusByIndex[activeSeatIndex] ? 'translate-x-5' : 'translate-x-0'
                    }`}
                  />
                </button>
              </div>
            </div>
          </div>
        </Card>

        <div className="grid grid-cols-[1fr_350px] gap-6">
          <ExchangeSeatMap
            isLoading={isLoading}
            activeSwapId={activeSwapId}
            seatItems={seatItems}
            zones={zones}
            getRowsByZone={getRowsByZone}
            getSeatsByZoneAndRow={getSeatsByZoneAndRow}
            onSeatClick={handleSeatClick}
            isSeatAvailable={isSeatAvailable}
            isReceivedRequestSeat={isReceivedRequestSeat}
            isMySeat={isMySeat}
            getSeatStyle={getSeatStyle}
          />

          <div className="space-y-4">
            <Card className="sticky top-6">
              {selectedSeat ? (
                <div className="space-y-4">
                  <div className="flex items-start justify-between">
                    <h3 className="font-bold text-lg">{isReceivedRequestMode ? '받은 교환 요청' : '좌석 교환 요청'}</h3>
                    <button
                      onClick={() => {
                        setSelectedSeat(null);
                        setIsReceivedRequestMode(false);
                      }}
                      className="text-muted-foreground hover:text-foreground"
                    >
                      <X className="w-4 h-4" />
                    </button>
                  </div>

                  {isReceivedRequestMode ? (
                    <>
                      <div className="bg-yellow-50 border-2 border-yellow-300 rounded-xl p-4">
                        <p className="text-sm text-yellow-700 mb-1">요청 좌석</p>
                        <p className="text-2xl font-bold text-yellow-700">{formatSeatText(selectedSeat)}</p>
                      </div>

                      <div className="space-y-2">
                        <p className="text-sm font-medium">교환 정보</p>
                        <div className="flex items-center justify-between text-sm p-3 bg-yellow-50 border border-yellow-200 rounded-lg">
                          <span className="text-yellow-700">상대 좌석</span>
                          <span className="font-medium text-yellow-800">{formatSeatText(selectedSeat)}</span>
                        </div>
                        <div className="flex justify-center py-2">
                          <ArrowLeftRight className="w-5 h-5 text-primary" />
                        </div>
                        <div className="flex items-center justify-between text-sm p-3 bg-primary/10 border border-primary/20 rounded-lg">
                          <span className="text-primary">내 좌석</span>
                          <span className="font-medium text-primary">{formatSeatText(activeSeat)}</span>
                        </div>
                      </div>

                      <div className="bg-accent/50 rounded-lg p-3">
                        <p className="text-xs text-muted-foreground mb-1">요청 메시지</p>
                        <p className="text-sm">
                          "{getReceivedRequestFromSeat(selectedSeat)?.offerMessage || '교환 요청 메시지가 없습니다.'}"
                        </p>
                      </div>

                      <div className="flex gap-3">
                        <Button
                          variant="outline"
                          className="flex-1 border-destructive text-destructive hover:bg-destructive/10"
                          onClick={handleRejectRequest}
                        >
                          <X className="w-4 h-4 mr-1" />
                          거절
                        </Button>
                        <Button className="flex-1 bg-green-600 hover:bg-green-700" onClick={handleAcceptAndExit}>
                          <Check className="w-4 h-4 mr-1" />
                          수락
                        </Button>
                      </div>
                    </>
                  ) : (
                    <>
                      <div className="bg-accent/50 rounded-xl p-4">
                        <p className="text-sm text-muted-foreground mb-1">선택 좌석</p>
                        <p className="text-2xl font-bold text-primary">{formatSeatText(selectedSeat)}</p>
                      </div>

                      <div className="space-y-2">
                        <p className="text-sm font-medium">교환 정보</p>
                        <div className="flex items-center justify-between text-sm p-3 bg-secondary rounded-lg">
                          <span className="text-muted-foreground">내 좌석</span>
                          <span className="font-medium">{formatSeatText(activeSeat)}</span>
                        </div>
                        <div className="flex justify-center py-2">
                          <ArrowLeftRight className="w-5 h-5 text-primary" />
                        </div>
                        <div className="flex items-center justify-between text-sm p-3 bg-accent rounded-lg">
                          <span className="text-muted-foreground">상대 좌석</span>
                          <span className="font-medium">{formatSeatText(selectedSeat)}</span>
                        </div>
                      </div>

                      <Button className="w-full" onClick={handleRequestSwap}>
                        <ArrowLeftRight className="w-5 h-5" />
                        교환 요청 보내기
                      </Button>
                    </>
                  )}
                </div>
              ) : (
                <div className="text-center py-8">
                  <MapPin className="w-12 h-12 mx-auto mb-3 text-muted-foreground opacity-50" />
                  <p className="text-muted-foreground">
                    좌석을 선택하면 교환 요청을 보낼 수 있습니다.
                    <br />
                    내 좌석 또는 교환 가능한 좌석을 선택하세요.
                  </p>
                </div>
              )}
            </Card>
          </div>
        </div>
      </div>

      {showRequestModal && selectedSeat && (
        <div className="fixed inset-0 bg-black/50 flex items-center justify-center z-50 p-6">
          <Card className="max-w-md w-full">
            <h2 className="text-2xl font-bold mb-4">교환 요청</h2>

            <div className="bg-accent/50 rounded-xl p-4 mb-4">
              <p className="text-sm text-muted-foreground mb-2">요청 좌석</p>
              <div className="bg-white rounded-lg p-3 text-center">
                <p className="text-3xl font-bold text-primary">{formatSeatText(selectedSeat)}</p>
              </div>
            </div>

            <div className="mb-4">
              <label className="block text-sm font-medium mb-2">메시지 (선택)</label>
              <textarea
                value={swapMessage}
                onChange={(e) => setSwapMessage(e.target.value)}
                placeholder="교환 요청 메시지를 입력하세요."
                className="w-full px-4 py-3 rounded-xl border border-border bg-input-background focus:outline-none focus:ring-2 focus:ring-primary/50 resize-none"
                rows={3}
              />
            </div>

            <div className="bg-secondary rounded-lg p-3 mb-6">
              <p className="text-sm font-medium mb-1">내 좌석</p>
              <p className="text-primary font-bold">{formatSeatText(activeSeat)}</p>
            </div>

            <div className="flex gap-3">
              <Button variant="outline" className="flex-1" onClick={() => setShowRequestModal(false)}>
                취소
              </Button>
              <Button className="flex-1" onClick={handleSendRequest}>
                요청 보내기
              </Button>
            </div>
          </Card>
        </div>
      )}

      {showSentRequestsModal && (
        <div className="fixed inset-0 bg-black/50 flex items-center justify-center z-50 p-6">
          <Card className="max-w-md w-full max-h-[80vh] overflow-hidden flex flex-col">
            <div className="flex items-center justify-between mb-4">
              <h2 className="text-2xl font-bold">보낸 요청</h2>
              <button
                onClick={() => setShowSentRequestsModal(false)}
                className="text-muted-foreground hover:text-foreground"
              >
                <X className="w-4 h-4" />
              </button>
            </div>

            <div className="overflow-y-auto flex-1 space-y-3">
              {pendingSentCount === 0 ? (
                <div className="text-center py-8">
                  <Send className="w-12 h-12 mx-auto mb-3 text-muted-foreground opacity-50" />
                  <p className="text-muted-foreground">보낸 요청이 없습니다.</p>
                </div>
              ) : (
                pendingSentRequests.map((request) => (
                  <div key={request.requestId} className="bg-green-50 border border-green-200 rounded-xl p-4">
                    <div className="flex items-center justify-between mb-2">
                      <div className="flex items-center gap-2">
                        <div className="w-8 h-8 bg-green-500 rounded-lg flex items-center justify-center">
                          <Send className="w-4 h-4 text-white" />
                        </div>
                        <div>
                          <p className="font-bold text-green-800">
                            {formatSeatText({
                              seatType: request.targetSeatType,
                              seatLabel: request.targetSeatLabel,
                              seatNumber: request.targetSeatNumber,
                            })}
                          </p>
                          <div className="flex items-center gap-1 text-xs text-green-600">
                            <Clock className="w-3 h-3" />
                            <span>{formatDateTime(request.swapCreatedAt) || '요청됨'}</span>
                          </div>
                        </div>
                      </div>
                      <span className="px-2 py-1 bg-yellow-100 text-yellow-700 text-xs font-medium rounded-full">
                        대기 중
                      </span>
                    </div>
                    <div className="flex justify-end">
                      <button
                        onClick={() => handleCancelSentRequest(request)}
                        className="text-xs text-destructive hover:underline"
                      >
                        요청 취소
                      </button>
                    </div>
                  </div>
                ))
              )}
            </div>

            <div className="pt-4 mt-4 border-t border-border">
              <Button variant="outline" className="w-full" onClick={() => setShowSentRequestsModal(false)}>
                닫기
              </Button>
            </div>
          </Card>
        </div>
      )}
    </Layout>
  );
}

