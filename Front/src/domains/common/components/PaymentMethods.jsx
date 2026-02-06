import { CreditCard } from 'lucide-react';
import { Card } from '@/shared/ui/Card';
import { Button } from '@/shared/ui/Button';

export function PaymentMethods() {
    const savedCards = [
        {
            id: 1,
            type: '신한카드',
            number: '****1234',
            expiry: '2026.12',
        },
    ];

    return (
        <Card>
            <div className="flex items-center justify-between mb-6">
                <h2 className="text-2xl font-bold">결제 수단</h2>
                <Button variant="outline" size="sm">
                    <CreditCard className="w-4 h-4" />
                    카드 추가
                </Button>
            </div>

            <div className="space-y-4">
                {savedCards.map((card) => (
                    <div
                        key={card.id}
                        className="p-4 border-2 border-primary bg-accent rounded-xl"
                    >
                        <div className="flex items-center justify-between mb-3">
                            <div className="flex items-center gap-3">
                                <div className="w-10 h-10 bg-primary rounded-lg flex items-center justify-center">
                                    <CreditCard className="w-5 h-5 text-white" />
                                </div>
                                <div>
                                    <p className="font-medium">{card.type}</p>
                                    <p className="text-sm text-muted-foreground">{card.number}</p>
                                </div>
                            </div>
                            <span className="px-3 py-1 bg-primary text-white rounded-full text-xs font-medium">
                                기본
                            </span>
                        </div>
                        <div className="flex items-center justify-between pt-3 border-t border-border">
                            <span className="text-sm text-muted-foreground">
                                유효기간: {card.expiry}
                            </span>
                            <div className="flex gap-2">
                                <Button variant="ghost" size="sm">
                                    수정
                                </Button>
                                <Button variant="ghost" size="sm" className="text-destructive">
                                    삭제
                                </Button>
                            </div>
                        </div>
                    </div>
                ))}

                <div className="bg-secondary rounded-xl p-4 text-center text-sm text-muted-foreground">
                    <p>
                        저장된 카드 정보는 안전하게 암호화되어 보관됩니다.
                        <br />
                        PCI DSS 인증을 받은 결제 시스템을 사용합니다.
                    </p>
                </div>
            </div>
        </Card>
    );
}
