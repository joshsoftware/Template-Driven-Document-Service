// Every backend URL, relative to VITE_API_BASE_URL. Admin API: backend AdminConstants.ADMIN_BASE_PATH.
const API_BASE_ADMIN = '/api/v1/admin';

export const AUTH_ENDPOINTS = Object.freeze({
  LOGIN: `${API_BASE_ADMIN}/auth/login`,
  CHANGE_PASSWORD: `${API_BASE_ADMIN}/auth/change-password`,
});
