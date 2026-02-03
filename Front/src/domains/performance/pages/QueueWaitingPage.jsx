import { useState, useEffect } from "react";
import { useNavigate, useParams, useLocation } from "react-router-dom";
import { paths } from "@/app/router/paths";
import { Layout } from "@/domains/common/components/Layout";
import { Card } from "@/shared/ui/Card";
import { Users, Clock, AlertCircle, TrendingDown } from "lucide-react";
import { registerQueue, connectQueueStatusSSE } from "../api/queue.api";

export function QueueWaitingPage() {
    const navigate = useNavigate();
    const { id } = useParams();
    const location = useLocation();
    const ticket = location.state;
    const optionId = ticket.optionId;
    const [queueNumber, setQueueNumber] = useState(0);
    const [estimatedWait, setEstimatedWait] = useState(0); // seconds
    const [totalWaiting, setTotalWaiting] = useState(0);
    const [initialOrder, setInitialOrder] = useState(0);

    useEffect(() => {
        // Real API integration
        let abortController = null;

        const startQueue = async () => {
            try {
                // 1. Register Queue
                await registerQueue({ performanceId: id, optionId });

                // 2. Connect SSE
                abortController = connectQueueStatusSSE({
                    performanceId: id,
                    optionId,
                    onMessage: (data) => {
                        console.log(
                            "발급된 Queue Token : " + JSON.stringify(data),
                        );

                        if (data.status === "WAITING") {
                            setQueueNumber(data.rank);
                            setInitialOrder(data.initialOrder);
                            setTotalWaiting(data.totalWaiting);
                            setEstimatedWait(data.rank * 10);
                        } else if (data.status === "ISSUED") {
                            // Token is already saved in API layer, just navigate
                            setTimeout(() => {
                                navigate(paths.performanceSeats(id), {
                                    state: {
                                        ...ticket,
                                        queueToken: data.queueToken,
                                    },
                                });
                            }, 500);
                        } else if (data.status === "REJECT") {
                            alert("대기열 진입이 거절되었습니다.");
                            navigate(paths.performanceDetail(id));
                        }
                    },
                    onError: (err) => {
                        console.error("SSE Error:", err);
                        // Optionally handle reconnection or error display
                    },
                });
            } catch (error) {
                console.error("Failed to register queue:", error);
                alert("대기열 등록에 실패했습니다.");
                navigate(paths.performanceDetail(id));
            }
        };

        startQueue();

        return () => {
            if (abortController) abortController.abort();
        };
    }, [navigate, id, optionId, ticket]);

    const formatTime = (seconds) => {
        const minutes = Math.floor(seconds / 60);
        const secs = seconds % 60;
        return `${minutes}분 ${secs}초`;
    };

    const progress =
        initialOrder > 0 ? Math.floor((queueNumber / initialOrder) * 100) : 0;

    return (
        <Layout currentPage="performances">
            <div className="max-w-2xl mx-auto space-y-8">
                {/* Header */}
                <div className="text-center">
                    <h1 className="text-4xl font-bold mb-4">예매 대기열</h1>
                    <p className="text-xl text-muted-foreground">
                        좌석 선택을 위해 대기 중입니다.
                    </p>
                </div>

                {/* Main Queue Display */}
                <Card className="text-center" padding="lg">
                    <div className="space-y-8">
                        {/* Queue Number */}
                        <div>
                            <p className="text-lg text-muted-foreground mb-2">
                                나의 대기 번호
                            </p>
                            <div className="text-7xl font-bold bg-gradient-to-r from-primary to-[#9BB9FF] bg-clip-text text-transparent mb-2">
                                {queueNumber.toLocaleString()}번
                            </div>
                        </div>

                        {/* Progress Bar */}
                        <div className="max-w-md mx-auto">
                            <div className="h-4 bg-muted rounded-full overflow-hidden">
                                <div
                                    className="h-full bg-gradient-to-r from-primary to-[#9BB9FF] transition-all duration-1000 ease-out rounded-full"
                                    style={{ width: `${progress}%` }}
                                />
                            </div>
                            <div className="flex justify-between mt-2 text-sm text-muted-foreground">
                                <span>진행률</span>
                                <span>{Math.round(progress)}%</span>
                            </div>
                        </div>

                        {/* Stats Grid */}
                        <div className="grid grid-cols-2 gap-4 max-w-md mx-auto">
                            <div className="bg-accent/50 rounded-xl p-4">
                                <div className="flex items-center justify-center gap-2 mb-2">
                                    <Clock className="w-5 h-5 text-primary" />
                                    <span className="text-sm font-medium">
                                        예상 대기 시간
                                    </span>
                                </div>
                                <p className="text-2xl font-bold">
                                    {formatTime(estimatedWait)}
                                </p>
                            </div>

                            <div className="bg-accent/50 rounded-xl p-4">
                                <div className="flex items-center justify-center gap-2 mb-2">
                                    <Users className="w-5 h-5 text-primary" />
                                    <span className="text-sm font-medium">
                                        대기 중인 인원
                                    </span>
                                </div>
                                <p className="text-2xl font-bold">
                                    {totalWaiting.toLocaleString()}명
                                </p>
                            </div>
                        </div>

                        {/* Live indicator */}
                        <div className="flex items-center justify-center gap-2 text-sm text-muted-foreground">
                            <div className="flex items-center gap-2">
                                <div className="w-2 h-2 bg-green-500 rounded-full animate-pulse" />
                                <span>실시간으로 업데이트 중</span>
                            </div>
                        </div>
                    </div>
                </Card>

                {/* Tips Card */}
                <Card className="border-primary/20 bg-accent/30">
                    <h3 className="text-lg font-bold mb-4 flex items-center gap-2">
                        <AlertCircle className="w-5 h-5 text-primary" />
                        대기 안내
                    </h3>
                    <ul className="space-y-3 text-sm text-muted-foreground">
                        <li className="flex items-start gap-2">
                            <span className="text-primary font-bold">•</span>
                            <span>
                                대기 중 새로고침을 하시면 순번이 변경될 수
                                있습니다.
                            </span>
                        </li>
                        <li className="flex items-start gap-2">
                            <span className="text-primary font-bold">•</span>
                            <span>
                                여러 기기에서 동시에 접속하면 순서가 지연될 수
                                있습니다.
                            </span>
                        </li>
                        <li className="flex items-start gap-2">
                            <span className="text-primary font-bold">•</span>
                            <span>
                                대기 시간이 변동될 수 있으니 참고해주세요.
                            </span>
                        </li>
                        <li className="flex items-start gap-2">
                            <span className="text-primary font-bold">•</span>
                            <span>입장 후 5분 내 좌석을 선택해야 합니다.</span>
                        </li>
                    </ul>
                </Card>

                {/* System Status */}
                <div className="flex items-center justify-center gap-6 text-sm">
                    <div className="flex items-center gap-2">
                        <div className="w-3 h-3 bg-green-500 rounded-full" />
                        <span className="text-muted-foreground">
                            시스템 정상
                        </span>
                    </div>
                    <div className="flex items-center gap-2">
                        <TrendingDown className="w-4 h-4 text-green-500" />
                        <span className="text-muted-foreground">
                            대기열 감소 중
                        </span>
                    </div>
                </div>
            </div>
        </Layout>
    );
}
