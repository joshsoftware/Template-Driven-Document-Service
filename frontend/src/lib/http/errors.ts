import type { TFunction } from 'i18next';

export type ApiErrorKind =
  | 'network'
  | 'timeout'
  | 'unauthorized'
  | 'forbidden'
  | 'not_found'
  | 'conflict'
  | 'validation'
  | 'rate_limited'
  | 'server_error'
  | 'cancelled'
  | 'unknown';

interface ApiErrorInit {
  kind: ApiErrorKind;
  status?: number;
  ref?: string;
  errorCode?: string;
  fieldErrors?: Record<string, string>;
}

// Every failed request becomes an ApiError. message is for logs only: never render it
export class ApiError extends Error {
  readonly kind: ApiErrorKind;
  readonly status?: number;
  // The backend's X-Request-Id, safe to show as a support reference
  readonly ref?: string;
  // The backend's ErrorCode, e.g. INVALID_CREDENTIALS
  readonly errorCode?: string;
  // Field name -> failed rule, from the backend's violations (never the value)
  readonly fieldErrors?: Record<string, string>;

  constructor(message: string, init: ApiErrorInit) {
    super(message);
    this.name = 'ApiError';
    this.kind = init.kind;
    this.status = init.status;
    this.ref = init.ref;
    this.errorCode = init.errorCode;
    this.fieldErrors = init.fieldErrors;
  }
}

export function isApiError(error: unknown): error is ApiError {
  return error instanceof ApiError;
}

export function kindFromStatus(status: number): ApiErrorKind {
  if (status === 401) return 'unauthorized';
  if (status === 403) return 'forbidden';
  if (status === 404) return 'not_found';
  if (status === 409) return 'conflict';
  if (status === 400 || status === 422) return 'validation';
  if (status === 429) return 'rate_limited';
  if (status === 408) return 'timeout';
  if (status >= 500) return 'server_error';
  return 'unknown';
}

export interface SafeErrorView {
  title: string;
  description: string;
}

// The only way an error reaches the UI: a generic message per kind, plus the reference code
export function toSafeView(error: unknown, t: TFunction): SafeErrorView {
  const kind: ApiErrorKind = isApiError(error) ? error.kind : 'unknown';
  const ref = isApiError(error) ? error.ref : undefined;
  const description = t(`errors.${kind}`);
  return {
    title: t('errors.title'),
    description: ref ? `${description} ${t('errors.ref', { ref })}` : description,
  };
}

// A feature's own message for the error code (errorKeyPrefix.CODE), else the generic safe message
export function toErrorMessage(error: unknown, t: TFunction, errorKeyPrefix: string): string {
  const errorCode = isApiError(error) ? error.errorCode : undefined;
  const key = `${errorKeyPrefix}.${errorCode ?? ''}`;
  return errorCode && t(key) !== key ? t(key) : toSafeView(error, t).description;
}
