import { Injectable, inject } from '@angular/core';
import { HttpClient, HttpParams } from '@angular/common/http';
import { Observable } from 'rxjs';
import { environment } from '../../../environments/environment';
import { ApiResponse, PagedResponse } from '../models/api-response.model';
import {
  CreateTaskRequest,
  FollowUpRequest,
  FollowUpResponse,
  FollowUpType,
  TaskPriority,
  TaskResponse,
  TaskStatus,
  UpdateTaskRequest
} from '../models/task.model';

@Injectable({
  providedIn: 'root'
})
export class TaskService {
  private readonly http = inject(HttpClient);
  private readonly tasksUrl = `${environment.apiBaseUrl}/tasks`;
  private readonly followUpsUrl = `${environment.apiBaseUrl}/follow-ups`;

  getTasks(
    page: number = 0,
    size: number = environment.defaultPageSize,
    search?: string,
    status?: TaskStatus | '',
    priority?: TaskPriority | '',
    overdueOnly: boolean = false
  ): Observable<ApiResponse<PagedResponse<TaskResponse>>> {
    let params = new HttpParams()
      .set('page', page.toString())
      .set('size', size.toString())
      .set('overdueOnly', String(overdueOnly));

    if (search && search.trim()) params = params.set('search', search.trim());
    if (status) params = params.set('status', status);
    if (priority) params = params.set('priority', priority);

    return this.http.get<ApiResponse<PagedResponse<TaskResponse>>>(this.tasksUrl, { params });
  }

  createTask(request: CreateTaskRequest): Observable<ApiResponse<TaskResponse>> {
    return this.http.post<ApiResponse<TaskResponse>>(this.tasksUrl, request);
  }

  updateTask(id: number, request: UpdateTaskRequest): Observable<ApiResponse<TaskResponse>> {
    return this.http.put<ApiResponse<TaskResponse>>(`${this.tasksUrl}/${id}`, request);
  }

  updateTaskStatus(id: number, status: TaskStatus): Observable<ApiResponse<TaskResponse>> {
    return this.http.patch<ApiResponse<TaskResponse>>(`${this.tasksUrl}/${id}/status`, { status });
  }

  assignTask(id: number, assigneeId: number): Observable<ApiResponse<TaskResponse>> {
    return this.http.patch<ApiResponse<TaskResponse>>(`${this.tasksUrl}/${id}/assign`, { assigneeId });
  }

  getFollowUps(
    page: number = 0,
    size: number = environment.defaultPageSize,
    type?: FollowUpType | '',
    completedOnly?: boolean
  ): Observable<ApiResponse<PagedResponse<FollowUpResponse>>> {
    let params = new HttpParams()
      .set('page', page.toString())
      .set('size', size.toString());

    if (type) params = params.set('type', type);
    if (completedOnly !== undefined) params = params.set('completedOnly', String(completedOnly));

    return this.http.get<ApiResponse<PagedResponse<FollowUpResponse>>>(this.followUpsUrl, { params });
  }

  createFollowUp(request: FollowUpRequest): Observable<ApiResponse<FollowUpResponse>> {
    return this.http.post<ApiResponse<FollowUpResponse>>(this.followUpsUrl, request);
  }

  completeFollowUp(id: number): Observable<ApiResponse<FollowUpResponse>> {
    return this.http.patch<ApiResponse<FollowUpResponse>>(`${this.followUpsUrl}/${id}/complete`, {});
  }
}
