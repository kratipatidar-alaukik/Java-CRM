import { HttpInterceptorFn } from '@angular/common/http';
import { environment } from '../../../environments/environment';

const PUBLIC_AUTH_PATHS = [
  '/auth/login',
  '/auth/refresh',
  '/auth/forgot-password',
  '/auth/reset-password'
];

export const authInterceptor: HttpInterceptorFn = (req, next) => {
  const token = localStorage.getItem(environment.tokenKey);
  const isPublicAuth = PUBLIC_AUTH_PATHS.some(path => req.url.includes(path));

  if (token && req.url.includes('/api/v1') && !isPublicAuth) {
    const cloned = req.clone({
      setHeaders: {
        Authorization: `Bearer ${token}`
      }
    });
    return next(cloned);
  }

  return next(req);
};
