import { buildApiUrl } from '@/shared/api/httpClient';
import { getAccessToken, getUserId } from '@/shared/storage/authStorage';

const buildQueueHeaders = () => {
  const headers = {};
  const userId = getUserId();
  if (userId) {
    headers['X-User-Id'] = userId;
  }
  const accessToken = getAccessToken();
  if (accessToken) {
    headers.Authorization = `Bearer ${accessToken}`;
  }
  return headers;
};

// POST /api/queue/in
export const registerQueue = async ({ performanceId, optionId }) => {
  const response = await fetch(buildApiUrl('/queue/in'), {
    method: 'POST',
    headers: {
      'Content-Type': 'application/json',
      ...buildQueueHeaders(),
    },
    body: JSON.stringify({ performanceId, optionId }),
    credentials: 'include',
  });

  if (!response.ok) {
    throw new Error(`Queue registration failed (${response.status})`);
  }

  return response.json();
};

/**
 * SSE connection (text/event-stream)
 * GET /api/queue/status?performanceId=...&optionId=...
 * @returns {{ close: () => void }}
 */
export const connectQueueStatusSSE = ({ performanceId, optionId, onEvent, onError }) => {
  const url = buildApiUrl(
    `/queue/status?performanceId=${encodeURIComponent(
      performanceId
    )}&optionId=${encodeURIComponent(optionId)}`
  );
  const controller = new AbortController();
  const headers = {
    Accept: 'text/event-stream',
    ...buildQueueHeaders(),
  };

  const dispatchEvent = (rawEvent) => {
    if (!rawEvent.trim() || !onEvent) {
      return;
    }
    const lines = rawEvent.split('\n');
    let eventName = 'message';
    let data = '';
    for (const line of lines) {
      if (line.startsWith('event:')) {
        eventName = line.slice(6).trim();
      } else if (line.startsWith('data:')) {
        const chunk = line.slice(5);
        data += data ? `\n${chunk.trimStart()}` : chunk.trimStart();
      }
    }
    // SSE 형식이 아닌 순수 JSON 응답도 처리
    if (!data) {
      try {
        JSON.parse(rawEvent);
        data = rawEvent;
      } catch {
        // JSON이 아니면 무시
      }
    }
    if (data) {
      onEvent({ event: eventName, data });
    }
  };

  const streamSse = async (reader) => {
    const decoder = new TextDecoder();
    let buffer = '';
    try {
      while (true) {
        const { value, done } = await reader.read();
        if (done) {
          break;
        }
        buffer += decoder.decode(value, { stream: true });
        buffer = buffer.replace(/\r\n/g, '\n');
        let separatorIndex = buffer.indexOf('\n\n');
        while (separatorIndex !== -1) {
          const rawEvent = buffer.slice(0, separatorIndex);
          buffer = buffer.slice(separatorIndex + 2);
          dispatchEvent(rawEvent);
          separatorIndex = buffer.indexOf('\n\n');
        }
      }
      if (buffer.trim()) {
        dispatchEvent(buffer);
      }
    } catch (error) {
      if (!controller.signal.aborted && onError) {
        onError(error);
      }
    }
  };

  fetch(url, {
    headers,
    credentials: 'include',
    signal: controller.signal,
  })
    .then((response) => {
      if (!response.ok) {
        throw new Error(`SSE connection failed (${response.status})`);
      }
      const contentType = response.headers.get('content-type') || '';
      if (contentType.includes('application/json')) {
        return response.text().then((text) => {
          if (text && onEvent) {
            onEvent({ event: 'message', data: text });
          }
        });
      }
      if (!response.body) {
        throw new Error('SSE stream is not available');
      }
      return streamSse(response.body.getReader());
    })
    .catch((error) => {
      if (!controller.signal.aborted && onError) {
        onError(error);
      }
    });

  return {
    close: () => controller.abort(),
  };
};
