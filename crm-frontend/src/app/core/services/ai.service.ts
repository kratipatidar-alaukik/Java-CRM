import { Injectable, inject } from '@angular/core';
import { HttpClient, HttpParams } from '@angular/common/http';
import { Observable } from 'rxjs';
import { environment } from '../../../environments/environment';
import { ApiResponse } from '../models/api-response.model';
import {
  AiChatRequest,
  AiChatResponse,
  AiInteractionHistoryResponse,
  AiSummaryResponse,
  EmailDraftRequest,
  EmailDraftResponse,
  FollowUpSuggestionResponse,
  LeadScoreResponse
} from '../models/ai.model';

@Injectable({ providedIn: 'root' })
export class AiService {
  private readonly http = inject(HttpClient);
  private readonly baseUrl = `${environment.apiBaseUrl}/ai`;

  chat(request: AiChatRequest): Observable<ApiResponse<AiChatResponse>> {
    return this.http.post<ApiResponse<AiChatResponse>>(`${this.baseUrl}/chat`, request);
  }

  scoreLead(leadId: number): Observable<ApiResponse<LeadScoreResponse>> {
    return this.http.get<ApiResponse<LeadScoreResponse>>(`${this.baseUrl}/leads/${leadId}/score`);
  }

  suggestFollowUp(entityType: 'LEAD' | 'DEAL' | 'CONTACT', entityId: number): Observable<ApiResponse<FollowUpSuggestionResponse>> {
    const params = new HttpParams()
      .set('entityType', entityType)
      .set('entityId', String(entityId));
    return this.http.get<ApiResponse<FollowUpSuggestionResponse>>(`${this.baseUrl}/follow-up`, { params });
  }

  draftEmail(request: EmailDraftRequest): Observable<ApiResponse<EmailDraftResponse>> {
    return this.http.post<ApiResponse<EmailDraftResponse>>(`${this.baseUrl}/email-draft`, request);
  }

  summarizeMeeting(meetingId: number): Observable<ApiResponse<AiSummaryResponse>> {
    return this.http.get<ApiResponse<AiSummaryResponse>>(`${this.baseUrl}/meetings/${meetingId}/summary`);
  }

  suggestTicketReply(ticketId: number): Observable<ApiResponse<AiSummaryResponse>> {
    return this.http.get<ApiResponse<AiSummaryResponse>>(`${this.baseUrl}/tickets/${ticketId}/suggest-reply`);
  }

  summarizeReports(): Observable<ApiResponse<AiSummaryResponse>> {
    return this.http.get<ApiResponse<AiSummaryResponse>>(`${this.baseUrl}/reports/summary`);
  }

  getHistory(limit: number = 15): Observable<ApiResponse<AiInteractionHistoryResponse[]>> {
    const params = new HttpParams().set('limit', String(limit));
    return this.http.get<ApiResponse<AiInteractionHistoryResponse[]>>(`${this.baseUrl}/history`, { params });
  }
}
