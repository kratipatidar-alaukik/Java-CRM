import { Injectable, inject } from '@angular/core';
import { HttpClient, HttpParams } from '@angular/common/http';
import { Observable } from 'rxjs';
import { environment } from '../../../environments/environment';
import { ApiResponse, PagedResponse } from '../models/api-response.model';
import {
  RoleResponse,
  PermissionResponse,
  UpdateRolePermissionsRequest,
  AuditLogResponse,
  LoginHistoryResponse,
  LoginStatus
} from '../models/role.model';

@Injectable({
  providedIn: 'root'
})
export class RoleService {
  private readonly http = inject(HttpClient);
  private readonly apiBase = environment.apiBaseUrl;

  listRoles(): Observable<ApiResponse<RoleResponse[]>> {
    return this.http.get<ApiResponse<RoleResponse[]>>(`${this.apiBase}/roles`);
  }

  updateRolePermissions(roleId: number, permissionIds: number[]): Observable<ApiResponse<RoleResponse>> {
    const body: UpdateRolePermissionsRequest = { permissionIds };
    return this.http.put<ApiResponse<RoleResponse>>(`${this.apiBase}/roles/${roleId}/permissions`, body);
  }

  listPermissions(moduleName?: string): Observable<ApiResponse<PermissionResponse[]>> {
    let params = new HttpParams();
    if (moduleName) {
      params = params.set('moduleName', moduleName);
    }
    return this.http.get<ApiResponse<PermissionResponse[]>>(`${this.apiBase}/permissions`, { params });
  }

  searchAuditLogs(
    page: number = 0,
    size: number = 15,
    entityType?: string,
    action?: string
  ): Observable<ApiResponse<PagedResponse<AuditLogResponse>>> {
    let params = new HttpParams()
      .set('page', page.toString())
      .set('size', size.toString());

    if (entityType) params = params.set('entityType', entityType);
    if (action) params = params.set('action', action);

    return this.http.get<ApiResponse<PagedResponse<AuditLogResponse>>>(`${this.apiBase}/audit-logs`, { params });
  }

  searchLoginHistory(
    page: number = 0,
    size: number = 15,
    status?: LoginStatus,
    email?: string
  ): Observable<ApiResponse<PagedResponse<LoginHistoryResponse>>> {
    let params = new HttpParams()
      .set('page', page.toString())
      .set('size', size.toString());

    if (status) params = params.set('status', status);
    if (email && email.trim()) params = params.set('email', email.trim());

    return this.http.get<ApiResponse<PagedResponse<LoginHistoryResponse>>>(`${this.apiBase}/login-history`, { params });
  }

  getMyLoginHistory(page: number = 0, size: number = 10): Observable<ApiResponse<PagedResponse<LoginHistoryResponse>>> {
    const params = new HttpParams()
      .set('page', page.toString())
      .set('size', size.toString());

    return this.http.get<ApiResponse<PagedResponse<LoginHistoryResponse>>>(`${this.apiBase}/login-history/me`, { params });
  }
}
