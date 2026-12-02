import { HttpErrorResponse, HttpInterceptorFn, HttpClient } from '@angular/common/http';
import { inject } from '@angular/core';
import { Router } from '@angular/router';
import { catchError, switchMap, throwError } from 'rxjs';
import { UserContextService } from '../services/user-context.service';
import { environment } from '../../../environments/environment';

/**
 * Functional Global Error Interceptor
 * Intercepts HTTP errors and handles session expiration and permission denials
 */
export const errorInterceptor: HttpInterceptorFn = (req, next) => {
  const router = inject(Router);
  const context = inject(UserContextService);
  const http = inject(HttpClient);
  let refreshAttempted = false;

  return next(req).pipe(
    catchError((error: HttpErrorResponse) => {
      // 1. Session Expired or Invalid Token (401 Unauthorized)
      if (error.status === 401) {
        const refreshToken = localStorage.getItem(environment.refreshTokenKey);
        if (refreshToken && !refreshAttempted && !req.url.endsWith('/auth/refresh')) {
          refreshAttempted = true;
          return http.post<any>(`${environment.apiBaseUrl}/auth/refresh`, { refreshToken }).pipe(
            switchMap(response => {
              const authData = response.data;
              localStorage.setItem(environment.tokenKey, authData.accessToken);
              if (authData.refreshToken) localStorage.setItem(environment.refreshTokenKey, authData.refreshToken);
              const retry = req.clone({ setHeaders: { Authorization: `Bearer ${authData.accessToken}` } });
              return next(retry);
            }),
            catchError(refreshError => {
              context.clearUser();
              router.navigate(['/login']);
              return throwError(() => refreshError);
            })
          );
        }
        context.clearUser();
        if (!req.url.endsWith('/auth/login')) router.navigate(['/login']);
      }

      // 2. Permission Denied / Hierarchy Violation (403 Forbidden)
      else if (error.status === 403) {
        console.warn('Access Forbidden: You do not have permission for this resource.');
      }

      // 3. Server Crash / Unhandled Exception (500)
      else if (error.status >= 500) {
        console.error('Server Error: Developer A backend encountered an unexpected error.');
      }

      // Re-throw the error so the calling component can still handle specific form messages
      return throwError(() => error);
    })
  );
};
