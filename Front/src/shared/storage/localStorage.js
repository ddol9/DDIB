export const setStorageItem = (key, value) => {
  if (value === undefined || value === null) {
    return;
  }
  localStorage.setItem(key, String(value));
};

export const getStorageItem = (key) => localStorage.getItem(key);

export const removeStorageItem = (key) => localStorage.removeItem(key);

export const clearStorageItems = (keys = []) => {
  keys.forEach(removeStorageItem);
};