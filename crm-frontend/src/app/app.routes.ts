import { Routes } from '@angular/router';
import { ShellComponent } from './shared/components/layout/shell/shell.component';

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
    children: [
      {
        path: 'dashboard',
        loadComponent: () => 
          import('./features/dashboard/dashboard.component').then(m => m.DashboardComponent)
      },
      {
        path: 'users',
        loadComponent: () => 
          import('./features/users/user-list/user-list.component').then(m => m.UserListComponent)
      },
      {
        path: 'teams',
        loadComponent: () => 
          import('./features/teams/team-list/team-list.component').then(m => m.TeamListComponent)
      },
      {
        path: 'pipeline',
        loadComponent: () => 
          import('./features/deals/deal-pipeline/deal-pipeline.component').then(m => m.DealPipelineComponent)
      },
      {
        path: 'security',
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