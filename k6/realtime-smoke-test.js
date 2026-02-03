import ws from 'k6/ws';
import { check, sleep } from 'k6';

// ==================== 설정 ====================
const BASE_URL = 'ws://localhost:8087/ws';
const PERFORMANCE_ID = 1;
const OPTION_ID = 1;

// ==================== 스모크 테스트 ====================
export const options = {
  vus: 5,
  duration: '30s',
};

// ==================== SockJS 헬퍼 ====================
function randomString(length) {
  const chars = 'abcdefghijklmnopqrstuvwxyz0123456789';
  let result = '';
  for (let i = 0; i < length; i++) {
    result += chars.charAt(Math.floor(Math.random() * chars.length));
  }
  return result;
}

// SockJS는 메시지를 배열로 감싸서 전송
function sockjsSend(socket, data) {
  socket.send(JSON.stringify([data]));
}

// STOMP 프레임 생성
function createStompFrame(command, headers = {}, body = '') {
  let frame = command + '\n';
  for (const [key, value] of Object.entries(headers)) {
    frame += `${key}:${value}\n`;
  }
  frame += '\n' + body + '\0';
  return frame;
}

function parseStompFrame(data) {
  // SockJS 배열 언래핑
  let content = data;
  if (data.startsWith('a[')) {
    try {
      const arr = JSON.parse(data.substring(1));
      content = arr[0] || '';
    } catch (e) {
      content = data;
    }
  }

  const nullIndex = content.indexOf('\0');
  const frameContent = nullIndex !== -1 ? content.substring(0, nullIndex) : content;

  const lines = frameContent.split('\n');
  const command = lines[0];
  const headers = {};
  let bodyStartIndex = 1;

  for (let i = 1; i < lines.length; i++) {
    if (lines[i] === '') {
      bodyStartIndex = i + 1;
      break;
    }
    const colonIndex = lines[i].indexOf(':');
    if (colonIndex !== -1) {
      headers[lines[i].substring(0, colonIndex)] = lines[i].substring(colonIndex + 1);
    }
  }

  const body = lines.slice(bodyStartIndex).join('\n');
  return { command, headers, body };
}

// ==================== 메인 ====================
export default function () {
  const userId = __VU;
  const seatId = userId;

  // SockJS WebSocket URL
  const serverId = Math.floor(Math.random() * 1000);
  const sessionId = randomString(8);
  const url = `${BASE_URL}/${serverId}/${sessionId}/websocket?performanceId=${PERFORMANCE_ID}&optionId=${OPTION_ID}&userId=${userId}`;

  console.log(`[VU ${userId}] Connecting to: ${url}`);

  const res = ws.connect(url, {}, function (socket) {
    let subId = 0;
    let stompConnected = false;

    socket.on('open', () => {
      console.log(`[VU ${userId}] WebSocket 연결됨, SockJS open frame 대기 중...`);
    });

    socket.on('message', (data) => {
      console.log(`[VU ${userId}] 수신: ${data.substring(0, 100)}`);

      // SockJS open frame
      if (data === 'o') {
        console.log(`[VU ${userId}] SockJS open frame 수신, STOMP CONNECT 전송`);
        sockjsSend(socket, createStompFrame('CONNECT', {
          'accept-version': '1.2',
          'heart-beat': '10000,10000',
        }));
        return;
      }

      // SockJS heartbeat
      if (data === 'h') {
        return;
      }

      // SockJS close
      if (data.startsWith('c[')) {
        console.log(`[VU ${userId}] SockJS close frame: ${data}`);
        return;
      }

      // STOMP 메시지 (a["..."] 형식)
      if (data.startsWith('a[')) {
        const frame = parseStompFrame(data);

        if (frame.command === 'CONNECTED') {
          stompConnected = true;
          console.log(`[VU ${userId}] STOMP CONNECTED`);

          // 구독
          sockjsSend(socket, createStompFrame('SUBSCRIBE', {
            'id': `sub-${subId++}`,
            'destination': `/user/queue/seats`,
          }));

          sockjsSend(socket, createStompFrame('SUBSCRIBE', {
            'id': `sub-${subId++}`,
            'destination': `/topic/seats.${PERFORMANCE_ID}.${OPTION_ID}`,
          }));

          // 초기 상태 요청
          sleep(0.1);
          sockjsSend(socket, createStompFrame('SEND', {
            'destination': '/app/seats/init',
            'content-type': 'application/json',
          }, '{}'));
          console.log(`[VU ${userId}] 초기 상태 요청 전송`);
        }

        if (frame.command === 'MESSAGE') {
          try {
            const msg = JSON.parse(frame.body);
            console.log(`[VU ${userId}] 메시지: ${msg.type}`);

            if (msg.type === 'INITIAL_STATE') {
              console.log(`[VU ${userId}] 초기 상태 수신 - 점유: ${msg.occupiedSeats?.length || 0}`);

              // 좌석 Lock
              sleep(0.5);
              sockjsSend(socket, createStompFrame('SEND', {
                'destination': '/app/seats/lock',
                'content-type': 'application/json',
              }, JSON.stringify({
                performanceId: PERFORMANCE_ID,
                optionId: OPTION_ID,
                seatIds: [seatId],
              })));
              console.log(`[VU ${userId}] 좌석 ${seatId} Lock 요청`);
            }

            if (msg.type === 'LOCK_SUCCESS') {
              console.log(`[VU ${userId}] ✓ 좌석 Lock 성공!`);
            }

            if (msg.type === 'LOCK_FAILED') {
              console.log(`[VU ${userId}] ✗ Lock 실패: ${msg.reason}`);
            }
          } catch (e) {
            // JSON 파싱 실패
          }
        }

        if (frame.command === 'ERROR') {
          console.log(`[VU ${userId}] STOMP ERROR: ${frame.body}`);
        }
      }
    });

    socket.on('error', (e) => {
      console.log(`[VU ${userId}] WebSocket 에러: ${e}`);
    });

    socket.on('close', () => {
      console.log(`[VU ${userId}] WebSocket 종료`);
    });

    socket.setTimeout(function () {
      if (stompConnected) {
        sockjsSend(socket, createStompFrame('DISCONNECT', {}));
      }
      socket.close();
    }, 10000);
  });

  check(res, { 'WebSocket 연결 성공 (101)': (r) => r && r.status === 101 });
  sleep(1);
}
