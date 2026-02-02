import { clearStorageItems, getStorageItem, setStorageItem } from './localStorage';

const ACCESS_TOKEN_KEY = 'ddib_access_token';
const REFRESH_TOKEN_KEY = 'ddib_refresh_token';
const USER_ID_KEY = 'ddib_user_id';
const USER_ROLE_KEY = 'ddib_user_role';
const USER_NAME_KEY = 'ddib_user_name';

export const setAuth = ({ accessToken, refreshToken, user } = {}) => {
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
