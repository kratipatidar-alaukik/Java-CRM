import { Component, inject } from '@angular/core';
import { CommonModule } from '@angular/common';
import { FormsModule } from '@angular/forms';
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
          <h2 class="text-2xl font-bold text-white tracking-tight">Security & Audit Center</h2>
          <p class="text-sm text-slate-400">Review system activity trails, user authentication history, and compliance logs</p>
        </div>

        <!-- Tab Switcher -->
        <div class="bg-[#111c38] border border-[#1d2d57] p-1 rounded-xl flex items-center gap-1">
          <button
            (click)="activeTab = 'AUDIT'"
            [ngClass]="activeTab === 'AUDIT' ? 'bg-blue-600 text-white font-semibold shadow' : 'text-slate-400 hover:text-white'"
            class="px-4 py-1.5 rounded-lg text-xs transition">
            Audit Trails
          </button>
          <button
            (click)="activeTab = 'LOGINS'"
            [ngClass]="activeTab === 'LOGINS' ? 'bg-blue-600 text-white font-semibold shadow' : 'text-slate-400 hover:text-white'"
            class="px-4 py-1.5 rounded-lg text-xs transition">
            Login History
          </button>
        </div>
      </div>

      <!-- TAB 1: AUDIT TRAILS -->
      <div *ngIf="activeTab === 'AUDIT'" class="space-y-4">

        <!-- Quick Stats -->
        <div class="grid grid-cols-1 md:grid-cols-3 gap-4">
          <div class="bg-[#111c38] border border-[#1d2d57] rounded-xl p-4">
            <span class="text-xs text-slate-400">Total Logged Actions</span>
            <p class="text-2xl font-bold text-white mt-1">{{ auditLogs.length }} Events</p>
          </div>
          <div class="bg-[#111c38] border border-[#1d2d57] rounded-xl p-4">
            <span class="text-xs text-slate-400">Critical Deletions</span>
            <p class="text-2xl font-bold text-rose-400 mt-1">0 Events</p>
          </div>
          <div class="bg-[#111c38] border border-[#1d2d57] rounded-xl p-4">
            <span class="text-xs text-slate-400">Compliance Status</span>
            <p class="text-2xl font-bold text-emerald-400 mt-1">100% Verified</p>
          </div>
        </div>

        <!-- Audit Table -->
        <div class="bg-[#111c38] border border-[#1d2d57] rounded-2xl overflow-hidden shadow-lg">
          <table class="w-full text-left text-sm text-slate-300">
            <thead class="text-xs text-slate-400 uppercase bg-[#0b1329] border-b border-[#1d2d57]">
              <tr>
                <th class="py-3 px-5">Timestamp</th>
                <th class="py-3 px-5">Actor</th>
                <th class="py-3 px-5">Action</th>
                <th class="py-3 px-5">Target Entity</th>
                <th class="py-3 px-5">Details</th>
                <th class="py-3 px-5">IP Address</th>
              </tr>
            </thead>
            <tbody class="divide-y divide-[#1d2d57]/60">
              <tr *ngFor="let log of auditLogs" class="hover:bg-[#141f3d] transition">
                <td class="py-3 px-5 text-xs text-slate-400 font-mono">{{ log.createdAt }}</td>
                <td class="py-3 px-5 font-medium text-white">{{ log.actorName }}</td>
                <td class="py-3 px-5">
                  <span [ngClass]="{
                    'bg-emerald-500/10 text-emerald-400 border-emerald-500/30': log.action === 'CREATE',
                    'bg-blue-500/10 text-blue-400 border-blue-500/30': log.action === 'UPDATE' || log.action === 'STATUS_CHANGE',
                    'bg-rose-500/10 text-rose-400 border-rose-500/30': log.action === 'DELETE'
                  }" class="border text-[11px] px-2 py-0.5 rounded-full font-bold">
                    {{ log.action }}
                  </span>
                </td>
                <td class="py-3 px-5 text-xs text-slate-300 font-semibold">{{ log.entityType }} #{{ log.entityId }}</td>
                <td class="py-3 px-5 text-xs text-slate-400">{{ log.details }}</td>
                <td class="py-3 px-5 text-xs text-slate-500 font-mono">{{ log.ipAddress }}</td>
              </tr>
            </tbody>
          </table>
        </div>
      </div>

      <!-- TAB 2: LOGIN HISTORY -->
      <div *ngIf="activeTab === 'LOGINS'" class="space-y-4">

        <div class="bg-[#111c38] border border-[#1d2d57] rounded-2xl overflow-hidden shadow-lg">
          <table class="w-full text-left text-sm text-slate-300">
            <thead class="text-xs text-slate-400 uppercase bg-[#0b1329] border-b border-[#1d2d57]">
              <tr>
                <th class="py-3 px-5">Login Time</th>
                <th class="py-3 px-5">Email Attempted</th>
                <th class="py-3 px-5">Status</th>
                <th class="py-3 px-5">IP Address</th>
                <th class="py-3 px-5">Client Browser / OS</th>
              </tr>
            </thead>
            <tbody class="divide-y divide-[#1d2d57]/60">
              <tr *ngFor="let login of loginHistory" class="hover:bg-[#141f3d] transition">
                <td class="py-3 px-5 text-xs text-slate-400 font-mono">{{ login.loggedInAt }}</td>
                <td class="py-3 px-5 font-medium text-white">{{ login.email }}</td>
                <td class="py-3 px-5">
                  <span [ngClass]="{
                    'bg-emerald-500/10 text-emerald-400 border-emerald-500/30': login.status === 'SUCCESS',
                    'bg-rose-500/10 text-rose-400 border-rose-500/30': login.status === 'FAILED'
                  }" class="border text-[11px] px-2.5 py-0.5 rounded-full font-bold inline-flex items-center gap-1.5">
                    <span class="w-1.5 h-1.5 rounded-full" [ngClass]="login.status === 'SUCCESS' ? 'bg-emerald-400' : 'bg-rose-400'"></span>
                    {{ login.status }}
                  </span>
                </td>
                <td class="py-3 px-5 text-xs text-slate-400 font-mono">{{ login.ipAddress }}</td>
                <td class="py-3 px-5 text-xs text-slate-400">{{ login.userAgent }}</td>
              </tr>
            </tbody>
          </table>
        </div>
      </div>

    </div>
  `
})
export class AuditViewerComponent {
  userContext = inject(UserContextService);

  activeTab: 'AUDIT' | 'LOGINS' = 'AUDIT';

  auditLogs: AuditLogItem[] = [
    { id: 101, actorName: 'Alex Morgan', action: 'CREATE', entityType: 'USER', entityId: '5', details: 'Created account for David Kim (EMPLOYEE)', ipAddress: '192.168.1.102', createdAt: '2026-11-27 10:14:22' },
    { id: 102, actorName: 'Sarah Chen', action: 'STATUS_CHANGE', entityType: 'DEAL', entityId: '3', details: 'Moved Vertex AI deal from PROPOSAL to NEGOTIATION', ipAddress: '192.168.1.144', createdAt: '2026-11-27 09:30:11' },
    { id: 103, actorName: 'Alex Morgan', action: 'UPDATE', entityType: 'ROLE_PERMISSION', entityId: '2', details: 'Updated ADMIN role permission: TEAM_MANAGE_MEMBERS', ipAddress: '192.168.1.102', createdAt: '2026-11-26 18:42:05' },
    { id: 104, actorName: 'Marcus Vance', action: 'CREATE', entityType: 'LEAD', entityId: '18', details: 'Added new inbound lead: Acme Global', ipAddress: '10.0.4.88', createdAt: '2026-11-26 14:15:39' }
  ];

  loginHistory: LoginHistoryItem[] = [
    { id: 1, email: 'alex@crm.com', status: 'SUCCESS', ipAddress: '192.168.1.102', userAgent: 'Chrome 131 / Windows 11', loggedInAt: '2026-11-27 10:00:15' },
    { id: 2, email: 'sarah.c@crm.com', status: 'SUCCESS', ipAddress: '192.168.1.144', userAgent: 'Edge 130 / macOS Sonoma', loggedInAt: '2026-11-27 09:12:44' },
    { id: 3, email: 'unknown@test.com', status: 'FAILED', ipAddress: '45.134.20.12', userAgent: 'Python-requests/2.31', loggedInAt: '2026-11-27 04:22:01' },
    { id: 4, email: 'marcus.v@crm.com', status: 'SUCCESS', ipAddress: '10.0.4.88', userAgent: 'Firefox 132 / Windows 11', loggedInAt: '2026-11-26 13:58:30' }
  ];
}
