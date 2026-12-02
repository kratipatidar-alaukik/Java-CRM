import { Role } from './user.model';

export interface LoginRequest {
  email: string;
  password?: string;
}

export interface UserSummaryResponse {
  id: number;
  fullName: string;
  firstName?: string;
  lastName?: string;
  email: string;
  role: Role;
  hierarchyLevel?: number;
  teamId?: number;
  teamName?: string;
  permissions?: string[];
}

export interface AuthResponse {
  accessToken: string;
  refreshToken?: string;
  tokenType: string;
  expiresInMs: number;
  user: UserSummaryResponse;
}

export interface RefreshTokenRequest {
  refreshToken: string;
}