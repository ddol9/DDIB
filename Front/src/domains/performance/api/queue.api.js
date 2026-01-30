import { httpClient } from '@/shared/api/httpClient';

// POST /api/queue/in
export const registerQueue = ({ performanceId, optionId }) =>
  httpClient.postJson('/api/queue/in', { performanceId, optionId });

/**
 * SSE 연결 (text/event-stream)
 * GET /api/queue/status?performanceId=...&optionId=...
 * @returns {EventSource}
 */
export const connectQueueStatusSSE = ({ performanceId, optionId }) => {
  const base =
    import.meta.env.VITE_API_BASE_URL || 'http://localhost:8081/api';

  // 백엔드가 /api/queue 라고 했으니 base에 /api가 이미 포함되면 중복 주의
  // 너희 VITE_API_BASE_URL이 보통 "http://localhost:8081/api" 라면,
  // 아래는 "/queue/status"가 되어야 정상.
  const url = `${base}/queue/status?performanceId=${encodeURIComponent(
    performanceId
  )}&optionId=${encodeURIComponent(optionId)}`;

  return new EventSource(url, { withCredentials: true }); // 쿠키 기반이면 true 유지
};
