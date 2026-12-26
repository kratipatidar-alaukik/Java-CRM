import { Routes } from '@angular/router';
import { ShellComponent } from './shared/components/layout/shell/shell.component';
import { authGuard, guestGuard, roleGuard } from './core/guards/auth.guard';
import { Role } from './core/models/user.model';

export const routes: Routes = [
  // 1. PUBLIC LANDING PAGE
  {
    path: '',
    pathMatch: 'full',
    canActivate: [guestGuard],
    loadComponent: () =>
      import('./features/landing/landing.component').then(m => m.LandingComponent)
  },

  // 2. AUTHENTICATION
  {
    path: 'login',
    canActivate: [guestGuard],
    loadComponent: () =>
      import('./features/auth/login/login.component').then(m => m.LoginComponent)
  },
  {
    path: 'forgot-password',
    loadComponent: () =>
      import('./features/auth/forgot-password/forgot-password.component').then(m => m.ForgotPasswordComponent)
  },
  {
    path: 'reset-password',
    loadComponent: () =>
      import('./features/auth/reset-password/reset-password.component').then(m => m.ResetPasswordComponent)
  },

  // 3. INTERNAL AUTHENTICATED PORTAL
  {
    path: '',
    component: ShellComponent,
    canActivate: [authGuard],
    children: [
      {
        path: 'dashboard',
        loadComponent: () =>
          import('./features/dashboard/dashboard.component').then(m => m.DashboardComponent)
      },
      // devA Modules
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
        path: 'workflows',
        canActivate: [roleGuard([Role.SUPER_ADMIN, Role.ADMIN])],
        loadComponent: () =>
          import('./features/workflows/workflows.component').then(m => m.WorkflowsComponent)
      },
      // devB Modules
      {
        path: 'contacts',
        loadComponent: () =>
          import('./features/contacts/contact-list/contact-list.component').then(m => m.ContactListComponent)
      },
      {
        path: 'pipeline',
        loadComponent: () =>
          import('./features/deals/deal-pipeline/deal-pipeline.component').then(m => m.DealPipelineComponent)
      },
      {
        path: 'products',
        loadComponent: () =>
          import('./features/products/product-list/product-list.component').then(m => m.ProductListComponent)
      },
      {
        path: 'tasks',
        loadComponent: () =>
          import('./features/tasks/task-list/task-list.component').then(m => m.TaskListComponent)
      },
      {
        path: 'meetings',
        loadComponent: () =>
          import('./features/meetings/meeting-calendar/meeting-calendar.component').then(m => m.MeetingCalendarComponent)
      },
      {
        path: 'activities',
        loadComponent: () =>
          import('./features/activities/activity-feed/activity-feed.component').then(m => m.ActivityFeedComponent)
      },
      {
        path: 'communications',
        loadComponent: () =>
          import('./features/communications/communication-inbox/communication-inbox.component').then(
            m => m.CommunicationInboxComponent
          )
      },
      {
        path: 'campaigns',
        loadComponent: () =>
          import('./features/campaigns/campaign-list/campaign-list.component').then(m => m.CampaignListComponent)
      },
      {
        path: 'tickets',
        loadComponent: () =>
          import('./features/tickets/ticket-list/ticket-list.component').then(m => m.TicketListComponent)
      },
      {
        path: 'reports',
        loadComponent: () =>
          import('./features/reports/reports.component').then(m => m.ReportsComponent)
      },
      {
        path: 'ai-assistant',
        loadComponent: () =>
          import('./features/ai-assistant/ai-assistant.component').then(m => m.AiAssistantComponent)
      },
      // Administration & Account
      {
        path: 'users',
        canActivate: [roleGuard([Role.SUPER_ADMIN, Role.ADMIN, Role.TEAM_LEAD])],
        loadComponent: () =>
          import('./features/users/user-list/user-list.component').then(m => m.UserListComponent)
      },
      {
        path: 'teams',
        canActivate: [roleGuard([Role.SUPER_ADMIN, Role.ADMIN, Role.TEAM_LEAD])],
        loadComponent: () =>
          import('./features/teams/team-list/team-list.component').then(m => m.TeamListComponent)
      },
      {
        path: 'roles',
        canActivate: [roleGuard([Role.SUPER_ADMIN, Role.ADMIN, Role.TEAM_LEAD])],
        loadComponent: () =>
          import('./features/roles/role-permission-manager/role-permission-manager.component')
            .then(m => m.RolePermissionManagerComponent)
      },
      {
        path: 'security',
        canActivate: [roleGuard([Role.SUPER_ADMIN, Role.ADMIN])],
        loadComponent: () =>
          import('./features/security/audit-viewer/audit-viewer.component').then(m => m.AuditViewerComponent)
      },
      {
        path: 'profile',
        loadComponent: () =>
          import('./features/profile/my-profile/my-profile.component').then(m => m.MyProfileComponent)
      },
      {
        path: 'settings',
        canActivate: [roleGuard([Role.SUPER_ADMIN, Role.ADMIN])],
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
