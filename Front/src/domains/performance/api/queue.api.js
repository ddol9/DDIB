import { httpClient, buildApiUrl } from '@/shared/api/httpClient';
import { getAccessToken } from '@/shared/storage/authStorage';
import { setStorageItem, removeStorageItem } from '@/shared/storage/localStorage'; // Import storage helpers

const QUEUE_TOKEN_KEY = 'queue_token';
const QUEUE_TOKEN_EXPIRY_MS = 5 * 60 * 1000; // 5 minutes

// POST /queue/in
export const registerQueue = async ({ performanceId = 1, optionId = 1 }) => {
  const token = getAccessToken();
  return httpClient.postJson(
    '/queue/in',
    { performanceId, optionId },
    {
      headers: {
        Authorization: `Bearer ${token}`,
        'Content-Type': 'application/json'
      },
    }
  );
};

/**
 * SSE 연결 (fetch + ReadableStream implemented to support Authorization header)
 * GET /queue/status?performanceId=...&optionId=... (Assumed GET for SSE)
 * 
 * @param {Object} params
 * @param {number} params.performanceId
 * @param {number} params.optionId
 * @param {Function} params.onMessage - Callback for valid messages
 * @param {Function} params.onError - Callback for errors
 * @returns {AbortController} - Controller to abort the connection
 */
export const connectQueueStatusSSE = ({ performanceId = 1, optionId = 1, onMessage, onError }) => {
  const token = getAccessToken();
  const controller = new AbortController();
  const url = buildApiUrl(`/queue/status?performanceId=${performanceId}&optionId=${optionId}`);

  fetch(url, {
    method: 'GET',
    headers: {
      'Authorization': `Bearer ${token}`,
      'Accept': 'text/event-stream',
      'Cache-Control': 'no-cache',
    },
    signal: controller.signal,
  })
    .then(async (response) => {
      if (!response.ok) {
        throw new Error(`SSE connection failed with status: ${response.status}`);
      }

      const reader = response.body.getReader();
      const decoder = new TextDecoder();
      let buffer = '';

      try {
        while (true) {
          const { done, value } = await reader.read();
          if (done) break;

          const chunk = decoder.decode(value, { stream: true });
          buffer += chunk;
          const lines = buffer.split('\n');
          buffer = lines.pop(); // Keep partial line in buffer

          for (const line of lines) {
            if (line.trim() === '') continue;

            // SSE format: "data: { ... }"
            if (line.startsWith('data:')) {
              try {
                const jsonStr = line.slice(5).trim(); // remove "data:"
                if (!jsonStr) continue;

                const data = JSON.parse(jsonStr);

                // Handle Queue Token logic
                if (data.status === 'ISSUED' && data.queueToken) {
                  setStorageItem(QUEUE_TOKEN_KEY, data.queueToken);
                  // Set expiration
                  setTimeout(() => {
                    removeStorageItem(QUEUE_TOKEN_KEY);
                  }, QUEUE_TOKEN_EXPIRY_MS);
                }

                if (onMessage) onMessage(data);

                // Close connection if needed (ISSUED or REJECT)
                if (data.status === 'REJECT') {
                  controller.abort();
                }
                // Optionally close on ISSUED too if logic dictates (User said "Connection closed" for REJECT, implied for ISSUED usually)
                if (data.status === 'ISSUED') {
                  controller.abort();
                }

              } catch (e) {
                console.error('Failed to parse SSE JSON:', e);
              }
            }
          }
        }
      } catch (err) {
        if (err.name !== 'AbortError' && onError) {
          onError(err);
        }
      }
    })
    .catch((err) => {
      if (err.name !== 'AbortError' && onError) {
        onError(err);
      }
    });

  return controller;
};
