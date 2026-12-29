import { Role } from './user.model';

export interface PermissionResponse {
  id: number;
  code: string;
  moduleName: string;
  description: string;
}

export interface RoleResponse {
  id: number;
  name: Role;
  hierarchyLevel: number;
  description: string;
  permissions: PermissionResponse[];
}

export interface UpdateRolePermissionsRequest {
  permissionIds: number[];
}

export interface AuditLogResponse {
  id: number;
  actorUserId?: number;
  actorFullName?: string;
  actorEmail?: string;
  action: string;
  entityType: string;
  entityId?: number;
  details?: string;
  ipAddress?: string;
  createdAt: string;
}

export type LoginStatus = 'SUCCESS' | 'FAILED' | 'INACTIVE_ACCOUNT';

export interface LoginHistoryResponse {
  id: number;
  userId?: number;
  userFullName?: string;
  emailAttempted: string;
  status: LoginStatus;
  ipAddress?: string;
  userAgent?: string;
  failureReason?: string;
  loggedInAt: string;
}
