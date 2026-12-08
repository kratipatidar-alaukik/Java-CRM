import { Routes } from '@angular/router';

<<<<<<< Updated upstream
export const routes: Routes = [];
=======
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
  {
    path: 'forgot-password',
    loadComponent: () =>
      import('./features/auth/forgot-password/forgot-password.component').then(m => m.ForgotPasswordComponent)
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
        path: 'workflows',
        canActivate: [roleGuard(['SUPER_ADMIN', 'ADMIN'])],
        loadComponent: () =>
          import('./features/workflows/workflows.component').then(m => m.WorkflowsComponent)
      },
      {
        path: 'companies',
        loadComponent: () =>
          import('./features/companies/companies.component').then(m => m.CompaniesComponent)
      },
      {
        path: 'leads',
        loadComponent: () =>
          import('./features/leads/leads.component').then(m => m.LeadsComponent)
      },
      {
        path: 'deals',
        loadComponent: () =>
          import('./features/deals/deals.component').then(m => m.DealsComponent)
      },
      {
        path: 'quotations',
        loadComponent: () =>
          import('./features/quotations/quotations.component').then(m => m.QuotationsComponent)
      },
      {
        path: 'invoices',
        loadComponent: () =>
          import('./features/invoices/invoices.component').then(m => m.InvoicesComponent)
      },
      {
        path: 'notifications',
        loadComponent: () =>
          import('./features/notifications/notifications.component').then(m => m.NotificationsComponent)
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
>>>>>>> Stashed changes
