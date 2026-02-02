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
