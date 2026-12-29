import { Injectable, inject } from '@angular/core';
import { HttpClient, HttpParams } from '@angular/common/http';
import { Observable } from 'rxjs';
import { environment } from '../../../environments/environment';
import { ApiResponse } from '../models/api-response.model';

export interface GlobalSearchResult {
  entityType: string;
  id: number;
  title: string;
  subtitle: string;
  badge?: string | null;
  route: string;
  searchTerm: string;
}

@Injectable({ providedIn: 'root' })
export class GlobalSearchService {
  private readonly http = inject(HttpClient);
  private readonly url = `${environment.apiBaseUrl}/search`;

  search(query: string, limit = 16): Observable<ApiResponse<GlobalSearchResult[]>> {
    const params = new HttpParams()
      .set('q', query.trim())
      .set('limit', String(limit));
    return this.http.get<ApiResponse<GlobalSearchResult[]>>(this.url, { params });
  }
}
