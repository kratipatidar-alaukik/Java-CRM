import { Component, OnInit, inject, ChangeDetectionStrategy } from '@angular/core';
import { CommonModule } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { RoleService } from '../../../core/services/role.service';
import { AuditLogResponse, LoginHistoryResponse, LoginStatus } from '../../../core/models/role.model';

@Component({
  changeDetection: ChangeDetectionStrategy.Eager,
  selector: 'app-audit-viewer',
  standalone: true,
  imports: [CommonModule, FormsModule],
  template: `
    <div class="space-y-6 max-w-[1400px] mx-auto text-slate-900">

      <!-- Top Header -->
      <div class="flex flex-wrap items-end justify-between gap-4">
        <div>
          <p class="text-sm font-medium text-blue-700">Security</p>
          <h2 class="mt-1 text-2xl font-semibold tracking-tight text-slate-950">Security &amp; Audit Center</h2>
          <p class="mt-1 text-sm text-slate-500">Live system audit trails and authentication history across all CRM modules</p>
        </div>

        <div class="bg-slate-100 border border-slate-200 p-1 rounded-xl flex items-center gap-1">
          <button
            (click)="switchTab('AUDIT')"
            [ngClass]="activeTab === 'AUDIT' ? 'bg-white text-blue-700 font-semibold shadow-xs' : 'text-slate-600 hover:text-slate-900'"
            class="px-4 py-1.5 rounded-lg text-xs transition">
            Audit Trails
          </button>
          <button
            (click)="switchTab('LOGINS')"
            [ngClass]="activeTab === 'LOGINS' ? 'bg-white text-blue-700 font-semibold shadow-xs' : 'text-slate-600 hover:text-slate-900'"
            class="px-4 py-1.5 rounded-lg text-xs transition">
            Login History
          </button>
        </div>
      </div>

      <div *ngIf="errorMessage" class="p-3.5 rounded-xl bg-rose-50 border border-rose-200 text-rose-700 text-xs">
        {{ errorMessage }}
      </div>

      <!-- TAB 1: AUDIT TRAILS -->
      <div *ngIf="activeTab === 'AUDIT'" class="space-y-4">
        <div class="bg-white border border-slate-200/80 rounded-2xl p-4 shadow-xs flex flex-wrap items-center justify-between gap-3">
          <div class="flex flex-wrap items-center gap-3">
            <select [(ngModel)]="entityTypeFilter" (change)="auditPage = 0; loadAuditLogs()"
                    class="bg-white border border-slate-200 text-xs text-slate-700 rounded-xl px-3 py-2.5">
              <option value="">All Entities</option>
              <option *ngFor="let ent of entityTypes" [value]="ent">{{ ent }}</option>
            </select>

            <input type="text" [(ngModel)]="actionFilter" (keyup.enter)="auditPage = 0; loadAuditLogs()"
                   placeholder="Filter action (e.g. TICKET_CREATED)..."
                   class="bg-white border border-slate-200 rounded-xl px-3.5 py-2 text-xs text-slate-800 placeholder-slate-400 w-64 focus:outline-none focus:border-blue-500 focus:ring-2 focus:ring-blue-100">

            <button (click)="auditPage = 0; loadAuditLogs()"
                    class="bg-slate-100 hover:bg-slate-200 border border-slate-200 text-slate-700 text-xs font-semibold px-3.5 py-2 rounded-xl transition">
              Apply
            </button>
          </div>

          <button (click)="loadAuditLogs()" class="p-2 bg-white border border-slate-200 rounded-xl text-slate-500 hover:text-blue-700 hover:bg-slate-50" title="Reload">
            <span class="material-symbols-outlined text-base" [ngClass]="{'animate-spin': isLoading}">sync</span>
          </button>
        </div>

        <div class="bg-white border border-slate-200/80 rounded-2xl overflow-hidden shadow-xs">
          <div *ngIf="isLoading" class="p-8 text-center text-sm text-slate-500">Loading audit logs...</div>
          <div *ngIf="!isLoading && auditLogs.length === 0" class="p-10 text-center text-sm text-slate-500">No audit records found.</div>

          <div *ngIf="!isLoading && auditLogs.length > 0" class="overflow-x-auto">
            <table class="w-full text-left text-xs text-slate-700">
              <thead class="text-[11px] font-semibold text-slate-500 uppercase bg-slate-50 border-b border-slate-200">
                <tr>
                  <th class="py-3.5 px-5">Timestamp</th>
                  <th class="py-3.5 px-5">Actor</th>
                  <th class="py-3.5 px-5">Action</th>
                  <th class="py-3.5 px-5">Entity</th>
                  <th class="py-3.5 px-5">Details</th>
                  <th class="py-3.5 px-5">IP Address</th>
                </tr>
              </thead>
              <tbody class="divide-y divide-slate-100">
                <tr *ngFor="let log of auditLogs" class="hover:bg-slate-50/80 transition">
                  <td class="py-3.5 px-5 text-slate-500 font-mono whitespace-nowrap">{{ log.createdAt | date:'short' }}</td>
                  <td class="py-3.5 px-5">
                    <p class="font-semibold text-slate-950">{{ log.actorFullName || 'System' }}</p>
                    <p class="text-[11px] text-slate-500">{{ log.actorEmail || '' }}</p>
                  </td>
                  <td class="py-3.5 px-5">
                    <span class="bg-blue-50 text-blue-700 border border-blue-200 text-[10px] px-2.5 py-0.5 rounded-full font-semibold whitespace-nowrap">
                      {{ log.action }}
                    </span>
                  </td>
                  <td class="py-3.5 px-5 font-medium text-slate-800 whitespace-nowrap">{{ log.entityType }} <span *ngIf="log.entityId">#{{ log.entityId }}</span></td>
                  <td class="py-3.5 px-5 text-slate-600 max-w-xs truncate">{{ log.details || '—' }}</td>
                  <td class="py-3.5 px-5 text-slate-500 font-mono whitespace-nowrap">{{ log.ipAddress || '—' }}</td>
                </tr>
              </tbody>
            </table>
          </div>

          <div *ngIf="auditTotalPages > 1" class="px-5 py-3 bg-slate-50 border-t border-slate-200 flex items-center justify-between text-xs text-slate-600">
            <span>Page {{ auditPage + 1 }} of {{ auditTotalPages }}</span>
            <div class="flex gap-2">
              <button (click)="auditPage = auditPage - 1; loadAuditLogs()" [disabled]="auditPage === 0" class="px-3 py-1.5 rounded-lg bg-white border border-slate-200 disabled:opacity-40 text-slate-700 hover:bg-slate-100">Previous</button>
              <button (click)="auditPage = auditPage + 1; loadAuditLogs()" [disabled]="auditPage + 1 >= auditTotalPages" class="px-3 py-1.5 rounded-lg bg-white border border-slate-200 disabled:opacity-40 text-slate-700 hover:bg-slate-100">Next</button>
            </div>
          </div>
        </div>
      </div>

      <!-- TAB 2: LOGIN HISTORY -->
      <div *ngIf="activeTab === 'LOGINS'" class="space-y-4">
        <div class="bg-white border border-slate-200/80 rounded-2xl p-4 shadow-xs flex flex-wrap items-center justify-between gap-3">
          <div class="flex flex-wrap items-center gap-3">
            <input type="text" [(ngModel)]="loginEmailFilter" (keyup.enter)="loginPage = 0; loadLoginHistory()"
                   placeholder="Filter email (Enter)..."
                   class="bg-white border border-slate-200 rounded-xl px-3.5 py-2 text-xs text-slate-800 placeholder-slate-400 w-64 focus:outline-none focus:border-blue-500 focus:ring-2 focus:ring-blue-100">
            <select [(ngModel)]="loginStatusFilter" (change)="loginPage = 0; loadLoginHistory()"
                    class="bg-white border border-slate-200 text-xs text-slate-700 rounded-xl px-3 py-2.5">
              <option value="">All Statuses</option>
              <option value="SUCCESS">SUCCESS</option>
              <option value="FAILED">FAILED</option>
              <option value="INACTIVE_ACCOUNT">INACTIVE_ACCOUNT</option>
            </select>
            <button (click)="loginPage = 0; loadLoginHistory()"
                    class="bg-slate-100 hover:bg-slate-200 border border-slate-200 text-slate-700 text-xs font-semibold px-3.5 py-2 rounded-xl transition">
              Apply
            </button>
          </div>
          <button (click)="loadLoginHistory()" class="p-2 bg-white border border-slate-200 rounded-xl text-slate-500 hover:text-blue-700 hover:bg-slate-50" title="Reload">
            <span class="material-symbols-outlined text-base" [ngClass]="{'animate-spin': isLoading}">sync</span>
          </button>
        </div>

        <div class="bg-white border border-slate-200/80 rounded-2xl overflow-hidden shadow-xs">
          <div *ngIf="isLoading" class="p-8 text-center text-sm text-slate-500">Loading login history...</div>
          <div *ngIf="!isLoading && loginHistory.length === 0" class="p-10 text-center text-sm text-slate-500">No login records found.</div>

          <div *ngIf="!isLoading && loginHistory.length > 0" class="overflow-x-auto">
            <table class="w-full text-left text-xs text-slate-700">
              <thead class="text-[11px] font-semibold text-slate-500 uppercase bg-slate-50 border-b border-slate-200">
                <tr>
                  <th class="py-3.5 px-5">Login Time</th>
                  <th class="py-3.5 px-5">Email Attempted</th>
                  <th class="py-3.5 px-5">Status</th>
                  <th class="py-3.5 px-5">Reason</th>
                  <th class="py-3.5 px-5">IP Address</th>
                  <th class="py-3.5 px-5">User Agent</th>
                </tr>
              </thead>
              <tbody class="divide-y divide-slate-100">
                <tr *ngFor="let login of loginHistory" class="hover:bg-slate-50/80 transition">
                  <td class="py-3.5 px-5 text-slate-500 font-mono whitespace-nowrap">{{ login.loggedInAt | date:'short' }}</td>
                  <td class="py-3.5 px-5 font-semibold text-slate-950">{{ login.emailAttempted }}</td>
                  <td class="py-3.5 px-5">
                    <span *ngIf="login.status === 'SUCCESS'" class="inline-flex items-center gap-1 bg-emerald-50 text-emerald-700 border border-emerald-200 text-[10px] px-2.5 py-0.5 rounded-full font-semibold">
                      <span class="material-symbols-outlined text-[12px]">check_circle</span> SUCCESS
                    </span>
                    <span *ngIf="login.status === 'FAILED'" class="inline-flex items-center gap-1 bg-rose-50 text-rose-700 border border-rose-200 text-[10px] px-2.5 py-0.5 rounded-full font-semibold">
                      <span class="material-symbols-outlined text-[12px]">error_outline</span> FAILED
                    </span>
                    <span *ngIf="login.status === 'INACTIVE_ACCOUNT'" class="inline-flex items-center gap-1 bg-amber-50 text-amber-700 border border-amber-200 text-[10px] px-2.5 py-0.5 rounded-full font-semibold">
                      <span class="material-symbols-outlined text-[12px]">block</span> INACTIVE
                    </span>
                  </td>
                  <td class="py-3.5 px-5 text-slate-600">{{ login.failureReason || '—' }}</td>
                  <td class="py-3.5 px-5 text-slate-500 font-mono whitespace-nowrap">{{ login.ipAddress || '—' }}</td>
                  <td class="py-3.5 px-5 text-slate-500 max-w-xs truncate">{{ login.userAgent || '—' }}</td>
                </tr>
              </tbody>
            </table>
          </div>

          <div *ngIf="loginTotalPages > 1" class="px-5 py-3 bg-slate-50 border-t border-slate-200 flex items-center justify-between text-xs text-slate-600">
            <span>Page {{ loginPage + 1 }} of {{ loginTotalPages }}</span>
            <div class="flex gap-2">
              <button (click)="loginPage = loginPage - 1; loadLoginHistory()" [disabled]="loginPage === 0" class="px-3 py-1.5 rounded-lg bg-white border border-slate-200 disabled:opacity-40 text-slate-700 hover:bg-slate-100">Previous</button>
              <button (click)="loginPage = loginPage + 1; loadLoginHistory()" [disabled]="loginPage + 1 >= loginTotalPages" class="px-3 py-1.5 rounded-lg bg-white border border-slate-200 disabled:opacity-40 text-slate-700 hover:bg-slate-100">Next</button>
            </div>
          </div>
        </div>
      </div>

    </div>
  `
})
export class AuditViewerComponent implements OnInit {
  private roleService = inject(RoleService);

  readonly entityTypes = [
    'User',
    'Team',
    'Role',
    'Contact',
    'Product',
    'ProductCategory',
    'Task',
    'FollowUp',
    'Meeting',
    'Activity',
    'Campaign',
    'CampaignMember',
    'SupportTicket',
    'CompanySettings',
    'SecurityPolicy',
    'SystemBackupLog'
  ];

  activeTab: 'AUDIT' | 'LOGINS' = 'AUDIT';
  isLoading = false;
  errorMessage = '';

  auditLogs: AuditLogResponse[] = [];
  auditPage = 0;
  auditTotalPages = 0;
  entityTypeFilter = '';
  actionFilter = '';

  loginHistory: LoginHistoryResponse[] = [];
  loginPage = 0;
  loginTotalPages = 0;
  loginStatusFilter: '' | LoginStatus = '';
  loginEmailFilter = '';

  ngOnInit() {
    this.loadAuditLogs();
  }

  switchTab(tab: 'AUDIT' | 'LOGINS') {
    this.activeTab = tab;
    if (tab === 'AUDIT') {
      this.loadAuditLogs();
    } else {
      this.loadLoginHistory();
    }
  }

  loadAuditLogs() {
    this.isLoading = true;
    this.errorMessage = '';
    this.roleService.searchAuditLogs(this.auditPage, 15, this.entityTypeFilter || undefined, this.actionFilter || undefined).subscribe({
      next: (res) => {
        this.isLoading = false;
        this.auditLogs = res?.data?.content || [];
        this.auditTotalPages = res?.data?.totalPages || 0;
      },
      error: (err) => {
        this.isLoading = false;
        this.errorMessage = err?.error?.message || 'Failed to load audit logs.';
      }
    });
  }

  loadLoginHistory() {
    this.isLoading = true;
    this.errorMessage = '';
    this.roleService.searchLoginHistory(
      this.loginPage,
      15,
      this.loginStatusFilter || undefined,
      this.loginEmailFilter || undefined
    ).subscribe({
      next: (res) => {
        this.isLoading = false;
        this.loginHistory = res?.data?.content || [];
        this.loginTotalPages = res?.data?.totalPages || 0;
      },
      error: (err) => {
        this.isLoading = false;
        this.errorMessage = err?.error?.message || 'Failed to load login history.';
      }
    });
  }
}
