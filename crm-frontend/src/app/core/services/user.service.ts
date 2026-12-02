import { Injectable, inject } from '@angular/core';
import { HttpClient, HttpParams } from '@angular/common/http';
import { Observable } from 'rxjs';
import { environment } from '../../../environments/environment';
import { ApiResponse, PagedResponse } from '../models/api-response.model';
import {
  User,
  CreateUserRequest,
  UpdateUserRequest,
  ChangePasswordRequest,
  RoleType
} from '../models/user.model';

@Injectable({
  providedIn: 'root'
})
export class UserService {
  private readonly http = inject(HttpClient);
  private readonly baseUrl = `${environment.apiBaseUrl}/users`;

  /**
   * Fetch paginated list of users with optional role, team, and search filtering
   */
  getUsers(
    page: number = 0,
    size: number = environment.defaultPageSize,
    role?: RoleType,
    teamId?: number,
    search?: string
  ): Observable<ApiResponse<PagedResponse<User>>> {
    let params = new HttpParams()
      .set('page', page.toString())
      .set('size', size.toString());

    if (role) {
      params = params.set('role', role);
    }
    if (teamId) {
      params = params.set('teamId', teamId.toString());
    }
    if (search && search.trim().length > 0) {
      params = params.set('search', search.trim());
    }

    return this.http.get<ApiResponse<PagedResponse<User>>>(this.baseUrl, { params });
  }

  /**
   * Fetch a single user by ID
   */
  getUserById(id: number): Observable<ApiResponse<User>> {
    return this.http.get<ApiResponse<User>>(`${this.baseUrl}/${id}`);
  }

  /**
   * Create a new user (Enforces 4-tier hierarchy)
   */
  createUser(request: CreateUserRequest): Observable<ApiResponse<User>> {
    return this.http.post<ApiResponse<User>>(this.baseUrl, request);
  }

  /**
   * Update an existing user's details
   */
  updateUser(id: number, request: UpdateUserRequest): Observable<ApiResponse<User>> {
    return this.http.put<ApiResponse<User>>(`${this.baseUrl}/${id}`, request);
  }

  /**
   * Activate or deactivate a user account (Soft-delete / Toggle)
   */
  toggleUserStatus(id: number, active: boolean): Observable<ApiResponse<void>> {
    return this.http.patch<ApiResponse<void>>(`${this.baseUrl}/${id}/status`, { active });
  }

  /**
   * Fetch potential managers for the "Reports To" hierarchy dropdown
   */
  getEligibleManagers(role: RoleType): Observable<ApiResponse<User[]>> {
    const params = new HttpParams().set('subordinateRole', role);
    return this.http.get<ApiResponse<User[]>>(`${this.baseUrl}/eligible-managers`, { params });
  }

  /**
   * Change current user's password
   */
  changePassword(request: ChangePasswordRequest): Observable<ApiResponse<void>> {
    return this.http.put<ApiResponse<void>>(`${this.baseUrl}/me/password`, request);
  }

  updateMyProfile(request: { firstName: string; lastName: string; phone?: string }): Observable<ApiResponse<User>> {
    return this.http.put<ApiResponse<User>>(`${this.baseUrl}/me/profile`, request);
  }
}
