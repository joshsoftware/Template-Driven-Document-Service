import { isAxiosError, isCancel, type AxiosInstance, type InternalAxiosRequestConfig } from 'axios';
import { ApiError, kindFromStatus } from './errors';

export const REQUEST_ID_HEADER = 'X-Request-Id';

// The backend's error envelope (ErrorResponse); only the parts the app uses
interface BackendErrorBody {
  errorCode?: string;
  requestId?: string;
  violations?: { field: string; rule: string }[];
}

function fieldErrorsOf(body: BackendErrorBody | undefined): Record<string, string> | undefined {
  if (!body?.violations?.length) return undefined;
  return Object.fromEntries(body.violations.map((v) => [v.field, v.rule]));
}

export function toApiError(error: unknown): ApiError {
  if (isCancel(error)) return new ApiError('Request cancelled', { kind: 'cancelled' });
  if (!isAxiosError(error)) return new ApiError('Unexpected error', { kind: 'unknown' });
  if (error.code === 'ECONNABORTED' || error.code === 'ETIMEDOUT') {
    return new ApiError('Request timed out', { kind: 'timeout' });
  }
  if (!error.response) return new ApiError('Network error', { kind: 'network' });

  const { status, headers } = error.response;
  const body = error.response.data as BackendErrorBody | undefined;
  const headerRef = headers[REQUEST_ID_HEADER.toLowerCase()] as string | undefined;
  return new ApiError(`HTTP ${status}`, {
    kind: kindFromStatus(status),
    status,
    ref: body?.requestId ?? headerRef,
    errorCode: body?.errorCode,
    fieldErrors: fieldErrorsOf(body),
  });
}

export interface InterceptorOptions {
  authHeaderName: string;
  onUnauthorized: () => void;
  clearAuthToken: (instance: AxiosInstance) => void;
}

export function attachInterceptors(instance: AxiosInstance, options: InterceptorOptions): void {
  // Correlates the request with the backend logs
  instance.interceptors.request.use((config: InternalAxiosRequestConfig) => {
    config.headers.set(REQUEST_ID_HEADER, crypto.randomUUID());
    return config;
  });

  instance.interceptors.response.use(
    (response) => response,
    (error: unknown) => {
      const apiError = toApiError(error);
      // Only a request that carried a token means the session ended; a failed login is also 401
      const sentToken =
        isAxiosError(error) && Boolean(error.config?.headers?.get?.(options.authHeaderName));
      if (apiError.kind === 'unauthorized' && sentToken) {
        options.clearAuthToken(instance);
        options.onUnauthorized();
      }
      return Promise.reject(apiError);
    },
  );
}
