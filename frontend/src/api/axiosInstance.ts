import { env } from '@/env';
import { createAxios } from '@/lib/http';
import { ROUTES } from '@/constants/routes';

// The app's single axios instance. A 401 on a request that carried the token ends the session:
// the token is already cleared, and a full reload to the login page also drops all in-memory state.
const axiosInstance = createAxios({
  baseURL: env.VITE_API_BASE_URL,
  timeoutMs: env.VITE_API_TIMEOUT_MS,
  authHeaderName: env.VITE_AUTH_HEADER_NAME,
  onUnauthorized: () => {
    if (typeof window !== 'undefined') {
      window.location.assign(ROUTES.login);
    }
  },
});

export default axiosInstance;
