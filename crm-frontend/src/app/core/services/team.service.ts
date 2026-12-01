import { Injectable, inject } from '@angular/core';
import { HttpClient, HttpParams } from '@angular/common/http';
import { Observable } from 'rxjs';
import { environment } from '../../../environments/environment';
import { ApiResponse, PagedResponse } from '../models/api-response.model';
import { Team, User } from '../models/user.model';

export interface CreateTeamRequest {
  name: string;
  description?: string;
  teamLeadId?: number;
  adminId?: number;
}

export interface UpdateTeamRequest {
  name: string;
  description?: string;
  teamLeadId?: number;
  adminId?: number;
}

@Injectable({
  providedIn: 'root'
})
export class TeamService {
  private readonly http = inject(HttpClient);
  private readonly baseUrl = `${environment.apiBaseUrl}/teams`;

  /**
   * Fetch paginated list of teams with optional search
   */
  getTeams(
    page: number = 0,
    size: number = environment.defaultPageSize,
    search?: string
  ): Observable<ApiResponse<PagedResponse<Team>>> {
    let params = new HttpParams()
      .set('page', page.toString())
      .set('size', size.toString());

    if (search && search.trim().length > 0) {
      params = params.set('search', search.trim());
    }

    return this.http.get<ApiResponse<PagedResponse<Team>>>(this.baseUrl, { params });
  }

  /**
   * Fetch lightweight list of all active teams for dropdown selectors in forms
   */
  getAllTeamsList(): Observable<ApiResponse<Team[]>> {
    return this.http.get<ApiResponse<Team[]>>(`${this.baseUrl}/all`);
  }

  /**
   * Fetch single team by ID
   */
  getTeamById(id: number): Observable<ApiResponse<Team>> {
    return this.http.get<ApiResponse<Team>>(`${this.baseUrl}/${id}`);
  }

  /**
   * Create a new team and assign managers
   */
  createTeam(request: CreateTeamRequest): Observable<ApiResponse<Team>> {
    return this.http.post<ApiResponse<Team>>(this.baseUrl, request);
  }

  /**
   * Update an existing team's name, description, or managers
   */
  updateTeam(id: number, request: UpdateTeamRequest): Observable<ApiResponse<Team>> {
    return this.http.put<ApiResponse<Team>>(`${this.baseUrl}/${id}`, request);
  }

  /**
   * Delete or archive a team
   */
  deleteTeam(id: number): Observable<ApiResponse<void>> {
    return this.http.delete<ApiResponse<void>>(`${this.baseUrl}/${id}`);
  }

  /**
   * Fetch all employees belonging to a specific team
   */
  getTeamMembers(teamId: number): Observable<ApiResponse<User[]>> {
    return this.http.get<ApiResponse<User[]>>(`${this.baseUrl}/${teamId}/members`);
  }
}
