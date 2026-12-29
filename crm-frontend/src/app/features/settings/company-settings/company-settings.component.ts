import { Component, OnInit, inject, signal, ChangeDetectionStrategy } from '@angular/core';
import { CommonModule } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { finalize, forkJoin } from 'rxjs';
import { UserContextService } from '../../../core/services/user-context.service';
import { SettingsService } from '../../../core/services/settings.service';
import { CompanySettings, SecurityPolicy, SystemBackupResponse } from '../../../core/models/settings.model';

@Component({
  changeDetection: ChangeDetectionStrategy.Eager,
  selector: 'app-company-settings',
  standalone: true,
  imports: [CommonModule, FormsModule],
  template: `
    <div class="space-y-6 max-w-[1400px] mx-auto text-slate-900">

      <!-- HEADER -->
      <div class="flex flex-wrap items-end justify-between gap-4">
        <div>
          <p class="text-sm font-medium text-blue-700">Configuration</p>
          <h2 class="mt-1 text-2xl font-semibold tracking-tight text-slate-950">System Settings &amp; Security Policies</h2>
          <p class="mt-1 text-sm text-slate-500">
            Manage organization profile, password compliance rules, and database recovery snapshots.
          </p>
        </div>

        <div class="flex flex-wrap items-center gap-3">
          @if (canManageSettings()) {
            <div class="bg-slate-100 border border-slate-200 p-1 rounded-xl flex items-center gap-1">
              <button
                (click)="activeTab.set('COMPANY')"
                [ngClass]="activeTab() === 'COMPANY' ? 'bg-white text-blue-700 font-semibold shadow-xs' : 'text-slate-600 hover:text-slate-900'"
                class="px-3.5 py-1.5 rounded-lg text-xs transition">
                Company Profile
              </button>
              <button
                (click)="activeTab.set('SECURITY')"
                [ngClass]="activeTab() === 'SECURITY' ? 'bg-white text-blue-700 font-semibold shadow-xs' : 'text-slate-600 hover:text-slate-900'"
                class="px-3.5 py-1.5 rounded-lg text-xs transition">
                Security Rules
              </button>
              <button
                (click)="activeTab.set('BACKUPS')"
                [ngClass]="activeTab() === 'BACKUPS' ? 'bg-white text-blue-700 font-semibold shadow-xs' : 'text-slate-600 hover:text-slate-900'"
                class="px-3.5 py-1.5 rounded-lg text-xs transition">
                Backup Snapshots
              </button>
            </div>

            @if (activeTab() !== 'BACKUPS') {
              <button
                (click)="saveChanges()"
                [disabled]="isSaving()"
                class="bg-blue-700 hover:bg-blue-800 disabled:opacity-50 text-white font-semibold text-sm px-4 py-2.5 rounded-xl shadow-sm flex items-center gap-2 transition">
                <span class="material-symbols-outlined text-base">save</span>
                <span>{{ isSaving() ? 'Saving...' : 'Save Configuration' }}</span>
              </button>
            }
          }
        </div>
      </div>

      <!-- BANNERS -->
      @if (errorMessage()) {
        <div class="bg-rose-50 border border-rose-200 text-rose-700 px-4 py-3 rounded-xl text-xs flex items-center justify-between">
          <span>{{ errorMessage() }}</span>
          <button (click)="errorMessage.set('')" class="font-semibold text-rose-600 hover:text-rose-900">Dismiss</button>
        </div>
      }
      @if (successMessage()) {
        <div class="bg-emerald-50 border border-emerald-200 text-emerald-800 px-4 py-3 rounded-xl text-xs flex items-center justify-between">
          <div class="flex items-center gap-2">
            <span class="material-symbols-outlined text-base text-emerald-600">check_circle</span>
            <span>{{ successMessage() }}</span>
          </div>
          <button (click)="successMessage.set('')" class="font-semibold text-emerald-700 hover:text-emerald-950">Dismiss</button>
        </div>
      }

      @if (!canManageSettings()) {
        <div class="p-3.5 rounded-xl bg-blue-50 border border-blue-200 text-blue-800 text-xs">
          Read-only workspace view. Only Administrators can modify company profile and security policies.
        </div>
      }

      <!-- TAB 1: COMPANY PROFILE -->
      @if (activeTab() === 'COMPANY') {
        <div class="grid grid-cols-1 lg:grid-cols-2 gap-5">

          <!-- Card A: Identity & Contact -->
          <div class="bg-white border border-slate-200/80 rounded-2xl p-6 shadow-xs space-y-4">
            <div class="flex items-center justify-between pb-3 border-b border-slate-200">
              <div class="flex items-center gap-2.5">
                <span class="material-symbols-outlined text-blue-700 text-xl">domain</span>
                <h3 class="text-sm font-semibold text-slate-950">Organization Identity</h3>
              </div>
              @if (companySettings.updatedByName) {
                <span class="text-[11px] text-slate-500">Updated by {{ companySettings.updatedByName }}</span>
              }
            </div>

            <div class="space-y-4">
              <div>
                <label class="block text-xs text-slate-700 mb-1.5 font-medium">Display Organization Name *</label>
                <input type="text" [(ngModel)]="companySettings.companyName" [disabled]="!canManageSettings()"
                       class="w-full bg-white border border-slate-300 rounded-xl px-3.5 py-2 text-xs text-slate-900 focus:outline-none focus:border-blue-600 focus:ring-2 focus:ring-blue-100 disabled:bg-slate-50 disabled:opacity-70">
              </div>

              <div>
                <label class="block text-xs text-slate-700 mb-1.5 font-medium">Registered Legal Entity Name</label>
                <input type="text" [(ngModel)]="companySettings.legalName" [disabled]="!canManageSettings()"
                       placeholder="e.g. Acme Global Technologies Inc."
                       class="w-full bg-white border border-slate-300 rounded-xl px-3.5 py-2 text-xs text-slate-900 focus:outline-none focus:border-blue-600 focus:ring-2 focus:ring-blue-100 disabled:bg-slate-50 disabled:opacity-70">
              </div>

              <div>
                <label class="block text-xs text-slate-700 mb-1.5 font-medium">Company Website</label>
                <input type="url" [(ngModel)]="companySettings.websiteUrl" [disabled]="!canManageSettings()"
                       placeholder="https://company.com"
                       class="w-full bg-white border border-slate-300 rounded-xl px-3.5 py-2 text-xs text-slate-900 focus:outline-none focus:border-blue-600 focus:ring-2 focus:ring-blue-100 disabled:bg-slate-50 disabled:opacity-70">
              </div>

              <div class="grid grid-cols-1 sm:grid-cols-2 gap-4">
                <div>
                  <label class="block text-xs text-slate-700 mb-1.5 font-medium">Customer Support Email</label>
                  <input type="email" [(ngModel)]="companySettings.supportEmail" [disabled]="!canManageSettings()"
                         placeholder="support@company.com"
                         class="w-full bg-white border border-slate-300 rounded-xl px-3.5 py-2 text-xs text-slate-900 focus:outline-none focus:border-blue-600 focus:ring-2 focus:ring-blue-100 disabled:bg-slate-50 disabled:opacity-70">
                </div>

                <div>
                  <label class="block text-xs text-slate-700 mb-1.5 font-medium">Admin Alert Email</label>
                  <input type="email" [(ngModel)]="companySettings.adminNotificationEmail" [disabled]="!canManageSettings()"
                         placeholder="security@company.com"
                         class="w-full bg-white border border-slate-300 rounded-xl px-3.5 py-2 text-xs text-slate-900 focus:outline-none focus:border-blue-600 focus:ring-2 focus:ring-blue-100 disabled:bg-slate-50 disabled:opacity-70">
                </div>
              </div>
            </div>
          </div>

          <!-- Card B: Regional & Fiscal -->
          <div class="bg-white border border-slate-200/80 rounded-2xl p-6 shadow-xs space-y-4">
            <div class="flex items-center gap-2.5 pb-3 border-b border-slate-200">
              <span class="material-symbols-outlined text-emerald-700 text-xl">public</span>
              <h3 class="text-sm font-semibold text-slate-950">Regional, Currency &amp; Fiscal Standards</h3>
            </div>

            <div class="space-y-4">
              <div>
                <label class="block text-xs text-slate-700 mb-1.5 font-medium">Default System Currency</label>
                <select [(ngModel)]="companySettings.defaultCurrency" [disabled]="!canManageSettings()"
                        class="w-full bg-white border border-slate-300 rounded-xl px-3.5 py-2 text-xs text-slate-900 focus:outline-none focus:border-blue-600 disabled:bg-slate-50 disabled:opacity-70">
                  <option value="USD">USD ($) — United States Dollar</option>
                  <option value="EUR">EUR (€) — Euro</option>
                  <option value="GBP">GBP (£) — British Pound</option>
                  <option value="INR">INR (₹) — Indian Rupee</option>
                </select>
              </div>

              <div>
                <label class="block text-xs text-slate-700 mb-1.5 font-medium">Primary Operational Timezone</label>
                <select [(ngModel)]="companySettings.defaultTimezone" [disabled]="!canManageSettings()"
                        class="w-full bg-white border border-slate-300 rounded-xl px-3.5 py-2 text-xs text-slate-900 focus:outline-none focus:border-blue-600 disabled:bg-slate-50 disabled:opacity-70">
                  <option value="America/New_York">America/New_York (EST / UTC-5)</option>
                  <option value="America/Los_Angeles">America/Los_Angeles (PST / UTC-8)</option>
                  <option value="Europe/London">Europe/London (GMT / UTC+0)</option>
                  <option value="Asia/Kolkata">Asia/Kolkata (IST / UTC+5:30)</option>
                  <option value="UTC">UTC (Coordinated Universal Time)</option>
                </select>
              </div>

              <div class="grid grid-cols-1 sm:grid-cols-2 gap-4">
                <div>
                  <label class="block text-xs text-slate-700 mb-1.5 font-medium">Display Date Format</label>
                  <select [(ngModel)]="companySettings.dateFormat" [disabled]="!canManageSettings()"
                          class="w-full bg-white border border-slate-300 rounded-xl px-3.5 py-2 text-xs text-slate-900 focus:outline-none focus:border-blue-600 disabled:bg-slate-50 disabled:opacity-70">
                    <option value="yyyy-MM-dd">YYYY-MM-DD (2026-12-09)</option>
                    <option value="dd/MM/yyyy">DD/MM/YYYY (09/12/2026)</option>
                    <option value="MM/dd/yyyy">MM/DD/YYYY (12/09/2026)</option>
                  </select>
                </div>

                <div>
                  <label class="block text-xs text-slate-700 mb-1.5 font-medium">Fiscal Year Start Month</label>
                  <select [(ngModel)]="companySettings.fiscalYearStartMonth" [disabled]="!canManageSettings()"
                          class="w-full bg-white border border-slate-300 rounded-xl px-3.5 py-2 text-xs text-slate-900 focus:outline-none focus:border-blue-600 disabled:bg-slate-50 disabled:opacity-70">
                    @for (m of months; track m.value) {
                      <option [ngValue]="m.value">{{ m.label }}</option>
                    }
                  </select>
                </div>
              </div>
            </div>
          </div>
        </div>
      }

      <!-- TAB 2: SECURITY & AUTH RULES -->
      @if (activeTab() === 'SECURITY' && canManageSettings()) {
        <div class="grid grid-cols-1 lg:grid-cols-2 gap-5">

          <!-- Card A: Password Complexity -->
          <div class="bg-white border border-slate-200/80 rounded-2xl p-6 shadow-xs space-y-5">
            <div class="flex items-center gap-2.5 pb-3 border-b border-slate-200">
              <span class="material-symbols-outlined text-amber-600 text-xl">password</span>
              <h3 class="text-sm font-semibold text-slate-950">Password Complexity &amp; Rotation</h3>
            </div>

            <div class="grid grid-cols-2 gap-4">
              <div>
                <label class="block text-xs text-slate-700 mb-1.5 font-medium">Minimum Length (chars)</label>
                <input type="number" [(ngModel)]="securityPolicy.minPasswordLength" min="8" max="64"
                       class="w-full bg-white border border-slate-300 rounded-xl px-3.5 py-2 text-xs text-slate-900 focus:outline-none focus:border-blue-600">
              </div>
              <div>
                <label class="block text-xs text-slate-700 mb-1.5 font-medium">Password Expiry (days)</label>
                <input type="number" [(ngModel)]="securityPolicy.passwordExpiryDays" min="0" max="3650"
                       class="w-full bg-white border border-slate-300 rounded-xl px-3.5 py-2 text-xs text-slate-900 focus:outline-none focus:border-blue-600">
              </div>
            </div>

            <div class="space-y-2.5 pt-1">
              <label class="flex items-center gap-3 p-3 rounded-xl bg-slate-50 border border-slate-200 cursor-pointer hover:bg-slate-100/70">
                <input type="checkbox" [(ngModel)]="securityPolicy.requireUppercase" class="accent-blue-700 w-4 h-4">
                <span class="text-xs text-slate-800">Require at least one uppercase letter (A–Z)</span>
              </label>
              <label class="flex items-center gap-3 p-3 rounded-xl bg-slate-50 border border-slate-200 cursor-pointer hover:bg-slate-100/70">
                <input type="checkbox" [(ngModel)]="securityPolicy.requireLowercase" class="accent-blue-700 w-4 h-4">
                <span class="text-xs text-slate-800">Require at least one lowercase letter (a–z)</span>
              </label>
              <label class="flex items-center gap-3 p-3 rounded-xl bg-slate-50 border border-slate-200 cursor-pointer hover:bg-slate-100/70">
                <input type="checkbox" [(ngModel)]="securityPolicy.requireNumber" class="accent-blue-700 w-4 h-4">
                <span class="text-xs text-slate-800">Require at least one numeric digit (0–9)</span>
              </label>
              <label class="flex items-center gap-3 p-3 rounded-xl bg-slate-50 border border-slate-200 cursor-pointer hover:bg-slate-100/70">
                <input type="checkbox" [(ngModel)]="securityPolicy.requireSpecialChar" class="accent-blue-700 w-4 h-4">
                <span class="text-xs text-slate-800">Require at least one special symbol (!&#64;#$%)</span>
              </label>
            </div>
          </div>

          <!-- Card B: Session & Access Protection -->
          <div class="bg-white border border-slate-200/80 rounded-2xl p-6 shadow-xs space-y-5">
            <div class="flex items-center gap-2.5 pb-3 border-b border-slate-200">
              <span class="material-symbols-outlined text-blue-700 text-xl">shield_lock</span>
              <h3 class="text-sm font-semibold text-slate-950">Session, Lockout &amp; Network Controls</h3>
            </div>

            <div class="grid grid-cols-1 sm:grid-cols-3 gap-4">
              <div>
                <label class="block text-xs text-slate-700 mb-1.5 font-medium">Max Failed Logins</label>
                <input type="number" [(ngModel)]="securityPolicy.maxFailedLoginAttempts" min="1" max="20"
                       class="w-full bg-white border border-slate-300 rounded-xl px-3.5 py-2 text-xs text-slate-900 focus:outline-none focus:border-blue-600">
              </div>
              <div>
                <label class="block text-xs text-slate-700 mb-1.5 font-medium">Lockout (mins)</label>
                <input type="number" [(ngModel)]="securityPolicy.lockoutDurationMinutes" min="1" max="1440"
                       class="w-full bg-white border border-slate-300 rounded-xl px-3.5 py-2 text-xs text-slate-900 focus:outline-none focus:border-blue-600">
              </div>
              <div>
                <label class="block text-xs text-slate-700 mb-1.5 font-medium">Session Timeout (mins)</label>
                <input type="number" [(ngModel)]="securityPolicy.sessionTimeoutMinutes" min="5" max="43200"
                       class="w-full bg-white border border-slate-300 rounded-xl px-3.5 py-2 text-xs text-slate-900 focus:outline-none focus:border-blue-600">
              </div>
            </div>

            <div class="space-y-2.5">
              <label class="flex items-center gap-3 p-3 rounded-xl bg-slate-50 border border-slate-200 cursor-pointer hover:bg-slate-100/70">
                <input type="checkbox" [(ngModel)]="securityPolicy.enforceTwoFactor" class="accent-amber-600 w-4 h-4">
                <span class="text-xs text-slate-800">Enforce Two-Factor Authentication across all accounts</span>
              </label>

              <label class="flex items-center gap-3 p-3 rounded-xl bg-slate-50 border border-slate-200 cursor-pointer hover:bg-slate-100/70">
                <input type="checkbox" [(ngModel)]="securityPolicy.ipAllowlistEnabled" class="accent-amber-600 w-4 h-4">
                <span class="text-xs text-slate-800">Restrict access to approved IP ranges</span>
              </label>
            </div>

            @if (securityPolicy.ipAllowlistEnabled) {
              <div>
                <label class="block text-xs text-slate-700 mb-1.5 font-medium">Allowed IP Ranges (comma-separated CIDR or IPs) *</label>
                <input type="text" [(ngModel)]="securityPolicy.allowedIpRanges" placeholder="e.g. 10.0.0.0/8, 192.168.1.50"
                       class="w-full bg-white border border-slate-300 rounded-xl px-3.5 py-2 text-xs text-slate-900 focus:outline-none focus:border-blue-600">
              </div>
            }
          </div>
        </div>
      }

      <!-- TAB 3: DATABASE BACKUPS -->
      @if (activeTab() === 'BACKUPS' && canManageSettings()) {
        <div class="bg-white border border-slate-200/80 rounded-2xl p-6 shadow-xs space-y-4">
          <div class="flex flex-wrap items-center justify-between gap-4 pb-3 border-b border-slate-200">
            <div class="flex items-center gap-2.5">
              <span class="material-symbols-outlined text-emerald-700 text-xl">database</span>
              <div>
                <h3 class="text-sm font-semibold text-slate-950">Database Snapshots &amp; Recovery History</h3>
                <p class="text-[11px] text-slate-500">Trigger on-demand MySQL state snapshots and inspect previous checkpoints.</p>
              </div>
            </div>

            <div class="flex items-center gap-2">
              <input type="text" [(ngModel)]="backupNote" placeholder="Optional snapshot note..."
                     class="bg-white border border-slate-300 rounded-xl px-3 py-2 text-xs text-slate-900 w-56 focus:outline-none focus:border-blue-600">
              <button
                (click)="triggerBackup()"
                [disabled]="isBackingUp()"
                class="bg-blue-700 hover:bg-blue-800 disabled:opacity-50 text-white text-xs font-semibold px-4 py-2 rounded-xl flex items-center gap-2 transition">
                <span class="material-symbols-outlined text-sm" [ngClass]="{'animate-spin': isBackingUp()}">sync</span>
                <span>{{ isBackingUp() ? 'Creating...' : 'Create Snapshot' }}</span>
              </button>
            </div>
          </div>

          @if (backups().length === 0) {
            <p class="text-sm text-slate-500 py-8 text-center">No backup snapshots recorded yet.</p>
          } @else {
            <div class="overflow-x-auto border border-slate-200 rounded-xl">
              <table class="w-full text-left text-xs text-slate-700">
                <thead class="text-[11px] font-semibold text-slate-500 uppercase bg-slate-50 border-b border-slate-200">
                  <tr>
                    <th class="py-3 px-4">Snapshot File</th>
                    <th class="py-3 px-4">Type</th>
                    <th class="py-3 px-4">Size</th>
                    <th class="py-3 px-4">Triggered By</th>
                    <th class="py-3 px-4">Notes</th>
                    <th class="py-3 px-4">Status</th>
                    <th class="py-3 px-4">Created</th>
                  </tr>
                </thead>
                <tbody class="divide-y divide-slate-100">
                  @for (b of backups(); track b.id) {
                    <tr class="hover:bg-slate-50/80">
                      <td class="py-3 px-4 font-mono text-slate-950 font-semibold">{{ b.snapshotName }}</td>
                      <td class="py-3 px-4">{{ b.triggerType }}</td>
                      <td class="py-3 px-4">{{ (b.sizeBytes / 1048576) | number:'1.1-2' }} MB</td>
                      <td class="py-3 px-4">{{ b.triggeredByName || 'System' }}</td>
                      <td class="py-3 px-4 text-slate-500">{{ b.notes || '—' }}</td>
                      <td class="py-3 px-4">
                        <span class="px-2 py-0.5 rounded-full bg-emerald-50 text-emerald-700 border border-emerald-200 font-semibold text-[10px]">{{ b.status }}</span>
                      </td>
                      <td class="py-3 px-4 text-slate-500">{{ b.createdAt | date:'medium' }}</td>
                    </tr>
                  }
                </tbody>
              </table>
            </div>
          }
        </div>
      }
    </div>
  `
})
export class CompanySettingsComponent implements OnInit {
  private readonly settingsService = inject(SettingsService);
  readonly userContext = inject(UserContextService);

  readonly activeTab = signal<'COMPANY' | 'SECURITY' | 'BACKUPS'>('COMPANY');
  readonly errorMessage = signal<string>('');
  readonly successMessage = signal<string>('');
  readonly isSaving = signal<boolean>(false);
  readonly isBackingUp = signal<boolean>(false);
  readonly backups = signal<SystemBackupResponse[]>([]);

  backupNote = '';

  readonly months = [
    { value: 1, label: 'January' },
    { value: 2, label: 'February' },
    { value: 3, label: 'March' },
    { value: 4, label: 'April (India/UK Fiscal)' },
    { value: 5, label: 'May' },
    { value: 6, label: 'June' },
    { value: 7, label: 'July' },
    { value: 8, label: 'August' },
    { value: 9, label: 'September' },
    { value: 10, label: 'October' },
    { value: 11, label: 'November' },
    { value: 12, label: 'December' }
  ];

  companySettings: CompanySettings = {
    companyName: 'CRM Enterprise Global Inc',
    legalName: '',
    defaultCurrency: 'USD',
    defaultTimezone: 'America/New_York',
    dateFormat: 'yyyy-MM-dd',
    fiscalYearStartMonth: 1,
    supportEmail: '',
    adminNotificationEmail: '',
    websiteUrl: ''
  };

  securityPolicy: SecurityPolicy = {
    minPasswordLength: 8,
    passwordExpiryDays: 90,
    requireUppercase: true,
    requireLowercase: true,
    requireNumber: true,
    requireSpecialChar: false,
    maxFailedLoginAttempts: 5,
    lockoutDurationMinutes: 15,
    sessionTimeoutMinutes: 480,
    enforceTwoFactor: false,
    ipAllowlistEnabled: false,
    allowedIpRanges: ''
  };

  ngOnInit(): void {
    this.settingsService.getCompanySettings().subscribe({
      next: res => {
        if (res.data) this.companySettings = res.data;
      },
      error: err => this.errorMessage.set(err?.error?.message || 'Failed to load company settings')
    });

    if (this.canManageSettings()) {
      this.settingsService.getSecurityPolicy().subscribe({
        next: res => {
          if (res.data) this.securityPolicy = res.data;
        }
      });
      this.loadBackups();
    }
  }

  canManageSettings(): boolean {
    return this.userContext.isSuperAdmin() || this.userContext.isAdmin();
  }

  loadBackups(): void {
    this.settingsService.getBackups(0, 10).subscribe({
      next: res => this.backups.set(res.data?.content || [])
    });
  }

  saveChanges(): void {
    if (!this.canManageSettings()) return;
    this.errorMessage.set('');
    this.successMessage.set('');
    this.isSaving.set(true);

    forkJoin([
      this.settingsService.updateCompanySettings(this.companySettings),
      this.settingsService.updateSecurityPolicy(this.securityPolicy)
    ])
      .pipe(finalize(() => this.isSaving.set(false)))
      .subscribe({
        next: ([companyRes, policyRes]) => {
          if (companyRes.data) this.companySettings = companyRes.data;
          if (policyRes.data) this.securityPolicy = policyRes.data;
          this.successMessage.set('Company settings and security policies saved successfully.');
        },
        error: err => {
          this.errorMessage.set(err?.error?.message || 'Failed to save configuration.');
        }
      });
  }

  triggerBackup(): void {
    this.isBackingUp.set(true);
    this.errorMessage.set('');
    this.successMessage.set('');

    this.settingsService
      .triggerBackup(this.backupNote.trim() || undefined)
      .pipe(finalize(() => this.isBackingUp.set(false)))
      .subscribe({
        next: res => {
          this.backupNote = '';
          this.successMessage.set(`Snapshot ${res.data?.snapshotName || ''} created.`);
          this.loadBackups();
        },
        error: err => {
          this.errorMessage.set(err?.error?.message || 'Backup snapshot failed.');
        }
      });
  }
}
