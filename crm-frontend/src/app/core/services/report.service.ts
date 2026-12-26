import { Injectable, inject } from '@angular/core';
import { HttpClient, HttpParams } from '@angular/common/http';
import { Observable } from 'rxjs';
import { environment } from '../../../environments/environment';
import { ApiResponse } from '../models/api-response.model';
import {
  BillingReportResponse,
  EmployeeReportResponse,
  LeadReportResponse,
  SalesReportResponse
} from '../models/report.model';

@Injectable({ providedIn: 'root' })
export class ReportService {
  private readonly http = inject(HttpClient);
  private readonly baseUrl = `${environment.apiBaseUrl}/reports`;

  getLeadReport(startDate?: string, endDate?: string, userId?: number | null): Observable<ApiResponse<LeadReportResponse>> {
    const params = this.buildParams(startDate, endDate, userId);
    return this.http.get<ApiResponse<LeadReportResponse>>(`${this.baseUrl}/leads`, { params });
  }

  getSalesReport(startDate?: string, endDate?: string, userId?: number | null): Observable<ApiResponse<SalesReportResponse>> {
    const params = this.buildParams(startDate, endDate, userId);
    return this.http.get<ApiResponse<SalesReportResponse>>(`${this.baseUrl}/sales`, { params });
  }

  getEmployeeReport(startDate?: string, endDate?: string): Observable<ApiResponse<EmployeeReportResponse[]>> {
    const params = this.buildParams(startDate, endDate);
    return this.http.get<ApiResponse<EmployeeReportResponse[]>>(`${this.baseUrl}/employees`, { params });
  }

  getBillingReport(startDate?: string, endDate?: string): Observable<ApiResponse<BillingReportResponse>> {
    const params = this.buildParams(startDate, endDate);
    return this.http.get<ApiResponse<BillingReportResponse>>(`${this.baseUrl}/billing`, { params });
  }

  exportLeadReportCsv(startDate?: string, endDate?: string, userId?: number | null): Observable<Blob> {
    const params = this.buildParams(startDate, endDate, userId);
    return this.http.get(`${this.baseUrl}/leads/export`, { params, responseType: 'blob' });
  }

  exportSalesReportCsv(startDate?: string, endDate?: string, userId?: number | null): Observable<Blob> {
    const params = this.buildParams(startDate, endDate, userId);
    return this.http.get(`${this.baseUrl}/sales/export`, { params, responseType: 'blob' });
  }

  exportEmployeeReportCsv(startDate?: string, endDate?: string): Observable<Blob> {
    const params = this.buildParams(startDate, endDate);
    return this.http.get(`${this.baseUrl}/employees/export`, { params, responseType: 'blob' });
  }

  private buildParams(startDate?: string, endDate?: string, userId?: number | null): HttpParams {
    let params = new HttpParams();
    if (startDate && startDate.trim().length > 0) {
      params = params.set('startDate', startDate.trim());
    }
    if (endDate && endDate.trim().length > 0) {
      params = params.set('endDate', endDate.trim());
    }
    if (userId !== undefined && userId !== null) {
      params = params.set('userId', String(userId));
    }
    return params;
  }
}
