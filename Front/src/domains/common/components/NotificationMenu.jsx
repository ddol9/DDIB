import { useState } from 'react';
import { Bell, Check } from 'lucide-react';
import { useNavigate } from 'react-router-dom';
import { paths } from '@/app/router/paths';
import { useNotifications } from '@/app/providers/NotificationProvider';

export function NotificationMenu() {
  const navigate = useNavigate();
  const [isNotificationOpen, setIsNotificationOpen] = useState(false);
  const {
    notifications,
    markNotificationAsRead,
    markAllNotificationsAsRead,
    loadNotifications,
    hasNext,
    nextCursor,
    isLoading,
    loadError,
  } = useNotifications();

  const unreadCount = notifications.filter(notification => !notification.isRead).length;

  const handleNotificationClick = (notification) => {
    markNotificationAsRead(notification.id);

    if (notification.type === 'SWAP_REQUEST_RECEIVED') {
      navigate(paths.exchange);
    }

    setIsNotificationOpen(false);
  };

  const handleMarkAllAsRead = () => {
    markAllNotificationsAsRead();
  };

  return (
    <div className="relative">
      <button
        onClick={() => setIsNotificationOpen(!isNotificationOpen)}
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
              {loadError && (
                <div className="px-4 py-4 text-center text-sm text-destructive">
                  {loadError}
                </div>
              )}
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
                      {/* <button
                        onClick={(event) => {
                          event.stopPropagation();
                          markNotificationAsRead(notification.id);
                          navigate(paths.profile);
                          setIsNotificationOpen(false);
                        }}
                        className="text-xs text-muted-foreground hover:text-primary transition-colors"
                      >
                        알림 상세
                      </button> */}
                    </div>
                  </div>
                ))
              ) : (
                <div className="px-4 py-8 text-center text-muted-foreground">
                  {isLoading ? '알림을 불러오는 중입니다...' : '새로운 알림이 없습니다'}
                </div>
              )}
            </div>
            {hasNext && (
              <button
                onClick={() => loadNotifications({ cursor: nextCursor })}
                className="w-full px-4 py-3 text-center text-sm text-muted-foreground hover:bg-secondary transition-colors border-t border-border"
              >
                더 보기
              </button>
            )}
            {/* <button
              onClick={() => {
                navigate(paths.profile);
                setIsNotificationOpen(false);
              }}
              className="w-full px-4 py-3 text-center text-sm text-primary font-medium hover:bg-secondary transition-colors border-t border-border"
            >
              모든 알림 보기
            </button> */}
          </div>
        </>
      )}
    </div>
  );
}
