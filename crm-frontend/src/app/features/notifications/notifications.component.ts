import { CommonModule } from '@angular/common';
import { Component, OnInit, inject, ChangeDetectionStrategy } from '@angular/core';
import { Router } from '@angular/router';
import { MatPaginatorModule, PageEvent } from '@angular/material/paginator';
import { MatSnackBar, MatSnackBarModule } from '@angular/material/snack-bar';
import { CrmNotification } from '../../core/models/notification.model';
import { NotificationService } from '../../core/services/notification.service';

@Component({
  changeDetection: ChangeDetectionStrategy.Eager,
  selector: 'app-notifications', standalone: true,
  imports: [CommonModule, MatPaginatorModule, MatSnackBarModule],
  template: `
    <section class="mx-auto max-w-4xl space-y-6">
      <header class="flex flex-wrap items-end justify-between gap-4">
        <div><p class="text-sm font-medium text-blue-700">Updates</p><h1 class="mt-1 text-2xl font-semibold tracking-tight text-slate-950">Notifications</h1><p class="mt-1 text-sm text-slate-500">Stay on top of customer and team activity.</p></div>
        <div class="flex items-center gap-2">
          <button type="button" (click)="refreshAll()" class="rounded-xl border border-slate-200 bg-white px-3.5 py-2.5 text-sm font-semibold text-slate-700 hover:bg-slate-50">Refresh</button>
          <button type="button" (click)="markAllRead()" [disabled]="!unreadCount()" class="rounded-xl border border-slate-200 bg-white px-4 py-2.5 text-sm font-semibold text-slate-700 hover:bg-slate-50 disabled:opacity-50">Mark all as read</button>
        </div>
      </header>
      <div class="flex gap-2 border-b border-slate-200"><button type="button" (click)="setTab(false)" [class]="!unreadOnly ? activeTab : inactiveTab">All notifications</button><button type="button" (click)="setTab(true)" [class]="unreadOnly ? activeTab : inactiveTab">Unread <span *ngIf="unreadCount()" class="ml-1 rounded-full bg-blue-100 px-2 py-0.5 text-xs text-blue-800">{{ unreadCount() }}</span></button></div>
      <div class="overflow-hidden rounded-xl border border-slate-200/80 bg-white shadow-xs">
        <div *ngIf="loading" class="flex items-center justify-center gap-3 p-10 text-sm text-slate-500"><span class="material-symbols-outlined animate-spin text-blue-700">progress_activity</span>Loading notifications…</div>
        <div *ngIf="!loading && !items.length" class="px-6 py-14 text-center"><div class="mx-auto flex h-12 w-12 items-center justify-center rounded-full bg-slate-100 text-slate-500"><span class="material-symbols-outlined">notifications_none</span></div><h2 class="mt-3 text-sm font-semibold text-slate-900">You're all caught up</h2><p class="mt-1 text-sm text-slate-500">{{ unreadOnly ? 'No unread notifications.' : 'New activity will appear here.' }}</p></div>
        <article *ngFor="let notification of items"
                 (click)="openEntity(notification)"
                 class="flex gap-4 border-b border-slate-100 p-5 last:border-0 transition hover:bg-slate-50/80 cursor-pointer"
                 [class.bg-blue-50/40]="!notification.isRead">
          <div class="mt-0.5 flex h-9 w-9 shrink-0 items-center justify-center rounded-full" [class]="notification.isRead ? 'bg-slate-100 text-slate-500' : 'bg-blue-100 text-blue-700'"><span class="material-symbols-outlined text-lg">notifications</span></div>
          <div class="min-w-0 flex-1">
            <div class="flex flex-wrap items-center justify-between gap-2">
              <div class="flex flex-wrap items-center gap-2">
                <h2 class="text-sm font-semibold text-slate-900">{{ notification.title }}</h2>
                <span *ngIf="notification.type" class="rounded-full bg-slate-100 px-2 py-0.5 text-[11px] font-medium text-slate-600">{{ typeLabel(notification.type) }}</span>
                <span *ngIf="notification.entityType" class="rounded-full bg-blue-50 px-2 py-0.5 text-[11px] font-medium text-blue-700">{{ notification.entityType }}<ng-container *ngIf="notification.entityId"> #{{ notification.entityId }}</ng-container></span>
              </div>
              <time class="text-xs text-slate-500">{{ notification.createdAt | date:'medium' }}</time>
            </div>
            <p class="mt-1 text-sm leading-6 text-slate-600">{{ notification.message }}</p>
            <div class="mt-3 flex gap-4">
              <button *ngIf="!notification.isRead" type="button" (click)="markRead(notification, $event)" class="text-xs font-semibold text-slate-600 hover:text-slate-900">Mark as read</button>
              <button *ngIf="canNavigate(notification)" type="button" (click)="openEntity(notification); $event.stopPropagation()" class="text-xs font-semibold text-blue-700 hover:text-blue-900">Open {{ notification.entityType }} →</button>
            </div>
          </div>
          <span *ngIf="!notification.isRead" class="mt-2 h-2 w-2 shrink-0 rounded-full bg-blue-600" aria-label="Unread"></span>
        </article>
        <mat-paginator *ngIf="total > pageSize" [length]="total" [pageIndex]="page" [pageSize]="pageSize" [pageSizeOptions]="[10,20,50]" (page)="pageChanged($event)" aria-label="Notification pages"></mat-paginator>
      </div>
    </section>
  `
})
export class NotificationsComponent implements OnInit {
  private readonly api = inject(NotificationService);
  private readonly snack = inject(MatSnackBar);
  private readonly router = inject(Router);
  readonly unreadCount = this.api.unreadCount;
  readonly activeTab = 'border-b-2 border-blue-700 px-3 py-3 text-sm font-semibold text-blue-700';
  readonly inactiveTab = 'px-3 py-3 text-sm font-medium text-slate-500 hover:text-slate-800';
  items: CrmNotification[] = [];
  unreadOnly = false;
  loading = false;
  page = 0;
  pageSize = 20;
  total = 0;
  ngOnInit(): void { this.refreshAll(); }
  refreshAll(): void { this.refreshUnread(); this.load(); }
  private refreshUnread(): void { this.api.refreshUnreadCount().subscribe({ error: () => this.snack.open('Unable to refresh unread count.', 'Dismiss', { duration: 3500 }) }); }
  load(): void {
    this.loading = true;
    this.api.list(this.unreadOnly, this.page, this.pageSize).subscribe({
      next: result => { this.items = result.data.content; this.total = result.data.totalElements; this.loading = false; },
      error: () => { this.loading = false; this.snack.open('Unable to load notifications.', 'Dismiss', { duration: 4000 }); }
    });
  }
  setTab(unread: boolean): void { this.unreadOnly = unread; this.page = 0; this.load(); }
  pageChanged(event: PageEvent): void { this.page = event.pageIndex; this.pageSize = event.pageSize; this.load(); }
  markRead(notification: CrmNotification, event?: Event): void {
    event?.stopPropagation();
    if (notification.isRead) return;
    this.api.markRead(notification.id).subscribe({
      next: () => { notification.isRead = true; if (this.unreadOnly) this.load(); },
      error: () => this.snack.open('Unable to mark notification as read.', 'Dismiss', { duration: 3500 })
    });
  }
  canNavigate(notification: CrmNotification): boolean {
    return this.api.routeForNotification(notification.entityType) !== '/notifications';
  }
  openEntity(notification: CrmNotification): void {
    if (!notification.isRead) {
      notification.isRead = true;
      this.api.markRead(notification.id).subscribe({ error: () => {} });
    }
    const target = this.api.routeForNotification(notification.entityType);
    if (target !== '/notifications') {
      this.router.navigate([target]);
    }
  }
  markAllRead(): void {
    this.api.markAllRead().subscribe({
      next: () => { this.items = this.items.map(item => ({ ...item, isRead: true })); this.snack.open('All notifications marked as read.', 'Dismiss', { duration: 2500 }); this.load(); },
      error: () => this.snack.open('Unable to mark notifications as read.', 'Dismiss', { duration: 3500 })
    });
  }
  typeLabel(type: string): string {
    return type.replaceAll('_', ' ').toLowerCase().replace(/\b\w/g, ch => ch.toUpperCase());
  }
}
