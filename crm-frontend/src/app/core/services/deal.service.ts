import { Injectable, inject } from '@angular/core';
import { HttpClient, HttpParams } from '@angular/common/http';
import { Observable } from 'rxjs';
import { environment } from '../../../environments/environment';
import { ApiResponse, PagedResponse } from '../models/api-response.model';
import { Deal, DealRequest, DealStage, DealStageHistory, PipelineSummary } from '../models/deal.model';

export interface DealQuery {
  search?: string;
  stage?: DealStage;
  companyId?: number;
  assignedToId?: number;
  archived?: boolean;
  page?: number;
  size?: number;
  sortBy?: string;
  sortDir?: 'asc' | 'desc';
}

@Injectable({ providedIn: 'root' })
export class DealService {
  private readonly http = inject(HttpClient);
  private readonly url = `${environment.apiBaseUrl}/deals`;

  list(query: DealQuery = {}): Observable<ApiResponse<PagedResponse<Deal>>> {
    let params = new HttpParams();
    Object.entries(query).forEach(([key, value]) => {
      if (value !== undefined && value !== null && value !== '') params = params.set(key, String(value));
    });
    return this.http.get<ApiResponse<PagedResponse<Deal>>>(this.url, { params });
  }

  pipelineSummary(): Observable<ApiResponse<PipelineSummary[]>> {
    return this.http.get<ApiResponse<PipelineSummary[]>>(`${this.url}/pipeline-summary`);
  }

  get(id: number): Observable<ApiResponse<Deal>> {
    return this.http.get<ApiResponse<Deal>>(`${this.url}/${id}`);
  }

  create(request: DealRequest): Observable<ApiResponse<Deal>> {
    return this.http.post<ApiResponse<Deal>>(this.url, request);
  }

  update(id: number, request: DealRequest): Observable<ApiResponse<Deal>> {
    return this.http.put<ApiResponse<Deal>>(`${this.url}/${id}`, request);
  }

  updateStage(id: number, stage: DealStage, lostReason?: string, notes?: string): Observable<ApiResponse<Deal>> {
    return this.http.patch<ApiResponse<Deal>>(`${this.url}/${id}/stage`, { stage, lostReason, notes });
  }

  stageHistory(id: number): Observable<ApiResponse<DealStageHistory[]>> {
    return this.http.get<ApiResponse<DealStageHistory[]>>(`${this.url}/${id}/stage-history`);
  }

  assign(id: number, assignedToId: number): Observable<ApiResponse<Deal>> {
    return this.http.patch<ApiResponse<Deal>>(`${this.url}/${id}/assign`, { assignedToId });
  }

  archive(id: number, archived: boolean): Observable<ApiResponse<void>> {
    return this.http.patch<ApiResponse<void>>(`${this.url}/${id}/archive`, null, {
      params: new HttpParams().set('archive', String(archived))
    });
  }
}
