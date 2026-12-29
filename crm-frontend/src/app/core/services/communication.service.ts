import { Injectable, inject } from '@angular/core';
import { HttpClient, HttpParams } from '@angular/common/http';
import { Observable } from 'rxjs';
import { environment } from '../../../environments/environment';
import { ApiResponse, PagedResponse } from '../models/api-response.model';
import {
  CommunicationChannel,
  CommunicationMessageResponse,
  CommunicationSummaryResponse,
  DeliveryReceiptWebhookRequest,
  DeliveryStatus,
  InboundWebhookPayload,
  MessageDirection,
  SendCommunicationRequest,
  WebhookLogResponse
} from '../models/communication.model';

@Injectable({
  providedIn: 'root'
})
export class CommunicationService {
  private readonly http = inject(HttpClient);
  private readonly baseUrl = `${environment.apiBaseUrl}/communications`;

  listMessages(
    page: number = 0,
    size: number = 20,
    search?: string,
    channel?: CommunicationChannel | '',
    direction?: MessageDirection | '',
    status?: DeliveryStatus | '',
    contactId?: number | null
  ): Observable<ApiResponse<PagedResponse<CommunicationMessageResponse>>> {
    let params = new HttpParams()
      .set('page', page.toString())
      .set('size', size.toString());

    if (search && search.trim()) params = params.set('search', search.trim());
    if (channel) params = params.set('channel', channel);
    if (direction) params = params.set('direction', direction);
    if (status) params = params.set('status', status);
    if (contactId) params = params.set('contactId', contactId.toString());

    return this.http.get<ApiResponse<PagedResponse<CommunicationMessageResponse>>>(this.baseUrl, { params });
  }

  getSummary(): Observable<ApiResponse<CommunicationSummaryResponse>> {
    return this.http.get<ApiResponse<CommunicationSummaryResponse>>(`${this.baseUrl}/summary`);
  }

  sendMessage(request: SendCommunicationRequest): Observable<ApiResponse<CommunicationMessageResponse>> {
    return this.http.post<ApiResponse<CommunicationMessageResponse>>(`${this.baseUrl}/send`, request);
  }

  assignConversation(id: number, assignedToId: number): Observable<ApiResponse<CommunicationMessageResponse>> {
    return this.http.patch<ApiResponse<CommunicationMessageResponse>>(`${this.baseUrl}/${id}/assign`, { assignedToId });
  }

  simulateInbound(payload: InboundWebhookPayload): Observable<ApiResponse<CommunicationMessageResponse>> {
    return this.http.post<ApiResponse<CommunicationMessageResponse>>(`${this.baseUrl}/simulate-inbound`, payload);
  }

  simulateReceipt(request: DeliveryReceiptWebhookRequest): Observable<ApiResponse<CommunicationMessageResponse>> {
    return this.http.post<ApiResponse<CommunicationMessageResponse>>(`${this.baseUrl}/simulate-receipt`, request);
  }

  listWebhookLogs(page: number = 0, size: number = 20): Observable<ApiResponse<PagedResponse<WebhookLogResponse>>> {
    const params = new HttpParams().set('page', page.toString()).set('size', size.toString());
    return this.http.get<ApiResponse<PagedResponse<WebhookLogResponse>>>(`${this.baseUrl}/webhooks/logs`, { params });
  }
}
