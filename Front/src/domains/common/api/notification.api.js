import { buildApiUrl } from '@/shared/api/httpClient';
import { getAccessToken, getUserId } from '@/shared/storage/authStorage';

const buildAuthHeaders = () => {
  const userId = getUserId();
  const headers = {};
  if (userId) {
    headers['X-User-Id'] = userId;
  }
  const accessToken = getAccessToken();
  if (accessToken) {
    headers.Authorization = `Bearer ${accessToken}`;
  }
  return headers;
};

const toQueryString = (params = {}) => {
  const query = new URLSearchParams();
  Object.entries(params).forEach(([key, value]) => {
    if (value !== undefined && value !== null && value !== '') {
      query.set(key, value);
    }
  });
  const qs = query.toString();
  return qs ? `?${qs}` : '';
};

export const getNotifications = async ({ cursor } = {}) => {
  const query = toQueryString({ cursor });
  const response = await fetch(buildApiUrl(`/swap/notice${query}`), {
    headers: buildAuthHeaders(),
  });

  if (!response.ok) {
    throw new Error('알림 목록 조회에 실패했습니다.');
  }

  return response.json();
};
