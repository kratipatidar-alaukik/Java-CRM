import { Injectable, inject } from '@angular/core';
import { HttpClient, HttpParams } from '@angular/common/http';
import { Observable, catchError, shareReplay, tap, throwError } from 'rxjs';
import { environment } from '../../../environments/environment';
import { ApiResponse, PagedResponse } from '../models/api-response.model';
import {
  ContactResponse,
  ContactSummaryResponse,
  CreateContactRequest,
  UpdateContactRequest,
  ContactLinkedSummary
} from '../models/contact.model';

@Injectable({
  providedIn: 'root'
})
export class ContactService {
  private readonly http = inject(HttpClient);
  private readonly baseUrl = `${environment.apiBaseUrl}/contacts`;
  private summaryCache$?: Observable<ApiResponse<ContactSummaryResponse[]>>;

  getContacts(
    page: number = 0,
    size: number = environment.defaultPageSize,
    search?: string,
    isArchived: boolean = false,
    companyId?: number
  ): Observable<ApiResponse<PagedResponse<ContactResponse>>> {
    let params = new HttpParams()
      .set('page', page.toString())
      .set('size', size.toString())
      .set('isArchived', String(isArchived));

    if (search && search.trim().length > 0) {
      params = params.set('search', search.trim());
    }
    if (companyId !== undefined && companyId !== null) {
      params = params.set('companyId', companyId.toString());
    }

    return this.http.get<ApiResponse<PagedResponse<ContactResponse>>>(this.baseUrl, { params });
  }

  getContactSummaries(): Observable<ApiResponse<ContactSummaryResponse[]>> {
    if (!this.summaryCache$) {
      this.summaryCache$ = this.http.get<ApiResponse<ContactSummaryResponse[]>>(`${this.baseUrl}/summary`).pipe(
        shareReplay(1),
        catchError(err => {
          this.summaryCache$ = undefined;
          return throwError(() => err);
        })
      );
    }
    return this.summaryCache$;
  }

  getContactById(id: number): Observable<ApiResponse<ContactResponse>> {
    return this.http.get<ApiResponse<ContactResponse>>(`${this.baseUrl}/${id}`);
  }

  getLinkedEntities(id: number): Observable<ApiResponse<ContactLinkedSummary>> {
    return this.http.get<ApiResponse<ContactLinkedSummary>>(`${this.baseUrl}/${id}/linked`);
  }

  createContact(request: CreateContactRequest): Observable<ApiResponse<ContactResponse>> {
    return this.http.post<ApiResponse<ContactResponse>>(this.baseUrl, request).pipe(
      tap(() => { this.summaryCache$ = undefined; })
    );
  }

  updateContact(id: number, request: UpdateContactRequest): Observable<ApiResponse<ContactResponse>> {
    return this.http.put<ApiResponse<ContactResponse>>(`${this.baseUrl}/${id}`, request).pipe(
      tap(() => { this.summaryCache$ = undefined; })
    );
  }

  archiveContact(id: number): Observable<ApiResponse<ContactResponse>> {
    return this.http.patch<ApiResponse<ContactResponse>>(`${this.baseUrl}/${id}/archive`, {}).pipe(
      tap(() => { this.summaryCache$ = undefined; })
    );
  }

  restoreContact(id: number): Observable<ApiResponse<ContactResponse>> {
    return this.http.patch<ApiResponse<ContactResponse>>(`${this.baseUrl}/${id}/restore`, {}).pipe(
      tap(() => { this.summaryCache$ = undefined; })
    );
  }
}
