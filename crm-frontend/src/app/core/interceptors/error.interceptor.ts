import { HttpErrorResponse, HttpInterceptorFn } from '@angular/common/http';
import { inject } from '@angular/core';
import { Router } from '@angular/router';
import { catchError, throwError } from 'rxjs';
import { environment } from '../../../environments/environment';

/**
 * Functional Global Error Interceptor
 * Intercepts HTTP errors and handles session expiration and permission denials
 */
export const errorInterceptor: HttpInterceptorFn = (req, next) => {
  const router = inject(Router);

  return next(req).pipe(
    catchError((error: HttpErrorResponse) => {
      // 1. Session Expired or Invalid Token (401 Unauthorized)
      if (error.status === 401) {
        // Clear stored tokens
        localStorage.removeItem(environment.tokenKey);
        localStorage.removeItem(environment.refreshTokenKey);

        // Redirect back to login screen
        router.navigate(['/login']);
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
