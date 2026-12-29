import { Injectable, inject } from '@angular/core';
import { HttpClient, HttpParams } from '@angular/common/http';
import { Observable } from 'rxjs';
import { environment } from '../../../environments/environment';
import { ApiResponse, PagedResponse } from '../models/api-response.model';
import { Quotation, QuotationRequest, QuotationStatus } from '../models/quotation-invoice.model';

export interface QuotationQuery {
  search?: string;
  status?: QuotationStatus;
  companyId?: number;
  dealId?: number;
  page?: number;
  size?: number;
  sortBy?: string;
  sortDir?: 'asc' | 'desc';
}

@Injectable({ providedIn: 'root' })
export class QuotationService {
  private readonly http = inject(HttpClient);
  private readonly url = `${environment.apiBaseUrl}/quotations`;

  list(query: QuotationQuery = {}): Observable<ApiResponse<PagedResponse<Quotation>>> {
    let params = new HttpParams();
    Object.entries(query).forEach(([key, value]) => {
      if (value !== undefined && value !== null && value !== '') params = params.set(key, String(value));
    });
    return this.http.get<ApiResponse<PagedResponse<Quotation>>>(this.url, { params });
  }

  get(id: number): Observable<ApiResponse<Quotation>> {
    return this.http.get<ApiResponse<Quotation>>(`${this.url}/${id}`);
  }

  create(request: QuotationRequest): Observable<ApiResponse<Quotation>> {
    return this.http.post<ApiResponse<Quotation>>(this.url, request);
  }

  update(id: number, request: QuotationRequest): Observable<ApiResponse<Quotation>> {
    return this.http.put<ApiResponse<Quotation>>(`${this.url}/${id}`, request);
  }

  updateStatus(id: number, status: QuotationStatus): Observable<ApiResponse<Quotation>> {
    return this.http.patch<ApiResponse<Quotation>>(`${this.url}/${id}/status`, null, {
      params: new HttpParams().set('status', status)
    });
  }

  convertToInvoice(id: number, dueDate: string): Observable<ApiResponse<unknown>> {
    return this.http.post<ApiResponse<unknown>>(`${this.url}/${id}/convert-to-invoice`, null, {
      params: new HttpParams().set('dueDate', dueDate)
    });
  }

  downloadPdf(id: number): Observable<Blob> {
    return this.http.get(`${this.url}/${id}/pdf`, { responseType: 'blob' });
  }

  sendEmail(
    id: number,
    request: { recipientEmail: string; subject?: string; message?: string }
  ): Observable<ApiResponse<{ status?: string; errorMessage?: string }>> {
    return this.http.post<ApiResponse<{ status?: string; errorMessage?: string }>>(
      `${this.url}/${id}/send-email`,
      request
    );
  }
}
