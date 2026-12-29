import { Injectable, inject } from '@angular/core';
import { HttpClient, HttpParams } from '@angular/common/http';
import { Observable, catchError, shareReplay, throwError } from 'rxjs';
import { environment } from '../../../environments/environment';
import { ApiResponse, PagedResponse } from '../models/api-response.model';
import { Lead, LeadAssignmentHistory, LeadConvertRequest, LeadImportResult, LeadRequest, LeadSource, LeadStatus } from '../models/lead.model';

export interface LeadQuery {
  search?: string;
  status?: LeadStatus;
  priority?: string;
  sourceId?: number;
  assignedToId?: number;
  archived?: boolean;
  page?: number;
  size?: number;
  sortBy?: string;
  sortDir?: 'asc' | 'desc';
}

@Injectable({ providedIn: 'root' })
export class LeadService {
  private readonly http = inject(HttpClient);
  private readonly url = `${environment.apiBaseUrl}/leads`;
  private sourcesCache$?: Observable<ApiResponse<LeadSource[]>>;

  list(query: LeadQuery = {}): Observable<ApiResponse<PagedResponse<Lead>>> {
    let params = new HttpParams();
    Object.entries(query).forEach(([key, value]) => {
      if (value !== undefined && value !== null && value !== '') params = params.set(key, String(value));
    });
    return this.http.get<ApiResponse<PagedResponse<Lead>>>(this.url, { params });
  }

  sources(): Observable<ApiResponse<LeadSource[]>> {
    if (!this.sourcesCache$) {
      this.sourcesCache$ = this.http.get<ApiResponse<LeadSource[]>>(`${environment.apiBaseUrl}/lead-sources`, {
        params: new HttpParams().set('activeOnly', 'true')
      }).pipe(
        shareReplay(1),
        catchError(err => {
          this.sourcesCache$ = undefined;
          return throwError(() => err);
        })
      );
    }
    return this.sourcesCache$;
  }

  get(id: number): Observable<ApiResponse<Lead>> {
    return this.http.get<ApiResponse<Lead>>(`${this.url}/${id}`);
  }

  create(request: LeadRequest): Observable<ApiResponse<Lead>> {
    return this.http.post<ApiResponse<Lead>>(this.url, request);
  }

  update(id: number, request: LeadRequest): Observable<ApiResponse<Lead>> {
    return this.http.put<ApiResponse<Lead>>(`${this.url}/${id}`, request);
  }

  updateStatus(id: number, status: LeadStatus): Observable<ApiResponse<Lead>> {
    return this.http.patch<ApiResponse<Lead>>(`${this.url}/${id}/status`, { status });
  }

  assign(id: number, assignedToId: number, reason: string): Observable<ApiResponse<Lead>> {
    return this.http.patch<ApiResponse<Lead>>(`${this.url}/${id}/assign`, { assignedToId, reason });
  }

  assignmentHistory(id: number): Observable<ApiResponse<LeadAssignmentHistory[]>> {
    return this.http.get<ApiResponse<LeadAssignmentHistory[]>>(`${this.url}/${id}/assignment-history`);
  }

  archive(id: number, archived: boolean): Observable<ApiResponse<void>> {
    return this.http.patch<ApiResponse<void>>(`${this.url}/${id}/archive`, null, {
      params: new HttpParams().set('archive', String(archived))
    });
  }

  convert(id: number, request: LeadConvertRequest): Observable<ApiResponse<unknown>> {
    return this.http.post<ApiResponse<unknown>>(`${this.url}/${id}/convert`, request);
  }

  import(file: File): Observable<ApiResponse<LeadImportResult>> {
    const body = new FormData();
    body.append('file', file);
    return this.http.post<ApiResponse<LeadImportResult>>(`${this.url}/import`, body);
  }

  export(query: Pick<LeadQuery, 'status' | 'assignedToId' | 'archived'> = {}): Observable<Blob> {
    let params = new HttpParams();
    Object.entries(query).forEach(([key, value]) => {
      if (value !== undefined && value !== null) params = params.set(key, String(value));
    });
    return this.http.get(`${this.url}/export`, { params, responseType: 'blob' });
  }
}
