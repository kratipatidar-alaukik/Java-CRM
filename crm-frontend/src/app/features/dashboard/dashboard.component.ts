import { Component, OnInit, inject } from '@angular/core';
import { CommonModule } from '@angular/common';
import { RouterLink } from '@angular/router';
import { finalize } from 'rxjs';
import { HttpErrorResponse } from '@angular/common/http';
import { UserContextService } from '../../core/services/user-context.service';
import { UserService } from '../../core/services/user.service';
import { TeamService } from '../../core/services/team.service';
import { AuthService } from '../../core/services/auth.service';
import { User } from '../../core/models/user.model';
import { Team } from '../../core/models/user.model';

@Component({
  selector: 'app-dashboard',
  standalone: true,
  imports: [CommonModule, RouterLink],
  template: `
    <div class="space-y-6 text-slate-900">
      <div class="flex flex-wrap items-end justify-between gap-4">
        <div>
          <p class="text-sm font-semibold text-blue-700">{{ roleLabel }}</p>
          <h1 class="mt-1 text-3xl font-bold text-slate-950">Welcome, {{ userName }}</h1>
        </div>
      </div>

      <div *ngIf="loading" class="rounded-xl border border-slate-200 bg-white p-8 text-sm text-slate-500">Loading dashboard data...</div>
      <div *ngIf="errorMessage" role="alert" class="rounded-xl border border-red-200 bg-red-50 p-4 text-sm text-red-700">{{ errorMessage }}</div>

      <div class="grid gap-4 sm:grid-cols-2 xl:grid-cols-4">
        <article class="rounded-xl border border-slate-200 bg-white p-5 shadow-sm">
          <p class="text-sm text-slate-500">{{ scopedLabel }}</p><p class="mt-2 text-3xl font-bold text-slate-950">{{ users.length }}</p>
        </article>
        <article class="rounded-xl border border-slate-200 bg-white p-5 shadow-sm">
          <p class="text-sm text-slate-500">Active users</p><p class="mt-2 text-3xl font-bold text-emerald-700">{{ activeUserCount }}</p>
        </article>
        <article class="rounded-xl border border-slate-200 bg-white p-5 shadow-sm">
          <p class="text-sm text-slate-500">{{ teamLabel }}</p><p class="mt-2 text-3xl font-bold text-slate-950">{{ teams.length }}</p>
        </article>
        <article class="rounded-xl border border-slate-200 bg-white p-5 shadow-sm">
          <p class="text-sm text-slate-500">Your role</p><p class="mt-2 text-xl font-bold text-blue-700">{{ roleName }}</p>
        </article>
      </div>

      <section class="grid gap-5 lg:grid-cols-[1fr_360px]">
        <div class="overflow-hidden rounded-xl border border-slate-200 bg-white">
          <div class="flex items-center justify-between border-b border-slate-200 px-5 py-4"><h2 class="font-bold">{{ userTableLabel }}</h2><span class="text-xs text-slate-500">{{ users.length }} records</span></div>
          <div *ngIf="!loading && users.length === 0" class="p-8 text-center text-sm text-slate-500">No users are available in your scope.</div>
          <div *ngIf="users.length" class="overflow-x-auto">
            <table class="w-full text-left text-sm"><thead class="bg-slate-50 text-xs uppercase text-slate-500"><tr><th class="px-5 py-3">Name</th><th class="px-5 py-3">Role</th><th class="px-5 py-3">Status</th></tr></thead>
              <tbody><tr *ngFor="let user of users" class="border-t border-slate-100"><td class="px-5 py-3 font-semibold">{{ fullName(user) }}</td><td class="px-5 py-3">{{ user.role }}</td><td class="px-5 py-3">{{ user.status || (user.enabled ? 'ACTIVE' : 'INACTIVE') }}</td></tr></tbody>
            </table>
          </div>
        </div>
        <aside class="rounded-xl border border-slate-200 bg-white p-5">
          <h2 class="font-bold text-slate-900">Quick actions</h2>
          <div class="mt-4 space-y-2">
            <a *ngIf="canManageUsers" routerLink="/users" class="flex rounded-lg border border-slate-200 px-4 py-3 text-sm font-semibold text-slate-800 hover:border-blue-300 hover:bg-blue-50"><span class="material-symbols-outlined mr-2 text-blue-700">group</span>User management</a>
            <a *ngIf="canManageTeams" routerLink="/teams" class="flex rounded-lg border border-slate-200 px-4 py-3 text-sm font-semibold text-slate-800 hover:border-blue-300 hover:bg-blue-50"><span class="material-symbols-outlined mr-2 text-blue-700">groups</span>Team management</a>
            <a *ngIf="canViewSecurity" routerLink="/security" class="flex rounded-lg border border-slate-200 px-4 py-3 text-sm font-semibold text-slate-800 hover:border-blue-300 hover:bg-blue-50"><span class="material-symbols-outlined mr-2 text-blue-700">shield</span>Security and audit</a>
            <a routerLink="/settings" class="flex rounded-lg border border-slate-200 px-4 py-3 text-sm font-semibold text-slate-800 hover:border-blue-300 hover:bg-blue-50"><span class="material-symbols-outlined mr-2 text-blue-700">person</span>Profile and password</a>
          </div>
        </aside>
      </section>
    </div>
  `
})
export class DashboardComponent implements OnInit {
  private context = inject(UserContextService);
  private usersApi = inject(UserService);
  private teamsApi = inject(TeamService);
  private authApi = inject(AuthService);

  users: User[] = [];
  teams: Team[] = [];
  loading = true;
  errorMessage = '';

  get roleName() { return this.context.currentRole() || ''; }
  get userName() { const user = this.context.currentUser(); return [user?.firstName, user?.lastName].filter(Boolean).join(' ') || user?.email || 'User'; }
  get roleLabel() { return this.roleName.replace('_', ' ') + ' dashboard'; }
  get scopedLabel() { return this.context.isEmployee() ? 'My account' : 'Users in scope'; }
  get teamLabel() { return this.context.isEmployee() ? 'Assigned team' : 'Teams in scope'; }
  get userTableLabel() { return this.context.isEmployee() ? 'Account information' : 'Users'; }
  get activeUserCount() { return this.users.filter(user => user.status === 'ACTIVE' || user.enabled !== false).length; }
  get canManageUsers() { return this.context.isSuperAdmin() || this.context.isAdmin() || this.context.isTeamLead(); }
  get canManageTeams() { return !this.context.isEmployee(); }
  get canViewSecurity() { return this.context.isSuperAdmin() || this.context.isAdmin(); }

  ngOnInit() {
    this.authApi.getCurrentUser().subscribe({
      next: response => {
        const summary = response.data;
        this.context.setUser({
          id: summary.id,
          email: summary.email,
          firstName: summary.firstName || summary.fullName?.split(' ')[0] || 'User',
          lastName: summary.lastName || summary.fullName?.split(' ')[1] || '',
          role: summary.role,
          status: 'ACTIVE',
          teamId: summary.teamId,
          teamName: summary.teamName
        }, localStorage.getItem('crm_access_token') || '', localStorage.getItem('crm_refresh_token') || undefined);
      },
      error: error => this.setError(error)
    });

    this.usersApi.getUsers(0, 10).pipe(finalize(() => this.loading = false)).subscribe({
      next: response => this.users = response.data.content || [],
      error: error => this.setError(error)
    });
    if (this.canManageTeams) {
      this.teamsApi.getTeams(0, 10).subscribe({
        next: response => this.teams = response.data.content || [],
        error: error => this.setError(error)
      });
    }
  }

  fullName(user: User) { return [user.firstName, user.lastName].filter(Boolean).join(' ') || user.email; }

  private setError(error: HttpErrorResponse) {
    this.errorMessage = error.status === 403
      ? 'Some dashboard data is not authorized for your account.'
      : 'Dashboard data could not be loaded. Please try again.';
  }
}
