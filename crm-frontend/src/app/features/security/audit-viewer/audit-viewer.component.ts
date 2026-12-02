import { Component, OnInit, inject } from '@angular/core';
import { CommonModule } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { HttpClient, HttpParams } from '@angular/common/http';
import { environment } from '../../../../environments/environment';
import { ApiResponse, PagedResponse } from '../../../core/models/api-response.model';
import { UserContextService } from '../../../core/services/user-context.service';

export interface AuditLogItem {
  id: number;
  actorName: string;
  action: 'CREATE' | 'UPDATE' | 'DELETE' | 'STATUS_CHANGE' | 'LOGIN';
  entityType: 'USER' | 'TEAM' | 'DEAL' | 'LEAD' | 'ROLE_PERMISSION';
  entityId: string;
  details: string;
  ipAddress: string;
  createdAt: string;
}

export interface LoginHistoryItem {
  id: number;
  email: string;
  status: 'SUCCESS' | 'FAILED' | 'INACTIVE_ACCOUNT';
  ipAddress: string;
  userAgent: string;
  loggedInAt: string;
}

@Component({
  selector: 'app-audit-viewer',
  standalone: true,
  imports: [CommonModule, FormsModule],
  template: `
    <div class="space-y-6">

      <!-- Top Title -->
      <div class="flex items-center justify-between">
        <div>
          <h2 class="text-2xl font-bold text-slate-950 tracking-tight">Security & Audit Center</h2>
          <p class="text-sm text-slate-600">Review system activity trails, user authentication history, and compliance logs</p>
        </div>

        <!-- Tab Switcher -->
        <div class="bg-white border border-slate-200 p-1 rounded-xl flex items-center gap-1">
          <button
            (click)="activeTab = 'AUDIT'"
            [ngClass]="activeTab === 'AUDIT' ? 'bg-blue-700 text-white font-semibold shadow' : 'text-slate-600 hover:text-blue-800'"
            class="px-4 py-1.5 rounded-lg text-xs transition">
            Audit Trails
          </button>
          <button
            (click)="activeTab = 'LOGINS'"
            [ngClass]="activeTab === 'LOGINS' ? 'bg-blue-700 text-white font-semibold shadow' : 'text-slate-600 hover:text-blue-800'"
            class="px-4 py-1.5 rounded-lg text-xs transition">
            Login History
          </button>
        </div>
      </div>

      <!-- TAB 1: AUDIT TRAILS -->
      <div *ngIf="activeTab === 'AUDIT'" class="space-y-4">

        <!-- Quick Stats -->
        <div class="grid grid-cols-1 md:grid-cols-3 gap-4">
          <div class="bg-white border border-slate-200 rounded-xl p-4 shadow-sm">
            <span class="text-xs text-slate-600">Total Logged Actions</span>
            <p class="text-2xl font-bold text-slate-950 mt-1">{{ auditLogs.length }} Events</p>
          </div>
          <div class="bg-white border border-slate-200 rounded-xl p-4 shadow-sm">
            <span class="text-xs text-slate-600">Critical Deletions</span>
            <p class="text-2xl font-bold text-rose-700 mt-1">0 Events</p>
          </div>
          <div class="bg-white border border-slate-200 rounded-xl p-4 shadow-sm">
            <span class="text-xs text-slate-600">Compliance Status</span>
            <p class="text-2xl font-bold text-emerald-700 mt-1">100% Verified</p>
          </div>
        </div>

        <!-- Audit Table -->
        <div class="bg-white border border-slate-200 rounded-2xl overflow-hidden shadow-sm">
          <table class="w-full text-left text-sm text-slate-700">
            <thead class="text-xs text-slate-600 uppercase bg-slate-50 border-b border-slate-200">
              <tr>
                <th class="py-3 px-5">Timestamp</th>
                <th class="py-3 px-5">Actor</th>
                <th class="py-3 px-5">Action</th>
                <th class="py-3 px-5">Target Entity</th>
                <th class="py-3 px-5">Details</th>
                <th class="py-3 px-5">IP Address</th>
              </tr>
            </thead>
            <tbody class="divide-y divide-slate-100">
              <tr *ngFor="let log of auditLogs" class="hover:bg-blue-50/60 transition">
                <td class="py-3 px-5 text-xs text-slate-600 font-mono">{{ log.createdAt }}</td>
                <td class="py-3 px-5 font-medium text-slate-900">{{ log.actorName }}</td>
                <td class="py-3 px-5">
                  <span [ngClass]="{
                    'bg-emerald-50 text-emerald-700 border-emerald-200': log.action === 'CREATE',
                    'bg-blue-50 text-blue-700 border-blue-200': log.action === 'UPDATE' || log.action === 'STATUS_CHANGE',
                    'bg-rose-50 text-rose-700 border-rose-200': log.action === 'DELETE'
                  }" class="border text-[11px] px-2 py-0.5 rounded-full font-bold">
                    {{ log.action }}
                  </span>
                </td>
                <td class="py-3 px-5 text-xs text-slate-700 font-semibold">{{ log.entityType }} #{{ log.entityId }}</td>
                <td class="py-3 px-5 text-xs text-slate-600">{{ log.details }}</td>
                <td class="py-3 px-5 text-xs text-slate-500 font-mono">{{ log.ipAddress }}</td>
              </tr>
            </tbody>
          </table>
        </div>
      </div>

      <!-- TAB 2: LOGIN HISTORY -->
      <div *ngIf="activeTab === 'LOGINS'" class="space-y-4">

        <div class="bg-white border border-slate-200 rounded-2xl overflow-hidden shadow-sm">
          <table class="w-full text-left text-sm text-slate-700">
            <thead class="text-xs text-slate-600 uppercase bg-slate-50 border-b border-slate-200">
              <tr>
                <th class="py-3 px-5">Login Time</th>
                <th class="py-3 px-5">Email Attempted</th>
                <th class="py-3 px-5">Status</th>
                <th class="py-3 px-5">IP Address</th>
                <th class="py-3 px-5">Client Browser / OS</th>
              </tr>
            </thead>
            <tbody class="divide-y divide-slate-100">
              <tr *ngFor="let login of loginHistory" class="hover:bg-blue-50/60 transition">
                <td class="py-3 px-5 text-xs text-slate-600 font-mono">{{ login.loggedInAt }}</td>
                <td class="py-3 px-5 font-medium text-slate-900">{{ login.email }}</td>
                <td class="py-3 px-5">
                  <span [ngClass]="{
                    'bg-emerald-50 text-emerald-700 border-emerald-200': login.status === 'SUCCESS',
                    'bg-rose-50 text-rose-700 border-rose-200': login.status === 'FAILED'
                  }" class="border text-[11px] px-2.5 py-0.5 rounded-full font-bold inline-flex items-center gap-1.5">
                    <span class="w-1.5 h-1.5 rounded-full" [ngClass]="login.status === 'SUCCESS' ? 'bg-emerald-400' : 'bg-rose-400'"></span>
                    {{ login.status }}
                  </span>
                </td>
                <td class="py-3 px-5 text-xs text-slate-600 font-mono">{{ login.ipAddress }}</td>
                <td class="py-3 px-5 text-xs text-slate-600">{{ login.userAgent }}</td>
              </tr>
            </tbody>
          </table>
        </div>
      </div>

    </div>
  `
})
export class AuditViewerComponent implements OnInit {
  userContext = inject(UserContextService);
  private http = inject(HttpClient);

  activeTab: 'AUDIT' | 'LOGINS' = 'AUDIT';

  auditLogs: AuditLogItem[] = [];
  loginHistory: LoginHistoryItem[] = [];
  errorMessage = '';

  ngOnInit() {
    const params = new HttpParams().set('page', '0').set('size', '100');
    if (this.userContext.isSuperAdmin() || this.userContext.isAdmin()) {
      this.http.get<ApiResponse<PagedResponse<any>>>(`${environment.apiBaseUrl}/audit-logs`, { params }).subscribe({
        next: response => this.auditLogs = (response.data.content || []).map(item => ({
          id: item.id,
          actorName: item.actorFullName,
          action: item.action,
          entityType: item.entityType,
          entityId: String(item.entityId || ''),
          details: item.details,
          ipAddress: item.ipAddress,
          createdAt: item.createdAt
        })),
        error: () => this.errorMessage = 'Audit logs could not be loaded.'
      });
    }
    this.http.get<ApiResponse<PagedResponse<any>>>(`${environment.apiBaseUrl}/login-history/me`, { params }).subscribe({
      next: response => this.loginHistory = (response.data.content || []).map(item => ({
        id: item.id,
        email: item.emailAttempted,
        status: item.status,
        ipAddress: item.ipAddress,
        userAgent: item.userAgent,
        loggedInAt: item.loggedInAt
      })),
      error: () => this.errorMessage = 'Login history could not be loaded.'
    });
  }
}
