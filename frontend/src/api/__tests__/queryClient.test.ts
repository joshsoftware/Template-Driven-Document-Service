import { describe, expect, it } from 'vitest';
import { ApiError } from '@/lib/http';
import { retryPolicy } from '../queryClient';

describe('retryPolicy', () => {
  it('retries a server or network error once', () => {
    expect(retryPolicy(0, new ApiError('x', { kind: 'server_error' }))).toBe(true);
    expect(retryPolicy(0, new ApiError('x', { kind: 'network' }))).toBe(true);
    expect(retryPolicy(1, new ApiError('x', { kind: 'server_error' }))).toBe(false);
  });

  it('never retries a client error', () => {
    expect(retryPolicy(0, new ApiError('x', { kind: 'validation' }))).toBe(false);
    expect(retryPolicy(0, new ApiError('x', { kind: 'unauthorized' }))).toBe(false);
  });
});
