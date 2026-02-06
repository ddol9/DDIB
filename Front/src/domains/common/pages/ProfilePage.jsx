import { useEffect,useState } from 'react';
import { useLocation, useNavigate } from 'react-router-dom';
import { paths } from '@/app/router/paths';
import { Layout } from '@/domains/common/components/Layout';
import { Card } from '@/shared/ui/Card';
import { logout } from '@/domains/auth/api/auth.api';
import { clearAuth } from '@/shared/storage/authStorage';
import { ProfileManager } from '@/domains/common/components/ProfileManager';
import { MyReservations } from '@/domains/common/components/MyReservations';
import { NotificationSettings } from '@/domains/common/components/NotificationSettings';
import { PaymentMethods } from '@/domains/common/components/PaymentMethods';
import {
  User,
  Bell,
  CreditCard,
  ChevronRight,
  Calendar,
} from 'lucide-react';

const PROFILE_SECTIONS = ['profile', 'bookings', 'notifications', 'payment'];

export function ProfilePage() {
  const location = useLocation();
  const navigate = useNavigate();
  const [activeSection, setActiveSection] = useState(() => {
    const section = location.state?.section;
    return PROFILE_SECTIONS.includes(section) ? section : 'profile';
  });

  useEffect(() => {
    const section = location.state?.section;
    if (PROFILE_SECTIONS.includes(section)) {
      setActiveSection(section);
    }
  }, [location.state]);

  const handleLogout = async () => {
    try {
      await logout();
    } finally {
      clearAuth();
      navigate(paths.login, { replace: true });
    }
  };

  const menuItems = [
    { id: 'profile', label: '프로필 관리', icon: User },
    { id: 'bookings', label: '나의 예매 내역', icon: Calendar },
    { id: 'notifications', label: '알림 설정', icon: Bell },
    { id: 'payment', label: '결제 수단', icon: CreditCard },
  ];


  
  return (
    <Layout currentPage="profile">
      <div className="space-y-6">
        {/* Header */}
        <div>
          <h1 className="text-4xl font-bold mb-2">마이페이지</h1>
          <p className="text-muted-foreground">계정 정보 및 설정을 관리하세요</p>
        </div>

        <div className="grid grid-cols-[280px_1fr] gap-6">
          {/* Left Sidebar Menu */}
          <Card padding="sm">
            <nav className="space-y-1">
              {menuItems.map((item) => {
                const Icon = item.icon;
                return (
                  <button
                    key={item.id}
                    onClick={() => setActiveSection(item.id)}
                    className={`w-full flex items-center gap-3 px-4 py-3 rounded-lg transition-colors ${activeSection === item.id
                      ? 'bg-primary text-white'
                      : 'text-foreground hover:bg-secondary'
                      }`}
                  >
                    <Icon className="w-5 h-5" />
                    <span className="flex-1 text-left">{item.label}</span>
                    <ChevronRight className="w-4 h-4" />
                  </button>
                );
              })}

              <div className="pt-4 border-t border-border mt-4">
                <button
                  onClick={handleLogout}
                  className="w-full flex items-center gap-3 px-4 py-3 rounded-lg text-destructive hover:bg-destructive/10 transition-colors"
                >
                  <span className="flex-1 text-left">로그아웃</span>
                </button>
              </div>
            </nav>
          </Card>

          {/* Right Content Panel */}
          <div className="space-y-6">
            {activeSection === 'profile' && <ProfileManager />}
            {activeSection === 'bookings' && <MyReservations />}
            {activeSection === 'notifications' && <NotificationSettings />}
            {activeSection === 'payment' && <PaymentMethods />}
          </div>
        </div>
      </div>
    </Layout>
  );
}







