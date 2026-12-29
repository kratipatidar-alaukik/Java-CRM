import { Injectable, inject } from '@angular/core';
import { HttpClient, HttpParams } from '@angular/common/http';
import { Observable } from 'rxjs';
import { environment } from '../../../environments/environment';
import { ApiResponse, PagedResponse } from '../models/api-response.model';
import { Invoice, InvoiceRequest } from '../models/quotation-invoice.model';

export interface InvoiceQuery {
  search?: string;
  status?: string;
  companyId?: number;
  dealId?: number;
  page?: number;
  size?: number;
  sortBy?: string;
  sortDir?: 'asc' | 'desc';
}

@Injectable({ providedIn: 'root' })
export class InvoiceService {
  private readonly http = inject(HttpClient);
  private readonly url = `${environment.apiBaseUrl}/invoices`;

  list(query: InvoiceQuery = {}): Observable<ApiResponse<PagedResponse<Invoice>>> {
    let params = new HttpParams();
    Object.entries(query).forEach(([key, value]) => {
      if (value !== undefined && value !== null && value !== '') params = params.set(key, String(value));
    });
    return this.http.get<ApiResponse<PagedResponse<Invoice>>>(this.url, { params });
  }

  get(id: number): Observable<ApiResponse<Invoice>> {
    return this.http.get<ApiResponse<Invoice>>(`${this.url}/${id}`);
  }

  create(request: InvoiceRequest): Observable<ApiResponse<Invoice>> {
    return this.http.post<ApiResponse<Invoice>>(this.url, request);
  }

  issue(id: number): Observable<ApiResponse<Invoice>> {
    return this.http.patch<ApiResponse<Invoice>>(`${this.url}/${id}/issue`, null);
  }

  recordPayment(id: number, paymentAmount: number, notes: string): Observable<ApiResponse<Invoice>> {
    return this.http.post<ApiResponse<Invoice>>(`${this.url}/${id}/payments`, { paymentAmount, notes });
  }

  cancel(id: number): Observable<ApiResponse<void>> {
    return this.http.patch<ApiResponse<void>>(`${this.url}/${id}/cancel`, null);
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
