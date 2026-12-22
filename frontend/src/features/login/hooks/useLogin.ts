import { useMutation } from '@tanstack/react-query';
import type { ApiError } from '@/lib/http';
import { loginService } from '../services';
import type { ILoginRequest, ILoginResponse } from '../types';

// Callers pass onSuccess / onError per call
export const useLogin = () =>
  useMutation<ILoginResponse, ApiError, ILoginRequest>({ mutationFn: loginService });
