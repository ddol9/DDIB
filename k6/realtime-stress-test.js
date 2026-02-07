import ws from 'k6/ws';
import http from 'k6/http';
import { check, sleep } from 'k6';
import { Counter, Trend, Rate, Gauge } from 'k6/metrics';

// ==================== 설정 ====================
// HTTP API 베이스 URL 목록 (로그인/대기열). 예: -e API_BASES="http://gw1:8080,http://gw2:8080"
const API_BASES = (__ENV.API_BASES
  ? __ENV.API_BASES.split(',').map((s) => s.trim()).filter(Boolean)
  : [__ENV.API_BASE || 'http://172.22.16.1:8080']);
// Ticketing API 베이스 URL 목록 (좌석 정보)
const TICKETING_BASES = (__ENV.TICKETING_BASES
  ? __ENV.TICKETING_BASES.split(',').map((s) => s.trim()).filter(Boolean)
  : API_BASES);
// Host 헤더 강제 주입 (예: -e HOST_HEADER=api.ddib.store)
const HOST_HEADER = __ENV.HOST_HEADER;
// 분산된 실시간 서버 엔드포인트를 콤마로 나열: -e WS_BASE_URLS="ws://rt1/ws,ws://rt2/ws"
const WS_BASE_URLS = (__ENV.WS_BASE_URLS
  ? __ENV.WS_BASE_URLS.split(',').map((s) => s.trim()).filter(Boolean)
  : ['ws://172.22.16.1:8080/ws']);

const PERFORMANCE_ID = __ENV.PERFORMANCE_ID ? parseInt(__ENV.PERFORMANCE_ID) : 1;
const OPTION_ID = __ENV.OPTION_ID ? parseInt(__ENV.OPTION_ID) : 1;
// 시작 OPTION_ID부터 연속 옵션 개수 지정. 예: OPTION_ID=1, OPTION_COUNT=3 => 1,2,3
const OPTION_COUNT = __ENV.OPTION_COUNT ? parseInt(__ENV.OPTION_COUNT) : 1;
const EFFECTIVE_OPTION_COUNT = Number.isFinite(OPTION_COUNT) && OPTION_COUNT > 0 ? OPTION_COUNT : 1;
const OPTION_IDS = Array.from({ length: EFFECTIVE_OPTION_COUNT }, (_, i) => OPTION_ID + i);
const TOTAL_SEATS = __ENV.TOTAL_SEATS ? parseInt(__ENV.TOTAL_SEATS) : 98;
const ALL_SEATS = Array.from({ length: TOTAL_SEATS }, (_, i) => i + 1);

// 옵션당 200명 기준 동시 접속 수 (기본: 옵션 수 * 200)
const DEFAULT_MAX_VUS = 200 * OPTION_IDS.length;
// 필요 시 MAX_VUS override 가능
const MAX_VUS = __ENV.MAX_VUS ? parseInt(__ENV.MAX_VUS) : DEFAULT_MAX_VUS;
const LOGIN_FAIL_DELAY_SEC = __ENV.LOGIN_FAIL_DELAY_SEC ? parseFloat(__ENV.LOGIN_FAIL_DELAY_SEC) : 2;
const QUEUE_FAIL_DELAY_SEC = __ENV.QUEUE_FAIL_DELAY_SEC ? parseFloat(__ENV.QUEUE_FAIL_DELAY_SEC) : 2;
const TOKEN_FAIL_DELAY_SEC = __ENV.TOKEN_FAIL_DELAY_SEC ? parseFloat(__ENV.TOKEN_FAIL_DELAY_SEC) : 3;
// k6는 SSE 스트리밍을 중간에 끊을 수 없으므로, 짧은 타임아웃으로 반복 호출해 연결을 종료 처리
const QUEUE_SSE_POLL_TIMEOUT_SEC = __ENV.QUEUE_SSE_POLL_TIMEOUT_SEC ? parseFloat(__ENV.QUEUE_SSE_POLL_TIMEOUT_SEC) : 8;
const QUEUE_SSE_MAX_WAIT_SEC = __ENV.QUEUE_SSE_MAX_WAIT_SEC ? parseFloat(__ENV.QUEUE_SSE_MAX_WAIT_SEC) : 120;
const QUEUE_SSE_RETRY_DELAY_SEC = __ENV.QUEUE_SSE_RETRY_DELAY_SEC ? parseFloat(__ENV.QUEUE_SSE_RETRY_DELAY_SEC) : 0.2;
const TOKEN_RETRY_MAX = __ENV.TOKEN_RETRY_MAX ? parseInt(__ENV.TOKEN_RETRY_MAX) : 2;
const TOKEN_RETRY_DELAY_SEC = __ENV.TOKEN_RETRY_DELAY_SEC ? parseFloat(__ENV.TOKEN_RETRY_DELAY_SEC) : 2;
// SockJS /ws/info 호출 및 STOMP 재연결/하트비트 설정
const SOCKJS_INFO_TIMEOUT_SEC = __ENV.SOCKJS_INFO_TIMEOUT_SEC ? parseFloat(__ENV.SOCKJS_INFO_TIMEOUT_SEC) : 5;
const RECONNECT_ATTEMPTS = __ENV.RECONNECT_ATTEMPTS ? parseInt(__ENV.RECONNECT_ATTEMPTS) : 2;
const RECONNECT_DELAY_SEC = __ENV.RECONNECT_DELAY_SEC ? parseFloat(__ENV.RECONNECT_DELAY_SEC) : 1;
const HEARTBEAT_MS = __ENV.HEARTBEAT_MS ? parseInt(__ENV.HEARTBEAT_MS) : 4000;
const DEBUG_LOG = (__ENV.DEBUG_LOG || '').toLowerCase() === 'true' || __ENV.DEBUG_LOG === '1';
const DEBUG_VU = __ENV.DEBUG_VU ? parseInt(__ENV.DEBUG_VU) : null;
const MAX_DURATION = __ENV.MAX_DURATION || '10m';
const BARRIER_WAIT_SEC = __ENV.BARRIER_WAIT_SEC ? parseFloat(__ENV.BARRIER_WAIT_SEC) : 0;
const BARRIER_START_AT = __ENV.BARRIER_START_AT ? parseInt(__ENV.BARRIER_START_AT) : null;

// ==================== 메트릭 ====================
// 로그인 / 대기열
const loginSuccess = new Counter('login_success');
const loginFailed = new Counter('login_failed');
const loginTime = new Trend('login_time_ms');

const queueJoined = new Counter('queue_joined');
const queueJoinFailed = new Counter('queue_join_failed');
const tokenIssued = new Counter('token_issued');
const tokenFailed = new Counter('token_failed');
const queueToTokenTime = new Trend('queue_to_token_ms');

// 좌석
const seatRequests = new Counter('seat_requests');
const seatSecured = new Counter('seat_secured');
const seatDenied = new Counter('seat_denied');
const seatReleased = new Counter('seat_released');
const seatChangeMind = new Counter('seat_change_mind');
const seatTimeout = new Counter('seat_timeout');
const secureRate = new Rate('seat_secure_rate');
const responseTime = new Trend('seat_response_ms');
const concurrentUsers = new Counter('total_sessions');

// Race Condition
const raceSameSeat = new Counter('race_same_seat');
const raceWon = new Counter('race_won');
const raceLost = new Counter('race_lost');
const raceRate = new Rate('race_win_rate');

// 연결/안정성
const wsConnectFailed = new Counter('ws_connect_failed');
const stompErrors = new Counter('stomp_errors');
const peakVUs = new Gauge('peak_vus');

// 엔드포인트 분배 추적 (태그)
const baseChoice = new Counter('base_choice');

// ==================== 시나리오 ====================
export const options = {
  scenarios: {
    seat_war: {
      executor: 'per-vu-iterations',
      vus: MAX_VUS,
      iterations: 1,
      maxDuration: MAX_DURATION,
    },
  },
  thresholds: {
    seat_response_ms: ['p(95)<3000'],
    ws_connect_failed: ['count<100'],
  },
};

// ==================== 헬퍼 ====================
function randomString(length) {
  const chars = 'abcdefghijklmnopqrstuvwxyz0123456789';
  let result = '';
  for (let i = 0; i < length; i++) result += chars.charAt(Math.floor(Math.random() * chars.length));
  return result;
}

function sockjsSend(socket, data) {
  socket.send(JSON.stringify([data]));
}

function createStompFrame(command, headers = {}, body = '') {
  let frame = command + '\n';
  for (const [key, value] of Object.entries(headers)) frame += `${key}:${value}\n`;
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
    const ci = lines[i].indexOf(':');
    if (ci !== -1) headers[lines[i].substring(0, ci)] = lines[i].substring(ci + 1);
  }
  const body = lines.slice(bodyStartIndex).join('\n');
  return { command, headers, body };
}

function pickRandomSeats(count, unavailable, seatPool = ALL_SEATS) {
  const available = seatPool.filter((id) => !unavailable.has(id));
  for (let i = available.length - 1; i > 0; i--) {
    const j = Math.floor(Math.random() * (i + 1));
    [available[i], available[j]] = [available[j], available[i]];
  }
  return available.slice(0, Math.min(count, available.length));
}

function chooseBaseUrl(userId) {
  if (WS_BASE_URLS.length === 1) return WS_BASE_URLS[0];
  const idx = userId % WS_BASE_URLS.length;
  return WS_BASE_URLS[idx];
}

function chooseApiBase(userId) {
  if (API_BASES.length === 1) return API_BASES[0];
  const idx = userId % API_BASES.length;
  return API_BASES[idx];
}

function chooseTicketingBase(key) {
  if (TICKETING_BASES.length === 1) return TICKETING_BASES[0];
  const idx = key % TICKETING_BASES.length;
  return TICKETING_BASES[idx];
}

function chooseOptionId(vu) {
  const idx = (vu - 1) % OPTION_IDS.length;
  return OPTION_IDS[idx];
}

function shouldLog() {
  if (!DEBUG_LOG) return false;
  if (typeof __VU === 'undefined') return true;
  if (Number.isFinite(DEBUG_VU) && DEBUG_VU !== null && __VU !== DEBUG_VU) return false;
  return true;
}

function logDebug(message) {
  if (shouldLog()) console.log(message);
}

function toHttpUrl(wsUrl) {
  if (wsUrl.startsWith('wss://')) return `https://${wsUrl.slice(6)}`;
  if (wsUrl.startsWith('ws://')) return `http://${wsUrl.slice(5)}`;
  return wsUrl;
}

function extractAccessToken(res) {
  // 1) JSON body: accessToken / access_token
  try {
    const json = res.json();
    if (json.accessToken) return json.accessToken;
    if (json.access_token) return json.access_token;
  } catch (e) {}

  // 2) Authorization 헤더 형태: "Bearer xxx"
  const headers = (res && res.headers) ? res.headers : {};
  const authHeader = headers.Authorization || headers.authorization;
  if (authHeader && authHeader.startsWith('Bearer ')) return authHeader.substring(7);

  // 3) 기타 헤더에 토큰 값이 오는 경우 대비
  for (const [k, v] of Object.entries(headers)) {
    if (k.toLowerCase().includes('token')) return v;
  }

  // 4) 쿠키
  const cookies = (res && res.cookies) ? res.cookies : {};
  const cookieNames = Object.keys(cookies);
  for (const name of cookieNames) {
    const cookie = cookies[name];
    if (cookie && cookie.length > 0 && cookie[0].value) return cookie[0].value;
  }

  return null;
}

function extractQueueTokenFromSse(body) {
  if (!body) return { token: null, status: null };

  const statusMatch = body.match(/"status"\s*:\s*"([A-Z_]+)"/);
  const tokenMatch = body.match(/"queueToken"\s*:\s*"([^"\\]+)"/);
  if (statusMatch && statusMatch[1] === 'ISSUED' && tokenMatch) {
    return { token: tokenMatch[1], status: 'ISSUED' };
  }
  if (statusMatch && statusMatch[1] === 'REJECT') {
    return { token: null, status: 'REJECT' };
  }

  // SSE 줄 단위 재파싱
  const lines = body.split('\n');
  for (const line of lines) {
    if (!line.startsWith('data:')) continue;
    try {
      const data = JSON.parse(line.substring(5).trim());
      if (data.status === 'ISSUED' && data.queueToken) {
        return { token: data.queueToken, status: 'ISSUED' };
      }
      if (data.status === 'REJECT') {
        return { token: null, status: 'REJECT' };
      }
    } catch (e) {}
  }

  return { token: null, status: null };
}

function fetchSeatIds(ticketingBase, optionId) {
  const headers = {};
  if (HOST_HEADER) headers.Host = HOST_HEADER;
  const url = `${ticketingBase}/api/ticketing/performances/${PERFORMANCE_ID}/options/${optionId}/seats`;
  const res = http.get(url, { headers, timeout: '10s' });
  if (res.status !== 200) {
    logDebug(`[setup] seat info fetch failed: status=${res.status} url=${url}`);
    return null;
  }
  try {
    const json = res.json();
    const seats = (json && json.seats) ? json.seats : [];
    const ids = seats.map((s) => s.id).filter((id) => typeof id === 'number');
    if (ids.length === 0) {
      logDebug(`[setup] seat info empty: url=${url}`);
      return null;
    }
    return ids;
  } catch (e) {
    logDebug(`[setup] seat info parse failed: url=${url}`);
    return null;
  }
}

export function setup() {
  const seatIdsByOption = {};
  OPTION_IDS.forEach((optionId) => {
    const base = chooseTicketingBase(optionId);
    const ids = fetchSeatIds(base, optionId);
    if (ids && ids.length > 0) {
      seatIdsByOption[optionId] = ids;
    }
  });
  let barrierAt = null;
  if (Number.isFinite(BARRIER_START_AT) && BARRIER_START_AT > 0) {
    barrierAt = BARRIER_START_AT;
  } else if (Number.isFinite(BARRIER_WAIT_SEC) && BARRIER_WAIT_SEC > 0) {
    barrierAt = Date.now() + Math.floor(BARRIER_WAIT_SEC * 1000);
  }
  return { seatIdsByOption, barrierAt };
}

function callSockJsInfo(baseUrl) {
  const httpBase = toHttpUrl(baseUrl);
  const infoUrl = `${httpBase}/info`;
  const headers = {};
  if (HOST_HEADER) headers.Host = HOST_HEADER;
  const res = http.get(infoUrl, { headers, timeout: `${SOCKJS_INFO_TIMEOUT_SEC}s` });
  if (shouldLog()) {
    logDebug(`[VU ${__VU}] SockJS info: status=${res.status} url=${infoUrl}`);
  }
}

// ==================== 단계 함수 ====================
function login(userId, apiBase) {
  const start = Date.now();
  const url = `${apiBase}/api/auth/test/login?userId=${userId}`;
  const headers = {};
  if (HOST_HEADER) headers.Host = HOST_HEADER;
  const res = http.post(url, null, {
    timeout: '20s',
    headers,
  });
  const token = extractAccessToken(res);

  if (token) {
    loginSuccess.add(1);
    loginTime.add(Date.now() - start);
    return token;
  }

  loginFailed.add(1);
  return null;
}

function joinQueue(userId, optionId, accessToken, apiBase) {
  const headers = { 'Content-Type': 'application/json' };
  if (accessToken) headers.Authorization = `Bearer ${accessToken}`;
  if (HOST_HEADER) headers.Host = HOST_HEADER;

  const res = http.post(
    `${apiBase}/api/queue/in`,
    JSON.stringify({ performanceId: PERFORMANCE_ID, optionId }),
    {
      headers,
      timeout: '10s',
    }
  );

  if (res.status === 200) {
    queueJoined.add(1);
    return true;
  }
  queueJoinFailed.add(1);
  return false;
}

function waitQueueToken(userId, optionId, accessToken, startTs, apiBase) {
  const headers = { Accept: 'text/event-stream' };
  if (accessToken) headers.Authorization = `Bearer ${accessToken}`;
  if (HOST_HEADER) headers.Host = HOST_HEADER;

  const url = `${apiBase}/api/queue/status?performanceId=${PERFORMANCE_ID}&optionId=${optionId}`;
  const res = http.get(url, {
    headers,
    timeout: `${QUEUE_SSE_MAX_WAIT_SEC}s`,
  });

  const body = res.body || '';
  const parsed = extractQueueTokenFromSse(body);
  if (parsed.status === 'ISSUED' && parsed.token) {
    queueToTokenTime.add(Date.now() - startTs);
    tokenIssued.add(1);
    logDebug(`[VU ${__VU}] queueToken issued: ${parsed.token.substring(0, 8)}...`);
    return parsed.token;
  }
  if (parsed.status === 'REJECT') {
    tokenFailed.add(1);
    logDebug(`[VU ${__VU}] queueToken rejected`);
    return null;
  }

  tokenFailed.add(1);
  logDebug(`[VU ${__VU}] queueToken not received (timeout or parse failure)`);
  return null;
}

function seatSelection(userId, optionId, queueToken, seatIds, barrierAt) {
  if (!queueToken) return;

  const baseUrl = chooseBaseUrl(userId);
  baseChoice.add(1, { base: baseUrl });

  for (let attempt = 0; attempt <= RECONNECT_ATTEMPTS; attempt++) {
    if (attempt > 0) sleep(RECONNECT_DELAY_SEC);
    const result = seatSelectionOnce(userId, optionId, queueToken, seatIds, baseUrl, barrierAt);
    if (result.ok) return;
    if (!result.retry) return;
  }
}

function seatSelectionOnce(userId, optionId, queueToken, seatIds, baseUrl, barrierAt) {
  concurrentUsers.add(1);
  peakVUs.add(__VU);

  callSockJsInfo(baseUrl);

  const serverId = Math.floor(Math.random() * 1000);
  const sessionId = randomString(8);
  const encodedToken = encodeURIComponent(queueToken);
  const url = `${baseUrl}/${serverId}/${sessionId}/websocket?performanceId=${PERFORMANCE_ID}&optionId=${optionId}&queueToken=${encodedToken}`;

  const wsParams = HOST_HEADER ? { headers: { Host: HOST_HEADER } } : {};

  let retryableFailure = false;
  let endedNormally = false;
  let stompConnected = false;

  const seatPool = (seatIds && seatIds.length > 0) ? seatIds : ALL_SEATS;
  if (seatPool === ALL_SEATS) {
    logDebug(`[VU ${__VU}] seat pool fallback to 1..${TOTAL_SEATS}`);
  }

  const res = ws.connect(url, wsParams, function (socket) {
    let subId = 0;
    const occupied = new Set();
    const sold = new Set();
    const myLocked = new Set();
    let lockSentTime = 0;
    let lockPending = false;
    let lockTargets = [];
    let actionCount = 0;
    const MAX_ACTIONS = 2;

    socket.on('message', (data) => {
      if (data === 'o') {
        sockjsSend(socket, createStompFrame('CONNECT', {
          'heart-beat': `${HEARTBEAT_MS},${HEARTBEAT_MS}`,
        }));
        logDebug(`[VU ${__VU}] STOMP CONNECT sent`);
        return;
      }
      if (data === 'h' || data.startsWith('c[') || !data.startsWith('a[')) return;

      const frame = parseStompFrame(data);

      if (frame.command === 'CONNECTED') {
        stompConnected = true;
        socket.setInterval(() => {
          sockjsSend(socket, '\n');
        }, HEARTBEAT_MS);

        sockjsSend(socket, createStompFrame('SUBSCRIBE', {
          id: `sub-${subId++}`,
          destination: '/user/queue/seats',
        }));
        sockjsSend(socket, createStompFrame('SUBSCRIBE', {
          id: `sub-${subId++}`,
          destination: `/topic/seats.${PERFORMANCE_ID}.${optionId}`,
        }));
        sockjsSend(socket, createStompFrame('SEND', {
          destination: '/app/seats/init',
        }, '{}'));
        logDebug(`[VU ${__VU}] STOMP CONNECTED, subscribed + init requested`);
      }

      if (frame.command === 'ERROR') {
        stompErrors.add(1);
        console.log(`[VU ${__VU}] [user ${userId}] STOMP ERROR frame received: ${frame.body}`);
        return;
      }

      if (frame.command !== 'MESSAGE') return;

      let msg;
      try {
        msg = JSON.parse(frame.body);
      } catch (e) {
        return;
      }

      if (msg.type === 'SEAT_LOCKED' && msg.seatIds) msg.seatIds.forEach((id) => occupied.add(id));
      if (msg.type === 'SEAT_RELEASED' && msg.seatIds) msg.seatIds.forEach((id) => occupied.delete(id));
      if (msg.type === 'SEAT_EXPIRED' && msg.seatIds) msg.seatIds.forEach((id) => { occupied.delete(id); myLocked.delete(id); });
      if (msg.type === 'SEAT_LOCKED') logDebug(`[VU ${__VU}] broadcast SEAT_LOCKED count=${msg.seatIds ? msg.seatIds.length : 0}`);
      if (msg.type === 'SEAT_RELEASED') logDebug(`[VU ${__VU}] broadcast SEAT_RELEASED count=${msg.seatIds ? msg.seatIds.length : 0}`);

      if (msg.type === 'INITIAL_STATE') {
        if (msg.occupiedSeats) msg.occupiedSeats.forEach((id) => occupied.add(id));
        if (msg.soldSeats) msg.soldSeats.forEach((id) => sold.add(id));
        if (msg.myLockedSeats) msg.myLockedSeats.forEach((id) => myLocked.add(id));
        logDebug(`[VU ${__VU}] INITIAL_STATE occupied=${occupied.size} sold=${sold.size} mine=${myLocked.size}`);
        if (barrierAt && Date.now() < barrierAt) {
          const waitSec = Math.max(0, (barrierAt - Date.now()) / 1000);
          logDebug(`[VU ${__VU}] barrier wait ${waitSec.toFixed(2)}s before sending`);
          sleep(waitSec);
        }
        sleep(0.5 + Math.random() * 1.5);
        doLock(socket);
      }

      if (msg.type === 'LOCK_SUCCESS') {
        responseTime.add(Date.now() - lockSentTime);
        lockPending = false;
        seatSecured.add(1);
        secureRate.add(true);
        logDebug(`[VU ${__VU}] LOCK_SUCCESS seats=${msg.seatIds ? msg.seatIds.join(',') : ''}`);

        const wasContested = lockTargets.some((id) => occupied.has(id));
        if (wasContested) {
          raceWon.add(1);
          raceRate.add(true);
        }

        if (msg.seatIds) msg.seatIds.forEach((id) => myLocked.add(id));

        actionCount++;
        if (actionCount < MAX_ACTIONS) {
          if (Math.random() < 0.7) {
            sleep(1 + Math.random() * 2);
            seatChangeMind.add(1);
            doRelease(socket);
            sleep(0.5 + Math.random());
            doLock(socket);
          } else {
            sleep(2 + Math.random() * 3);
            doRelease(socket);
          }
        }
      }

      if (msg.type === 'LOCK_FAILED') {
        responseTime.add(Date.now() - lockSentTime);
        lockPending = false;
        seatDenied.add(1);
        secureRate.add(false);
        raceLost.add(1);
        raceRate.add(false);
        logDebug(`[VU ${__VU}] LOCK_FAILED reason=${msg.reason || 'unknown'} failed=${msg.failedSeatIds ? msg.failedSeatIds.join(',') : ''}`);

        actionCount++;
        if (actionCount < MAX_ACTIONS) {
          sleep(0.3 + Math.random() * 0.7);
          doLock(socket);
        }
      }
    });

    function doLock(sock) {
      const unavailable = new Set([...occupied, ...sold, ...myLocked]);
      const count = Math.ceil(Math.random() * 4);
      let targets = pickRandomSeats(count, unavailable, seatPool);

      if (targets.length === 0) {
        const contestable = [...occupied].filter((id) => !myLocked.has(id) && !sold.has(id));
        if (contestable.length > 0) {
          targets = [contestable[Math.floor(Math.random() * contestable.length)]];
          raceSameSeat.add(1);
        } else {
          return;
        }
      }

      lockTargets = targets;
      seatRequests.add(1);
      lockSentTime = Date.now();
      lockPending = true;
      sockjsSend(sock, createStompFrame('SEND', {
        destination: '/app/seats/lock',
      }, JSON.stringify({
        performanceId: PERFORMANCE_ID,
        optionId,
        seatIds: targets,
      })));
      logDebug(`[VU ${__VU}] SEND lock seats=${targets.join(',')}`);
    }

    function doRelease(sock) {
      if (myLocked.size === 0) return;
      const lockedArr = [...myLocked];
      const releaseTargets = Math.random() < 0.5 ? lockedArr : lockedArr.slice(0, Math.ceil(lockedArr.length / 2));

      sockjsSend(sock, createStompFrame('SEND', {
        destination: '/app/seats/release',
      }, JSON.stringify({
        performanceId: PERFORMANCE_ID,
        optionId,
        seatIds: releaseTargets,
      })));
      logDebug(`[VU ${__VU}] SEND release seats=${releaseTargets.join(',')}`);
      releaseTargets.forEach((id) => myLocked.delete(id));
      seatReleased.add(releaseTargets.length);
    }

    socket.on('error', (e) => {
      wsConnectFailed.add(1);
      if (!stompConnected) retryableFailure = true;
      const errMsg = e ? String(e) : 'unknown error';
      console.log(`[VU ${__VU}] [user ${userId}] WebSocket runtime error: ${errMsg} | ${url}`);
      if (lockPending) {
        responseTime.add(Date.now() - lockSentTime);
        seatTimeout.add(1);
        lockPending = false;
      }
    });

    socket.setTimeout(function () {
      endedNormally = true;
      if (lockPending) {
        responseTime.add(Date.now() - lockSentTime);
        seatTimeout.add(1);
        lockPending = false;
      }
      if (myLocked.size > 0) {
        sockjsSend(socket, createStompFrame('SEND', {
          destination: '/app/seats/release',
        }, JSON.stringify({
          performanceId: PERFORMANCE_ID,
          optionId,
          seatIds: [...myLocked],
        })));
        seatReleased.add(myLocked.size);
        sleep(0.5);
      }
      if (stompConnected) {
        sockjsSend(socket, createStompFrame('DISCONNECT', {}));
      }
      socket.close();
    }, 30000);
  });

  const wsConnected = check(res, { 'WebSocket 연결 성공': (r) => r && r.status === 101 });
  if (!wsConnected) {
    const status = res && typeof res.status !== 'undefined' ? res.status : 'N/A';
    const err = res && res.error ? String(res.error) : 'N/A';
    const body = res && res.body ? String(res.body).slice(0, 300) : '';
    console.log(`[VU ${__VU}] [user ${userId}] WebSocket handshake failed: status=${status}, error=${err}, url=${url}`);
    if (body) {
      console.log(`[VU ${__VU}] [user ${userId}] WebSocket handshake response body: ${body}`);
    }
    return { ok: false, retry: true };
  }

  if (retryableFailure && !endedNormally) {
    return { ok: false, retry: true };
  }

  return { ok: true, retry: false };
}

// ==================== 메인 ====================
export default function (data) {
  // 모든 VU가 서로 다른 userId로 순차 로그인 (VU1 -> user1, VU2 -> user2, ...)
  const userId = __VU + 100;
  const optionId = chooseOptionId(__VU);
  const apiBase = chooseApiBase(userId);
  const seatIds = data && data.seatIdsByOption ? data.seatIdsByOption[optionId] : null;
  const barrierAt = data && data.barrierAt ? data.barrierAt : null;

  // 로그인
  const accessToken = login(userId, apiBase);
  if (!accessToken) {
    sleep(LOGIN_FAIL_DELAY_SEC);
    return;
  }

  let queueToken = null;
  for (let attempt = 0; attempt <= TOKEN_RETRY_MAX; attempt++) {
    if (attempt > 0) {
      sleep(TOKEN_RETRY_DELAY_SEC);
    }
    const queued = joinQueue(userId, optionId, accessToken, apiBase);
    if (!queued) {
      sleep(QUEUE_FAIL_DELAY_SEC);
      continue;
    }
    const queueStart = Date.now();
    queueToken = waitQueueToken(userId, optionId, accessToken, queueStart, apiBase);
    if (queueToken) break;
  }

  if (!queueToken) {
    // test-seats-token.html과 동일하게 유효 토큰이 없으면 소켓 연결을 시도하지 않음
    sleep(TOKEN_FAIL_DELAY_SEC);
    return;
  }

  seatSelection(userId, optionId, queueToken, seatIds, barrierAt);
}

// ==================== 결과 요약 ====================
export function handleSummary(data) {
  const metrics = (data && data.metrics) ? data.metrics : {};
  const lines = [];

  const asNumber = (v, fallback = 0) => (typeof v === 'number' && isFinite(v) ? v : fallback);
  const formatMs = (v) => (typeof v === 'number' && isFinite(v) ? `${v.toFixed(1)}ms` : 'N/A');
  const formatMsWithCount = (v, count) => (count > 0 ? formatMs(v) : 'N/A');
  const formatSec = (v) => (typeof v === 'number' && isFinite(v) ? `${(v / 1000).toFixed(1)}s` : 'N/A');
  const formatPercent = (v) => (typeof v === 'number' && isFinite(v) ? `${(v * 100).toFixed(1)}%` : 'N/A');

  const get = (name) => {
    const metric = metrics[name];
    return (metric && metric.values) ? metric.values : {};
  };

  const loginOk = asNumber(get('login_success').count);
  const loginFail = asNumber(get('login_failed').count);
  const loginT = get('login_time_ms');

  const joined = asNumber(get('queue_joined').count);
  const joinFail = asNumber(get('queue_join_failed').count);
  const issued = asNumber(get('token_issued').count);
  const tFailed = asNumber(get('token_failed').count);
  const q2t = get('queue_to_token_ms');

  const requests = asNumber(get('seat_requests').count);
  const secured = asNumber(get('seat_secured').count);
  const denied = asNumber(get('seat_denied').count);
  const released = asNumber(get('seat_released').count);
  const changeMind = asNumber(get('seat_change_mind').count);
  const timeouts = asNumber(get('seat_timeout').count);
  const sr = get('seat_secure_rate').rate;
  const rt = get('seat_response_ms');
  const rtCount = asNumber(rt.count);

  const sameSeat = asNumber(get('race_same_seat').count);
  const won = asNumber(get('race_won').count);
  const lost = asNumber(get('race_lost').count);
  const rr = get('race_win_rate').rate;

  const connFailed = asNumber(get('ws_connect_failed').count);
  const sErrors = asNumber(get('stomp_errors').count);
  const sessions = asNumber(get('total_sessions').count);
  const wsConnMetric = metrics.ws_connecting;
  const wsConn = (wsConnMetric && wsConnMetric.values) ? wsConnMetric.values : {};
  const wsConnCount = asNumber(wsConn.count);
  const wsSessionsMetric = metrics.ws_sessions;
  const wsSessions = (wsSessionsMetric && wsSessionsMetric.values) ? wsSessionsMetric.values : {};

  const checksMetric = metrics.checks;
  const checksValues = (checksMetric && checksMetric.values) ? checksMetric.values : {};
  const checksOk = asNumber(checksValues.passes);
  const checksFail = asNumber(checksValues.fails);

  // 엔드포인트 분배 요약 (태그 기반)
  const baseDist = [];
  Object.keys(metrics).forEach((key) => {
    if (!key.startsWith('base_choice{base:')) return;
    const metric = metrics[key];
    const values = (metric && metric.values) ? metric.values : {};
    const count = values.count || 0;
    const baseMatch = key.match(/base_choice\{base:(.*)\}/);
    const base = baseMatch ? baseMatch[1] : key;
    baseDist.push({ base, count });
  });
  if (baseDist.length === 0) baseDist.push({ base: WS_BASE_URLS.join(','), count: requests });
  baseDist.sort((a, b) => b.count - a.count);

  lines.push('');
  lines.push('=== Realtime Stress Test Summary ===');
  lines.push(`flow: login -> queue -> token -> realtime seat`);
  lines.push(`target vus: ${MAX_VUS} | ws endpoints: ${WS_BASE_URLS.length}`);
  lines.push(`options: ${OPTION_IDS.join(',')} (count=${OPTION_IDS.length})`);
  lines.push('');
  lines.push('[login]');
  lines.push(`- success: ${loginOk}`);
  lines.push(`- failed: ${loginFail}`);
  lines.push(`- response avg: ${formatMs(loginT.avg)}`);
  lines.push('');
  lines.push('[queue -> token]');
  lines.push(`- queue joined: ${joined}`);
  lines.push(`- queue join failed: ${joinFail}`);
  lines.push(`- token issued: ${issued}`);
  lines.push(`- token failed: ${tFailed}`);
  lines.push(`- queue->token avg: ${formatSec(q2t.avg)}`);
  lines.push(`- queue->token p95: ${formatSec(q2t['p(95)'])}`);
  lines.push('');
  lines.push('[endpoint distribution]');
  baseDist.forEach(({ base, count }) => {
    lines.push(`- ${base}: ${count}`);
  });
  lines.push('');
  lines.push('[seat lock]');
  lines.push(`- lock requests: ${requests}`);
  lines.push(`- lock success: ${secured}`);
  lines.push(`- lock failed: ${denied}`);
  lines.push(`- released seats: ${released}`);
  lines.push(`- change mind: ${changeMind}`);
  lines.push(`- lock timeout/error: ${timeouts}`);
  lines.push(`- secure rate: ${formatPercent(sr)}`);
  lines.push('');
  lines.push('[race]');
  lines.push(`- same seat race: ${sameSeat}`);
  lines.push(`- race win: ${won}`);
  lines.push(`- race lose: ${lost}`);
  lines.push(`- race win rate: ${formatPercent(rr)}`);
  lines.push('');
  lines.push('[latency]');
  lines.push(`- seat response avg: ${formatMsWithCount(rt.avg, rtCount)}`);
  lines.push(`- seat response p50: ${formatMsWithCount(rt.med, rtCount)}`);
  lines.push(`- seat response p95: ${formatMsWithCount(rt['p(95)'], rtCount)}`);
  lines.push(`- seat response max: ${formatMsWithCount(rt.max, rtCount)}`);
  lines.push(`- ws connect avg: ${formatMsWithCount(wsConn.avg, wsConnCount)}`);
  lines.push(`- ws connect p95: ${formatMsWithCount(wsConn['p(95)'], wsConnCount)}`);
  lines.push('');
  lines.push('[stability]');
  lines.push(`- total session attempts: ${sessions}`);
  lines.push(`- total ws sessions: ${asNumber(wsSessions.count)}`);
  lines.push(`- check passed: ${checksOk}`);
  lines.push(`- check failed: ${checksFail}`);
  lines.push(`- ws runtime errors: ${connFailed}`);
  lines.push(`- stomp errors: ${sErrors}`);
  lines.push('');

  const warnings = [];
  if (checksFail > 0 || connFailed > 0 || sErrors > 0) {
    warnings.push('connection failures/errors detected (possible server capacity issue)');
  }
  if (asNumber(rt['p(95)']) > 1000) {
    warnings.push('seat response p95 is over 1s (high server load)');
  }
  if (warnings.length === 0 && joinFail === 0) {
    lines.push(`[health] OK (${MAX_VUS} users flow handled stably)`);
  } else {
    lines.push('[health] WARN');
    warnings.forEach((w) => lines.push(`- ${w}`));
    if (joinFail > 0) lines.push('- queue join failures exist');
  }

  lines.push('');

  return {
    stdout: lines.join('\n'),
    'realtime-stress-result.json': JSON.stringify(data, null, 2),
  };
}
