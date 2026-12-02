import { Routes } from '@angular/router';
import { inject } from '@angular/core';
import { ShellComponent } from './shared/components/layout/shell/shell.component';
import { UserContextService } from './core/services/user-context.service';

const authenticatedGuard = () => {
  const context = inject(UserContextService);
  if (context.isLoggedIn()) return true;
  context.restoreSession();
  return context.isLoggedIn();
};

const roleGuard = (allowedRoles: string[]) => () => {
  const context = inject(UserContextService);
  const role = context.currentRole();
  return !!role && allowedRoles.includes(role);
};

export const routes: Routes = [
  // 1. PUBLIC LANDING PAGE (Default entry point)
  {
    path: '',
    pathMatch: 'full',
    loadComponent: () => 
      import('./features/landing/landing.component').then(m => m.LandingComponent)
  },

  // 2. AUTHENTICATION (Sign In)
  {
    path: 'login',
    loadComponent: () => 
      import('./features/auth/login/login.component').then(m => m.LoginComponent)
  },

  // 3. INTERNAL AUTHENTICATED PORTAL (Protected inside App Shell)
  {
    path: '',
    component: ShellComponent,
    canActivate: [authenticatedGuard],
    children: [
      {
        path: 'dashboard',
        loadComponent: () => 
          import('./features/dashboard/dashboard.component').then(m => m.DashboardComponent)
      },
      {
        path: 'users',
        canActivate: [roleGuard(['SUPER_ADMIN', 'ADMIN'])],
        loadComponent: () => 
          import('./features/users/user-list/user-list.component').then(m => m.UserListComponent)
      },
      {
        path: 'teams',
        canActivate: [roleGuard(['SUPER_ADMIN', 'ADMIN', 'TEAM_LEAD'])],
        loadComponent: () => 
          import('./features/teams/team-list/team-list.component').then(m => m.TeamListComponent)
      },
      {
        path: 'security',
        canActivate: [roleGuard(['SUPER_ADMIN', 'ADMIN'])],
        loadComponent: () => 
          import('./features/security/audit-viewer/audit-viewer.component').then(m => m.AuditViewerComponent)
      },
      {
        path: 'settings',
        loadComponent: () => 
          import('./features/settings/company-settings/company-settings.component').then(m => m.CompanySettingsComponent)
      }
    ]
  },

  // 4. WILDCARD FALLBACK
  {
    path: '**',
    redirectTo: ''
  }
];