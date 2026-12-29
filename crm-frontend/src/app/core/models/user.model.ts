export enum Role {
  SUPER_ADMIN = 'SUPER_ADMIN',
  ADMIN = 'ADMIN',
  TEAM_LEAD = 'TEAM_LEAD',
  EMPLOYEE = 'EMPLOYEE'
}

export type RoleType = Role | 'SUPER_ADMIN' | 'ADMIN' | 'TEAM_LEAD' | 'EMPLOYEE';

export interface ChangePasswordRequest {
  currentPassword: string;
  newPassword: string;
}

export interface UpdateProfileRequest {
  firstName: string;
  lastName: string;
  phone?: string;
}

export interface Team {
  id: number;
  name: string;
  description?: string;
  adminId?: number;
  adminName?: string;
  teamLeadId?: number;
  teamLeadName?: string;
  isActive?: boolean;
  activeMemberCount?: number;
  memberCount?: number;
  createdAt?: string;
  updatedAt?: string;
}

export interface User {
  id: number;
  email: string;
  firstName: string;
  lastName: string;
  fullName?: string;
  roleId?: number;
  role: Role;
  hierarchyLevel?: number;
  phone?: string;
  managerId?: number;
  managerName?: string;
  teamId?: number;
  teamName?: string;
  isActive?: boolean;
  status?: string;
  department?: string;
  lastLoginAt?: string;
  createdAt?: string;
  updatedAt?: string;
}

export interface CreateUserRequest {
  firstName: string;
  lastName: string;
  email: string;
  phone?: string;
  password: string;
  role: Role;
  managerId?: number | null;
  teamId?: number | null;
}

export interface UpdateUserRequest {
  firstName: string;
  lastName: string;
  phone?: string;
  managerId?: number | null;
  teamId?: number | null;
}

export interface UpdateUserStatusRequest {
  isActive: boolean;
}
