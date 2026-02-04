const API_BASE_URL = isProd ? import.meta.env.VITE_API_BASE_URL : '';

export const buildApiUrl = (path) => `${API_BASE_URL}/api${path}`;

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