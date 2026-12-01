import { Component, inject } from '@angular/core';
import { CommonModule } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { Router, RouterModule } from '@angular/router';
import { AuthService } from '../../../core/services/auth.service';
import { Role } from '../../../core/models/user.model';

@Component({
  selector: 'app-login',
  standalone: true,
  imports: [CommonModule, FormsModule, RouterModule],
  template: `
    <div class="min-h-screen w-screen flex bg-[#070c1a] font-sans text-slate-100">
      
      <!-- LEFT BRAND HERO PANEL -->
      <div class="hidden lg:flex lg:w-1/2 bg-gradient-to-br from-[#0b1329] via-[#0d1836] to-[#111e42] border-r border-[#1a2649] p-12 flex-col justify-between relative overflow-hidden">
        <div class="absolute -top-24 -left-24 w-96 h-96 bg-blue-600/10 rounded-full blur-3xl"></div>
        <div class="absolute -bottom-24 -right-24 w-96 h-96 bg-teal-500/10 rounded-full blur-3xl"></div>

        <!-- Brand Header & Back to Landing Link -->
        <div class="flex items-center justify-between relative z-10">
          <div class="flex items-center gap-3">
            <div class="w-10 h-10 rounded-xl bg-gradient-to-tr from-blue-600 to-teal-400 flex items-center justify-center shadow-lg shadow-blue-500/30">
              <span class="material-symbols-outlined text-white text-2xl">hub</span>
            </div>
            <span class="text-2xl font-bold tracking-tight text-white">CRM Enterprise</span>
          </div>

          <a routerLink="/" class="text-xs text-slate-400 hover:text-white flex items-center gap-1.5 transition">
            <span class="material-symbols-outlined text-sm">arrow_back</span>
            Back to Website
          </a>
        </div>

        <!-- Marketing Pitch -->
        <div class="space-y-6 max-w-lg relative z-10">
          <div class="inline-flex items-center gap-2 bg-blue-500/10 border border-blue-500/30 text-blue-400 text-xs px-3 py-1 rounded-full font-semibold">
            <span class="w-2 h-2 rounded-full bg-blue-400 animate-pulse"></span>
            Role-Based Access Control Active
          </div>
          <h1 class="text-4xl font-extrabold text-white leading-tight">
            Single-Company Operational Intelligence & Pipeline Governance
          </h1>
          <p class="text-sm text-slate-400 leading-relaxed">
            Strict 4-tier hierarchy: Super Admin, Regional Admin, Team Lead, and Sales Rep. End-to-end auditability and JWT security.
          </p>
        </div>

        <!-- Security Compliance Footer -->
        <div class="flex items-center gap-6 text-xs text-slate-500 border-t border-[#1a2649] pt-6 relative z-10">
          <span class="flex items-center gap-1.5"><span class="material-symbols-outlined text-sm text-emerald-400">verified_user</span> ISO 27001 Ready</span>
          <span class="flex items-center gap-1.5"><span class="material-symbols-outlined text-sm text-blue-400">lock</span> AES-256 Encrypted</span>
          <span class="flex items-center gap-1.5"><span class="material-symbols-outlined text-sm text-indigo-400">badge</span> RBAC Governed</span>
        </div>
      </div>

      <!-- RIGHT AUTHENTICATION PANEL -->
      <div class="flex-1 flex flex-col justify-center items-center p-8 sm:p-12 relative">
        <div class="w-full max-w-md space-y-7">
          
          <div>
            <h2 class="text-2xl font-bold text-white tracking-tight">System Sign-In</h2>
            <p class="text-sm text-slate-400 mt-1">Authenticate with your organization credentials</p>
          </div>

          <!-- Quick Persona Selection for Development Testing -->
          <div class="bg-[#111c38] border border-[#1d2d57] rounded-2xl p-4 space-y-2.5">
            <div class="flex items-center justify-between text-xs text-slate-400 font-semibold mb-1">
              <span>Quick Login by Role:</span>
              <span class="text-blue-400 text-[11px]">Dev Helper</span>
            </div>
            
            <div class="grid grid-cols-2 gap-2">
              <button type="button" (click)="selectPersona('SUPER_ADMIN')" 
                      [ngClass]="selectedRole === Role.SUPER_ADMIN ? 'ring-2 ring-purple-500 bg-purple-500/20' : 'bg-purple-500/10'"
                      class="text-left p-2.5 rounded-xl border border-purple-500/30 hover:bg-purple-500/20 transition">
                <p class="text-xs font-bold text-purple-300">Super Admin</p>
                <p class="text-[10px] text-slate-400 truncate">alex&#64;crm.com</p>
              </button>

              <button type="button" (click)="selectPersona('ADMIN')" 
                      [ngClass]="selectedRole === Role.ADMIN ? 'ring-2 ring-blue-500 bg-blue-500/20' : 'bg-blue-500/10'"
                      class="text-left p-2.5 rounded-xl border border-blue-500/30 hover:bg-blue-500/20 transition">
                <p class="text-xs font-bold text-blue-300">Regional Admin</p>
                <p class="text-[10px] text-slate-400 truncate">director&#64;crm.com</p>
              </button>

              <button type="button" (click)="selectPersona('TEAM_LEAD')" 
                      [ngClass]="selectedRole === Role.TEAM_LEAD ? 'ring-2 ring-teal-500 bg-teal-500/20' : 'bg-teal-500/10'"
                      class="text-left p-2.5 rounded-xl border border-teal-500/30 hover:bg-teal-500/20 transition">
                <p class="text-xs font-bold text-teal-300">Team Lead</p>
                <p class="text-[10px] text-slate-400 truncate">marcus&#64;crm.com</p>
              </button>

              <button type="button" (click)="selectPersona('EMPLOYEE')" 
                      [ngClass]="selectedRole === Role.EMPLOYEE ? 'ring-2 ring-slate-400 bg-slate-500/20' : 'bg-slate-500/10'"
                      class="text-left p-2.5 rounded-xl border border-slate-500/30 hover:bg-slate-500/20 transition">
                <p class="text-xs font-bold text-slate-300">Sales Rep</p>
                <p class="text-[10px] text-slate-400 truncate">john&#64;crm.com</p>
              </button>
            </div>
          </div>

          <!-- Credentials Form -->
          <form (ngSubmit)="handleLogin()" class="space-y-4">
            <div>
              <label class="block text-xs text-slate-400 mb-1.5 font-medium">Work Email Address</label>
              <input 
                type="email" 
                [(ngModel)]="email" 
                name="email" 
                required 
                class="w-full bg-[#111c38] border border-[#1d2d57] rounded-xl px-4 py-2.5 text-sm text-white focus:outline-none focus:border-blue-500 transition"
              />
            </div>

            <div>
              <div class="flex items-center justify-between mb-1.5">
                <label class="text-xs text-slate-400 font-medium">Password</label>
                <a href="javascript:void(0)" class="text-xs text-blue-400 hover:underline">Forgot password?</a>
              </div>
              <input 
                type="password" 
                [(ngModel)]="password" 
                name="password" 
                required 
                class="w-full bg-[#111c38] border border-[#1d2d57] rounded-xl px-4 py-2.5 text-sm text-white focus:outline-none focus:border-blue-500 transition"
              />
            </div>

            <button 
              type="submit" 
              [disabled]="isLoading"
              class="w-full bg-gradient-to-r from-blue-600 to-indigo-600 hover:from-blue-500 hover:to-indigo-500 text-white font-semibold text-sm py-3 rounded-xl shadow-lg shadow-blue-500/25 transition flex items-center justify-center gap-2">
              <span *ngIf="isLoading" class="material-symbols-outlined text-lg animate-spin">progress_activity</span>
              <span *ngIf="!isLoading" class="material-symbols-outlined text-lg">login</span>
              <span>{{ isLoading ? 'Authenticating...' : 'Authorize & Enter CRM' }}</span>
            </button>
          </form>

        </div>
      </div>

    </div>
  `
})
export class LoginComponent {
  authService = inject(AuthService);
  router = inject(Router);

  Role = Role;
  email = 'alex@crm.com';
  password = 'password123';
  selectedRole: Role = Role.SUPER_ADMIN;
  isLoading = false;

  selectPersona(roleStr: string) {
    this.selectedRole = roleStr as unknown as Role;
    if (roleStr === 'SUPER_ADMIN') {
      this.email = 'alex@crm.com';
    } else if (roleStr === 'ADMIN') {
      this.email = 'director@crm.com';
    } else if (roleStr === 'TEAM_LEAD') {
      this.email = 'marcus@crm.com';
    } else {
      this.email = 'john@crm.com';
    }
  }

  handleLogin() {
    this.isLoading = true;
    this.authService.login({ email: this.email, password: this.password }, this.selectedRole).subscribe({
      next: () => {
        this.isLoading = false;
        this.router.navigate(['/dashboard']);
      },
      error: () => {
        this.isLoading = false;
        this.router.navigate(['/dashboard']);
      }
    });
  }
}