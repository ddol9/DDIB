import { httpClient } from '@/shared/api/httpClient';
import { getAccessToken, getUserId } from '@/shared/storage/authStorage';

export const preparePayment = async (payload) => {
  const token = getAccessToken();
  const userId = getUserId();
  return httpClient.postJson('/payments/prepare', payload, {
    headers: {
      Authorization: `Bearer ${token}`,
      ...(userId ? { 'X-User-Id': userId } : {}),
      'Content-Type': 'application/json',
    },
  });
};

export const confirmPayment = async (payload) => {
  const token = getAccessToken();
  const userId = getUserId();
  return httpClient.postJson('/payments/confirm', payload, {
    headers: {
      Authorization: `Bearer ${token}`,
      ...(userId ? { 'X-User-Id': userId } : {}),
      'Content-Type': 'application/json',
    },
  });
};

export const getPaymentStatus = async (orderId) => {
  const token = getAccessToken();
  const userId = getUserId();
  return httpClient.getJson(`/payments/${orderId}`, {
    headers: {
      Authorization: `Bearer ${token}`,
      ...(userId ? { 'X-User-Id': userId } : {}),
    },
  });
};

export const getMyPayments = async () => {
  const token = getAccessToken();
  const userId = getUserId();
  const response = await httpClient.get('/payments/my', {
    headers: {
      Authorization: `Bearer ${token}`,
      ...(userId ? { 'X-User-Id': userId } : {}),
    },
  });

  if (!response.ok) {
    console.error('getMyPayments failed:', response.status, response.statusText);
    throw new Error('결제 내역 조회에 실패했습니다.');
  }

  return response.json();
};

export const cancelPayment = async (paymentId, reason) => {
  const token = getAccessToken();
  const userId = getUserId();
  const response = await fetch(`${import.meta.env.VITE_API_BASE_URL || 'https://api.ddib.store'}/api/payments/${paymentId}/cancel`, {
    method: 'POST',
    headers: {
      Authorization: `Bearer ${token}`,
      ...(userId ? { 'X-User-Id': userId } : {}),
      'Content-Type': 'application/json',
    },
    body: JSON.stringify({ reason }),
  });

  if (!response.ok) {
    const errorData = await response.json().catch(() => ({}));
    console.error('cancelPayment failed:', response.status, errorData);
    throw new Error(errorData.message || '결제 취소에 실패했습니다.');
  }

  return response.json();
};
