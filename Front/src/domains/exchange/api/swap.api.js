import { buildApiUrl } from '@/shared/api/httpClient';
import { getAccessToken, getUserId } from '@/shared/storage/authStorage';

const buildAuthHeaders = () => {
  const headers = {};
  const accessToken = getAccessToken();
  if (accessToken) {
    headers.Authorization = `Bearer ${accessToken}`;
  }
  const userId = getUserId();
  if (userId) {
    headers['X-User-Id'] = userId;
  }
  return headers;
};

const requestJson = async (path, options = {}, errorMessage = '요청에 실패했습니다.') => {
  const headers = {
    ...buildAuthHeaders(),
    ...(options.headers || {}),
  };

  const response = await fetch(buildApiUrl(path), {
    ...options,
    headers,
  });

  if (!response.ok) {
    throw new Error(errorMessage);
  }

  return response.json();
};

export const getSwapSeatStatus = async ({ swapId, performanceOptionId } = {}) => {
  if (!swapId) {
    throw new Error('swapId가 필요합니다.');
  }
  const query = performanceOptionId ? `?performanceOptionId=${performanceOptionId}` : '';
  return requestJson(
    `/swap/${swapId}/seats${query}`,
    { method: 'GET' },
    '좌석 상태 조회에 실패했습니다.'
  );
};

export const toggleSwap = async ({ ticketId, status } = {}) => {
  if (!ticketId || !status) {
    throw new Error('ticketId와 status가 필요합니다.');
  }
  return requestJson(
    `/swap/${ticketId}/${status}`,
    { method: 'POST' },
    '교환 활성화 변경에 실패했습니다.'
  );
};

export const createSwapRequest = async ({ targetTicketId, targetSeatId, offerTicketId, message } = {}) => {
  if (!offerTicketId || (!targetTicketId && !targetSeatId)) {
    throw new Error('교환 요청에 필요한 정보가 부족합니다.');
  }
  return requestJson(
    '/swap/request',
    {
      method: 'POST',
      headers: { 'Content-Type': 'application/json' },
      body: JSON.stringify({
        targetTicketId,
        targetSeatId,
        offerTicketId,
        message,
      }),
    },
    '교환 요청에 실패했습니다.'
  );
};

export const getReceivedRequests = async ({ swapId } = {}) => {
  if (!swapId) {
    throw new Error('swapId가 필요합니다.');
  }
  return requestJson(
    `/swap/request/received/${swapId}`,
    { method: 'GET' },
    '받은 요청 조회에 실패했습니다.'
  );
};

export const getSentRequests = async () => {
  return requestJson(
    '/swap/request/sent',
    { method: 'GET' },
    '보낸 요청 조회에 실패했습니다.'
  );
};

export const getSwapStatusByTicketId = async ({ ticketId } = {}) => {
  if (!ticketId) {
    throw new Error('ticketId가 필요합니다.');
  }
  return requestJson(
    `/swap/${ticketId}/status`,
    { method: 'GET' },
    '교환 상태 조회에 실패했습니다.'
  );
};

export const acceptSwapRequest = async ({ swapId, requestId } = {}) => {
  if (!swapId || !requestId) {
    throw new Error('swapId와 requestId가 필요합니다.');
  }
  return requestJson(
    `/swap/request/${swapId}/accept`,
    {
      method: 'PATCH',
      headers: { 'Content-Type': 'application/json' },
      body: JSON.stringify({ requestId }),
    },
    '교환 요청 수락에 실패했습니다.'
  );
};

export const rejectSwapRequest = async ({ swapId, requestId } = {}) => {
  if (!swapId || !requestId) {
    throw new Error('swapId와 requestId가 필요합니다.');
  }
  return requestJson(
    `/swap/request/${swapId}/reject`,
    {
      method: 'PATCH',
      headers: { 'Content-Type': 'application/json' },
      body: JSON.stringify({ requestId }),
    },
    '교환 요청 거절에 실패했습니다.'
  );
};

export const cancelSwapRequest = async ({ swapId, requestId } = {}) => {
  if (!swapId || !requestId) {
    throw new Error('swapId와 requestId가 필요합니다.');
  }
  return requestJson(
    `/swap/request/${swapId}/cancel`,
    {
      method: 'PATCH',
      headers: { 'Content-Type': 'application/json' },
      body: JSON.stringify({ requestId }),
    },
    '교환 요청 취소에 실패했습니다.'
  );
};
