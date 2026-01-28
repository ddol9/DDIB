import { createContext, useContext, useMemo, useState } from 'react';

const NotificationContext = createContext(null);

const initialNotifications = [
  {
    id: 1,
    type: 'exchange_request',
    title: '좌석 교환 요청',
    message: '박**님이 R석 C12 좌석 교환을 요청했습니다.',
    time: '5분 전',
    isRead: false,
  },
  {
    id: 2,
    type: 'exchange_accepted',
    title: '교환 수락',
    message: '김**님이 교환 요청을 수락했습니다.',
    time: '1시간 전',
    isRead: false,
  },
  {
    id: 3,
    type: 'booking_reminder',
    title: '공연 알림',
    message: '뮤지컬 공연이 3시간 남았습니다.',
    time: '2시간 전',
    isRead: true,
  },
];

export function NotificationProvider({ children }) {
  const [notifications, setNotifications] = useState(initialNotifications);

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
  }), [notifications]);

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