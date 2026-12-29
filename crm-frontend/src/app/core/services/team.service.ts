import { Injectable, inject } from '@angular/core';
import { HttpClient, HttpParams } from '@angular/common/http';
import { Observable } from 'rxjs';
import { environment } from '../../../environments/environment';
import { ApiResponse, PagedResponse } from '../models/api-response.model';
import { Team } from '../models/user.model';

export interface TeamRequest {
  name: string;
  description?: string;
  adminId?: number | null;
  teamLeadId?: number | null;
  isActive?: boolean;
}

export interface TeamMembersRequest {
  userIds: number[];
}

@Injectable({
  providedIn: 'root'
})
export class TeamService {
  private readonly http = inject(HttpClient);
  private readonly baseUrl = `${environment.apiBaseUrl}/teams`;

  getTeams(
    page: number = 0,
    size: number = environment.defaultPageSize,
    search?: string,
    activeOnly?: boolean
  ): Observable<ApiResponse<PagedResponse<Team>>> {
    let params = new HttpParams()
      .set('page', page.toString())
      .set('size', size.toString());

    if (search && search.trim().length > 0) {
      params = params.set('search', search.trim());
    }
    if (activeOnly !== undefined && activeOnly !== null) {
      params = params.set('activeOnly', String(activeOnly));
    }

    return this.http.get<ApiResponse<PagedResponse<Team>>>(this.baseUrl, { params });
  }

  getTeamById(id: number): Observable<ApiResponse<Team>> {
    return this.http.get<ApiResponse<Team>>(`${this.baseUrl}/${id}`);
  }

  createTeam(request: TeamRequest): Observable<ApiResponse<Team>> {
    return this.http.post<ApiResponse<Team>>(this.baseUrl, request);
  }

  updateTeam(id: number, request: TeamRequest): Observable<ApiResponse<Team>> {
    return this.http.put<ApiResponse<Team>>(`${this.baseUrl}/${id}`, request);
  }

  assignMembers(teamId: number, userIds: number[]): Observable<ApiResponse<Team>> {
    const body: TeamMembersRequest = { userIds };
    return this.http.put<ApiResponse<Team>>(`${this.baseUrl}/${teamId}/members`, body);
  }

  removeMember(teamId: number, userId: number): Observable<ApiResponse<Team>> {
    return this.http.delete<ApiResponse<Team>>(`${this.baseUrl}/${teamId}/members/${userId}`);
  }
}
