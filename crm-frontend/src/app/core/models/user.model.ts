export enum Role {
  SUPER_ADMIN = 'SUPER_ADMIN',
  ADMIN = 'ADMIN',
  TEAM_LEAD = 'TEAM_LEAD',
  EMPLOYEE = 'EMPLOYEE'
}

// Exported alias for compatibility across services
export type RoleType = Role | 'SUPER_ADMIN' | 'ADMIN' | 'TEAM_LEAD' | 'EMPLOYEE';

export interface ChangePasswordRequest {
  currentPassword?: string;
  oldPassword?: string;
  newPassword: string;
  confirmPassword?: string;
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
  activeDealsCount?: number;
  totalPipelineValue?: number;
  status?: string;
  createdAt?: string;
  updatedAt?: string;
}

export interface User {
  id: number;
  email: string;
  firstName: string;
  lastName: string;
  role: Role;
  status?: string;
  department?: string;
  phone?: string;
  teamId?: number;
  teamName?: string;
  managerId?: number;
  managerName?: string;
  enabled?: boolean;
  createdAt?: string;
  updatedAt?: string;
}

export interface CreateUserRequest {
  email: string;
  password?: string;
  firstName: string;
  lastName: string;
  role: Role;
  phone?: string;
  teamId?: number;
  managerId?: number;
}

export interface UpdateUserRequest {
  firstName?: string;
  lastName?: string;
  role?: Role;
  status?: string;
  department?: string;
  phone?: string;
  teamId?: number;
  managerId?: number;
  enabled?: boolean;
}
