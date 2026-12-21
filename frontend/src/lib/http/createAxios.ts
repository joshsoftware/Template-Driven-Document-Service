import axios, { type AxiosInstance } from 'axios';
import { attachInterceptors } from './interceptors';

export interface CreateAxiosOptions {
  baseURL: string;
  timeoutMs: number;
  authHeaderName: string;
  onUnauthorized: () => void;
}

const authHeaderNames = new WeakMap<AxiosInstance, string>();

// The token lives only on the instance's default headers: never in localStorage or sessionStorage
export function setAuthToken(instance: AxiosInstance, token: string): void {
  const header = authHeaderNames.get(instance) ?? 'Authorization';
  instance.defaults.headers.common[header] = `Bearer ${token}`;
}

export function clearAuthToken(instance: AxiosInstance): void {
  const header = authHeaderNames.get(instance) ?? 'Authorization';
  delete instance.defaults.headers.common[header];
}

export function createAxios(options: CreateAxiosOptions): AxiosInstance {
  const instance = axios.create({
    baseURL: options.baseURL,
    timeout: options.timeoutMs,
    headers: { Accept: 'application/json' },
  });
  authHeaderNames.set(instance, options.authHeaderName);
  attachInterceptors(instance, {
    authHeaderName: options.authHeaderName,
    onUnauthorized: options.onUnauthorized,
    clearAuthToken,
  });
  return instance;
}
