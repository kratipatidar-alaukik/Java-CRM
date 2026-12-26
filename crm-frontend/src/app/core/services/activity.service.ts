import { Injectable, inject } from '@angular/core';
import { HttpClient, HttpParams } from '@angular/common/http';
import { Observable } from 'rxjs';
import { environment } from '../../../environments/environment';
import { ApiResponse, PagedResponse } from '../models/api-response.model';
import {
  ActivityCommentRequest,
  ActivityResponse,
  ActivitySummaryResponse,
  ActivityType,
  CreateActivityRequest,
  TimelineItemResponse,
  UpdateActivityRequest
} from '../models/activity.model';

@Injectable({
  providedIn: 'root'
})
export class ActivityService {
  private readonly http = inject(HttpClient);
  private readonly baseUrl = `${environment.apiBaseUrl}/activities`;

  getActivities(
    page: number = 0,
    size: number = environment.defaultPageSize,
    search?: string,
    activityType?: ActivityType | '',
    contactId?: number | null,
    pinnedOnly: boolean = false
  ): Observable<ApiResponse<PagedResponse<ActivityResponse>>> {
    let params = new HttpParams()
      .set('page', page.toString())
      .set('size', size.toString())
      .set('pinnedOnly', String(pinnedOnly))
      .set('sortBy', 'occurredAt')
      .set('sortDir', 'desc');

    if (search && search.trim()) params = params.set('search', search.trim());
    if (activityType) params = params.set('activityType', activityType);
    if (contactId) params = params.set('contactId', contactId.toString());

    return this.http.get<ApiResponse<PagedResponse<ActivityResponse>>>(this.baseUrl, { params });
  }

  getSummary(): Observable<ApiResponse<ActivitySummaryResponse>> {
    return this.http.get<ApiResponse<ActivitySummaryResponse>>(`${this.baseUrl}/summary`);
  }

  getUnifiedTimeline(
    contactId?: number | null,
    leadId?: number | null,
    dealId?: number | null,
    limit: number = 40
  ): Observable<ApiResponse<TimelineItemResponse[]>> {
    let params = new HttpParams().set('limit', limit.toString());
    if (contactId) params = params.set('contactId', contactId.toString());
    if (leadId) params = params.set('leadId', leadId.toString());
    if (dealId) params = params.set('dealId', dealId.toString());

    return this.http.get<ApiResponse<TimelineItemResponse[]>>(`${this.baseUrl}/timeline`, { params });
  }

  createActivity(request: CreateActivityRequest): Observable<ApiResponse<ActivityResponse>> {
    return this.http.post<ApiResponse<ActivityResponse>>(this.baseUrl, request);
  }

  updateActivity(id: number, request: UpdateActivityRequest): Observable<ApiResponse<ActivityResponse>> {
    return this.http.put<ApiResponse<ActivityResponse>>(`${this.baseUrl}/${id}`, request);
  }

  togglePin(id: number): Observable<ApiResponse<ActivityResponse>> {
    return this.http.patch<ApiResponse<ActivityResponse>>(`${this.baseUrl}/${id}/pin`, {});
  }

  addComment(id: number, request: ActivityCommentRequest): Observable<ApiResponse<ActivityResponse>> {
    return this.http.post<ApiResponse<ActivityResponse>>(`${this.baseUrl}/${id}/comments`, request);
  }

  deleteComment(activityId: number, commentId: number): Observable<ApiResponse<ActivityResponse>> {
    return this.http.delete<ApiResponse<ActivityResponse>>(
      `${this.baseUrl}/${activityId}/comments/${commentId}`
    );
  }

  deleteActivity(id: number): Observable<ApiResponse<void>> {
    return this.http.delete<ApiResponse<void>>(`${this.baseUrl}/${id}`);
  }
}
