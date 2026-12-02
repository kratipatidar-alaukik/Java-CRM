import { Component, inject } from '@angular/core';
import { CommonModule } from '@angular/common';
import { RouterModule, Router } from '@angular/router';
import { UserContextService } from '../../../../core/services/user-context.service';
import { AuthService } from '../../../../core/services/auth.service';

@Component({
  selector: 'app-shell',
  standalone: true,
  imports: [CommonModule, RouterModule],
  template: `
    <div class="flex h-screen w-screen overflow-hidden bg-white text-slate-900 font-sans">
      
      <!-- LEFT SIDEBAR -->
      <aside class="w-64 flex-shrink-0 bg-[#12345b] border-r border-[#0e2b4d] flex flex-col justify-between p-5">
        <div>
          <!-- Brand Logo -->
          <div class="flex items-center gap-3 px-2 py-3 mb-6">
            <div class="w-9 h-9 rounded-xl bg-blue-600 flex items-center justify-center shadow-lg shadow-blue-950/20">
              <span class="material-symbols-outlined text-white text-xl">hub</span>
            </div>
            <span class="text-xl font-bold tracking-tight text-white">CRM</span>
          </div>

          <!-- Navigation Links (Protected by Current Role Perspective) -->
          <nav class="space-y-1.5">
            <!-- Dashboard (All Roles) -->
            <a routerLink="/dashboard" 
               routerLinkActive="bg-blue-100 text-blue-950 font-semibold"
               class="flex items-center gap-3.5 px-3.5 py-2.5 rounded-xl text-blue-100 hover:text-white hover:bg-[#1e4f80] transition-all">
              <span class="material-symbols-outlined text-xl">dashboard</span>
              <span class="text-sm">Dashboard</span>
            </a>

            <!-- Users (Only Super Admin & Admin) -->
            <a routerLink="/users" 
               routerLinkActive="bg-blue-100 text-blue-950 font-semibold"
               *ngIf="userContext.isSuperAdmin() || userContext.isAdmin()"
               class="flex items-center gap-3.5 px-3.5 py-2.5 rounded-xl text-blue-100 hover:text-white hover:bg-[#1e4f80] transition-all">
              <span class="material-symbols-outlined text-xl">group</span>
              <span class="text-sm">Users</span>
            </a>

            <!-- Teams (Super Admin, Admin, & Team Lead) -->
            <a routerLink="/teams" 
               routerLinkActive="bg-blue-100 text-blue-950 font-semibold"
               *ngIf="!userContext.isEmployee()"
               class="flex items-center gap-3.5 px-3.5 py-2.5 rounded-xl text-blue-100 hover:text-white hover:bg-[#1e4f80] transition-all">
              <span class="material-symbols-outlined text-xl">groups_2</span>
              <span class="text-sm">Teams</span>
            </a>

            <!-- Security & Audit (Only Super Admin & Admin) -->
            <a routerLink="/security" 
               routerLinkActive="bg-blue-100 text-blue-950 font-semibold"
               *ngIf="userContext.isSuperAdmin() || userContext.isAdmin()"
               class="flex items-center gap-3.5 px-3.5 py-2.5 rounded-xl text-blue-100 hover:text-white hover:bg-[#1e4f80] transition-all">
              <span class="material-symbols-outlined text-xl">shield</span>
              <span class="text-sm">Security & Audit</span>
            </a>

            <!-- Settings (All Roles) -->
            <a routerLink="/settings" 
               routerLinkActive="bg-blue-100 text-blue-950 font-semibold"
               class="flex items-center gap-3.5 px-3.5 py-2.5 rounded-xl text-blue-100 hover:text-white hover:bg-[#1e4f80] transition-all">
              <span class="material-symbols-outlined text-xl">settings</span>
              <span class="text-sm">Settings</span>
            </a>
          </nav>
        </div>

        <!-- Session Status & Sign Out -->
        <div class="space-y-3">
          <div class="p-3 bg-[#1e4f80] border border-blue-300/20 rounded-xl flex items-center justify-between">
            <div class="flex items-center gap-2.5">
              <span class="w-2.5 h-2.5 rounded-full bg-emerald-400 animate-pulse"></span>
              <div>
                  <p class="text-[11px] text-blue-100">Active Role</p>
                  <p class="text-xs font-semibold text-white">{{ userContext.currentRole() }}</p>
              </div>
            </div>
          </div>

          <button 
            (click)="handleLogout()"
            class="w-full flex items-center justify-center gap-2 p-2.5 rounded-xl bg-[#1e4f80] hover:bg-rose-500/15 text-blue-100 hover:text-white border border-blue-300/20 hover:border-rose-300/50 text-xs font-semibold transition">
            <span class="material-symbols-outlined text-base">logout</span>
            Sign Out
          </button>
        </div>
      </aside>

      <!-- MAIN CONTENT WRAPPER -->
      <div class="flex-1 flex flex-col min-w-0 overflow-hidden">
        
        <!-- TOP HEADER -->
        <header class="h-16 flex-shrink-0 bg-white border-b border-slate-200 px-8 flex items-center justify-between">
          
          <!-- Search Bar -->
          <div class="relative w-96">
            <span class="material-symbols-outlined absolute left-3.5 top-1/2 -translate-y-1/2 text-slate-500 text-lg">search</span>
            <input 
              type="text" 
              placeholder="Search leads, deals, contacts, or audit logs..." 
              class="w-full bg-slate-50 border border-slate-300 rounded-xl pl-10 pr-4 py-2 text-sm text-slate-900 placeholder-slate-500 focus:outline-none focus:border-blue-600"
            />
          </div>

          <!-- Topbar Actions & PERSISTENT SUPER ADMIN SIMULATION TOOL -->
          <div class="flex items-center gap-4">
            
            <!-- Notifications Bell -->
            <button class="relative w-9 h-9 rounded-xl bg-white border border-slate-300 flex items-center justify-center text-slate-600 hover:text-blue-800 hover:bg-blue-50 transition">
              <span class="material-symbols-outlined text-lg">notifications</span>
              <span class="absolute top-1.5 right-1.5 w-2 h-2 rounded-full bg-cyan-400 animate-pulse"></span>
            </button>

            <!-- User Profile Avatar -->
            <div class="flex items-center gap-3 pl-2 border-l border-[#1a2649]">
              <div class="w-9 h-9 rounded-full bg-blue-700 flex items-center justify-center font-bold text-sm text-white shadow-md">
                {{ userContext.currentUser()?.firstName?.charAt(0) || 'A' }}
              </div>
              <div class="hidden md:block">
                <p class="text-sm font-medium text-slate-900 leading-tight">
                  {{ userContext.currentUser()?.firstName }} {{ userContext.currentUser()?.lastName }}
                </p>
                <p class="text-[11px] text-slate-500">
                  {{ userContext.currentRole() }}
                </p>
              </div>
            </div>

          </div>
        </header>

        <!-- ROUTER BODY -->
        <main class="flex-1 overflow-y-auto p-8 bg-white">
          <router-outlet></router-outlet>
        </main>

      </div>
    </div>
  `
})
export class ShellComponent {
  userContext = inject(UserContextService);
  authService = inject(AuthService);
  router = inject(Router);

  handleLogout() {
    this.authService.logout();
    this.router.navigate(['/']);
  }
}