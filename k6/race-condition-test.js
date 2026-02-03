import ws from 'k6/ws';
import { check, sleep } from 'k6';
import { Counter, Trend, Rate } from 'k6/metrics';

// ==================== 설정 ====================
const BASE_URL = 'ws://localhost:8087/ws';
const PERFORMANCE_ID = 1;
const OPTION_ID = 1;

// 테스트 대상 좌석 - 모든 VU가 이 좌석들을 동시에 노림
const HOT_SEATS = [1, 2, 3, 4, 5];

// ==================== 커스텀 메트릭 ====================
const lockAttempts = new Counter('lock_attempts');         // Lock 시도 횟수
const lockSuccess = new Counter('lock_success');           // Lock 성공
const lockFailedAlready = new Counter('lock_failed_occupied');  // 이미 선점됨
const lockFailedSold = new Counter('lock_failed_sold');    // 이미 판매됨
const lockSuccessRate = new Rate('lock_success_rate');     // Lock 성공률
const lockLatency = new Trend('lock_latency_ms');          // Lock 응답 시간
const releaseSuccess = new Counter('release_success');     // Release 성공
const doubleBooking = new Counter('double_booking');       // 동일 좌석 중복 성공 (버그!)
const initLatency = new Trend('init_latency_ms');          // 초기 상태 응답 시간

// ==================== 시나리오 ====================
export const options = {
  scenarios: {
    // 시나리오 1: 동시 접속 - 모든 유저가 동시에 같은 좌석 Lock 시도
    race_condition: {
      executor: 'shared-iterations',
      vus: 50,             // 50명 동시 접속
      iterations: 50,      // 각 1회씩
      maxDuration: '60s',
    },
  },
  thresholds: {
    'double_booking': ['count==0'],        // 중복 예약은 0이어야 함!
    'lock_latency_ms': ['p(95)<1000'],     // 95%가 1초 이내
  },
};

// ==================== SockJS/STOMP 헬퍼 ====================
function randomString(length) {
  const chars = 'abcdefghijklmnopqrstuvwxyz0123456789';
  let result = '';
  for (let i = 0; i < length; i++) {
    result += chars.charAt(Math.floor(Math.random() * chars.length));
  }
  return result;
}

function sockjsSend(socket, data) {
  socket.send(JSON.stringify([data]));
}

function createStompFrame(command, headers = {}, body = '') {
  let frame = command + '\n';
  for (const [key, value] of Object.entries(headers)) {
    frame += `${key}:${value}\n`;
  }
  frame += '\n' + body + '\0';
  return frame;
}

function parseStompFrame(data) {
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

// ==================== 메인: Race Condition 테스트 ====================
export default function () {
  const userId = __VU;

  // 모든 VU가 같은 인기 좌석을 노림
  const targetSeat = HOT_SEATS[userId % HOT_SEATS.length];

  const serverId = Math.floor(Math.random() * 1000);
  const sessionId = randomString(8);
  const url = `${BASE_URL}/${serverId}/${sessionId}/websocket?performanceId=${PERFORMANCE_ID}&optionId=${OPTION_ID}&userId=${userId}`;

  const res = ws.connect(url, {}, function (socket) {
    let subId = 0;
    let stompConnected = false;
    let lockSentTime = 0;
    let initSentTime = 0;
    let gotLockResponse = false;

    socket.on('open', () => {});

    socket.on('message', (data) => {
      // SockJS open frame
      if (data === 'o') {
        sockjsSend(socket, createStompFrame('CONNECT', {
          'accept-version': '1.2',
          'heart-beat': '10000,10000',
        }));
        return;
      }

      if (data === 'h') return;

      if (data.startsWith('c[')) {
        console.log(`[VU ${userId}] SockJS close: ${data}`);
        return;
      }

      if (data.startsWith('a[')) {
        const frame = parseStompFrame(data);

        if (frame.command === 'CONNECTED') {
          stompConnected = true;

          // 개인 큐 구독
          sockjsSend(socket, createStompFrame('SUBSCRIBE', {
            'id': `sub-${subId++}`,
            'destination': `/user/queue/seats`,
          }));

          // 룸 토픽 구독
          sockjsSend(socket, createStompFrame('SUBSCRIBE', {
            'id': `sub-${subId++}`,
            'destination': `/topic/seats.${PERFORMANCE_ID}.${OPTION_ID}`,
          }));

          // 초기 상태 요청
          initSentTime = Date.now();
          sockjsSend(socket, createStompFrame('SEND', {
            'destination': '/app/seats/init',
            'content-type': 'application/json',
          }, '{}'));
        }

        if (frame.command === 'MESSAGE') {
          try {
            const msg = JSON.parse(frame.body);

            if (msg.type === 'INITIAL_STATE') {
              initLatency.add(Date.now() - initSentTime);

              // ★ 핵심: 즉시 같은 좌석을 Lock 시도 (race condition 발생)
              lockAttempts.add(1);
              lockSentTime = Date.now();
              sockjsSend(socket, createStompFrame('SEND', {
                'destination': '/app/seats/lock',
                'content-type': 'application/json',
              }, JSON.stringify({
                performanceId: PERFORMANCE_ID,
                optionId: OPTION_ID,
                seatIds: [targetSeat],
              })));
              console.log(`[VU ${userId}] 좌석 ${targetSeat} Lock 시도`);
            }

            if (msg.type === 'LOCK_SUCCESS' && !gotLockResponse) {
              gotLockResponse = true;
              const latency = Date.now() - lockSentTime;
              lockLatency.add(latency);
              lockSuccess.add(1);
              lockSuccessRate.add(true);
              console.log(`[VU ${userId}] ✓ 좌석 ${targetSeat} Lock 성공! (${latency}ms)`);

              // 성공한 좌석 Release 후 다른 좌석도 시도
              sleep(1);
              sockjsSend(socket, createStompFrame('SEND', {
                'destination': '/app/seats/release',
                'content-type': 'application/json',
              }, JSON.stringify({
                performanceId: PERFORMANCE_ID,
                optionId: OPTION_ID,
                seatIds: [targetSeat],
              })));
              releaseSuccess.add(1);
            }

            if (msg.type === 'LOCK_FAILED' && !gotLockResponse) {
              gotLockResponse = true;
              const latency = Date.now() - lockSentTime;
              lockLatency.add(latency);
              lockSuccessRate.add(false);

              if (msg.reason && msg.reason.includes('판매')) {
                lockFailedSold.add(1);
              } else {
                lockFailedAlready.add(1);
              }
              console.log(`[VU ${userId}] ✗ 좌석 ${targetSeat} 실패: ${msg.reason} (${latency}ms)`);
            }

          } catch (e) {}
        }

        if (frame.command === 'ERROR') {
          console.log(`[VU ${userId}] STOMP ERROR: ${frame.body}`);
        }
      }
    });

    socket.on('error', (e) => {
      console.log(`[VU ${userId}] 에러: ${e}`);
    });

    // 충분한 시간 대기 후 종료
    socket.setTimeout(function () {
      if (stompConnected) {
        sockjsSend(socket, createStompFrame('DISCONNECT', {}));
      }
      socket.close();
    }, 15000);
  });

  check(res, { 'WebSocket 연결 성공': (r) => r && r.status === 101 });
}

// ==================== 결과 요약 ====================
export function handleSummary(data) {
  const lines = [];
  lines.push('\n');
  lines.push('╔══════════════════════════════════════════════════════╗');
  lines.push('║          Race Condition 테스트 결과                  ║');
  lines.push('╠══════════════════════════════════════════════════════╣');

  const get = (name) => data.metrics[name]?.values || {};

  lines.push(`║  Lock 시도:        ${String(get('lock_attempts').count || 0).padStart(6)}회                      ║`);
  lines.push(`║  Lock 성공:        ${String(get('lock_success').count || 0).padStart(6)}회                      ║`);
  lines.push(`║  Lock 실패(선점):  ${String(get('lock_failed_occupied').count || 0).padStart(6)}회                      ║`);
  lines.push(`║  Lock 실패(판매):  ${String(get('lock_failed_sold').count || 0).padStart(6)}회                      ║`);
  lines.push('║──────────────────────────────────────────────────────║');

  const successRate = get('lock_success_rate').rate;
  lines.push(`║  Lock 성공률:      ${successRate !== undefined ? (successRate * 100).toFixed(1) + '%' : 'N/A'}                          ║`);

  const latency = get('lock_latency_ms');
  lines.push(`║  응답시간 avg:     ${latency.avg ? latency.avg.toFixed(1) + 'ms' : 'N/A'}                        ║`);
  lines.push(`║  응답시간 p95:     ${latency['p(95)'] ? latency['p(95)'].toFixed(1) + 'ms' : 'N/A'}                        ║`);

  const dbl = get('double_booking').count || 0;
  lines.push('║──────────────────────────────────────────────────────║');
  if (dbl > 0) {
    lines.push(`║  ⚠️  중복 예약 발생: ${dbl}건 (버그!)                    ║`);
  } else {
    lines.push('║  ✓ 중복 예약 없음 (정상)                              ║');
  }
  lines.push('╚══════════════════════════════════════════════════════╝');
  lines.push('\n');

  return {
    'stdout': lines.join('\n'),
    'race-condition-result.json': JSON.stringify(data, null, 2),
  };
}
