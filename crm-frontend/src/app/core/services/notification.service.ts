import { Injectable, inject, signal } from '@angular/core';
import { HttpClient, HttpParams } from '@angular/common/http';
import { Observable, catchError, finalize, of, shareReplay, tap, throwError } from 'rxjs';
import { environment } from '../../../environments/environment';
import { ApiResponse, PagedResponse } from '../models/api-response.model';
import { CrmNotification, UnreadCount } from '../models/notification.model';

@Injectable({ providedIn: 'root' })
export class NotificationService {
  private readonly http = inject(HttpClient);
  private readonly url = `${environment.apiBaseUrl}/notifications`;
  private readonly count = signal(0);
  readonly unreadCount = this.count.asReadonly();

  private unreadInFlight$?: Observable<ApiResponse<UnreadCount>>;
  private lastUnreadFetchedAt = 0;
  private static readonly UNREAD_COOLDOWN_MS = 10_000;

  list(unreadOnly = false, page = 0, size = 20): Observable<ApiResponse<PagedResponse<CrmNotification>>> {
    const params = new HttpParams()
      .set('unreadOnly', String(unreadOnly))
      .set('page', String(page))
      .set('size', String(size));
    return this.http.get<ApiResponse<PagedResponse<CrmNotification>>>(this.url, { params });
  }

  refreshUnreadCount(force = false): Observable<ApiResponse<UnreadCount>> {
    const now = Date.now();
    if (!force && this.lastUnreadFetchedAt > 0 && now - this.lastUnreadFetchedAt < NotificationService.UNREAD_COOLDOWN_MS) {
      return of({
        success: true,
        message: 'Cached unread count',
        data: { unreadCount: this.count() },
        timestamp: new Date(this.lastUnreadFetchedAt).toISOString()
      });
    }
    if (this.unreadInFlight$) {
      return this.unreadInFlight$;
    }

    this.unreadInFlight$ = this.http.get<ApiResponse<UnreadCount>>(`${this.url}/unread-count`).pipe(
      tap(response => {
        this.count.set(response.data.unreadCount);
        this.lastUnreadFetchedAt = Date.now();
      }),
      catchError(err => throwError(() => err)),
      finalize(() => {
        this.unreadInFlight$ = undefined;
      }),
      shareReplay(1)
    );
    return this.unreadInFlight$;
  }

  markRead(id: number): Observable<ApiResponse<void>> {
    return this.http.patch<ApiResponse<void>>(`${this.url}/${id}/read`, null).pipe(
      tap(() => {
        this.count.update(value => Math.max(0, value - 1));
        this.lastUnreadFetchedAt = Date.now();
      })
    );
  }

  markAllRead(): Observable<ApiResponse<void>> {
    return this.http.patch<ApiResponse<void>>(`${this.url}/read-all`, null).pipe(
      tap(() => {
        this.count.set(0);
        this.lastUnreadFetchedAt = Date.now();
      })
    );
  }

  resetUnreadCount(): void {
    this.count.set(0);
    this.lastUnreadFetchedAt = 0;
    this.unreadInFlight$ = undefined;
  }

  routeForNotification(entityType?: string | null): string {
    const key = (entityType || '').trim().toLowerCase();
    switch (key) {
      case 'lead': return '/leads';
      case 'contact': return '/contacts';
      case 'company': return '/companies';
      case 'deal': return '/deals';
      case 'task':
      case 'followup':
      case 'follow_up': return '/tasks';
      case 'meeting': return '/meetings';
      case 'supportticket':
      case 'ticket': return '/tickets';
      case 'invoice': return '/invoices';
      case 'quotation': return '/quotations';
      case 'communicationmessage':
      case 'communication': return '/communications';
      default: return '/notifications';
    }
  }
}
