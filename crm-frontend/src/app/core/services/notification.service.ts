import { Injectable, inject, signal } from '@angular/core';
import { HttpClient, HttpParams } from '@angular/common/http';
import { Observable, tap } from 'rxjs';
import { environment } from '../../../environments/environment';
import { ApiResponse, PagedResponse } from '../models/api-response.model';
import { CrmNotification, UnreadCount } from '../models/notification.model';

@Injectable({ providedIn: 'root' })
export class NotificationService {
  private readonly http = inject(HttpClient);
  private readonly url = `${environment.apiBaseUrl}/notifications`;
  private readonly count = signal(0);
  readonly unreadCount = this.count.asReadonly();

  list(unreadOnly = false, page = 0, size = 20): Observable<ApiResponse<PagedResponse<CrmNotification>>> {
    const params = new HttpParams()
      .set('unreadOnly', String(unreadOnly))
      .set('page', String(page))
      .set('size', String(size));
    return this.http.get<ApiResponse<PagedResponse<CrmNotification>>>(this.url, { params });
  }

  refreshUnreadCount(): Observable<ApiResponse<UnreadCount>> {
    return this.http.get<ApiResponse<UnreadCount>>(`${this.url}/unread-count`).pipe(
      tap(response => this.count.set(response.data.unreadCount))
    );
  }

  markRead(id: number): Observable<ApiResponse<void>> {
    return this.http.patch<ApiResponse<void>>(`${this.url}/${id}/read`, null).pipe(
      tap(() => this.count.update(value => Math.max(0, value - 1)))
    );
  }

  markAllRead(): Observable<ApiResponse<void>> {
    return this.http.patch<ApiResponse<void>>(`${this.url}/read-all`, null).pipe(
      tap(() => this.count.set(0))
    );
  }
}
