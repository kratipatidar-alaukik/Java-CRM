import { Injectable, inject } from '@angular/core';
import { HttpClient, HttpParams } from '@angular/common/http';
import { Observable } from 'rxjs';
import { environment } from '../../../environments/environment';
import { ApiResponse, PagedResponse } from '../models/api-response.model';
import {
  WorkflowExecutionLog,
  WorkflowRule,
  WorkflowRuleRequest,
  WorkflowTriggerType
} from '../models/workflow.model';

export interface WorkflowRuleQuery {
  triggerType?: WorkflowTriggerType;
  activeOnly?: boolean;
  page?: number;
  size?: number;
}

export interface WorkflowLogQuery {
  ruleId?: number;
  page?: number;
  size?: number;
}

@Injectable({ providedIn: 'root' })
export class WorkflowService {
  private readonly http = inject(HttpClient);
  private readonly url = `${environment.apiBaseUrl}/workflows`;

  listRules(query: WorkflowRuleQuery = {}): Observable<ApiResponse<PagedResponse<WorkflowRule>>> {
    let params = new HttpParams();
    Object.entries(query).forEach(([key, value]) => {
      if (value !== undefined && value !== null && value !== '') {
        params = params.set(key, String(value));
      }
    });
    return this.http.get<ApiResponse<PagedResponse<WorkflowRule>>>(`${this.url}/rules`, { params });
  }

  createRule(request: WorkflowRuleRequest): Observable<ApiResponse<WorkflowRule>> {
    return this.http.post<ApiResponse<WorkflowRule>>(`${this.url}/rules`, request);
  }

  updateRule(id: number, request: WorkflowRuleRequest): Observable<ApiResponse<WorkflowRule>> {
    return this.http.put<ApiResponse<WorkflowRule>>(`${this.url}/rules/${id}`, request);
  }

  toggleRule(id: number, active: boolean): Observable<ApiResponse<WorkflowRule>> {
    const params = new HttpParams().set('active', String(active));
    return this.http.patch<ApiResponse<WorkflowRule>>(`${this.url}/rules/${id}/toggle`, null, { params });
  }

  testRule(id: number, entityType?: string, entityId?: number): Observable<ApiResponse<WorkflowExecutionLog>> {
    let params = new HttpParams();
    if (entityType) params = params.set('entityType', entityType);
    if (entityId !== undefined && entityId !== null) params = params.set('entityId', String(entityId));
    return this.http.post<ApiResponse<WorkflowExecutionLog>>(`${this.url}/rules/${id}/test`, null, { params });
  }

  listLogs(query: WorkflowLogQuery = {}): Observable<ApiResponse<PagedResponse<WorkflowExecutionLog>>> {
    let params = new HttpParams();
    Object.entries(query).forEach(([key, value]) => {
      if (value !== undefined && value !== null && value !== '') {
        params = params.set(key, String(value));
      }
    });
    return this.http.get<ApiResponse<PagedResponse<WorkflowExecutionLog>>>(`${this.url}/logs`, { params });
  }
}
