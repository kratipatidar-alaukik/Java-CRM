import { Injectable, inject, signal } from '@angular/core';
import { HttpClient, HttpParams } from '@angular/common/http';
import { Observable, tap } from 'rxjs';
import { environment } from '../../../environments/environment';
import { ApiResponse, PagedResponse } from '../models/api-response.model';
import { CompanySettings, SecurityPolicy, SystemBackupResponse } from '../models/settings.model';

const CURRENCY_STORAGE_KEY = 'crm_default_currency';

@Injectable({
  providedIn: 'root'
})
export class SettingsService {
  private readonly http = inject(HttpClient);
  private readonly baseUrl = `${environment.apiBaseUrl}/settings`;

  readonly activeCurrency = signal<string>(localStorage.getItem(CURRENCY_STORAGE_KEY) || 'USD');

  setCurrency(currency?: string | null): void {
    const normalized = (currency || 'USD').trim().toUpperCase() || 'USD';
    this.activeCurrency.set(normalized);
    localStorage.setItem(CURRENCY_STORAGE_KEY, normalized);
  }

  loadActiveCurrency(): Observable<ApiResponse<CompanySettings>> {
    return this.getCompanySettings();
  }

  getCompanySettings(): Observable<ApiResponse<CompanySettings>> {
    return this.http.get<ApiResponse<CompanySettings>>(`${this.baseUrl}/company`).pipe(
      tap(res => {
        if (res?.data?.defaultCurrency) {
          this.setCurrency(res.data.defaultCurrency);
        }
      })
    );
  }

  updateCompanySettings(payload: CompanySettings): Observable<ApiResponse<CompanySettings>> {
    return this.http.put<ApiResponse<CompanySettings>>(`${this.baseUrl}/company`, payload).pipe(
      tap(res => {
        if (res?.data?.defaultCurrency) {
          this.setCurrency(res.data.defaultCurrency);
        }
      })
    );
  }

  getSecurityPolicy(): Observable<ApiResponse<SecurityPolicy>> {
    return this.http.get<ApiResponse<SecurityPolicy>>(`${this.baseUrl}/security-policy`);
  }

  updateSecurityPolicy(payload: SecurityPolicy): Observable<ApiResponse<SecurityPolicy>> {
    return this.http.put<ApiResponse<SecurityPolicy>>(`${this.baseUrl}/security-policy`, payload);
  }

  getBackups(page: number = 0, size: number = 5): Observable<ApiResponse<PagedResponse<SystemBackupResponse>>> {
    const params = new HttpParams()
      .set('page', page.toString())
      .set('size', size.toString());
    return this.http.get<ApiResponse<PagedResponse<SystemBackupResponse>>>(`${this.baseUrl}/backups`, { params });
  }

  triggerBackup(notes?: string): Observable<ApiResponse<SystemBackupResponse>> {
    return this.http.post<ApiResponse<SystemBackupResponse>>(`${this.baseUrl}/backups`, { notes });
  }
}
