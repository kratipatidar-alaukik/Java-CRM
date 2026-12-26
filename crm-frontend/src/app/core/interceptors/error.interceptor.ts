import { HttpContext, HttpContextToken, HttpErrorResponse, HttpInterceptorFn } from '@angular/common/http';
import { Injector, inject } from '@angular/core';
import { Router } from '@angular/router';
import { Observable, catchError, finalize, shareReplay, switchMap, throwError } from 'rxjs';
import { environment } from '../../../environments/environment';
import { AuthService } from '../services/auth.service';
import { UserContextService } from '../services/user-context.service';

const RETRIED_AFTER_REFRESH = new HttpContextToken<boolean>(() => false);
const SKIP_REFRESH_PATHS = ['/auth/login', '/auth/refresh', '/auth/forgot-password', '/auth/reset-password'];

let refreshInFlight$: Observable<string> | null = null;

export const errorInterceptor: HttpInterceptorFn = (req, next) => {
  const router = inject(Router);
  const userContext = inject(UserContextService);
  const injector = inject(Injector);

  return next(req).pipe(
    catchError((error: HttpErrorResponse) => {
      const isPublicAuth = SKIP_REFRESH_PATHS.some(path => req.url.includes(path));

      if (error.status === 401 && !isPublicAuth && !req.context.get(RETRIED_AFTER_REFRESH)) {
        const hasRefreshToken = !!localStorage.getItem(environment.refreshTokenKey);
        if (!hasRefreshToken) {
          userContext.clearUser();
          router.navigate(['/login']);
          return throwError(() => error);
        }

        if (!refreshInFlight$) {
          const authService = injector.get(AuthService);
          refreshInFlight$ = authService.refreshToken().pipe(
            shareReplay(1),
            finalize(() => {
              refreshInFlight$ = null;
            })
          );
        }

        return refreshInFlight$.pipe(
          switchMap(newAccessToken => {
            const retriedReq = req.clone({
              setHeaders: { Authorization: `Bearer ${newAccessToken}` },
              context: new HttpContext().set(RETRIED_AFTER_REFRESH, true)
            });
            return next(retriedReq);
          }),
          catchError(refreshError => {
            userContext.clearUser();
            router.navigate(['/login']);
            return throwError(() => refreshError);
          })
        );
      }

      if (error.status === 401 && !isPublicAuth) {
        userContext.clearUser();
        router.navigate(['/login']);
      } else if (error.status === 403) {
        console.warn('Access Forbidden:', error.error?.message || 'Insufficient permissions.');
      } else if (error.status >= 500) {
        console.error('Server Error:', error.error?.message || error.message);
      }

      return throwError(() => error);
    })
  );
};
