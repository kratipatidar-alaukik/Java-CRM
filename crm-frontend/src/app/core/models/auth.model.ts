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
  permissions?: string[];
}

export interface AuthResponse {
  accessToken: string;
  tokenType: string;
  expiresInMs: number;
  user: UserSummaryResponse;
}