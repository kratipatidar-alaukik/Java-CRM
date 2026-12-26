import { Injectable, inject } from '@angular/core';
import { HttpClient, HttpParams } from '@angular/common/http';
import { Observable } from 'rxjs';
import { environment } from '../../../environments/environment';
import { ApiResponse, PagedResponse } from '../models/api-response.model';
import {
  CreateTicketRequest,
  TicketCategory,
  TicketPriority,
  TicketResponse,
  TicketStatus,
  TicketSummaryResponse,
  UpdateTicketRequest
} from '../models/ticket.model';

@Injectable({
  providedIn: 'root'
})
export class TicketService {
  private readonly http = inject(HttpClient);
  private readonly baseUrl = `${environment.apiBaseUrl}/tickets`;

  getTickets(
    page: number = 0,
    size: number = environment.defaultPageSize,
    search?: string,
    status?: TicketStatus | '',
    priority?: TicketPriority | '',
    category?: TicketCategory | '',
    slaBreachedOnly: boolean = false
  ): Observable<ApiResponse<PagedResponse<TicketResponse>>> {
    let params = new HttpParams()
      .set('page', page.toString())
      .set('size', size.toString())
      .set('slaBreachedOnly', String(slaBreachedOnly));

    if (search && search.trim()) params = params.set('search', search.trim());
    if (status) params = params.set('status', status);
    if (priority) params = params.set('priority', priority);
    if (category) params = params.set('category', category);

    return this.http.get<ApiResponse<PagedResponse<TicketResponse>>>(this.baseUrl, { params });
  }

  getSummary(): Observable<ApiResponse<TicketSummaryResponse>> {
    return this.http.get<ApiResponse<TicketSummaryResponse>>(`${this.baseUrl}/summary`);
  }

  getTicketById(id: number): Observable<ApiResponse<TicketResponse>> {
    return this.http.get<ApiResponse<TicketResponse>>(`${this.baseUrl}/${id}`);
  }

  createTicket(request: CreateTicketRequest): Observable<ApiResponse<TicketResponse>> {
    return this.http.post<ApiResponse<TicketResponse>>(this.baseUrl, request);
  }

  updateTicket(id: number, request: UpdateTicketRequest): Observable<ApiResponse<TicketResponse>> {
    return this.http.put<ApiResponse<TicketResponse>>(`${this.baseUrl}/${id}`, request);
  }

  updateStatus(
    id: number,
    status: TicketStatus,
    resolutionNotes?: string
  ): Observable<ApiResponse<TicketResponse>> {
    return this.http.patch<ApiResponse<TicketResponse>>(`${this.baseUrl}/${id}/status`, {
      status,
      resolutionNotes
    });
  }

  assignTicket(id: number, assignedToId: number): Observable<ApiResponse<TicketResponse>> {
    return this.http.patch<ApiResponse<TicketResponse>>(`${this.baseUrl}/${id}/assign`, { assignedToId });
  }

  addComment(
    ticketId: number,
    body: string,
    isInternal: boolean = false
  ): Observable<ApiResponse<TicketResponse>> {
    return this.http.post<ApiResponse<TicketResponse>>(`${this.baseUrl}/${ticketId}/comments`, {
      body,
      isInternal
    });
  }

  deleteComment(ticketId: number, commentId: number): Observable<ApiResponse<TicketResponse>> {
    return this.http.delete<ApiResponse<TicketResponse>>(
      `${this.baseUrl}/${ticketId}/comments/${commentId}`
    );
  }

  deleteTicket(id: number): Observable<ApiResponse<void>> {
    return this.http.delete<ApiResponse<void>>(`${this.baseUrl}/${id}`);
  }
}
