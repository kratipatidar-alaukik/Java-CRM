import { Component, ElementRef, HostListener, OnDestroy, OnInit, ViewChild, computed, inject, signal, ChangeDetectionStrategy } from '@angular/core';
import { CommonModule } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { RouterModule, Router } from '@angular/router';
import { Subject, Subscription, interval, of } from 'rxjs';
import { catchError, debounceTime, distinctUntilChanged, switchMap } from 'rxjs/operators';
import { MatSnackBar, MatSnackBarModule } from '@angular/material/snack-bar';
import { UserContextService } from '../../../../core/services/user-context.service';
import { AuthService } from '../../../../core/services/auth.service';
import { NotificationService } from '../../../../core/services/notification.service';
import { SettingsService } from '../../../../core/services/settings.service';
import { GlobalSearchResult, GlobalSearchService } from '../../../../core/services/global-search.service';
import { CrmNotification } from '../../../../core/models/notification.model';
import { AiChatWidgetComponent } from '../../ai-chat-widget/ai-chat-widget.component';

interface QuickNavItem {
  label: string;
  route: string;
  icon: string;
  keywords: string;
  adminOnly?: boolean;
  managerOnly?: boolean;
}

@Component({
  changeDetection: ChangeDetectionStrategy.Eager,
  selector: 'app-shell',
  standalone: true,
  imports: [CommonModule, RouterModule, FormsModule, MatSnackBarModule, AiChatWidgetComponent],
  styles: [`
    .crm-nav-link {
      position: relative;
      display: flex;
      align-items: center;
      gap: 0.75rem;
      padding: 0.55rem 0.9rem;
      border-radius: 0.75rem;
      color: #dbeafe;
      font-size: 0.875rem;
      transition: transform 0.22s cubic-bezier(0.22, 1, 0.36, 1), background-color 0.2s ease, color 0.2s ease, box-shadow 0.2s ease;
    }

    .crm-nav-link .crm-nav-icon {
      font-size: 1.15rem;
      transition: transform 0.22s cubic-bezier(0.22, 1, 0.36, 1), color 0.2s ease;
    }

    .crm-nav-link:hover {
      background-color: rgba(255, 255, 255, 0.1);
      color: #ffffff;
      transform: translateX(5px);
    }

    .crm-nav-link:hover .crm-nav-icon {
      transform: scale(1.15);
      color: #7dd3fc;
    }

    .crm-nav-active,
    .crm-nav-active:hover {
      background: linear-gradient(90deg, #dbeafe 0%, #eff6ff 100%);
      color: #0f172a;
      font-weight: 600;
      transform: translateX(3px);
      box-shadow: 0 8px 18px -6px rgba(15, 23, 42, 0.45);
    }

    .crm-nav-active .crm-nav-icon,
    .crm-nav-active:hover .crm-nav-icon {
      color: #1d4ed8;
      transform: scale(1.08);
    }

    .crm-nav-active::before {
      content: '';
      position: absolute;
      left: 0;
      top: 20%;
      bottom: 20%;
      width: 3.5px;
      border-radius: 999px;
      background: #2563eb;
    }

    .crm-sidebar-scroll::-webkit-scrollbar-thumb {
      background: rgba(148, 163, 184, 0.25);
    }
    .crm-sidebar-scroll::-webkit-scrollbar-thumb:hover {
      background: rgba(148, 163, 184, 0.45);
    }
  `],
  template: `
    <div class="flex h-screen w-screen overflow-hidden bg-white text-slate-900 font-sans">

      <!-- Mobile Backdrop -->
      <div
        *ngIf="sidebarOpen()"
        (click)="sidebarOpen.set(false)"
        class="fixed inset-0 z-40 bg-slate-950/50 backdrop-blur-xs lg:hidden"
      ></div>

      <!-- LEFT SIDEBAR (Responsive Drawer on Mobile, Animated Navy Rail on Desktop) -->
      <aside
        class="fixed inset-y-0 left-0 z-50 w-64 flex-shrink-0 bg-gradient-to-b from-[#0f2b4d] via-[#12345b] to-[#0c2340] border-r border-[#0e2b4d] flex flex-col justify-between transition-transform duration-300 lg:static lg:translate-x-0"
        [class.-translate-x-full]="!sidebarOpen()"
        [class.translate-x-0]="sidebarOpen()"
      >
        <!-- Subtle top radial glow inside sidebar -->
        <div class="pointer-events-none absolute -top-16 -left-16 h-48 w-48 rounded-full bg-sky-400/10 blur-2xl"></div>

        <!-- Brand Logo -->
        <div class="relative z-10 flex items-center justify-between gap-3 px-5 py-5 border-b border-white/10">
          <a routerLink="/dashboard" class="group flex items-center gap-3">
            <div class="w-9 h-9 rounded-xl bg-gradient-to-br from-blue-500 to-indigo-600 flex items-center justify-center shadow-lg shadow-blue-950/40 transition-all duration-300 group-hover:scale-110 group-hover:rotate-12">
              <span class="material-symbols-outlined text-white text-xl">hub</span>
            </div>
            <div>
              <span class="text-lg font-bold tracking-tight text-white block leading-none">CRM</span>
              <span class="text-[10px] text-blue-200 uppercase tracking-wider">Enterprise Suite</span>
            </div>
          </a>
          <button
            type="button"
            (click)="sidebarOpen.set(false)"
            aria-label="Close sidebar"
            class="lg:hidden rounded-lg p-1 text-blue-200 hover:bg-white/10 hover:text-white"
          >
            <span class="material-symbols-outlined text-lg">close</span>
          </button>
        </div>

        <!-- Scrollable Grouped Navigation -->
        <nav class="crm-sidebar-scroll relative z-10 flex-1 overflow-y-auto px-3.5 py-4 space-y-5">

          <!-- GROUP 1: CORE CRM -->
          <div class="space-y-1">
            <p class="px-3 text-[10px] font-semibold uppercase tracking-wider text-blue-200/60 mb-1.5">Core CRM</p>

            <a routerLink="/dashboard" routerLinkActive="crm-nav-active" (click)="sidebarOpen.set(false)" class="crm-nav-link">
              <span class="material-symbols-outlined crm-nav-icon">dashboard</span>
              <span>Dashboard</span>
            </a>

            <a routerLink="/companies" routerLinkActive="crm-nav-active" (click)="sidebarOpen.set(false)" class="crm-nav-link">
              <span class="material-symbols-outlined crm-nav-icon">domain</span>
              <span>Companies</span>
            </a>

            <a routerLink="/leads" routerLinkActive="crm-nav-active" (click)="sidebarOpen.set(false)" class="crm-nav-link">
              <span class="material-symbols-outlined crm-nav-icon">person_search</span>
              <span>Leads</span>
            </a>

            <a routerLink="/contacts" routerLinkActive="crm-nav-active" (click)="sidebarOpen.set(false)" class="crm-nav-link">
              <span class="material-symbols-outlined crm-nav-icon">contacts</span>
              <span>Contacts</span>
            </a>

            <a routerLink="/deals" routerLinkActive="crm-nav-active" (click)="sidebarOpen.set(false)" class="crm-nav-link">
              <span class="material-symbols-outlined crm-nav-icon">view_kanban</span>
              <span>Deals</span>
            </a>

            <a routerLink="/products" routerLinkActive="crm-nav-active" (click)="sidebarOpen.set(false)" class="crm-nav-link">
              <span class="material-symbols-outlined crm-nav-icon">inventory_2</span>
              <span>Products &amp; Services</span>
            </a>

            <a routerLink="/quotations" routerLinkActive="crm-nav-active" (click)="sidebarOpen.set(false)" class="crm-nav-link">
              <span class="material-symbols-outlined crm-nav-icon">request_quote</span>
              <span>Quotations</span>
            </a>

            <a routerLink="/invoices" routerLinkActive="crm-nav-active" (click)="sidebarOpen.set(false)" class="crm-nav-link">
              <span class="material-symbols-outlined crm-nav-icon">receipt_long</span>
              <span>Invoices</span>
            </a>
          </div>

          <!-- GROUP 2: WORK & ENGAGEMENT -->
          <div class="space-y-1">
            <p class="px-3 text-[10px] font-semibold uppercase tracking-wider text-blue-200/60 mb-1.5">Work &amp; Engagement</p>

            <a routerLink="/tasks" routerLinkActive="crm-nav-active" (click)="sidebarOpen.set(false)" class="crm-nav-link">
              <span class="material-symbols-outlined crm-nav-icon">task_alt</span>
              <span>Tasks &amp; Follow-Ups</span>
            </a>

            <a routerLink="/meetings" routerLinkActive="crm-nav-active" (click)="sidebarOpen.set(false)" class="crm-nav-link">
              <span class="material-symbols-outlined crm-nav-icon">calendar_month</span>
              <span>Meetings</span>
            </a>

            <a routerLink="/activities" routerLinkActive="crm-nav-active" (click)="sidebarOpen.set(false)" class="crm-nav-link">
              <span class="material-symbols-outlined crm-nav-icon">timeline</span>
              <span>Activities</span>
            </a>

            <a routerLink="/communications" routerLinkActive="crm-nav-active" (click)="sidebarOpen.set(false)" class="crm-nav-link">
              <span class="material-symbols-outlined crm-nav-icon">forum</span>
              <span>Communications</span>
            </a>

            <a routerLink="/campaigns" routerLinkActive="crm-nav-active" (click)="sidebarOpen.set(false)" class="crm-nav-link">
              <span class="material-symbols-outlined crm-nav-icon">campaign</span>
              <span>Campaigns</span>
            </a>

            <a routerLink="/tickets" routerLinkActive="crm-nav-active" (click)="sidebarOpen.set(false)" class="crm-nav-link">
              <span class="material-symbols-outlined crm-nav-icon">support_agent</span>
              <span>Support Tickets</span>
            </a>

            <a routerLink="/notifications" routerLinkActive="crm-nav-active" (click)="sidebarOpen.set(false)" class="crm-nav-link">
              <span class="material-symbols-outlined crm-nav-icon">notifications</span>
              <span>Notifications</span>
            </a>

            <a routerLink="/reports" routerLinkActive="crm-nav-active" (click)="sidebarOpen.set(false)" class="crm-nav-link">
              <span class="material-symbols-outlined crm-nav-icon">bar_chart</span>
              <span>Reports &amp; Analytics</span>
            </a>

            <a routerLink="/ai-assistant" routerLinkActive="crm-nav-active" (click)="sidebarOpen.set(false)" class="crm-nav-link">
              <span class="material-symbols-outlined crm-nav-icon">smart_toy</span>
              <span>AI Assistant</span>
            </a>
          </div>

          <!-- GROUP 3: ADMINISTRATION -->
          <div class="space-y-1">
            <p class="px-3 text-[10px] font-semibold uppercase tracking-wider text-blue-200/60 mb-1.5">Administration</p>

            <a routerLink="/users" routerLinkActive="crm-nav-active" (click)="sidebarOpen.set(false)"
               *ngIf="userContext.isSuperAdmin() || userContext.isAdmin() || userContext.isTeamLead()"
               class="crm-nav-link">
              <span class="material-symbols-outlined crm-nav-icon">group</span>
              <span>Users</span>
            </a>

            <a routerLink="/teams" routerLinkActive="crm-nav-active" (click)="sidebarOpen.set(false)"
               *ngIf="!userContext.isEmployee()"
               class="crm-nav-link">
              <span class="material-symbols-outlined crm-nav-icon">groups_2</span>
              <span>Teams</span>
            </a>

            <a routerLink="/roles" routerLinkActive="crm-nav-active" (click)="sidebarOpen.set(false)"
               *ngIf="!userContext.isEmployee()"
               class="crm-nav-link">
              <span class="material-symbols-outlined crm-nav-icon">admin_panel_settings</span>
              <span>Roles &amp; Permissions</span>
            </a>

            <a routerLink="/workflows" routerLinkActive="crm-nav-active" (click)="sidebarOpen.set(false)"
               *ngIf="userContext.isSuperAdmin() || userContext.isAdmin()"
               class="crm-nav-link">
              <span class="material-symbols-outlined crm-nav-icon">account_tree</span>
              <span>Workflows</span>
            </a>

            <a routerLink="/security" routerLinkActive="crm-nav-active" (click)="sidebarOpen.set(false)"
               *ngIf="userContext.isSuperAdmin() || userContext.isAdmin()"
               class="crm-nav-link">
              <span class="material-symbols-outlined crm-nav-icon">shield</span>
              <span>Security &amp; Audit</span>
            </a>

            <a routerLink="/profile" routerLinkActive="crm-nav-active" (click)="sidebarOpen.set(false)" class="crm-nav-link">
              <span class="material-symbols-outlined crm-nav-icon">account_circle</span>
              <span>My Profile</span>
            </a>

            <a routerLink="/settings" routerLinkActive="crm-nav-active" (click)="sidebarOpen.set(false)"
               *ngIf="userContext.isSuperAdmin() || userContext.isAdmin()"
               class="crm-nav-link">
              <span class="material-symbols-outlined crm-nav-icon">settings</span>
              <span>Settings</span>
            </a>
          </div>
        </nav>

        <!-- Session Status & Sign Out -->
        <div class="relative z-10 p-4 border-t border-white/10 space-y-2.5 bg-slate-950/15">
          <div class="p-3 bg-white/8 border border-white/15 rounded-xl flex items-center gap-2.5 transition hover:border-emerald-400/40 hover:bg-white/12">
            <span class="relative flex h-2.5 w-2.5">
              <span class="absolute inline-flex h-full w-full animate-ping rounded-full bg-emerald-400 opacity-75"></span>
              <span class="relative inline-flex h-2.5 w-2.5 rounded-full bg-emerald-400"></span>
            </span>
            <div>
              <p class="text-[11px] text-blue-200/80">Active Role</p>
              <p class="text-xs font-bold text-white tracking-wide">{{ userContext.currentRole() }}</p>
            </div>
          </div>

          <button
            (click)="handleLogout()"
            class="group w-full flex items-center justify-center gap-2 p-2.5 rounded-xl bg-white/8 hover:bg-rose-600 text-blue-100 hover:text-white border border-white/15 hover:border-rose-500 text-xs font-semibold transition-all duration-200 hover:-translate-y-0.5 hover:shadow-lg hover:shadow-rose-950/30">
            <span class="material-symbols-outlined text-base transition-transform duration-200 group-hover:-translate-x-0.5">logout</span>
            Sign Out
          </button>
        </div>
      </aside>

      <!-- MAIN CONTENT WRAPPER -->
      <div class="flex-1 flex flex-col min-w-0 overflow-hidden">

        <!-- TOP HEADER (devA White Header) -->
        <header class="relative z-30 h-16 flex-shrink-0 bg-white/95 backdrop-blur-sm border-b border-slate-200 px-4 sm:px-8 flex items-center justify-between gap-3">

          <div class="flex items-center gap-3 flex-1 min-w-0">
            <button
              type="button"
              (click)="sidebarOpen.set(true)"
              aria-label="Open menu"
              class="lg:hidden rounded-xl border border-slate-200 p-2 text-slate-600 hover:bg-slate-100 hover:text-slate-900"
            >
              <span class="material-symbols-outlined text-xl">menu</span>
            </button>

            <!-- Global Quick-Jump & CRM Record Search Bar -->
            <div class="relative w-full max-w-md" #searchWrapper>
            <span class="material-symbols-outlined absolute left-3.5 top-1/2 -translate-y-1/2 text-slate-500 text-lg pointer-events-none">search</span>
            <input
              type="text"
              [ngModel]="quickSearch()"
              (ngModelChange)="onSearchInput($event)"
              (focus)="onSearchFocus()"
              (keydown)="onSearchKeydown($event)"
              placeholder="Search modules, leads, contacts, companies, deals..."
              aria-label="Global CRM search"
              class="w-full bg-slate-50 border border-slate-300 rounded-xl pl-10 pr-9 py-2 text-sm text-slate-900 placeholder-slate-500 focus:outline-none focus:border-blue-600 focus:bg-white transition"
            />
            <button
              *ngIf="quickSearch().length > 0"
              type="button"
              (mousedown)="$event.preventDefault(); clearSearch()"
              aria-label="Clear search"
              class="absolute right-2.5 top-1/2 -translate-y-1/2 rounded-md p-0.5 text-slate-400 hover:bg-slate-200/70 hover:text-slate-700"
            >
              <span class="material-symbols-outlined text-base">close</span>
            </button>

            <div *ngIf="searchOpen() && quickSearch().trim().length > 0"
                 class="absolute left-0 right-0 mt-2 max-h-[26rem] overflow-y-auto bg-white border border-slate-200 rounded-xl shadow-2xl z-50 divide-y divide-slate-100">

              <!-- Matching Modules -->
              <div *ngIf="matchingRoutes().length > 0" class="py-1.5">
                <p class="px-3.5 py-1 text-[10px] font-bold uppercase tracking-wider text-slate-400">Modules</p>
                <button *ngFor="let item of matchingRoutes(); let idx = index"
                        type="button"
                        (mousedown)="$event.preventDefault(); navigateTo(item.route)"
                        [class.bg-blue-50]="activeSearchIndex() === idx"
                        class="w-full flex items-center justify-between px-4 py-2 text-left text-xs text-slate-700 hover:bg-blue-50 hover:text-blue-900 transition">
                  <span class="flex items-center gap-2.5 font-medium">
                    <span class="material-symbols-outlined text-base text-blue-700">{{ item.icon }}</span>
                    {{ item.label }}
                  </span>
                  <span class="text-[11px] text-slate-400">{{ item.route }}</span>
                </button>
              </div>

              <!-- Matching CRM Records -->
              <div *ngIf="quickSearch().trim().length >= 2" class="py-1.5">
                <div class="flex items-center justify-between px-3.5 py-1">
                  <p class="text-[10px] font-bold uppercase tracking-wider text-slate-400">CRM Records</p>
                  <span *ngIf="searchLoading()" class="text-[11px] text-blue-600 flex items-center gap-1">
                    <span class="material-symbols-outlined text-xs animate-spin">progress_activity</span>
                    Searching…
                  </span>
                </div>

                <button *ngFor="let rec of recordResults(); let rIdx = index"
                        type="button"
                        (mousedown)="$event.preventDefault(); navigateToRecord(rec)"
                        [class.bg-blue-50]="activeSearchIndex() === matchingRoutes().length + rIdx"
                        class="w-full flex items-center justify-between gap-3 px-4 py-2.5 text-left text-xs text-slate-700 hover:bg-blue-50 hover:text-blue-900 transition">
                  <span class="min-w-0 flex-1">
                    <span class="flex items-center gap-2">
                      <span class="shrink-0 rounded-md bg-slate-100 px-1.5 py-0.5 text-[10px] font-bold uppercase text-slate-600">{{ rec.entityType }}</span>
                      <span class="truncate font-semibold text-slate-900">{{ rec.title }}</span>
                    </span>
                    <span *ngIf="rec.subtitle" class="mt-0.5 block truncate text-[11px] text-slate-500">{{ rec.subtitle }}</span>
                  </span>
                  <span *ngIf="rec.badge" class="shrink-0 rounded-full bg-blue-50 px-2 py-0.5 text-[10px] font-semibold text-blue-700">{{ rec.badge }}</span>
                </button>

                <div *ngIf="!searchLoading() && recordResults().length === 0 && matchingRoutes().length === 0" class="px-4 py-4 text-center text-xs text-slate-500">
                  No modules or CRM records found for "{{ quickSearch().trim() }}".
                </div>
              </div>

              <div *ngIf="quickSearch().trim().length < 2 && matchingRoutes().length === 0" class="px-4 py-3 text-xs text-slate-500">
                Type at least 2 characters to search CRM records.
              </div>
            </div>
          </div>
          </div>

          <!-- Topbar Actions -->
          <div class="flex items-center gap-4">

            <!-- Notifications Bell (devA NotificationService) -->
            <div class="relative" #notificationsWrapper>
              <button type="button" (click)="toggleNotifications()" aria-label="Notifications"
                class="relative w-9 h-9 rounded-xl bg-white border border-slate-300 flex items-center justify-center text-slate-600 hover:text-blue-800 hover:bg-blue-50 transition">
                <span class="material-symbols-outlined text-lg">notifications</span>
                <span *ngIf="notificationService.unreadCount() > 0"
                      class="absolute -right-2 -top-2 min-w-5 rounded-full bg-rose-600 px-1 text-[10px] font-bold leading-5 text-white text-center">
                  {{ notificationService.unreadCount() > 99 ? '99+' : notificationService.unreadCount() }}
                </span>
              </button>

              <div *ngIf="notificationsOpen"
                   class="absolute right-0 top-12 z-50 w-80 overflow-hidden rounded-xl border border-slate-200 bg-white shadow-2xl sm:w-96">
                <div class="flex items-center justify-between border-b border-slate-100 px-4 py-3">
                  <div>
                    <h2 class="text-sm font-semibold text-slate-900">Notifications</h2>
                    <p class="text-xs text-slate-500">{{ notificationService.unreadCount() }} unread</p>
                  </div>
                  <div class="flex items-center gap-2">
                    <button type="button" (click)="loadNotificationsPreview()" title="Refresh notifications"
                            class="rounded-lg p-1 text-slate-400 hover:bg-slate-100 hover:text-slate-700">
                      <span class="material-symbols-outlined text-base" [class.animate-spin]="notificationsLoading">refresh</span>
                    </button>
                    <button type="button" (click)="markAllNotificationsRead()" [disabled]="notificationService.unreadCount() === 0"
                            class="text-xs font-semibold text-blue-700 hover:text-blue-900 disabled:opacity-40">
                      Mark all read
                    </button>
                  </div>
                </div>
                <div *ngIf="notificationsLoading && !notificationPreview.length" class="px-4 py-6 text-center text-xs text-slate-500">
                  Loading notifications…
                </div>
                <div *ngIf="!notificationsLoading && !notificationPreview.length" class="px-4 py-8 text-center text-sm text-slate-500">
                  You're all caught up.
                </div>
                <div class="max-h-80 overflow-y-auto">
                  <button *ngFor="let notification of notificationPreview" type="button" (click)="openNotification(notification)"
                    class="block w-full border-b border-slate-100 px-4 py-3 text-left hover:bg-slate-50 transition"
                    [class.bg-blue-50/40]="!notification.isRead">
                    <span class="flex items-start gap-3">
                      <span class="mt-1.5 h-2 w-2 shrink-0 rounded-full" [class]="notification.isRead ? 'bg-slate-300' : 'bg-blue-600'"></span>
                      <span class="min-w-0 flex-1">
                        <span class="flex items-center justify-between gap-2">
                          <span class="block truncate text-sm font-medium text-slate-900">{{ notification.title }}</span>
                          <span *ngIf="notification.entityType" class="shrink-0 rounded bg-slate-100 px-1.5 py-0.5 text-[10px] font-medium text-slate-600">{{ notification.entityType }}</span>
                        </span>
                        <span class="mt-0.5 block line-clamp-2 text-xs text-slate-500">{{ notification.message }}</span>
                        <span class="mt-1 block text-[11px] text-slate-400">{{ notification.createdAt | date:'short' }}</span>
                      </span>
                    </span>
                  </button>
                </div>
                <a routerLink="/notifications" (click)="notificationsOpen = false"
                   class="block border-t border-slate-100 px-4 py-3 text-center text-xs font-semibold text-blue-700 hover:bg-blue-50">
                  View all notifications
                </a>
              </div>
            </div>

            <!-- User Profile Avatar -->
            <a routerLink="/profile" class="flex items-center gap-3 pl-3 border-l border-slate-200 hover:opacity-90 transition">
              <div class="w-9 h-9 rounded-full bg-gradient-to-br from-blue-700 to-indigo-700 flex items-center justify-center font-bold text-sm text-white shadow-sm">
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
            </a>

          </div>
        </header>

        <!-- ROUTER BODY (devA Light Workspace) -->
        <main class="flex-1 overflow-y-auto p-8 bg-slate-50">
          <router-outlet></router-outlet>
        </main>

      </div>

      <!-- Global Floating AI Chatbot Bubble -->
      <app-ai-chat-widget></app-ai-chat-widget>
    </div>
  `
})
export class ShellComponent implements OnInit, OnDestroy {
  readonly userContext = inject(UserContextService);
  private readonly authService = inject(AuthService);
  private readonly router = inject(Router);
  readonly notificationService = inject(NotificationService);
  private readonly settingsService = inject(SettingsService);
  private readonly globalSearchService = inject(GlobalSearchService);
  private readonly snack = inject(MatSnackBar);
  private unreadPollSub?: Subscription;
  private searchSub?: Subscription;
  private readonly searchQuery$ = new Subject<string>();

  @ViewChild('notificationsWrapper') notificationsWrapper?: ElementRef<HTMLElement>;
  @ViewChild('searchWrapper') searchWrapper?: ElementRef<HTMLElement>;

  notificationsOpen = false;
  notificationsLoading = false;
  notificationPreview: CrmNotification[] = [];

  quickSearch = signal('');
  searchOpen = signal(false);
  searchLoading = signal(false);
  recordResults = signal<GlobalSearchResult[]>([]);
  activeSearchIndex = signal(0);
  sidebarOpen = signal(false);

  private readonly navItems: QuickNavItem[] = [
    { label: 'Dashboard', route: '/dashboard', icon: 'dashboard', keywords: 'home kpi overview' },
    { label: 'Companies', route: '/companies', icon: 'domain', keywords: 'accounts organizations clients' },
    { label: 'Leads', route: '/leads', icon: 'person_search', keywords: 'prospects csv convert' },
    { label: 'Contacts', route: '/contacts', icon: 'contacts', keywords: 'customers people directory' },
    { label: 'Deals', route: '/deals', icon: 'view_kanban', keywords: 'pipeline stages opportunities' },
    { label: 'Products & Services', route: '/products', icon: 'inventory_2', keywords: 'catalog pricing sku' },
    { label: 'Quotations', route: '/quotations', icon: 'request_quote', keywords: 'quotes proposals' },
    { label: 'Invoices', route: '/invoices', icon: 'receipt_long', keywords: 'billing payments' },
    { label: 'Tasks & Follow-Ups', route: '/tasks', icon: 'task_alt', keywords: 'todo overdue reminders' },
    { label: 'Meetings & Calendar', route: '/meetings', icon: 'calendar_month', keywords: 'schedule appointments' },
    { label: 'Activity Feed', route: '/activities', icon: 'timeline', keywords: 'calls notes timeline' },
    { label: 'Communications', route: '/communications', icon: 'forum', keywords: 'whatsapp email sms phone webhook inbox' },
    { label: 'Campaigns', route: '/campaigns', icon: 'campaign', keywords: 'marketing outreach' },
    { label: 'Support Tickets', route: '/tickets', icon: 'support_agent', keywords: 'helpdesk sla issues' },
    { label: 'Notifications', route: '/notifications', icon: 'notifications', keywords: 'alerts unread' },
    { label: 'Reports & Analytics', route: '/reports', icon: 'bar_chart', keywords: 'reports analytics csv export sales leads' },
    { label: 'AI Assistant', route: '/ai-assistant', icon: 'smart_toy', keywords: 'ai copilot gemini chat score draft summary' },
    { label: 'Users', route: '/users', icon: 'group', keywords: 'accounts staff', managerOnly: true },
    { label: 'Teams', route: '/teams', icon: 'groups_2', keywords: 'groups hierarchy', managerOnly: true },
    { label: 'Roles & Permissions', route: '/roles', icon: 'admin_panel_settings', keywords: 'access matrix', managerOnly: true },
    { label: 'Workflows', route: '/workflows', icon: 'account_tree', keywords: 'automation rules', adminOnly: true },
    { label: 'Security & Audit', route: '/security', icon: 'shield', keywords: 'audit logs history', adminOnly: true },
    { label: 'My Profile', route: '/profile', icon: 'account_circle', keywords: 'password account' },
    { label: 'Settings', route: '/settings', icon: 'settings', keywords: 'company backup policy', adminOnly: true }
  ];

  matchingRoutes = computed(() => {
    const q = this.quickSearch().trim().toLowerCase();
    const isAdmin = this.userContext.isSuperAdmin() || this.userContext.isAdmin();
    const isManager = !this.userContext.isEmployee();

    return this.navItems
      .filter(item => (!item.adminOnly || isAdmin) && (!item.managerOnly || isManager))
      .filter(item => !q || item.label.toLowerCase().includes(q) || item.keywords.includes(q) || item.route.includes(q))
      .slice(0, 5);
  });

  ngOnInit(): void {
    this.settingsService.loadActiveCurrency().subscribe({
      error: () => {}
    });
    this.notificationService.refreshUnreadCount().subscribe({
      error: () => {}
    });
    this.unreadPollSub = interval(30000).subscribe(() => {
      if (this.userContext.isLoggedIn() && !document.hidden) {
        this.notificationService.refreshUnreadCount().subscribe({ error: () => {} });
      }
    });
    this.searchSub = this.searchQuery$.pipe(
      debounceTime(250),
      distinctUntilChanged(),
      switchMap(query => {
        if (query.length < 2) {
          this.searchLoading.set(false);
          return of(null);
        }
        this.searchLoading.set(true);
        return this.globalSearchService.search(query).pipe(catchError(() => of(null)));
      })
    ).subscribe(response => {
      this.searchLoading.set(false);
      this.recordResults.set(response?.data ?? []);
    });
  }

  ngOnDestroy(): void {
    this.unreadPollSub?.unsubscribe();
    this.searchSub?.unsubscribe();
  }

  @HostListener('document:click', ['$event'])
  onDocumentClick(event: MouseEvent): void {
    const target = event.target as Node;
    if (
      this.notificationsOpen &&
      this.notificationsWrapper &&
      !this.notificationsWrapper.nativeElement.contains(target)
    ) {
      this.notificationsOpen = false;
    }
    if (
      this.searchOpen() &&
      this.searchWrapper &&
      !this.searchWrapper.nativeElement.contains(target)
    ) {
      this.searchOpen.set(false);
    }
  }

  @HostListener('document:keydown.escape')
  onEscapeKey(): void {
    this.notificationsOpen = false;
    this.searchOpen.set(false);
    this.sidebarOpen.set(false);
  }

  @HostListener('document:visibilitychange')
  onVisibilityChange(): void {
    if (!document.hidden && this.userContext.isLoggedIn()) {
      this.notificationService.refreshUnreadCount().subscribe({ error: () => {} });
    }
  }

  onSearchFocus(): void {
    if (this.quickSearch().trim().length > 0) {
      this.searchOpen.set(true);
    }
  }

  onSearchInput(value: string): void {
    const query = (value ?? '').trim();
    this.quickSearch.set(value ?? '');
    this.activeSearchIndex.set(0);
    if (!query) {
      this.searchOpen.set(false);
      this.recordResults.set([]);
      this.searchLoading.set(false);
      this.searchQuery$.next('');
      return;
    }
    this.searchOpen.set(true);
    if (query.length >= 2) {
      this.searchLoading.set(true);
      this.searchQuery$.next(query);
    } else {
      this.searchLoading.set(false);
      this.recordResults.set([]);
      this.searchQuery$.next('');
    }
  }

  clearSearch(): void {
    this.quickSearch.set('');
    this.recordResults.set([]);
    this.searchLoading.set(false);
    this.searchOpen.set(false);
    this.activeSearchIndex.set(0);
    this.searchQuery$.next('');
  }

  onSearchKeydown(event: KeyboardEvent): void {
    const routes = this.matchingRoutes();
    const records = this.recordResults();
    const total = routes.length + records.length;

    if (event.key === 'Escape') {
      this.searchOpen.set(false);
      return;
    }
    if (event.key === 'ArrowDown' && total > 0) {
      event.preventDefault();
      this.searchOpen.set(true);
      this.activeSearchIndex.set((this.activeSearchIndex() + 1) % total);
      return;
    }
    if (event.key === 'ArrowUp' && total > 0) {
      event.preventDefault();
      this.searchOpen.set(true);
      this.activeSearchIndex.set((this.activeSearchIndex() - 1 + total) % total);
      return;
    }
    if (event.key === 'Enter') {
      event.preventDefault();
      if (total === 0) return;
      const idx = Math.min(this.activeSearchIndex(), total - 1);
      if (idx < routes.length) {
        this.navigateTo(routes[idx].route);
      } else {
        this.navigateToRecord(records[idx - routes.length]);
      }
    }
  }

  navigateTo(route: string): void {
    this.clearSearch();
    this.sidebarOpen.set(false);
    this.router.navigate([route]);
  }

  navigateToRecord(rec: GlobalSearchResult): void {
    this.clearSearch();
    this.sidebarOpen.set(false);
    this.router.navigate([rec.route], {
      queryParams: rec.searchTerm ? { search: rec.searchTerm } : undefined
    });
  }

  toggleNotifications(): void {
    this.notificationsOpen = !this.notificationsOpen;
    if (!this.notificationsOpen) return;
    this.searchOpen.set(false);
    this.loadNotificationsPreview();
  }

  loadNotificationsPreview(): void {
    this.notificationsLoading = true;
    this.notificationService.list(false, 0, 6).subscribe({
      next: response => {
        this.notificationPreview = response.data.content;
        this.notificationsLoading = false;
      },
      error: () => {
        this.notificationsLoading = false;
        this.snack.open('Unable to load notifications.', 'Dismiss', { duration: 3500 });
      }
    });
    this.notificationService.refreshUnreadCount(true).subscribe({
      error: () => {}
    });
  }

  openNotification(notification: CrmNotification): void {
    if (!notification.isRead) {
      notification.isRead = true;
      this.notificationService.markRead(notification.id).subscribe({
        error: () => {
          notification.isRead = false;
          this.snack.open('Unable to mark notification as read.', 'Dismiss', { duration: 3500 });
        }
      });
    }
    this.notificationsOpen = false;
    const targetRoute = this.notificationService.routeForNotification(notification.entityType);
    this.router.navigate([targetRoute]);
  }

  markAllNotificationsRead(): void {
    this.notificationService.markAllRead().subscribe({
      next: () => this.notificationPreview = this.notificationPreview.map(item => ({ ...item, isRead: true })),
      error: () => this.snack.open('Unable to mark notifications as read.', 'Dismiss', { duration: 3500 })
    });
  }

  handleLogout(): void {
    this.authService.logout();
    this.router.navigate(['/']);
  }
}
