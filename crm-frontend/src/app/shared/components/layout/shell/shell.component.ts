import { Component, inject } from '@angular/core';
import { CommonModule } from '@angular/common';
import { RouterModule, Router } from '@angular/router';
import { UserContextService } from '../../../../core/services/user-context.service';
import { AuthService } from '../../../../core/services/auth.service';
import { Role } from '../../../../core/models/user.model';

@Component({
  selector: 'app-shell',
  standalone: true,
  imports: [CommonModule, RouterModule],
  template: `
    <div class="flex h-screen w-screen overflow-hidden bg-[#070c1a] text-slate-100 font-sans">
      
      <!-- LEFT SIDEBAR -->
      <aside class="w-64 flex-shrink-0 bg-[#0b1329] border-r border-[#1a2649] flex flex-col justify-between p-5">
        <div>
          <!-- Brand Logo -->
          <div class="flex items-center gap-3 px-2 py-3 mb-6">
            <div class="w-9 h-9 rounded-xl bg-gradient-to-tr from-cyan-500 via-blue-600 to-violet-600 flex items-center justify-center shadow-lg shadow-cyan-500/20">
              <span class="material-symbols-outlined text-white text-xl">hub</span>
            </div>
            <span class="text-xl font-bold tracking-tight text-white">CRM</span>
          </div>

          <!-- Navigation Links (Protected by Current Role Perspective) -->
          <nav class="space-y-1.5">
            <!-- Dashboard (All Roles) -->
            <a routerLink="/dashboard" 
               routerLinkActive="bg-[#1c2c54] text-cyan-300 font-semibold shadow-inner" 
               class="flex items-center gap-3.5 px-3.5 py-2.5 rounded-xl text-slate-400 hover:text-white hover:bg-[#141f3d] transition-all">
              <span class="material-symbols-outlined text-xl">dashboard</span>
              <span class="text-sm">Dashboard</span>
            </a>

            <!-- Users (Only Super Admin & Admin) -->
            <a routerLink="/users" 
               routerLinkActive="bg-[#1c2c54] text-cyan-300 font-semibold shadow-inner"
               *ngIf="userContext.isSuperAdmin() || userContext.isAdmin()"
               class="flex items-center gap-3.5 px-3.5 py-2.5 rounded-xl text-slate-400 hover:text-white hover:bg-[#141f3d] transition-all">
              <span class="material-symbols-outlined text-xl">group</span>
              <span class="text-sm">Users</span>
            </a>

            <!-- Teams (Super Admin, Admin, & Team Lead) -->
            <a routerLink="/teams" 
               routerLinkActive="bg-[#1c2c54] text-cyan-300 font-semibold shadow-inner"
               *ngIf="!userContext.isEmployee()"
               class="flex items-center gap-3.5 px-3.5 py-2.5 rounded-xl text-slate-400 hover:text-white hover:bg-[#141f3d] transition-all">
              <span class="material-symbols-outlined text-xl">groups_2</span>
              <span class="text-sm">Teams</span>
            </a>

            <!-- Pipeline (All Roles) -->
            <a routerLink="/pipeline" 
               routerLinkActive="bg-[#1c2c54] text-cyan-300 font-semibold shadow-inner"
               class="flex items-center gap-3.5 px-3.5 py-2.5 rounded-xl text-slate-400 hover:text-white hover:bg-[#141f3d] transition-all">
              <span class="material-symbols-outlined text-xl">filter_alt</span>
              <span class="text-sm">Pipeline</span>
            </a>

            <!-- Security & Audit (Only Super Admin & Admin) -->
            <a routerLink="/security" 
               routerLinkActive="bg-[#1c2c54] text-cyan-300 font-semibold shadow-inner"
               *ngIf="userContext.isSuperAdmin() || userContext.isAdmin()"
               class="flex items-center gap-3.5 px-3.5 py-2.5 rounded-xl text-slate-400 hover:text-white hover:bg-[#141f3d] transition-all">
              <span class="material-symbols-outlined text-xl">shield</span>
              <span class="text-sm">Security & Audit</span>
            </a>

            <!-- Settings (All Roles) -->
            <a routerLink="/settings" 
               routerLinkActive="bg-[#1c2c54] text-cyan-300 font-semibold shadow-inner"
               class="flex items-center gap-3.5 px-3.5 py-2.5 rounded-xl text-slate-400 hover:text-white hover:bg-[#141f3d] transition-all">
              <span class="material-symbols-outlined text-xl">settings</span>
              <span class="text-sm">Settings</span>
            </a>
          </nav>
        </div>

        <!-- Session Status & Sign Out -->
        <div class="space-y-3">
          <div class="p-3 bg-[#111c38] border border-[#1d2d57] rounded-xl flex items-center justify-between">
            <div class="flex items-center gap-2.5">
              <span class="w-2.5 h-2.5 rounded-full" [ngClass]="userContext.isSimulating() ? 'bg-amber-400 animate-ping' : 'bg-emerald-400 animate-pulse'"></span>
              <div>
                <p class="text-[11px] text-slate-400">{{ userContext.isSimulating() ? 'Active Simulation' : 'Active Role' }}</p>
                <p class="text-xs font-semibold" [ngClass]="userContext.isSimulating() ? 'text-amber-300 font-bold' : 'text-slate-200'">{{ userContext.currentRole() }}</p>
              </div>
            </div>
          </div>

          <button 
            (click)="handleLogout()"
            class="w-full flex items-center justify-center gap-2 p-2.5 rounded-xl bg-[#141f3d]/60 hover:bg-rose-500/10 text-slate-400 hover:text-rose-400 border border-[#1d2d57] hover:border-rose-500/30 text-xs font-semibold transition">
            <span class="material-symbols-outlined text-base">logout</span>
            Sign Out
          </button>
        </div>
      </aside>

      <!-- MAIN CONTENT WRAPPER -->
      <div class="flex-1 flex flex-col min-w-0 overflow-hidden">
        
        <!-- TOP HEADER -->
        <header class="h-16 flex-shrink-0 bg-[#0b1329] border-b border-[#1a2649] px-8 flex items-center justify-between">
          
          <!-- Search Bar -->
          <div class="relative w-96">
            <span class="material-symbols-outlined absolute left-3.5 top-1/2 -translate-y-1/2 text-slate-400 text-lg">search</span>
            <input 
              type="text" 
              placeholder="Search leads, deals, contacts, or audit logs..." 
              class="w-full bg-[#131d36] border border-[#203058] rounded-xl pl-10 pr-4 py-2 text-sm text-slate-200 placeholder-slate-500 focus:outline-none focus:border-cyan-400"
            />
          </div>

          <!-- Topbar Actions & PERSISTENT SUPER ADMIN SIMULATION TOOL -->
          <div class="flex items-center gap-4">
            
            <!-- PERSISTENT SUPER ADMIN SIMULATION SWITCHER (Always visible if logged in as Super Admin) -->
            <div *ngIf="userContext.isAuthenticatedSuperAdmin()" class="flex items-center gap-2.5 bg-gradient-to-r from-amber-500/10 via-purple-500/10 to-cyan-500/10 border border-amber-500/30 rounded-xl px-3.5 py-1.5 shadow-sm">
              <span class="material-symbols-outlined text-amber-400 text-base">visibility</span>
              <span class="text-[11px] text-amber-300 font-bold uppercase tracking-wider">Super Admin View:</span>
              
              <select 
                [value]="userContext.currentRole()" 
                (change)="onRoleSwitch($event)"
                class="bg-[#111c38] text-xs text-amber-300 font-bold px-2.5 py-1 rounded-lg border border-amber-500/40 focus:outline-none cursor-pointer hover:border-amber-400 transition">
                <option value="SUPER_ADMIN" class="bg-[#111c38] text-slate-200">SUPER_ADMIN (Default Funnel)</option>
                <option value="ADMIN" class="bg-[#111c38] text-slate-200">ADMIN (Regional Board)</option>
                <option value="TEAM_LEAD" class="bg-[#111c38] text-slate-200">TEAM_LEAD (Coaching Grid)</option>
                <option value="EMPLOYEE" class="bg-[#111c38] text-slate-200">EMPLOYEE (Daily Action Center)</option>
              </select>

              <!-- Quick Exit Simulation Button -->
              <button 
                *ngIf="userContext.isSimulating()"
                (click)="exitSimulation()"
                title="Reset back to Super Admin"
                class="bg-amber-500/20 hover:bg-amber-500/30 text-amber-300 border border-amber-500/40 text-[10px] font-bold px-2 py-0.5 rounded-md flex items-center gap-1 transition">
                <span>Reset</span>
                <span class="material-symbols-outlined text-[12px]">restart_alt</span>
              </button>
            </div>

            <!-- Notifications Bell -->
            <button class="relative w-9 h-9 rounded-xl bg-[#131d36] border border-[#203058] flex items-center justify-center text-slate-400 hover:text-white transition">
              <span class="material-symbols-outlined text-lg">notifications</span>
              <span class="absolute top-1.5 right-1.5 w-2 h-2 rounded-full bg-cyan-400 animate-pulse"></span>
            </button>

            <!-- User Profile Avatar -->
            <div class="flex items-center gap-3 pl-2 border-l border-[#1a2649]">
              <div class="w-9 h-9 rounded-full bg-gradient-to-tr from-cyan-500 to-violet-600 flex items-center justify-center font-bold text-sm text-white shadow-md">
                {{ userContext.currentUser()?.firstName?.charAt(0) || 'A' }}
              </div>
              <div class="hidden md:block">
                <p class="text-sm font-medium text-slate-200 leading-tight">
                  {{ userContext.currentUser()?.firstName }} {{ userContext.currentUser()?.lastName }}
                </p>
                <p class="text-[11px] text-slate-400">
                  {{ userContext.isSimulating() ? 'Simulating: ' + userContext.currentRole() : userContext.currentRole() }}
                </p>
              </div>
            </div>

          </div>
        </header>

        <!-- ROUTER BODY -->
        <main class="flex-1 overflow-y-auto p-8 bg-[#070c1a]">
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

  onRoleSwitch(event: Event) {
    const selected = (event.target as HTMLSelectElement).value as unknown as Role;
    this.userContext.simulateRole(selected);
  }

  exitSimulation() {
    this.userContext.resetSimulation();
  }

  handleLogout() {
    this.authService.logout();
    this.router.navigate(['/']);
  }
}