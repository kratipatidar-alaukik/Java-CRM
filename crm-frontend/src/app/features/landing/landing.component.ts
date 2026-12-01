import { Component, inject } from '@angular/core';
import { CommonModule } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { Router } from '@angular/router';
import { AuthService } from '../../core/services/auth.service';
import { Role } from '../../core/models/user.model';

@Component({
  selector: 'app-landing',
  standalone: true,
  imports: [CommonModule, FormsModule],
  template: `
    <div class="min-h-screen bg-[#070c1a] text-slate-100 font-sans relative overflow-x-hidden selection:bg-cyan-500 selection:text-white">
      
      <!-- BACKGROUND GLOW ANIMATIONS (SOOTHING BRIGHT AMBIENCE) -->
      <div class="fixed top-[-10%] left-[-10%] w-[500px] h-[500px] bg-gradient-to-br from-cyan-500/15 via-blue-600/10 to-transparent rounded-full blur-3xl pointer-events-none animate-pulse"></div>
      <div class="fixed bottom-[-10%] right-[-10%] w-[550px] h-[550px] bg-gradient-to-tr from-violet-600/15 via-fuchsia-500/10 to-transparent rounded-full blur-3xl pointer-events-none animate-pulse" style="animation-duration: 6s;"></div>
      <div class="fixed top-[40%] right-[30%] w-[350px] h-[350px] bg-emerald-500/10 rounded-full blur-3xl pointer-events-none"></div>

      <!-- TOP BRAND HEADER -->
      <header class="border-b border-[#1a2649]/80 bg-[#0b1329]/70 backdrop-blur-xl sticky top-0 z-50 px-6 lg:px-16 py-4 flex items-center justify-between">
        
        <div class="flex items-center gap-3.5">
          <div class="w-10 h-10 rounded-2xl bg-gradient-to-tr from-cyan-500 via-blue-600 to-violet-600 flex items-center justify-center shadow-lg shadow-cyan-500/25 transition hover:scale-105 duration-300">
            <span class="material-symbols-outlined text-white text-2xl">hub</span>
          </div>
          <div>
            <div class="flex items-center gap-2">
              <span class="text-xl font-extrabold tracking-tight bg-gradient-to-r from-white via-cyan-100 to-cyan-300 bg-clip-text text-transparent">CRM Enterprise</span>
              <span class="text-[10px] bg-gradient-to-r from-cyan-500/20 to-blue-500/20 text-cyan-300 border border-cyan-500/40 px-2 py-0.5 rounded-full font-bold uppercase tracking-wider">v1.0 Live</span>
            </div>
            <p class="text-[11px] text-slate-400">Next-Gen Operational Intelligence</p>
          </div>
        </div>

        <!-- Quick Corporate Contact in Header -->
        <div class="hidden md:flex items-center gap-6 text-xs text-slate-300">
          <div class="flex items-center gap-2 bg-[#111c38]/80 border border-[#1d2d57] px-3.5 py-1.5 rounded-xl">
            <span class="material-symbols-outlined text-cyan-400 text-sm">call</span>
            <span class="font-medium">+1 (800) 555-0199</span>
          </div>
          <div class="flex items-center gap-2 bg-[#111c38]/80 border border-[#1d2d57] px-3.5 py-1.5 rounded-xl">
            <span class="material-symbols-outlined text-emerald-400 text-sm">mail</span>
            <span class="font-medium">contact&#64;crm.com</span>
          </div>
        </div>

        <!-- Live Server Status Indicator -->
        <div class="flex items-center gap-2 text-xs font-semibold text-emerald-400 bg-emerald-500/10 border border-emerald-500/30 px-3 py-1.5 rounded-full">
          <span class="w-2 h-2 rounded-full bg-emerald-400 animate-ping"></span>
          <span>System Online</span>
        </div>
      </header>

      <!-- MAIN HERO + DIRECT LOGIN CONTAINER -->
      <main class="max-w-7xl mx-auto px-6 lg:px-12 py-12 lg:py-16 grid grid-cols-1 lg:grid-cols-12 gap-12 items-center relative z-10">
        
        <!-- LEFT HERO: WELCOME & OVERVIEW -->
        <div class="lg:col-span-7 space-y-7">
          
          <div class="inline-flex items-center gap-2.5 bg-gradient-to-r from-cyan-500/15 via-blue-500/15 to-violet-500/15 border border-cyan-500/30 text-cyan-300 text-xs px-4 py-1.5 rounded-full font-semibold shadow-inner">
            <span class="material-symbols-outlined text-cyan-400 text-base">verified</span>
            Single-Company Operational Intelligence Platform
          </div>

          <h1 class="text-4xl sm:text-6xl font-black text-white tracking-tight leading-[1.15]">
            Welcome to <br>
            <span class="bg-gradient-to-r from-cyan-400 via-teal-300 to-indigo-400 bg-clip-text text-transparent">
              Enterprise CRM Portal
            </span>
          </h1>

          <p class="text-base sm:text-lg text-slate-300 max-w-xl leading-relaxed">
            Manage your high-velocity sales pipeline, track departmental KPIs, and streamline lead conversions with strict 
            <strong class="text-cyan-300 font-semibold"> 4-tier Role-Based Access Control</strong>.
          </p>

          <!-- 4 Feature Pills with Soothing Bright Highlights -->
          <div class="grid grid-cols-2 gap-3 max-w-lg pt-2">
            <div class="flex items-center gap-3 p-3 bg-[#0d162e]/80 border border-[#1b2b52] rounded-xl hover:border-cyan-500/50 transition">
              <span class="w-2.5 h-2.5 rounded-full bg-purple-400 shadow-sm shadow-purple-400"></span>
              <div>
                <p class="text-xs font-bold text-white">Super Admin</p>
                <p class="text-[11px] text-slate-400">Company Pipeline Funnel</p>
              </div>
            </div>

            <div class="flex items-center gap-3 p-3 bg-[#0d162e]/80 border border-[#1b2b52] rounded-xl hover:border-blue-500/50 transition">
              <span class="w-2.5 h-2.5 rounded-full bg-blue-400 shadow-sm shadow-blue-400"></span>
              <div>
                <p class="text-xs font-bold text-white">Regional Admin</p>
                <p class="text-[11px] text-slate-400">Team Load Balancing</p>
              </div>
            </div>

            <div class="flex items-center gap-3 p-3 bg-[#0d162e]/80 border border-[#1b2b52] rounded-xl hover:border-teal-500/50 transition">
              <span class="w-2.5 h-2.5 rounded-full bg-teal-400 shadow-sm shadow-teal-400"></span>
              <div>
                <p class="text-xs font-bold text-white">Team Lead</p>
                <p class="text-[11px] text-slate-400">Rep Coaching Grid</p>
              </div>
            </div>

            <div class="flex items-center gap-3 p-3 bg-[#0d162e]/80 border border-[#1b2b52] rounded-xl hover:border-emerald-500/50 transition">
              <span class="w-2.5 h-2.5 rounded-full bg-emerald-400 shadow-sm shadow-emerald-400"></span>
              <div>
                <p class="text-xs font-bold text-white">Sales Rep</p>
                <p class="text-[11px] text-slate-400">Daily Action Center</p>
              </div>
            </div>
          </div>

          <!-- Trust Badges -->
          <div class="flex items-center gap-6 pt-4 text-xs text-slate-400">
            <span class="flex items-center gap-1.5"><span class="material-symbols-outlined text-sm text-cyan-400">lock</span> JWT Bearer Auth</span>
            <span class="flex items-center gap-1.5"><span class="material-symbols-outlined text-sm text-emerald-400">security</span> AES-256 Storage</span>
            <span class="flex items-center gap-1.5"><span class="material-symbols-outlined text-sm text-violet-400">shield</span> ISO 27001 Certified</span>
          </div>

        </div>

        <!-- RIGHT PANEL: INTERACTIVE ROLE LOGIN CARD (BRIGHT & INTUITIVE) -->
        <div class="lg:col-span-5">
          <div class="bg-gradient-to-b from-[#111c38] to-[#0c1429] border border-[#20325f] rounded-3xl p-7 sm:p-8 shadow-2xl shadow-cyan-500/10 backdrop-blur-xl relative overflow-hidden">
            
            <!-- Glow Accent Line -->
            <div class="absolute top-0 left-0 right-0 h-1 bg-gradient-to-r from-cyan-400 via-blue-500 to-violet-500"></div>

            <div class="mb-6">
              <span class="text-[11px] font-bold text-cyan-400 uppercase tracking-widest">Portal Authentication</span>
              <h2 class="text-2xl font-black text-white mt-1">Sign In to Workspace</h2>
              <p class="text-xs text-slate-400 mt-1">Choose a persona or enter authorized credentials</p>
            </div>

            <!-- Role Persona Picker -->
            <div class="space-y-2 mb-6">
              <label class="block text-xs font-semibold text-slate-300">Quick 1-Click Role Access:</label>
              <div class="grid grid-cols-2 gap-2">
                <button 
                  type="button" 
                  (click)="selectRole(Role.SUPER_ADMIN, 'alex@crm.com')"
                  [ngClass]="selectedRole === Role.SUPER_ADMIN ? 'ring-2 ring-purple-400 bg-purple-500/20 border-purple-400/60' : 'bg-[#142142]/80 border-[#1f315e]'"
                  class="text-left p-3 rounded-2xl border transition hover:scale-[1.02] duration-200">
                  <div class="flex items-center justify-between">
                    <span class="text-xs font-bold text-purple-300">Super Admin</span>
                    <span class="w-2 h-2 rounded-full bg-purple-400"></span>
                  </div>
                  <p class="text-[10px] text-slate-400 mt-0.5 truncate">alex&#64;crm.com</p>
                </button>

                <button 
                  type="button" 
                  (click)="selectRole(Role.ADMIN, 'director@crm.com')"
                  [ngClass]="selectedRole === Role.ADMIN ? 'ring-2 ring-blue-400 bg-blue-500/20 border-blue-400/60' : 'bg-[#142142]/80 border-[#1f315e]'"
                  class="text-left p-3 rounded-2xl border transition hover:scale-[1.02] duration-200">
                  <div class="flex items-center justify-between">
                    <span class="text-xs font-bold text-blue-300">Regional Admin</span>
                    <span class="w-2 h-2 rounded-full bg-blue-400"></span>
                  </div>
                  <p class="text-[10px] text-slate-400 mt-0.5 truncate">director&#64;crm.com</p>
                </button>

                <button 
                  type="button" 
                  (click)="selectRole(Role.TEAM_LEAD, 'marcus@crm.com')"
                  [ngClass]="selectedRole === Role.TEAM_LEAD ? 'ring-2 ring-teal-400 bg-teal-500/20 border-teal-400/60' : 'bg-[#142142]/80 border-[#1f315e]'"
                  class="text-left p-3 rounded-2xl border transition hover:scale-[1.02] duration-200">
                  <div class="flex items-center justify-between">
                    <span class="text-xs font-bold text-teal-300">Team Lead</span>
                    <span class="w-2 h-2 rounded-full bg-teal-400"></span>
                  </div>
                  <p class="text-[10px] text-slate-400 mt-0.5 truncate">marcus&#64;crm.com</p>
                </button>

                <button 
                  type="button" 
                  (click)="selectRole(Role.EMPLOYEE, 'john@crm.com')"
                  [ngClass]="selectedRole === Role.EMPLOYEE ? 'ring-2 ring-cyan-400 bg-cyan-500/20 border-cyan-400/60' : 'bg-[#142142]/80 border-[#1f315e]'"
                  class="text-left p-3 rounded-2xl border transition hover:scale-[1.02] duration-200">
                  <div class="flex items-center justify-between">
                    <span class="text-xs font-bold text-cyan-300">Sales Rep</span>
                    <span class="w-2 h-2 rounded-full bg-cyan-400"></span>
                  </div>
                  <p class="text-[10px] text-slate-400 mt-0.5 truncate">john&#64;crm.com</p>
                </button>
              </div>
            </div>

            <!-- Login Form -->
            <form (ngSubmit)="handleLogin()" class="space-y-4">
              <div>
                <label class="block text-xs font-semibold text-slate-300 mb-1">Corporate Email</label>
                <div class="relative">
                  <span class="material-symbols-outlined absolute left-3.5 top-1/2 -translate-y-1/2 text-slate-400 text-lg">mail</span>
                  <input 
                    type="email" 
                    [(ngModel)]="email" 
                    name="email" 
                    required 
                    class="w-full bg-[#0a1226] border border-[#20325f] rounded-xl pl-10 pr-4 py-2.5 text-sm text-white focus:outline-none focus:border-cyan-400 focus:ring-1 focus:ring-cyan-400 transition"
                  />
                </div>
              </div>

              <div>
                <label class="block text-xs font-semibold text-slate-300 mb-1">Password</label>
                <div class="relative">
                  <span class="material-symbols-outlined absolute left-3.5 top-1/2 -translate-y-1/2 text-slate-400 text-lg">lock</span>
                  <input 
                    type="password" 
                    [(ngModel)]="password" 
                    name="password" 
                    required 
                    class="w-full bg-[#0a1226] border border-[#20325f] rounded-xl pl-10 pr-4 py-2.5 text-sm text-white focus:outline-none focus:border-cyan-400 focus:ring-1 focus:ring-cyan-400 transition"
                  />
                </div>
              </div>

              <button 
                type="submit" 
                [disabled]="isLoading"
                class="w-full mt-2 bg-gradient-to-r from-cyan-500 via-blue-600 to-indigo-600 hover:from-cyan-400 hover:to-indigo-500 text-white font-bold text-sm py-3.5 rounded-xl shadow-lg shadow-cyan-500/25 transition-all duration-300 hover:shadow-cyan-500/40 hover:scale-[1.01] flex items-center justify-center gap-2">
                <span *ngIf="isLoading" class="material-symbols-outlined text-lg animate-spin">progress_activity</span>
                <span *ngIf="!isLoading" class="material-symbols-outlined text-lg">login</span>
                <span>{{ isLoading ? 'Authorizing Access...' : 'Enter CRM Dashboard' }}</span>
              </button>
            </form>

          </div>
        </div>

      </main>

      <!-- CORPORATE FOOTER WITH CONTACT & ADDRESS -->
      <footer class="border-t border-[#1a2649] bg-[#070c1a]/90 backdrop-blur px-6 lg:px-16 py-8 relative z-10">
        <div class="max-w-7xl mx-auto flex flex-col md:flex-row items-center justify-between gap-6 text-xs text-slate-400">
          <div>
            <p class="text-slate-200 font-semibold">CRM Enterprise Global HQ</p>
            <p>100 Montgomery St, Suite 2400, San Francisco, CA 94104</p>
            <p class="text-slate-500 text-[11px] mt-1">Direct Helpdesk: +1 (800) 555-0199 | Dedicated Support: support&#64;crm.com</p>
          </div>
          <div class="text-center md:text-right text-slate-500">
            <p>© 2026 CRM Enterprise Systems. All rights reserved.</p>
            <p class="text-[11px] text-slate-600">Enterprise Security Tier 4 · ISO/IEC 27001 Compliant</p>
          </div>
        </div>
      </footer>

    </div>
  `
})
export class LandingComponent {
  authService = inject(AuthService);
  router = inject(Router);

  Role = Role;
  email = 'alex@crm.com';
  password = 'password123';
  selectedRole: Role = Role.SUPER_ADMIN;
  isLoading = false;

  selectRole(role: Role, defaultEmail: string) {
    this.selectedRole = role;
    this.email = defaultEmail;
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