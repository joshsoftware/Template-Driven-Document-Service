import { AxiosError, AxiosHeaders, type InternalAxiosRequestConfig } from 'axios';
import { describe, expect, it, vi } from 'vitest';
import { clearAuthToken, createAxios, setAuthToken } from '../createAxios';
import { ApiError } from '../errors';
import { REQUEST_ID_HEADER } from '../interceptors';

function setup() {
  const onUnauthorized = vi.fn();
  const instance = createAxios({
    baseURL: 'http://localhost',
    timeoutMs: 1000,
    authHeaderName: 'Authorization',
    onUnauthorized,
  });
  return { instance, onUnauthorized };
}

// Makes the instance's transport answer with this status and body, instead of a network call
function respondWith(
  instance: ReturnType<typeof setup>['instance'],
  status: number,
  data: unknown,
) {
  instance.defaults.adapter = (config: InternalAxiosRequestConfig) => {
    const response = { data, status, statusText: '', headers: {}, config };
    return Promise.reject(new AxiosError(`HTTP ${status}`, undefined, config, null, response));
  };
}

describe('createAxios', () => {
  it('keeps the token on the instance only', () => {
    const { instance } = setup();
    setAuthToken(instance, 'abc');
    expect(instance.defaults.headers.common.Authorization).toBe('Bearer abc');
    clearAuthToken(instance);
    expect(instance.defaults.headers.common.Authorization).toBeUndefined();
  });

  it('sends a request id on every call', async () => {
    const { instance } = setup();
    let sent: AxiosHeaders | undefined;
    instance.defaults.adapter = (config) => {
      sent = config.headers;
      return Promise.resolve({ data: {}, status: 200, statusText: '', headers: {}, config });
    };
    await instance.get('/x');
    expect(sent?.get(REQUEST_ID_HEADER)).toMatch(/^[A-Za-z0-9-]{36}$/);
  });

  it('maps the backend error body to an ApiError', async () => {
    const { instance } = setup();
    respondWith(instance, 400, {
      errorCode: 'INVALID_REQUEST',
      requestId: 'req-1',
      violations: [{ field: 'email', rule: 'REQUIRED' }],
    });
    const error = await instance.get('/x').catch((e: unknown) => e);
    expect(error).toBeInstanceOf(ApiError);
    expect(error).toMatchObject({
      kind: 'validation',
      status: 400,
      ref: 'req-1',
      errorCode: 'INVALID_REQUEST',
      fieldErrors: { email: 'REQUIRED' },
    });
  });

  it('reads the JSON error body of a failed file request', async () => {
    const { instance } = setup();
    respondWith(
      instance,
      404,
      new Blob([JSON.stringify({ errorCode: 'DRAFT_NOT_FOUND', requestId: 'req-2' })]),
    );
    const error = await instance.post('/preview').catch((e: unknown) => e);
    expect(error).toMatchObject({ errorCode: 'DRAFT_NOT_FOUND', ref: 'req-2' });
  });

  it('keeps the status when a failed file request has no JSON body', async () => {
    const { instance } = setup();
    respondWith(instance, 502, new Blob(['<html>']));
    const error = await instance.post('/preview').catch((e: unknown) => e);
    expect(error).toMatchObject({ kind: 'server_error', status: 502, errorCode: undefined });
  });

  it('ends the session on a 401 when the request carried a token', async () => {
    const { instance, onUnauthorized } = setup();
    setAuthToken(instance, 'abc');
    respondWith(instance, 401, { errorCode: 'INVALID_TOKEN' });
    await instance.get('/x').catch(() => undefined);
    expect(onUnauthorized).toHaveBeenCalledOnce();
    expect(instance.defaults.headers.common.Authorization).toBeUndefined();
  });

  it('does not end the session on a 401 from a failed login', async () => {
    const { instance, onUnauthorized } = setup();
    respondWith(instance, 401, { errorCode: 'INVALID_CREDENTIALS' });
    const error = await instance.post('/login', {}).catch((e: unknown) => e);
    expect(onUnauthorized).not.toHaveBeenCalled();
    expect(error).toMatchObject({ kind: 'unauthorized', errorCode: 'INVALID_CREDENTIALS' });
  });
});
