import { createContext, useContext, useEffect, useMemo, useState } from 'react';
import { getNotifications } from '@/domains/common/api/notification.api';

const NotificationContext = createContext(null);

const formatEventTime = (value) => {
  if (!value) {
    return '알 수 없음';
  }
  const parsed = new Date(value);
  if (Number.isNaN(parsed.getTime())) {
    return '알 수 없음';
  }
  return parsed.toLocaleString('ko-KR', {
    year: 'numeric',
    month: '2-digit',
    day: '2-digit',
    hour: '2-digit',
    minute: '2-digit',
    hour12: false,
  });
};

const buildNotificationMessage = (item) => {
  if (item.type === 'SWAP_REQUEST_RECEIVED') {
    return `${item.offerSeatLabel || '좌석'} → ${item.targetSeatLabel || '좌석'} 교환 요청이 도착했습니다.`;
  }
  return '새로운 알림이 도착했습니다.';
};

const buildNotificationTitle = (item) => {
  if (item.type === 'SWAP_REQUEST_RECEIVED') {
    return '좌석 교환 요청';
  }
  return '알림';
};

export function NotificationProvider({ children }) {
  const [notifications, setNotifications] = useState([]);
  const [nextCursor, setNextCursor] = useState(null);
  const [hasNext, setHasNext] = useState(false);
  const [isLoading, setIsLoading] = useState(false);
  const [loadError, setLoadError] = useState('');

  const loadNotifications = async ({ cursor } = {}) => {
    setIsLoading(true);
    setLoadError('');
    try {
      const response = await getNotifications({ cursor });
      const items = Array.isArray(response?.items) ? response.items : [];
      const mapped = items.map((item) => ({
        id: `${item.type}-${item.sourceId || item.requestId || item.swapId}-${item.eventAt}`,
        type: item.type,
        title: buildNotificationTitle(item),
        message: buildNotificationMessage(item),
        time: formatEventTime(item.eventAt),
        isRead: false,
        raw: item,
      }));
      setNotifications(prev => (cursor ? [...prev, ...mapped] : mapped));
      setNextCursor(response?.nextCursor || null);
      setHasNext(Boolean(response?.hasNext));
    } catch (error) {
      setLoadError('알림을 불러오지 못했습니다.');
    } finally {
      setIsLoading(false);
    }
  };

  useEffect(() => {
    loadNotifications();
  }, []);

  const markNotificationAsRead = (notificationId) => {
    setNotifications(prev =>
      prev.map(notification =>
        notification.id === notificationId
          ? { ...notification, isRead: true }
          : notification
      )
    );
  };

  const markAllNotificationsAsRead = () => {
    setNotifications(prev => prev.map(notification => ({ ...notification, isRead: true })));
  };

  const value = useMemo(() => ({
    notifications,
    markNotificationAsRead,
    markAllNotificationsAsRead,
    loadNotifications,
    nextCursor,
    hasNext,
    isLoading,
    loadError,
  }), [notifications, nextCursor, hasNext, isLoading, loadError]);

  return (
    <NotificationContext.Provider value={value}>
      {children}
    </NotificationContext.Provider>
  );
}

export function useNotifications() {
  const context = useContext(NotificationContext);
  if (!context) {
    throw new Error('useNotifications는 NotificationProvider 내부에서만 사용할 수 있습니다.');
  }
  return context;
}
