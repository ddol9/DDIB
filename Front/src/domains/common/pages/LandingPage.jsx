import { Ticket, Sparkles, Shield, Zap } from 'lucide-react';
import { Button } from '@/shared/ui/Button';
import { motion } from 'framer-motion';
import { useNavigate } from 'react-router-dom';
import { paths } from '@/app/router/paths';

export function LandingPage() {
  const navigate = useNavigate();
  // Animation Variants
  const containerVariants = {
    hidden: { opacity: 0 },
    visible: {
      opacity: 1,
      transition: {
        staggerChildren: 0.2,
      },
    },
  };

  const itemVariants = {
    hidden: { opacity: 0, y: 30 },
    visible: {
      opacity: 1,
      y: 0,
      transition: { duration: 0.6, ease: 'easeOut' },
    },
  };

  const floatingAnimation = {
    y: [0, -20, 0],
    transition: {
      duration: 4,
      repeat: Infinity,
      ease: 'easeInOut',
    },
  };

  return (
    <div className="min-h-screen bg-background">
      {/* Hero Section */}
      <div className="relative overflow-hidden">
        <div className="max-w-[1200px] mx-auto px-6 pt-20 pb-32">
          <motion.div
            className="grid grid-cols-2 gap-16 items-center"
            initial="hidden"
            animate="visible"
            variants={containerVariants}
          >
            {/* Left Content */}
            <div className="space-y-8">
              <motion.div variants={itemVariants} className="inline-block px-4 py-2 bg-accent rounded-full">
                <span className="text-primary font-medium">빠르고 안전한 티켓팅</span>
              </motion.div>

              <motion.h1 variants={itemVariants} className="text-6xl font-bold leading-tight">
                DDIB - Smart
                <br />
                <span className="bg-gradient-to-r from-primary to-[#9BB9FF] bg-clip-text text-transparent">
                  Ticketing
                </span>
                <br />
                Experience
              </motion.h1>

              <motion.p variants={itemVariants} className="text-xl text-muted-foreground">
                공연 예매부터 교환까지, DDIB에서 한 번에 해결하세요.
              </motion.p>

              <motion.div variants={itemVariants} className="flex gap-4">
                <motion.div whileHover={{ scale: 1.05 }} whileTap={{ scale: 0.95 }}>
                  <Button size="lg" onClick={() => navigate(paths.home)}>
                    <Ticket className="w-5 h-5" />
                    공연 보러가기
                  </Button>
                </motion.div>
                <motion.div whileHover={{ scale: 1.05 }} whileTap={{ scale: 0.95 }}>
                  <Button variant="outline" size="lg" onClick={() => navigate(paths.login)}>
                    로그인
                  </Button>
                </motion.div>
              </motion.div>

              {/* Stats */}
              <motion.div variants={itemVariants} className="flex gap-8 pt-8">
                <div>
                  <div className="text-3xl font-bold text-foreground">50K+</div>
                  <div className="text-sm text-muted-foreground">누적 회원</div>
                </div>
                <div>
                  <div className="text-3xl font-bold text-foreground">200+</div>
                  <div className="text-sm text-muted-foreground">파트너 공연장</div>
                </div>
                <div>
                  <div className="text-3xl font-bold text-foreground">99.9%</div>
                  <div className="text-sm text-muted-foreground">만족도</div>
                </div>
              </motion.div>
            </div>

            {/* Right Illustration */}
            <div className="relative">
              <motion.div
                initial={{ opacity: 0, scale: 0.8 }}
                animate={{ opacity: 1, scale: 1 }}
                transition={{ duration: 0.8 }}
                className="relative w-full h-[500px] rounded-3xl overflow-hidden bg-gradient-to-br from-primary/10 to-[#9BB9FF]/10 flex items-center justify-center"
              >
                <motion.div animate={floatingAnimation} className="relative">
                  <div className="absolute inset-0 bg-gradient-to-br from-primary to-[#9BB9FF] blur-3xl opacity-30 animate-pulse" />
                  <Ticket className="w-48 h-48 text-primary relative z-10" />
                </motion.div>
              </motion.div>

              {/* Floating elements */}
              <motion.div
                animate={{ y: [0, -15, 0] }}
                transition={{ duration: 3, repeat: Infinity, delay: 0.5 }}
                className="absolute top-10 right-10 bg-white rounded-2xl p-4 shadow-lg"
              >
                <Sparkles className="w-6 h-6 text-primary" />
              </motion.div>
              <motion.div
                animate={{ y: [0, -10, 0] }}
                transition={{ duration: 3.5, repeat: Infinity, delay: 1 }}
                className="absolute bottom-10 left-10 bg-white rounded-2xl p-4 shadow-lg"
              >
                <Shield className="w-6 h-6 text-primary" />
              </motion.div>
            </div>
          </motion.div>
        </div>

        {/* Background decoration */}
        <div className="absolute top-0 right-0 w-1/3 h-full bg-gradient-to-l from-accent to-transparent -z-10" />
      </div>

      {/* Features Section */}
      <div className="max-w-[1200px] mx-auto px-6 py-24">
        <motion.div
          initial={{ opacity: 0, y: 30 }}
          whileInView={{ opacity: 1, y: 0 }}
          viewport={{ once: true }}
          transition={{ duration: 0.6 }}
          className="text-center mb-16"
        >
          <h2 className="text-4xl font-bold mb-4">DDIB에서 가능한 일들</h2>
          <p className="text-xl text-muted-foreground">티켓팅을 더 쉽고 안전하게 만드는 핵심 기능들</p>
        </motion.div>

        <div className="grid grid-cols-3 gap-8">
          {[
            {
              icon: Zap,
              title: '빠른 예매/교환',
              desc: '실시간 잔여 좌석과 검증된 교환으로 더 빠르게 결정하세요.',
            },
            {
              icon: Shield,
              title: '안전한 거래',
              desc: '검증된 프로세스와 보안 결제로 안심하고 거래할 수 있어요.',
            },
            {
              icon: Sparkles,
              title: '맞춤 추천',
              desc: '취향 기반 추천으로 놓치고 싶지 않은 공연을 발견하세요.',
            },
          ].map((feature, index) => (
            <motion.div
              key={index}
              initial={{ opacity: 0, y: 30 }}
              whileInView={{ opacity: 1, y: 0 }}
              viewport={{ once: true }}
              transition={{ duration: 0.6, delay: index * 0.2 }}
              whileHover={{ y: -10 }}
              className="bg-card rounded-2xl p-8 border border-border hover:shadow-lg transition-shadow"
            >
              <div className="w-12 h-12 rounded-xl bg-gradient-to-br from-primary to-[#9BB9FF] flex items-center justify-center mb-4">
                <feature.icon className="w-6 h-6 text-white" />
              </div>
              <h3 className="text-xl font-bold mb-3">{feature.title}</h3>
              <p className="text-muted-foreground">{feature.desc}</p>
            </motion.div>
          ))}
        </div>
      </div>

      {/* CTA Section */}
      <div className="max-w-[1200px] mx-auto px-6 pb-24">
        <motion.div
          initial={{ opacity: 0, scale: 0.95 }}
          whileInView={{ opacity: 1, scale: 1 }}
          viewport={{ once: true }}
          transition={{ duration: 0.6 }}
          className="bg-gradient-to-r from-primary to-[#9BB9FF] rounded-3xl p-16 text-center text-white"
        >
          <h2 className="text-4xl font-bold mb-4">지금 시작할까요?</h2>
          <p className="text-xl mb-8 opacity-90">
            회원가입 후 더 많은 혜택을 경험하세요.
          </p>
          <div className="flex gap-4 justify-center">
            <motion.div whileHover={{ scale: 1.05 }} whileTap={{ scale: 0.95 }}>
              <Button
                variant="secondary"
                size="lg"
                onClick={() => navigate(paths.login)}
                className="bg-white text-primary hover:bg-white/90"
              >
                회원가입
              </Button>
            </motion.div>
            <motion.div whileHover={{ scale: 1.05 }} whileTap={{ scale: 0.95 }}>
              <Button
                variant="outline"
                size="lg"
                onClick={() => navigate(paths.performances)}
                className="border-white text-white hover:bg-white/10"
              >
                공연 둘러보기
              </Button>
            </motion.div>
          </div>
        </motion.div>
      </div>
    </div>
  );
}
