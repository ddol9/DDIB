import { useEffect, useState } from 'react';
import { User, LogOut, ChevronDown, Bell, Check } from 'lucide-react';
import { useLocation, useNavigate } from 'react-router-dom';
import { Button } from '@/shared/ui/Button';
import { fetchAuthMe, logout } from '@/domains/auth/api/auth.api';
import { clearAuth } from '@/shared/storage/authStorage';
import { paths } from '@/app/router/paths';
import { useNotifications } from '@/app/providers/NotificationProvider';

export function Navigation({ currentPage = 'home' }) {
  const navigate = useNavigate();
  const location = useLocation();
  const [isDropdownOpen, setIsDropdownOpen] = useState(false);
  const [isNotificationOpen, setIsNotificationOpen] = useState(false);
  const [isAuthenticated, setIsAuthenticated] = useState(false);
  const [isAuthChecked, setIsAuthChecked] = useState(false);

  const {
    notifications,
    markNotificationAsRead,
    markAllNotificationsAsRead,
  } = useNotifications();

  useEffect(() => {
    let isMounted = true;

    const checkAuth = async () => {
      try {
        const response = await fetchAuthMe();
        if (!isMounted) {
          return;
        }
        setIsAuthenticated(response.ok);
      } catch (error) {
        if (isMounted) {
          setIsAuthenticated(false);
        }
      } finally {
        if (isMounted) {
          setIsAuthChecked(true);
        }
      }
    };

    checkAuth();

    return () => {
      isMounted = false;
    };
  }, [location.pathname]);

  const unreadCount = notifications.filter(notification => !notification.isRead).length;

  const handleNotificationClick = (notification) => {
    markNotificationAsRead(notification.id);

    if (notification.type === 'exchange_request' || notification.type === 'exchange_accepted') {
      handleNavClick(paths.exchange);
    }

    setIsNotificationOpen(false);
  };

  const handleMarkAllAsRead = () => {
    markAllNotificationsAsRead();
  };

  const menuItems = [
    { id: 'home', label: '홈', path: paths.home },
    { id: 'performances', label: '예매', path: paths.performances },
    { id: 'exchange', label: '교환 라운지', path: paths.exchange },
    { id: 'mypage', label: '내 티켓', path: paths.myTickets },
  ];

  const handleNavClick = (path) => {
    navigate(path);
  };

  const handleLogout = async () => {
    try {
      await logout();
    } finally {
      clearAuth();
      setIsAuthenticated(false);
      navigate(paths.login, { replace: true });
    }
  };

  return (
    <>
      <nav className="w-full bg-white border-b border-border fixed top-0 left-0 z-50">
        <div className="max-w-[1200px] mx-auto px-6 h-16 flex items-center justify-between">
          <button
            onClick={() => handleNavClick(paths.home)}
            className="flex items-center gap-2 group"
          >
            <img src="/icon.png" alt="DDIB Logo" className="h-8 w-auto object-contain" />
            <span className="text-2xl font-logo text-primary tracking-wider pt-1">DDIP</span>
          </button>

          <div className="flex gap-8">
            {menuItems.map((item) => (
              <button
                key={item.id}
                onClick={() => handleNavClick(item.path)}
                className={`px-4 py-2 rounded-lg transition-colors ${currentPage === item.id
                  ? 'text-primary bg-accent'
                  : 'text-foreground hover:text-primary hover:bg-accent/50'
                  }`}
              >
                {item.label}
              </button>
            ))}
          </div>

          <div className="flex items-center gap-2">
            {isAuthChecked && !isAuthenticated && (
              <Button variant="outline" size="sm" onClick={() => handleNavClick(paths.login)}>
                로그인
              </Button>
            )}

            {isAuthChecked && isAuthenticated && (
              <>
                <div className="relative">
                  <button
                    onClick={() => {
                      setIsNotificationOpen(!isNotificationOpen);
                      setIsDropdownOpen(false);
                    }}
                    className="relative p-2 rounded-lg hover:bg-secondary transition-colors"
                  >
                    <Bell className="w-5 h-5 text-muted-foreground" />
                    {unreadCount > 0 && (
                      <span className="absolute -top-0.5 -right-0.5 w-5 h-5 bg-destructive text-white text-xs font-bold rounded-full flex items-center justify-center">
                        {unreadCount}
                      </span>
                    )}
                  </button>

                  {isNotificationOpen && (
                    <>
                      <div
                        className="fixed inset-0 z-10"
                        onClick={() => setIsNotificationOpen(false)}
                      />
                      <div className="absolute right-0 top-full mt-2 w-80 bg-white rounded-xl shadow-lg border border-border overflow-hidden z-20">
                        <div className="px-4 py-3 border-b border-border flex items-center justify-between">
                          <span className="font-semibold text-foreground">알림</span>
                          <div className="flex items-center gap-2">
                            {unreadCount > 0 && (
                              <>
                                <span className="text-xs text-primary font-medium">
                                  {unreadCount}개의 새 알림
                                </span>
                                <button
                                  onClick={handleMarkAllAsRead}
                                  className="flex items-center gap-1 text-xs text-muted-foreground hover:text-primary transition-colors"
                                >
                                  <Check className="w-3 h-3" />
                                  모두 읽음
                                </button>
                              </>
                            )}
                          </div>
                        </div>
                        <div className="max-h-80 overflow-y-auto">
                          {notifications.length > 0 ? (
                            notifications.map((notification) => (
                              <div
                                key={notification.id}
                                className={`w-full px-4 py-3 text-left border-b border-border last:border-b-0 ${!notification.isRead ? 'bg-accent/30' : ''
                                  }`}
                              >
                                <button
                                  onClick={() => handleNotificationClick(notification)}
                                  className="w-full text-left hover:opacity-80 transition-opacity"
                                >
                                  <div className="flex items-start gap-3">
                                    <div className={`w-2 h-2 rounded-full mt-2 flex-shrink-0 ${!notification.isRead ? 'bg-primary' : 'bg-transparent'
                                      }`} />
                                    <div className="flex-1 min-w-0">
                                      <p className="font-medium text-sm text-foreground">
                                        {notification.title}
                                      </p>
                                      <p className="text-sm text-muted-foreground mt-0.5 line-clamp-2">
                                        {notification.message}
                                      </p>
                                      <p className="text-xs text-muted-foreground mt-1">
                                        {notification.time}
                                      </p>
                                    </div>
                                  </div>
                                </button>
                                <div className="flex justify-end mt-2">
                                  <button
                                    onClick={(event) => {
                                      event.stopPropagation();
                                      markNotificationAsRead(notification.id);
                                      navigate(paths.profile);
                                      setIsNotificationOpen(false);
                                    }}
                                    className="text-xs text-muted-foreground hover:text-primary transition-colors"
                                  >
                                    알림 상세
                                  </button>
                                </div>
                              </div>
                            ))
                          ) : (
                            <div className="px-4 py-8 text-center text-muted-foreground">
                              새로운 알림이 없습니다
                            </div>
                          )}
                        </div>
                        <button
                          onClick={() => {
                            handleNavClick(paths.profile);
                            setIsNotificationOpen(false);
                          }}
                          className="w-full px-4 py-3 text-center text-sm text-primary font-medium hover:bg-secondary transition-colors border-t border-border"
                        >
                          모든 알림 보기
                        </button>
                      </div>
                    </>
                  )}
                </div>

                <div className="relative">
                  <button
                    onClick={() => {
                      setIsDropdownOpen(!isDropdownOpen);
                      setIsNotificationOpen(false);
                    }}
                    className="flex items-center gap-2 px-3 py-2 rounded-lg hover:bg-secondary transition-colors"
                  >
                    <div className="w-8 h-8 rounded-full bg-gradient-to-br from-primary to-[#9BB9FF] flex items-center justify-center">
                      <User className="w-4 h-4 text-white" />
                    </div>
                    <ChevronDown className="w-4 h-4 text-muted-foreground" />
                  </button>

                  {isDropdownOpen && (
                    <>
                      <div
                        className="fixed inset-0 z-10"
                        onClick={() => setIsDropdownOpen(false)}
                      />
                      <div className="absolute right-0 top-full mt-2 w-48 bg-white rounded-xl shadow-lg border border-border overflow-hidden z-20">
                        <button
                          onClick={() => {
                            handleNavClick(paths.profile);
                            setIsDropdownOpen(false);
                          }}
                          className="w-full px-4 py-3 text-left hover:bg-secondary transition-colors flex items-center gap-3"
                        >
                          <User className="w-4 h-4" />
                          <span>Profile</span>
                        </button>
                        <button
                          onClick={() => {
                            handleLogout();
                            setIsDropdownOpen(false);
                          }}
                          className="w-full px-4 py-3 text-left hover:bg-secondary transition-colors flex items-center gap-3 text-destructive"
                        >
                          <LogOut className="w-4 h-4" />
                          <span>Logout</span>
                        </button>
                      </div>
                    </>
                  )}
                </div>
              </>
            )}
          </div>
        </div>
      </nav>
      <div className="h-16" />
    </>
  );
}