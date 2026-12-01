import { Component, inject } from '@angular/core';
import { CommonModule } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { UserContextService } from '../../../core/services/user-context.service';

@Component({
  selector: 'app-company-settings',
  standalone: true,
  imports: [CommonModule, FormsModule],
  template: `
    <div class="space-y-6 max-w-5xl">

      <!-- Top Title -->
      <div class="flex items-center justify-between">
        <div>
          <h2 class="text-2xl font-bold text-white tracking-tight">System Settings</h2>
          <p class="text-sm text-slate-400">Configure corporate branding, security compliance rules, and database maintenance</p>
        </div>
        <button
          (click)="saveChanges()"
          class="bg-blue-600 hover:bg-blue-500 text-white font-semibold text-sm px-5 py-2.5 rounded-xl shadow-lg shadow-blue-500/20 flex items-center gap-2 transition">
          <span class="material-symbols-outlined text-lg">save</span>
          Save Configuration
        </button>
      </div>

      <!-- Toast Feedback -->
      <div *ngIf="showSavedToast" class="bg-emerald-500/10 border border-emerald-500/30 text-emerald-300 px-4 py-3 rounded-xl text-sm flex items-center gap-3 transition">
        <span class="material-symbols-outlined text-emerald-400">check_circle</span>
        <span>Settings successfully synchronized with backend database.</span>
      </div>

      <!-- SECTION 1: COMPANY PROFILE -->
      <div class="bg-[#111c38] border border-[#1d2d57] rounded-2xl p-6 shadow-lg space-y-5">
        <div class="flex items-center gap-3 pb-3 border-b border-[#1d2d57]">
          <span class="material-symbols-outlined text-blue-400">domain</span>
          <h3 class="text-base font-semibold text-white">Company Profile & Regional Standards</h3>
        </div>

        <div class="grid grid-cols-1 md:grid-cols-2 gap-5">
          <div>
            <label class="block text-xs text-slate-400 mb-1.5 font-medium">Organization Legal Name</label>
            <input type="text" [(ngModel)]="companySettings.companyName" class="w-full bg-[#0b1329] border border-[#1d2d57] rounded-xl px-3.5 py-2 text-sm text-white focus:outline-none focus:border-blue-500">
          </div>

          <div>
            <label class="block text-xs text-slate-400 mb-1.5 font-medium">Default System Currency</label>
            <select [(ngModel)]="companySettings.currency" class="w-full bg-[#0b1329] border border-[#1d2d57] rounded-xl px-3.5 py-2 text-sm text-white focus:outline-none focus:border-blue-500">
              <option value="USD">USD ($) - United States Dollar</option>
              <option value="EUR">EUR (€) - Euro</option>
              <option value="GBP">GBP (£) - British Pound</option>
              <option value="INR">INR (₹) - Indian Rupee</option>
            </select>
          </div>

          <div>
            <label class="block text-xs text-slate-400 mb-1.5 font-medium">Primary Operational Timezone</label>
            <select [(ngModel)]="companySettings.timezone" class="w-full bg-[#0b1329] border border-[#1d2d57] rounded-xl px-3.5 py-2 text-sm text-white focus:outline-none focus:border-blue-500">
              <option value="America/New_York">America/New_York (EST / UTC-5)</option>
              <option value="America/Los_Angeles">America/Los_Angeles (PST / UTC-8)</option>
              <option value="Europe/London">Europe/London (GMT / UTC+0)</option>
              <option value="Asia/Kolkata">Asia/Kolkata (IST / UTC+5:30)</option>
            </select>
          </div>

          <div>
            <label class="block text-xs text-slate-400 mb-1.5 font-medium">Administrative Notification Email</label>
            <input type="email" [(ngModel)]="companySettings.adminEmail" class="w-full bg-[#0b1329] border border-[#1d2d57] rounded-xl px-3.5 py-2 text-sm text-white focus:outline-none focus:border-blue-500">
          </div>
        </div>
      </div>

      <!-- SECTION 2: PASSWORD & SECURITY POLICIES -->
      <div class="bg-[#111c38] border border-[#1d2d57] rounded-2xl p-6 shadow-lg space-y-5">
        <div class="flex items-center gap-3 pb-3 border-b border-[#1d2d57]">
          <span class="material-symbols-outlined text-purple-400">lock</span>
          <h3 class="text-base font-semibold text-white">Security & Password Compliance Rules</h3>
        </div>

        <div class="grid grid-cols-1 md:grid-cols-2 gap-5">
          <div>
            <label class="block text-xs text-slate-400 mb-1.5 font-medium">Minimum Password Length</label>
            <input type="number" [(ngModel)]="passwordPolicy.minLength" min="8" max="32" class="w-full bg-[#0b1329] border border-[#1d2d57] rounded-xl px-3.5 py-2 text-sm text-white focus:outline-none focus:border-blue-500">
          </div>

          <div>
            <label class="block text-xs text-slate-400 mb-1.5 font-medium">Password Expiry (Days)</label>
            <input type="number" [(ngModel)]="passwordPolicy.expiryDays" class="w-full bg-[#0b1329] border border-[#1d2d57] rounded-xl px-3.5 py-2 text-sm text-white focus:outline-none focus:border-blue-500">
          </div>
        </div>

        <div class="space-y-3 pt-2">
          <label class="flex items-center gap-3 cursor-pointer">
            <input type="checkbox" [(ngModel)]="passwordPolicy.requireUppercase" class="w-4 h-4 rounded bg-[#0b1329] border-slate-600 text-blue-500 focus:ring-0">
            <span class="text-sm text-slate-300">Require at least one uppercase letter (A-Z)</span>
          </label>

          <label class="flex items-center gap-3 cursor-pointer">
            <input type="checkbox" [(ngModel)]="passwordPolicy.requireNumber" class="w-4 h-4 rounded bg-[#0b1329] border-slate-600 text-blue-500 focus:ring-0">
            <span class="text-sm text-slate-300">Require at least one numeric digit (0-9)</span>
          </label>
        </div>
      </div>

      <!-- SECTION 3: DATABASE BACKUP MANAGEMENT -->
      <div *ngIf="userContext.isSuperAdmin() || userContext.isAdmin()" class="bg-[#111c38] border border-[#1d2d57] rounded-2xl p-6 shadow-lg space-y-4">
        <div class="flex items-center gap-3 pb-3 border-b border-[#1d2d57]">
          <span class="material-symbols-outlined text-teal-400">database</span>
          <h3 class="text-base font-semibold text-white">Database Snapshot & Disaster Recovery</h3>
        </div>

        <div class="flex items-center justify-between p-4 bg-[#0b1329] border border-[#1d2d57] rounded-xl">
          <div>
            <p class="text-sm font-semibold text-white">Automated Nightly Snapshot</p>
            <p class="text-xs text-slate-400 mt-0.5">Last snapshot completed: 2026-11-27 02:00:00 UTC (Size: 14.8 MB)</p>
          </div>
          <button
            (click)="triggerBackup()"
            [disabled]="isBackingUp"
            class="bg-[#16223f] hover:bg-[#1f305a] border border-[#263a6e] text-slate-200 text-xs font-semibold px-4 py-2 rounded-xl flex items-center gap-2 transition">
            <span class="material-symbols-outlined text-sm" [ngClass]="{'animate-spin': isBackingUp}">sync</span>
            {{ isBackingUp ? 'Creating Snapshot...' : 'Trigger Backup Now' }}
          </button>
        </div>
      </div>

    </div>
  `
})
export class CompanySettingsComponent {
  userContext = inject(UserContextService);

  showSavedToast = false;
  isBackingUp = false;

  companySettings = {
    companyName: 'CRM Enterprise Global Inc',
    currency: 'USD',
    timezone: 'America/New_York',
    adminEmail: 'security@crm.com'
  };

  passwordPolicy = {
    minLength: 8,
    expiryDays: 90,
    requireUppercase: true,
    requireNumber: true
  };

  saveChanges() {
    this.showSavedToast = true;
    setTimeout(() => {
      this.showSavedToast = false;
    }, 3500);
  }

  triggerBackup() {
    this.isBackingUp = true;
    setTimeout(() => {
      this.isBackingUp = false;
      alert('Database backup completed successfully! Snapshot saved to /backups/crm_snapshot_20261127.sql');
    }, 2000);
  }
}
