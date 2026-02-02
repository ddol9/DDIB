import { clearStorageItems, getStorageItem, setStorageItem, removeStorageItem } from './localStorage';

const ACCESS_TOKEN_KEY = 'ddib_access_token';
const REFRESH_TOKEN_KEY = 'ddib_refresh_token';
const USER_ID_KEY = 'ddib_user_id';
const USER_ROLE_KEY = 'ddib_user_role';
const USER_NAME_KEY = 'ddib_user_name';
const QUEUE_TOKEN_KEY = 'queue_token';

export const setAuth = ({ accessToken, refreshToken, user } = {}) => {
  // 새로운 사용자 로그인 시 이전 사용자의 큐 토큰 삭제
  removeStorageItem(QUEUE_TOKEN_KEY);

  setStorageItem(ACCESS_TOKEN_KEY, accessToken);
  setStorageItem(REFRESH_TOKEN_KEY, refreshToken);
  setStorageItem(USER_ID_KEY, user?.userId);
  setStorageItem(USER_ROLE_KEY, user?.role);
  setStorageItem(USER_NAME_KEY, user?.nickname);
};

export const clearAuth = () => {
  clearStorageItems([
    ACCESS_TOKEN_KEY,
    REFRESH_TOKEN_KEY,
    USER_ID_KEY,
    USER_ROLE_KEY,
    USER_NAME_KEY,
    QUEUE_TOKEN_KEY,
  ]);
};

export const getAccessToken = () => getStorageItem(ACCESS_TOKEN_KEY);

export const getRefreshToken = () => getStorageItem(REFRESH_TOKEN_KEY);

export const getUserId = () => getStorageItem(USER_ID_KEY);

export const getUserProfile = () => ({
  userId: getStorageItem(USER_ID_KEY),
  role: getStorageItem(USER_ROLE_KEY),
  nickname: getStorageItem(USER_NAME_KEY),
});
