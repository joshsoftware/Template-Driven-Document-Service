import { beforeEach, describe, expect, it, vi } from 'vitest';

vi.mock('@/api/axiosInstance', () => ({
  default: { get: vi.fn(), post: vi.fn(), put: vi.fn(), patch: vi.fn(), delete: vi.fn() },
}));

import axiosInstance from '@/api/axiosInstance';
import { AUTH_ENDPOINTS } from '@/constants/endPoints';
import { loginService } from '../services';
import type { ILoginResponse } from '../types';

const mockedPost = vi.mocked(axiosInstance.post);

const RESPONSE: ILoginResponse = {
  message: 'Logged in',
  statusCode: 200,
  data: {
    accessToken: 'token',
    tokenType: 'Bearer',
    expiresAt: '2026-12-18T10:00:00Z',
    user: {
      username: 'maker',
      displayName: 'Maker One',
      email: null,
      roles: ['MAKER'],
      passwordChangeRequired: false,
    },
  },
};

describe('loginService', () => {
  beforeEach(() => vi.clearAllMocks());

  it('POSTs the credentials to the login endpoint and returns the body', async () => {
    mockedPost.mockResolvedValueOnce({ data: RESPONSE });
    const payload = { email: 'maker@bank.test', password: 'secret' };

    await expect(loginService(payload)).resolves.toEqual(RESPONSE);
    expect(mockedPost).toHaveBeenCalledWith(AUTH_ENDPOINTS.LOGIN, payload, undefined);
  });

  it('passes errors through', async () => {
    mockedPost.mockRejectedValueOnce(new Error('boom'));
    await expect(loginService({ email: 'a@b.co', password: 'x' })).rejects.toThrow('boom');
  });
});
