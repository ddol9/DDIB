import { buildApiUrl } from '@/shared/api/httpClient';
import { getAccessToken, getUserId } from '@/shared/storage/authStorage';

export const getOAuthLoginUrl = (provider) => buildApiUrl(`/auth/login/${provider}/url`);

export const exchangeOAuthCode = async (provider, code) => {
  const url = buildApiUrl(`/auth/login/${provider}?code=${encodeURIComponent(code)}`);
  const response = await fetch(url, {
    method: 'POST',
  });

  if (!response.ok) {
    throw new Error('OAuth 로그인에 실패했습니다.');
  }

  return response.json();
};

export const fetchAuthMe = async () => {
  const userId = getUserId();
  if (!userId) {
    return { ok: false, status: 401 };
  }

  const headers = { 'X-User-Id': userId };
  const accessToken = getAccessToken();
  if (accessToken) {
    headers.Authorization = `Bearer ${accessToken}`;
  }

  return fetch(buildApiUrl('/users/me'), {
    headers,
  });
};

export const logout = async () => {
  const userId = getUserId();
  if (!userId) {
    return { ok: false, status: 401 };
  }

  return fetch(buildApiUrl('/auth/logout'), {
    method: 'POST',
    headers: { 'X-User-Id': userId },
  });
};