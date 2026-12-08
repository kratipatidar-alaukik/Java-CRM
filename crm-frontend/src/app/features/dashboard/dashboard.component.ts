import { CommonModule } from '@angular/common';
import { Component, OnInit, inject, signal } from '@angular/core';
import { MatSnackBar, MatSnackBarModule } from '@angular/material/snack-bar';
import { finalize } from 'rxjs';
import { ChartSeriesResponse, DashboardResponse } from '../../core/models/dashboard.model';
import { DashboardService } from '../../core/services/dashboard.service';

@Component({
  selector: 'app-dashboard',
  standalone: true,
  imports: [CommonModule, MatSnackBarModule],
  template: `
    <section class="space-y-6 text-slate-900">
      <header class="flex flex-wrap items-end justify-between gap-4">
        <div>
          <p class="text-sm font-medium text-blue-700">Role-based overview</p>
          <div class="mt-1 flex flex-wrap items-center gap-3">
            <h1 class="text-2xl font-semibold tracking-tight text-slate-950">Dashboard</h1>
            <span *ngIf="dashboard()" class="rounded-full border border-blue-200 bg-blue-50 px-3 py-1 text-xs font-semibold text-blue-800">{{ dashboard()?.scopeLabel }}</span>
          </div>
        </div>
        <button type="button" (click)="load()" [disabled]="loading()" class="inline-flex items-center gap-2 rounded-xl border border-slate-200 bg-white px-4 py-2.5 text-sm font-semibold text-slate-700 hover:bg-slate-50 disabled:cursor-wait disabled:opacity-60">
          <span class="material-symbols-outlined text-lg" [class.animate-spin]="loading()">refresh</span>{{ loading() ? 'Refreshing…' : 'Refresh' }}
        </button>
      </header>

      <div *ngIf="errorMessage()" role="alert" class="rounded-xl border border-rose-200 bg-rose-50 p-4 text-sm text-rose-700">{{ errorMessage() }}</div>
      <div *ngIf="loading() && !dashboard()" class="rounded-xl border border-slate-200/80 bg-white p-8 text-center text-sm text-slate-500">Loading dashboard…</div>

      <ng-container *ngIf="dashboard() as data">
        <div class="grid gap-4 sm:grid-cols-2 xl:grid-cols-3">
          <article class="rounded-xl border border-slate-200/80 bg-white p-5 shadow-xs">
            <div class="flex items-start justify-between"><p class="text-sm font-medium text-slate-500">Total Leads</p><span class="material-symbols-outlined rounded-lg bg-blue-50 p-2 text-blue-700">person_search</span></div>
            <p class="mt-3 text-2xl font-semibold tracking-tight text-slate-950">{{ data.kpis.totalLeads | number }}</p>
            <p class="mt-1 text-xs text-slate-500">{{ data.kpis.convertedLeads | number }} converted <span class="mx-1">·</span>{{ data.kpis.conversionRatePercent | number:'1.0-1' }}% conversion</p>
          </article>
          <article class="rounded-xl border border-slate-200/80 bg-white p-5 shadow-xs">
            <div class="flex items-start justify-between"><p class="text-sm font-medium text-slate-500">Open Pipeline Value</p><span class="material-symbols-outlined rounded-lg bg-indigo-50 p-2 text-indigo-700">trending_up</span></div>
            <p class="mt-3 text-2xl font-semibold tracking-tight text-slate-950">{{ data.kpis.pipelineValue | currency:'USD':'symbol':'1.0-0' }}</p>
            <p class="mt-1 text-xs text-slate-500">{{ data.kpis.totalDeals | number }} total deals</p>
          </article>
          <article class="rounded-xl border border-emerald-200/80 bg-white p-5 shadow-xs">
            <div class="flex items-start justify-between"><p class="text-sm font-medium text-slate-500">Won Revenue</p><span class="material-symbols-outlined rounded-lg bg-emerald-50 p-2 text-emerald-700">paid</span></div>
            <p class="mt-3 text-2xl font-semibold tracking-tight text-emerald-700">{{ data.kpis.wonRevenue | currency:'USD':'symbol':'1.0-0' }}</p>
            <p class="mt-1 text-xs text-slate-500">{{ data.kpis.wonDeals | number }} deals won</p>
          </article>
          <article class="rounded-xl border border-slate-200/80 bg-white p-5 shadow-xs">
            <div class="flex items-start justify-between"><p class="text-sm font-medium text-slate-500">Collected Revenue</p><span class="material-symbols-outlined rounded-lg bg-teal-50 p-2 text-teal-700">account_balance_wallet</span></div>
            <p class="mt-3 text-2xl font-semibold tracking-tight text-slate-950">{{ data.kpis.collectedRevenue | currency:'USD':'symbol':'1.0-0' }}</p>
            <p class="mt-1 text-xs text-slate-500">{{ data.kpis.totalInvoiced | currency:'USD':'symbol':'1.0-0' }} invoiced</p>
          </article>
          <article class="rounded-xl border border-slate-200/80 bg-white p-5 shadow-xs">
            <div class="flex items-start justify-between"><p class="text-sm font-medium text-slate-500">Active Companies</p><span class="material-symbols-outlined rounded-lg bg-cyan-50 p-2 text-cyan-700">domain</span></div>
            <p class="mt-3 text-2xl font-semibold tracking-tight text-slate-950">{{ data.kpis.totalCompanies | number }}</p>
            <p class="mt-1 text-xs text-slate-500">Companies in your scope</p>
          </article>
          <article class="rounded-xl border border-slate-200/80 bg-white p-5 shadow-xs">
            <div class="flex items-start justify-between"><p class="text-sm font-medium text-slate-500">Tasks &amp; Meetings</p><span class="material-symbols-outlined rounded-lg bg-amber-50 p-2 text-amber-700">event_available</span></div>
            <p class="mt-3 text-2xl font-semibold tracking-tight text-slate-950">{{ data.kpis.pendingTasks | number }} <span class="text-sm font-medium text-slate-400">/</span> {{ data.kpis.upcomingMeetings | number }}</p>
            <p class="mt-1 text-xs text-slate-500">Pending tasks <span class="mx-1">·</span> upcoming meetings</p>
          </article>
        </div>

        <div class="grid gap-5 lg:grid-cols-2 2xl:grid-cols-3">
          <article class="rounded-xl border border-slate-200/80 bg-white p-5 shadow-xs">
            <div class="mb-5 flex items-start justify-between"><div><h2 class="font-semibold text-slate-900">Sales Pipeline by Stage</h2><p class="mt-1 text-xs text-slate-500">Deal volume and total value by stage</p></div><span class="material-symbols-outlined text-slate-400">bar_chart</span></div>
            <div class="space-y-4">
              <div *ngFor="let label of data.pipelineByStage.labels; let i = index">
                <div class="mb-1.5 flex items-center justify-between gap-3 text-xs"><span class="truncate font-medium text-slate-700">{{ label }}</span><span class="shrink-0 text-slate-500">{{ data.pipelineByStage.counts[i] || 0 }} deals <span class="mx-1">·</span>{{ data.pipelineByStage.values[i] || 0 | currency:'USD':'symbol':'1.0-0' }}</span></div>
                <div class="h-2 overflow-hidden rounded-full bg-slate-100"><div class="h-full rounded-full bg-blue-600 transition-all duration-500" [style.width.%]="valueWidth(data.pipelineByStage, i)"></div></div>
              </div>
              <p *ngIf="!data.pipelineByStage.labels.length" class="py-5 text-center text-sm text-slate-400">No pipeline data available.</p>
            </div>
          </article>

          <article class="rounded-xl border border-slate-200/80 bg-white p-5 shadow-xs">
            <div class="mb-5 flex items-start justify-between"><div><h2 class="font-semibold text-slate-900">Leads by Status</h2><p class="mt-1 text-xs text-slate-500">Distribution of leads by current status</p></div><span class="material-symbols-outlined text-slate-400">donut_small</span></div>
            <div class="space-y-4">
              <div *ngFor="let label of data.leadsByStatus.labels; let i = index">
                <div class="mb-1.5 flex items-center justify-between text-xs"><span class="font-medium text-slate-700">{{ label }}</span><span class="text-slate-500">{{ data.leadsByStatus.counts[i] || 0 | number }}</span></div>
                <div class="h-2 overflow-hidden rounded-full bg-slate-100"><div class="h-full rounded-full bg-indigo-500 transition-all duration-500" [style.width.%]="countWidth(data.leadsByStatus, i)"></div></div>
              </div>
              <p *ngIf="!data.leadsByStatus.labels.length" class="py-5 text-center text-sm text-slate-400">No lead status data available.</p>
            </div>
          </article>

          <article class="rounded-xl border border-slate-200/80 bg-white p-5 shadow-xs">
            <div class="mb-5 flex items-start justify-between"><div><h2 class="font-semibold text-slate-900">Leads by Source</h2><p class="mt-1 text-xs text-slate-500">Lead acquisition channels</p></div><span class="material-symbols-outlined text-slate-400">campaign</span></div>
            <div class="space-y-4">
              <div *ngFor="let label of data.leadsBySource.labels; let i = index">
                <div class="mb-1.5 flex items-center justify-between text-xs"><span class="font-medium text-slate-700">{{ label }}</span><span class="text-slate-500">{{ data.leadsBySource.counts[i] || 0 | number }}</span></div>
                <div class="h-2 overflow-hidden rounded-full bg-slate-100"><div class="h-full rounded-full bg-cyan-500 transition-all duration-500" [style.width.%]="countWidth(data.leadsBySource, i)"></div></div>
              </div>
              <p *ngIf="!data.leadsBySource.labels.length" class="py-5 text-center text-sm text-slate-400">No lead source data available.</p>
            </div>
          </article>
        </div>

        <div class="grid gap-5 2xl:grid-cols-2">
          <article *ngIf="data.role !== 'EMPLOYEE' && data.topPerformers.length" class="overflow-hidden rounded-xl border border-slate-200/80 bg-white shadow-xs">
            <div class="flex items-center justify-between border-b border-slate-100 px-5 py-4"><div><h2 class="font-semibold text-slate-900">Top Performers</h2><p class="mt-1 text-xs text-slate-500">Team performance in your scope</p></div><span class="material-symbols-outlined text-amber-500">workspace_premium</span></div>
            <div class="overflow-x-auto">
              <table class="w-full text-left text-sm">
                <thead class="bg-slate-50 text-xs uppercase tracking-wide text-slate-500"><tr><th class="px-5 py-3 font-medium">Employee</th><th class="px-4 py-3 font-medium">Leads</th><th class="px-4 py-3 font-medium">Converted</th><th class="px-4 py-3 font-medium">Won</th><th class="px-5 py-3 text-right font-medium">Revenue</th></tr></thead>
                <tbody><tr *ngFor="let person of data.topPerformers" class="border-t border-slate-100"><td class="px-5 py-3"><p class="font-medium text-slate-800">{{ person.fullName }}</p><p class="text-xs text-slate-400">{{ roleLabel(person.role) }}</p></td><td class="px-4 py-3 text-slate-600">{{ person.leadsHandled | number }}</td><td class="px-4 py-3 text-slate-600">{{ person.convertedLeads | number }}</td><td class="px-4 py-3 text-slate-600">{{ person.dealsWon | number }}</td><td class="px-5 py-3 text-right font-medium text-emerald-700">{{ person.wonRevenue | currency:'USD':'symbol':'1.0-0' }}</td></tr></tbody>
              </table>
            </div>
          </article>
          <article class="overflow-hidden rounded-xl border border-slate-200/80 bg-white shadow-xs">
            <div class="border-b border-slate-100 px-5 py-4"><h2 class="font-semibold text-slate-900">Recent Activity</h2><p class="mt-1 text-xs text-slate-500">Latest updates across your workspace</p></div>
            <div *ngIf="!data.recentActivities.length" class="px-5 py-10 text-center text-sm text-slate-400">No recent activity to show.</div>
            <ol *ngIf="data.recentActivities.length" class="divide-y divide-slate-100">
              <li *ngFor="let activity of data.recentActivities" class="flex gap-3 px-5 py-4">
                <span class="mt-1 h-2.5 w-2.5 shrink-0 rounded-full bg-blue-500 ring-4 ring-blue-50"></span>
                <div class="min-w-0 flex-1"><div class="flex flex-wrap items-center gap-2"><span class="text-sm font-medium text-slate-900">{{ activity.actorName }}</span><span [class]="actionBadge(activity.action)">{{ activity.action }}</span></div><p class="mt-1 text-sm text-slate-600">{{ activity.entityType }} <span *ngIf="activity.entityId !== null" class="font-medium text-slate-800">#{{ activity.entityId }}</span></p><p class="mt-1 text-xs text-slate-400">{{ relativeTime(activity.createdAt) }}</p></div>
              </li>
            </ol>
          </article>
        </div>
      </ng-container>
    </section>
  `
})
export class DashboardComponent implements OnInit {
  private readonly api = inject(DashboardService);
  private readonly snack = inject(MatSnackBar);

  readonly dashboard = signal<DashboardResponse | null>(null);
  readonly loading = signal(false);
  readonly errorMessage = signal('');

  ngOnInit(): void {
    this.load();
  }

  load(): void {
    this.loading.set(true);
    this.errorMessage.set('');
    this.api.getDashboard().pipe(finalize(() => this.loading.set(false))).subscribe({
      next: response => this.dashboard.set(response.data),
      error: () => {
        this.errorMessage.set('Dashboard data could not be loaded. Please try again.');
        this.snack.open('Unable to load dashboard data.', 'Dismiss', { duration: 4000 });
      }
    });
  }

  countWidth(series: ChartSeriesResponse, index: number): number {
    const count = series.counts[index] || 0;
    const maximum = Math.max(...series.counts, 0);
    return maximum ? Math.max(3, (count / maximum) * 100) : 0;
  }

  valueWidth(series: ChartSeriesResponse, index: number): number {
    const value = series.values[index] || 0;
    const maximum = Math.max(...series.values, 0);
    return maximum ? Math.max(3, (value / maximum) * 100) : 0;
  }

  roleLabel(role: string): string {
    return role.replaceAll('_', ' ').toLowerCase().replace(/\b\w/g, character => character.toUpperCase());
  }

  actionBadge(action: string): string {
    const color = /creat|convert|won|complet/i.test(action)
      ? 'bg-emerald-50 text-emerald-700'
      : /delet|remov|fail/i.test(action)
        ? 'bg-rose-50 text-rose-700'
        : 'bg-blue-50 text-blue-700';
    return `rounded-full px-2 py-0.5 text-[11px] font-semibold ${color}`;
  }

  relativeTime(value: string): string {
    const timestamp = new Date(value).getTime();
    if (!Number.isFinite(timestamp)) return 'Time unavailable';
    const seconds = Math.max(0, Math.floor((Date.now() - timestamp) / 1000));
    if (seconds < 60) return 'Just now';
    if (seconds < 3600) return `${Math.floor(seconds / 60)}m ago`;
    if (seconds < 86400) return `${Math.floor(seconds / 3600)}h ago`;
    if (seconds < 604800) return `${Math.floor(seconds / 86400)}d ago`;
    return new Date(timestamp).toLocaleDateString();
  }
}
