import { Role } from './user.model';

export interface LoginRequest {
  email: string;
  password: string;
}

export interface AuthUserInfo {
  id: number;
  firstName: string;
  lastName: string;
  fullName: string;
  email: string;
  role: Role;
  hierarchyLevel: number;
  teamId?: number;
  teamName?: string;
  permissions: string[];
}

export interface AuthResponse {
  accessToken: string;
  refreshToken: string;
  tokenType: string;
  expiresInMs: number;
  user: AuthUserInfo;
}
