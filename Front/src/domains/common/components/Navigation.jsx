import { useEffect, useState } from 'react';
import { User, LogOut, ChevronDown } from 'lucide-react';
import { useLocation, useNavigate } from 'react-router-dom';
import { Button } from '@/shared/ui/Button';
import { fetchAuthMe, logout } from '@/domains/auth/api/auth.api';
import { clearAuth } from '@/shared/storage/authStorage';
import { paths } from '@/app/router/paths';
import { NotificationMenu } from '@/domains/common/components/NotificationMenu';

export function Navigation({ currentPage = 'home' }) {
  const navigate = useNavigate();
  const location = useLocation();
  const [isDropdownOpen, setIsDropdownOpen] = useState(false);
  const [isAuthenticated, setIsAuthenticated] = useState(false);
  const [isAuthChecked, setIsAuthChecked] = useState(false);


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
                <NotificationMenu />

                <div className="relative">
                  <button
                    onClick={() => {
                      setIsDropdownOpen(!isDropdownOpen);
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
