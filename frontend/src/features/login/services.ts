import { POST } from '@/api/http';
import { AUTH_ENDPOINTS } from '@/constants/endPoints';
import type { ILoginRequest, ILoginResponse } from './types';

export const loginService = (payload: ILoginRequest): Promise<ILoginResponse> =>
  POST<ILoginRequest, ILoginResponse>(AUTH_ENDPOINTS.LOGIN, payload);
