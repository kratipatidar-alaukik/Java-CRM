import { Injectable, inject } from '@angular/core';
import { HttpClient, HttpParams } from '@angular/common/http';
import { Observable, catchError, shareReplay, tap, throwError } from 'rxjs';
import { environment } from '../../../environments/environment';
import { ApiResponse, PagedResponse } from '../models/api-response.model';
import { Company, CompanyRequest, CompanySummary, CompanySize } from '../models/company.model';

export interface CompanyQuery {
  search?: string;
  industry?: string;
  companySize?: CompanySize;
  activeOnly?: boolean;
  ownerId?: number;
  page?: number;
  size?: number;
  sortBy?: string;
  sortDir?: 'asc' | 'desc';
}

@Injectable({ providedIn: 'root' })
export class CompanyService {
  private readonly http = inject(HttpClient);
  private readonly url = `${environment.apiBaseUrl}/companies`;
  private dropdownCache$?: Observable<ApiResponse<CompanySummary[]>>;

  list(query: CompanyQuery = {}): Observable<ApiResponse<PagedResponse<Company>>> {
    let params = new HttpParams();
    Object.entries(query).forEach(([key, value]) => {
      if (value !== undefined && value !== null && value !== '') params = params.set(key, String(value));
    });
    return this.http.get<ApiResponse<PagedResponse<Company>>>(this.url, { params });
  }

  dropdown(): Observable<ApiResponse<CompanySummary[]>> {
    if (!this.dropdownCache$) {
      this.dropdownCache$ = this.http.get<ApiResponse<CompanySummary[]>>(`${this.url}/dropdown`).pipe(
        shareReplay(1),
        catchError(err => {
          this.dropdownCache$ = undefined;
          return throwError(() => err);
        })
      );
    }
    return this.dropdownCache$;
  }

  get(id: number): Observable<ApiResponse<Company>> {
    return this.http.get<ApiResponse<Company>>(`${this.url}/${id}`);
  }

  create(request: CompanyRequest): Observable<ApiResponse<Company>> {
    return this.http.post<ApiResponse<Company>>(this.url, request).pipe(
      tap(() => { this.dropdownCache$ = undefined; })
    );
  }

  update(id: number, request: CompanyRequest): Observable<ApiResponse<Company>> {
    return this.http.put<ApiResponse<Company>>(`${this.url}/${id}`, request).pipe(
      tap(() => { this.dropdownCache$ = undefined; })
    );
  }

  archive(id: number, archived: boolean): Observable<ApiResponse<void>> {
    return this.http.patch<ApiResponse<void>>(`${this.url}/${id}/archive`, null, {
      params: new HttpParams().set('archive', String(archived))
    }).pipe(
      tap(() => { this.dropdownCache$ = undefined; })
    );
  }
}
