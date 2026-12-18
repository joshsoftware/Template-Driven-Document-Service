import type { AdminRole } from '@/constants/permissions';

// POST /api/v1/admin/auth/login (backend LoginRequestDTO)
export interface ILoginRequest {
  email: string;
  password: string;
}

// Backend CurrentUserResponseDTO
export interface ILoginUser {
  username: string;
  displayName: string;
  email: string | null;
  roles: AdminRole[];
  passwordChangeRequired: boolean;
}

// Backend LoginResponseDTO: send accessToken as "Authorization: Bearer <token>"
export interface ILoginResponseData {
  accessToken: string;
  tokenType: string;
  expiresAt: string;
  user: ILoginUser;
}

// Backend ApiResponse envelope
export interface ILoginResponse {
  message: string;
  statusCode: number;
  data: ILoginResponseData;
}
