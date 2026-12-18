import { renderHook, waitFor } from '@testing-library/react';
import { beforeEach, describe, expect, it, vi } from 'vitest';

vi.mock('../../services', () => ({ loginService: vi.fn() }));

import { ApiError } from '@/lib/http';
import { createWrapper } from '@/test-utils/render';
import { useLogin } from '../../hooks/useLogin';
import { loginService } from '../../services';
import type { ILoginResponse } from '../../types';

const mockedLogin = vi.mocked(loginService);

describe('useLogin', () => {
  beforeEach(() => vi.clearAllMocks());

  it('exposes the response on success', async () => {
    const response = { message: 'Logged in', statusCode: 200 } as ILoginResponse;
    mockedLogin.mockResolvedValueOnce(response);
    const { wrapper } = createWrapper();

    const { result } = renderHook(() => useLogin(), { wrapper });
    result.current.mutate({ email: 'maker@bank.test', password: 'secret' });

    await waitFor(() => expect(result.current.isSuccess).toBe(true));
    expect(result.current.data).toEqual(response);
  });

  it('exposes the ApiError on failure', async () => {
    mockedLogin.mockRejectedValueOnce(
      new ApiError('HTTP 401', { kind: 'unauthorized', errorCode: 'INVALID_CREDENTIALS' }),
    );
    const { wrapper } = createWrapper();

    const { result } = renderHook(() => useLogin(), { wrapper });
    result.current.mutate({ email: 'maker@bank.test', password: 'wrong' });

    await waitFor(() => expect(result.current.isError).toBe(true));
    expect(result.current.error?.errorCode).toBe('INVALID_CREDENTIALS');
  });
});
