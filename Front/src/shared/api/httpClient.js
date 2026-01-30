const API_BASE_URL = import.meta.env.VITE_API_BASE_URL
  || (import.meta.env.DEV ? '/api' : 'http://localhost:8080/api');

export const buildApiUrl = (path) => `${API_BASE_URL}${path}`;

export const httpClient = {
  get: (path, options = {}) => fetch(buildApiUrl(path), options),
  getJson: async (path, options = {}) => {
    const response = await fetch(buildApiUrl(path), options);
    return response.json();
  },
  postJson: async (path, body, options = {}) => {
    const response = await fetch(buildApiUrl(path), {
      method: 'POST',
      headers: { 'Content-Type': 'application/json', ...(options.headers || {}) },
      body: JSON.stringify(body),
      ...options,
    });
    return response.json();
  },
};