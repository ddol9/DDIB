import { Layout } from '@/domains/common/components/Layout';
import { Card } from '@/shared/ui/Card';
import { Button } from '@/shared/ui/Button';
import { ArrowLeftRight, MapPin, Sparkles, Shield, Clock } from 'lucide-react';
import { useNavigate } from 'react-router-dom';
import { paths } from '@/app/router/paths';

export function ExchangeLoungePage() {
  const navigate = useNavigate();
  return (
    <Layout currentPage="exchange">
      <div className="space-y-12 pb-12">
        {/* Hero Section */}
        <div className="text-center py-12 px-4 bg-gradient-to-b from-primary/10 to-transparent rounded-3xl">
          <div className="max-w-3xl mx-auto space-y-6">
            <div className="inline-flex items-center gap-2 px-4 py-2 bg-primary/10 rounded-full text-primary font-medium text-sm mb-4">
              <Sparkles className="w-4 h-4" />
              <span>안전한 티켓 교환 라운지</span>
            </div>
            <h1 className="text-4xl md:text-5xl font-bold bg-clip-text text-transparent bg-gradient-to-r from-primary to-[#9BB9FF]">
              DDIB 교환 라운지
            </h1>
            <p className="text-xl text-muted-foreground leading-relaxed">
              복잡한 과정 없이 빠르게<br className="md:hidden" />
              안전한 교환을 위해 DDIB가 중간에서 검증하는 1:1 Atomic Swap을 제공합니다.
            </p>
            <div className="pt-4">
              <Button
                size="lg"
                className="text-lg px-8 py-6 shadow-lg shadow-primary/25 hover:shadow-primary/40 transition-all"
                onClick={() => navigate(paths.myTickets)}
              >
                내 티켓에서 교환하기
                <ArrowLeftRight className="ml-2 w-5 h-5" />
              </Button>
            </div>
          </div>
        </div>

        {/* How It Works */}
        <div className="grid md:grid-cols-3 gap-8">
          <Card className="text-center p-8 hover:shadow-lg transition-all border-primary/10">
            <div className="w-16 h-16 bg-primary/10 rounded-2xl flex items-center justify-center mx-auto mb-6">
              <MapPin className="w-8 h-8 text-primary" />
            </div>
            <h3 className="text-xl font-bold mb-3">1. 교환 요청</h3>
            <p className="text-muted-foreground">
              '교환 라운지'에서 원하는 티켓을 찾고<br />
              내 티켓으로 교환을 요청하세요.
            </p>
          </Card>

          <Card className="text-center p-8 hover:shadow-lg transition-all border-primary/10">
            <div className="w-16 h-16 bg-primary/10 rounded-2xl flex items-center justify-center mx-auto mb-6">
              <Sparkles className="w-8 h-8 text-primary" />
            </div>
            <h3 className="text-xl font-bold mb-3">2. 교환 매칭</h3>
            <p className="text-muted-foreground">
              교환 라운지에서 조건이 맞으면<br />
              상대와 자동으로 매칭됩니다.
            </p>
          </Card>

          <Card className="text-center p-8 hover:shadow-lg transition-all border-primary/10">
            <div className="w-16 h-16 bg-primary/10 rounded-2xl flex items-center justify-center mx-auto mb-6">
              <ArrowLeftRight className="w-8 h-8 text-primary" />
            </div>
            <h3 className="text-xl font-bold mb-3">3. 1:1 교환</h3>
            <p className="text-muted-foreground">
              서로 동의하면 바로 교환이 진행되고<br />
              티켓이 안전하게 교체됩니다.
            </p>
          </Card>
        </div>

        {/* Features */}
        <div className="bg-secondary/50 rounded-3xl p-8 md:p-12">
          <div className="grid md:grid-cols-2 gap-12 items-center">
            <div className="space-y-6">
              <h2 className="text-3xl font-bold">
                DDIB 교환의 강점
              </h2>
              <div className="space-y-4">
                <div className="flex gap-4">
                  <div className="w-12 h-12 bg-white rounded-xl flex items-center justify-center flex-shrink-0 shadow-sm">
                    <Shield className="w-6 h-6 text-primary" />
                  </div>
                  <div>
                    <h3 className="font-bold text-lg mb-1">안전한 교환</h3>
                    <p className="text-muted-foreground">
                      거래 전후 검증으로 사기 위험을 낮추고,<br />
                      신뢰할 수 있는 교환 경험을 제공합니다.
                    </p>
                  </div>
                </div>
                <div className="flex gap-4">
                  <div className="w-12 h-12 bg-white rounded-xl flex items-center justify-center flex-shrink-0 shadow-sm">
                    <Clock className="w-6 h-6 text-primary" />
                  </div>
                  <div>
                    <h3 className="font-bold text-lg mb-1">즉시 매칭</h3>
                    <p className="text-muted-foreground">
                      조건이 맞는 상대를 빠르게 찾고,<br />
                      교환 요청부터 완료까지 간편합니다.
                    </p>
                  </div>
                </div>
              </div>
            </div>
            <div className="relative h-64 md:h-full min-h-[300px] bg-gradient-to-br from-primary/20 to-[#9BB9FF]/20 rounded-2xl flex items-center justify-center overflow-hidden">
              {/* Decorative Element */}
              <div className="absolute inset-0 flex items-center justify-center opacity-30">
                <ArrowLeftRight className="w-48 h-48 text-primary animate-pulse" />
              </div>
              <div className="relative bg-white p-6 rounded-2xl shadow-xl transform rotate-3">
                <div className="flex items-center gap-4 mb-4">
                  <div className="w-10 h-10 bg-primary rounded-full flex items-center justify-center text-white font-bold">A</div>
                  <ArrowLeftRight className="w-6 h-6 text-muted-foreground" />
                  <div className="w-10 h-10 bg-[#9BB9FF] rounded-full flex items-center justify-center text-white font-bold">B</div>
                </div>
                <p className="text-center font-bold text-primary">Exchange Complete!</p>
              </div>
            </div>
          </div>
        </div>
      </div>
    </Layout>
  );
}


