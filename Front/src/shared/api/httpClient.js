export const buildApiUrl = (path) => `/api${path}`;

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