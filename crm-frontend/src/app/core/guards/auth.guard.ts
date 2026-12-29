import { inject } from '@angular/core';
import { CanActivateFn, Router } from '@angular/router';
import { UserContextService } from '../services/user-context.service';
import { Role } from '../models/user.model';

/**
 * Blocks unauthenticated users from entering internal CRM routes
 */
export const authGuard: CanActivateFn = () => {
  const userContext = inject(UserContextService);
  const router = inject(Router);

  if (userContext.isLoggedIn()) {
    return true;
  }

  return router.createUrlTree(['/login']);
};

/**
 * Redirects already-authenticated users away from public landing/login pages
 */
export const guestGuard: CanActivateFn = () => {
  const userContext = inject(UserContextService);
  const router = inject(Router);

  if (userContext.isLoggedIn()) {
    return router.createUrlTree(['/dashboard']);
  }

  return true;
};

/**
 * Enforces role-based route access matching backend @PreAuthorize rules
 */
export const roleGuard = (allowedRoles: Role[]): CanActivateFn => {
  return () => {
    const userContext = inject(UserContextService);
    const router = inject(Router);

    if (!userContext.isLoggedIn()) {
      return router.createUrlTree(['/login']);
    }

    const currentRole = userContext.currentRole();
    if (currentRole && allowedRoles.includes(currentRole)) {
      return true;
    }

    return router.createUrlTree(['/dashboard']);
  };
};
