import ws from 'k6/ws';
import { check, sleep } from 'k6';
import { Counter, Trend } from 'k6/metrics';

// ==================== 설정 ====================
const WS_URL = 'ws://localhost:8087/ws';  // RealTime 서버 주소
const PERFORMANCE_ID = 1;
const OPTION_ID = 1;

// ==================== 커스텀 메트릭 ====================
const wsConnectSuccess = new Counter('ws_connect_success');
const wsConnectFailed = new Counter('ws_connect_failed');
const seatLockSuccess = new Counter('seat_lock_success');
const seatLockFailed = new Counter('seat_lock_failed');
const messageLatency = new Trend('message_latency_ms');

// ==================== 테스트 시나리오 ====================
export const options = {
  scenarios: {
    // 시나리오 1: 점진적 부하 증가
    ramping_users: {
      executor: 'ramping-vus',
      startVUs: 0,
      stages: [
        { duration: '30s', target: 50 },   // 30초 동안 50명까지 증가
        { duration: '1m', target: 100 },   // 1분 동안 100명 유지
        { duration: '30s', target: 200 },  // 30초 동안 200명까지 증가
        { duration: '1m', target: 200 },   // 1분 동안 200명 유지
        { duration: '30s', target: 0 },    // 30초 동안 0명으로 감소
      ],
    },
  },
  thresholds: {
    'ws_connect_success': ['count>0'],
    'message_latency_ms': ['p(95)<500'],  // 95%가 500ms 이내
  },
};

// ==================== STOMP 헬퍼 함수 ====================
function createStompFrame(command, headers = {}, body = '') {
  let frame = command + '\n';
  for (const [key, value] of Object.entries(headers)) {
    frame += `${key}:${value}\n`;
  }
  frame += '\n' + body + '\0';
  return frame;
}

function parseStompFrame(data) {
  const nullIndex = data.indexOf('\0');
  const content = nullIndex !== -1 ? data.substring(0, nullIndex) : data;

  const lines = content.split('\n');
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

// ==================== 메인 테스트 함수 ====================
export default function () {
  const userId = __VU;  // 가상 유저 ID 사용
  const queueToken = `test-token-${userId}-${Date.now()}`;

  // 좌석 ID는 VU별로 다르게 선택 (충돌 테스트용)
  const seatId = (userId % 100) + 1;  // 1~100번 좌석 중 선택

  const url = `${WS_URL}?queueToken=${queueToken}&performanceId=${PERFORMANCE_ID}&optionId=${OPTION_ID}&userId=${userId}`;

  const res = ws.connect(url, {}, function (socket) {
    let subscriptionId = 0;
    let messageReceivedTime = {};

    socket.on('open', () => {
      wsConnectSuccess.add(1);
      console.log(`[VU ${userId}] WebSocket 연결 성공`);

      // STOMP CONNECT
      socket.send(createStompFrame('CONNECT', {
        'accept-version': '1.2',
        'heart-beat': '10000,10000',
      }));
    });

    socket.on('message', (data) => {
      const frame = parseStompFrame(data);

      switch (frame.command) {
        case 'CONNECTED':
          console.log(`[VU ${userId}] STOMP 연결 성공`);

          // 1. 개인 큐 구독
          socket.send(createStompFrame('SUBSCRIBE', {
            'id': `sub-${subscriptionId++}`,
            'destination': `/user/${userId}/queue/seats`,
          }));

          // 2. 룸 토픽 구독
          socket.send(createStompFrame('SUBSCRIBE', {
            'id': `sub-${subscriptionId++}`,
            'destination': `/topic/seats.${PERFORMANCE_ID}.${OPTION_ID}`,
          }));

          // 3. 초기 상태 요청
          messageReceivedTime['init'] = Date.now();
          socket.send(createStompFrame('SEND', {
            'destination': '/app/seats/init',
            'content-type': 'application/json',
          }, JSON.stringify({
            performanceId: PERFORMANCE_ID,
            optionId: OPTION_ID,
          })));
          break;

        case 'MESSAGE':
          try {
            const message = JSON.parse(frame.body);

            if (message.type === 'INITIAL_STATE') {
              if (messageReceivedTime['init']) {
                messageLatency.add(Date.now() - messageReceivedTime['init']);
              }
              console.log(`[VU ${userId}] 초기 상태 수신 - 점유: ${message.occupiedSeats?.length || 0}, 판매: ${message.soldSeats?.length || 0}`);

              // 4. 좌석 Lock 시도
              sleep(Math.random() * 2);  // 랜덤 딜레이 (동시 접근 시뮬레이션)

              messageReceivedTime['lock'] = Date.now();
              socket.send(createStompFrame('SEND', {
                'destination': '/app/seats/lock',
                'content-type': 'application/json',
              }, JSON.stringify({
                performanceId: PERFORMANCE_ID,
                optionId: OPTION_ID,
                seatIds: [seatId],
              })));
            }

            if (message.type === 'LOCK_SUCCESS') {
              if (messageReceivedTime['lock']) {
                messageLatency.add(Date.now() - messageReceivedTime['lock']);
              }
              seatLockSuccess.add(1);
              console.log(`[VU ${userId}] 좌석 Lock 성공: ${message.seatIds}`);

              // 5. 결제 페이지 이동 플래그 설정
              sleep(1);
              socket.send(createStompFrame('SEND', {
                'destination': '/app/seats/going-to-payment',
                'content-type': 'application/json',
              }, JSON.stringify({
                performanceId: PERFORMANCE_ID,
                optionId: OPTION_ID,
              })));
            }

            if (message.type === 'LOCK_FAILED') {
              if (messageReceivedTime['lock']) {
                messageLatency.add(Date.now() - messageReceivedTime['lock']);
              }
              seatLockFailed.add(1);
              console.log(`[VU ${userId}] 좌석 Lock 실패: ${message.reason}`);
            }

            if (message.type === 'SEAT_LOCKED') {
              console.log(`[VU ${userId}] 다른 사용자가 좌석 선점: ${message.seatIds}`);
            }

            if (message.type === 'TOKEN_EXPIRED') {
              console.log(`[VU ${userId}] 토큰 만료됨`);
            }

          } catch (e) {
            // JSON 파싱 실패 - 무시
          }
          break;

        case 'ERROR':
          console.log(`[VU ${userId}] STOMP 에러: ${frame.body}`);
          break;
      }
    });

    socket.on('error', (e) => {
      wsConnectFailed.add(1);
      console.log(`[VU ${userId}] WebSocket 에러: ${e}`);
    });

    socket.on('close', () => {
      console.log(`[VU ${userId}] WebSocket 연결 종료`);
    });

    // 연결 유지 시간 (30초 동안 유지 후 종료)
    socket.setTimeout(function () {
      console.log(`[VU ${userId}] 테스트 완료, 연결 종료`);
      socket.close();
    }, 30000);
  });

  check(res, {
    'WebSocket 연결 성공': (r) => r && r.status === 101,
  });
}

// ==================== 테스트 종료 후 요약 ====================
export function handleSummary(data) {
  return {
    'stdout': textSummary(data, { indent: ' ', enableColors: true }),
    'summary.json': JSON.stringify(data, null, 2),
  };
}

function textSummary(data, options) {
  const lines = [];
  lines.push('\n========== RealTime 부하 테스트 결과 ==========\n');

  if (data.metrics.ws_connect_success) {
    lines.push(`WebSocket 연결 성공: ${data.metrics.ws_connect_success.values.count}`);
  }
  if (data.metrics.ws_connect_failed) {
    lines.push(`WebSocket 연결 실패: ${data.metrics.ws_connect_failed.values.count}`);
  }
  if (data.metrics.seat_lock_success) {
    lines.push(`좌석 Lock 성공: ${data.metrics.seat_lock_success.values.count}`);
  }
  if (data.metrics.seat_lock_failed) {
    lines.push(`좌석 Lock 실패: ${data.metrics.seat_lock_failed.values.count}`);
  }
  if (data.metrics.message_latency_ms) {
    const latency = data.metrics.message_latency_ms.values;
    lines.push(`메시지 응답시간 (p95): ${latency['p(95)']?.toFixed(2) || 'N/A'}ms`);
    lines.push(`메시지 응답시간 (avg): ${latency.avg?.toFixed(2) || 'N/A'}ms`);
  }

  lines.push('\n==============================================\n');
  return lines.join('\n');
}
