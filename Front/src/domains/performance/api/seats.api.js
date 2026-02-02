import SockJS from 'sockjs-client';
import { Client } from '@stomp/stompjs';

/**
 * RealTime WebSocket connection for seat management
 * Uses STOMP over SockJS
 */
export const createSeatWebSocket = ({
  performanceId,
  optionId,
  queueToken,
  onInitialState,
  onSeatLocked,
  onSeatReleased,
  onSeatExpired,
  onLockSuccess,
  onLockFailed,
  onError,
  onConnect,
  onDisconnect,
}) => {
  let stompClient = null;
  let roomSubscription = null;
  let userSubscription = null;

  const wsUrl = `http://localhost:8087/ws?queueToken=${encodeURIComponent(queueToken)}&performanceId=${performanceId}&optionId=${optionId}`;

  stompClient = new Client({
    webSocketFactory: () => new SockJS(wsUrl),
    debug: () => {},
    reconnectDelay: 5000,
    heartbeatIncoming: 4000,
    heartbeatOutgoing: 4000,
  });

  stompClient.onConnect = () => {
    // Subscribe to room broadcasts (other users' actions)
    roomSubscription = stompClient.subscribe(
      `/topic/seats.${performanceId}.${optionId}`,
      (message) => {
        try {
          const data = JSON.parse(message.body);
          switch (data.type) {
            case 'SEAT_LOCKED':
              onSeatLocked?.(data.seatIds);
              break;
            case 'SEAT_RELEASED':
              onSeatReleased?.(data.seatIds);
              break;
            case 'SEAT_SOLD':
              onSeatLocked?.(data.seatIds);
              break;
            case 'SEAT_EXPIRED':
              onSeatExpired?.(data.seatIds);
              break;
          }
        } catch (e) {
          // ignore parse error
        }
      }
    );

    // Subscribe to personal messages (lock results)
    userSubscription = stompClient.subscribe(
      '/user/queue/seats',
      (message) => {
        try {
          const data = JSON.parse(message.body);
          switch (data.type) {
            case 'INITIAL_STATE':
              onInitialState?.({
                occupiedSeats: data.occupiedSeats || [],
                soldSeats: data.soldSeats || [],
                myLockedSeats: data.myLockedSeats || [],
                expiresAt: data.expiresAt,
              });
              break;
            case 'LOCK_SUCCESS':
              onLockSuccess?.({
                seatIds: data.seatIds,
                expiresAt: data.expiresAt,
              });
              break;
            case 'LOCK_FAILED':
              onLockFailed?.({
                failedSeatIds: data.failedSeatIds,
                reason: data.reason,
              });
              break;
          }
        } catch (e) {
          // ignore parse error
        }
      }
    );

    // Request initial state
    stompClient.publish({
      destination: '/app/seats/init',
      body: '',
    });

    onConnect?.();
  };

  stompClient.onStompError = (frame) => {
    onError?.(new Error(frame.headers?.message || 'STOMP connection error'));
  };

  stompClient.onWebSocketClose = () => {
    onDisconnect?.();
  };

  stompClient.onWebSocketError = () => {
    onError?.(new Error('WebSocket connection error'));
  };

  // Activate connection
  stompClient.activate();

  return {
    lockSeats: (seatIds) => {
      if (!stompClient?.connected) return;
      stompClient.publish({
        destination: '/app/seats/lock',
        body: JSON.stringify({
          performanceId,
          optionId,
          seatIds,
        }),
      });
    },

    releaseSeats: (seatIds) => {
      if (!stompClient?.connected) return;
      stompClient.publish({
        destination: '/app/seats/release',
        body: JSON.stringify({
          performanceId,
          optionId,
          seatIds,
        }),
      });
    },

    /**
     * 결제 페이지로 이동 전 호출 - 선점 유지를 위해 서버에 알림
     * @returns {Promise<void>} 메시지가 서버에 처리되면 resolve
     */
    goingToPayment: () => {
      return new Promise((resolve) => {
        if (!stompClient?.connected) {
          console.log('[Seats] goingToPayment - not connected, resolving immediately');
          resolve();
          return;
        }

        stompClient.publish({
          destination: '/app/seats/going-to-payment',
          body: '',
        });
        console.log('[Seats] goingToPayment - message sent, waiting for server processing');

        // 서버가 메시지를 처리할 시간을 줌 (300ms)
        setTimeout(() => {
          console.log('[Seats] goingToPayment - done');
          resolve();
        }, 300);
      });
    },

    disconnect: () => {
      if (roomSubscription) roomSubscription.unsubscribe();
      if (userSubscription) userSubscription.unsubscribe();
      if (stompClient) stompClient.deactivate();
    },

    isConnected: () => stompClient?.connected ?? false,
  };
};
