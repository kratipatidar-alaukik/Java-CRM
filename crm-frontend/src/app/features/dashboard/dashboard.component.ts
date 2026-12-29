import { CommonModule } from '@angular/common';
import { Component, OnInit, inject, signal, ChangeDetectionStrategy } from '@angular/core';
import { RouterModule } from '@angular/router';
import { MatSnackBar, MatSnackBarModule } from '@angular/material/snack-bar';
import { finalize } from 'rxjs';
import { ChartSeriesResponse, DashboardResponse } from '../../core/models/dashboard.model';
import { DashboardService } from '../../core/services/dashboard.service';
import { SettingsService } from '../../core/services/settings.service';
import { UserContextService } from '../../core/services/user-context.service';

interface DonutSlice {
  label: string;
  count: number;
  percent: number;
  color: string;
  dashArray: string;
  dashOffset: number;
}

@Component({
  changeDetection: ChangeDetectionStrategy.Eager,
  selector: 'app-dashboard',
  standalone: true,
  imports: [CommonModule, RouterModule, MatSnackBarModule],
  styles: [`
    @keyframes dashFadeUp {
      from {
        opacity: 0;
        transform: translateY(14px);
      }
      to {
        opacity: 1;
        transform: translateY(0);
      }
    }

    @keyframes barGrowUp {
      from {
        transform: scaleY(0);
      }
      to {
        transform: scaleY(1);
      }
    }

    .dash-enter { animation: dashFadeUp 0.45s cubic-bezier(0.22, 1, 0.36, 1) both; }
    .dash-enter-1 { animation: dashFadeUp 0.45s cubic-bezier(0.22, 1, 0.36, 1) 0.06s both; }
    .dash-enter-2 { animation: dashFadeUp 0.45s cubic-bezier(0.22, 1, 0.36, 1) 0.12s both; }
    .dash-enter-3 { animation: dashFadeUp 0.45s cubic-bezier(0.22, 1, 0.36, 1) 0.18s both; }

    .bar-grow {
      transform-origin: bottom;
      animation: barGrowUp 0.65s cubic-bezier(0.22, 1, 0.36, 1) both;
    }

    @media (prefers-reduced-motion: reduce) {
      .dash-enter, .dash-enter-1, .dash-enter-2, .dash-enter-3, .bar-grow {
        animation: none !important;
      }
    }
  `],
  template: `
    <section class="space-y-6 text-slate-900">

      <!-- EXECUTIVE HERO HEADER -->
      <header class="dash-enter relative overflow-hidden rounded-2xl bg-gradient-to-r from-[#12345b] via-[#174275] to-[#1e4f8f] p-6 text-white shadow-lg shadow-blue-950/15">
        <div class="pointer-events-none absolute -right-12 -top-12 h-56 w-56 rounded-full bg-sky-400/15 blur-2xl"></div>
        <div class="pointer-events-none absolute -bottom-16 left-1/3 h-44 w-44 rounded-full bg-indigo-400/20 blur-2xl"></div>

        <div class="relative z-10 flex flex-wrap items-center justify-between gap-4">
          <div>
            <div class="flex flex-wrap items-center gap-2.5">
              <span class="inline-flex items-center gap-1.5 rounded-full border border-white/20 bg-white/10 px-3 py-1 text-[11px] font-semibold text-sky-100 backdrop-blur-xs">
                <span class="h-1.5 w-1.5 rounded-full bg-emerald-400 animate-pulse"></span>
                {{ dashboard()?.scopeLabel || 'Workspace Overview' }}
              </span>
              <span class="rounded-full bg-blue-950/40 px-2.5 py-1 text-[11px] font-medium text-blue-200">
                {{ userContext.currentRole() }}
              </span>
            </div>

            <h1 class="mt-2.5 text-2xl font-bold tracking-tight sm:text-3xl">
              {{ greetingText }}, {{ userContext.currentUser()?.firstName || 'Team' }}
            </h1>
          </div>

          <div class="flex flex-wrap items-center gap-2.5">
            <a routerLink="/leads" class="inline-flex items-center gap-1.5 rounded-xl border border-white/20 bg-white/10 px-3.5 py-2 text-xs font-semibold text-white backdrop-blur-xs transition hover:-translate-y-0.5 hover:bg-white/20">
              <span class="material-symbols-outlined text-base">person_search</span>
              Leads
            </a>
            <a routerLink="/deals" class="inline-flex items-center gap-1.5 rounded-xl border border-white/20 bg-white/10 px-3.5 py-2 text-xs font-semibold text-white backdrop-blur-xs transition hover:-translate-y-0.5 hover:bg-white/20">
              <span class="material-symbols-outlined text-base">view_kanban</span>
              Deals
            </a>
            <a routerLink="/reports" class="inline-flex items-center gap-1.5 rounded-xl border border-white/20 bg-white/10 px-3.5 py-2 text-xs font-semibold text-white backdrop-blur-xs transition hover:-translate-y-0.5 hover:bg-white/20">
              <span class="material-symbols-outlined text-base">bar_chart</span>
              Reports
            </a>
            <button
              type="button"
              (click)="load()"
              [disabled]="loading()"
              class="inline-flex items-center gap-2 rounded-xl bg-white px-4 py-2 text-xs font-bold text-slate-900 shadow-sm transition hover:-translate-y-0.5 hover:bg-blue-50 disabled:cursor-wait disabled:opacity-60"
            >
              <span class="material-symbols-outlined text-base text-blue-700" [class.animate-spin]="loading()">refresh</span>
              {{ loading() ? 'Refreshing…' : 'Refresh' }}
            </button>
          </div>
        </div>
      </header>

      <div *ngIf="errorMessage()" role="alert" class="rounded-xl border border-rose-200 bg-rose-50 p-4 text-sm text-rose-700">
        {{ errorMessage() }}
      </div>
      <div *ngIf="loading() && !dashboard()" class="rounded-2xl border border-slate-200/80 bg-white p-10 text-center text-sm text-slate-500 shadow-xs">
        <span class="material-symbols-outlined animate-spin text-2xl text-blue-600 mb-2">progress_activity</span>
        <p>Loading live CRM analytics…</p>
      </div>

      <ng-container *ngIf="dashboard() as data">

        <!-- 6 INTERACTIVE KPI CARDS -->
        <div class="dash-enter-1 grid gap-4 sm:grid-cols-2 xl:grid-cols-3">
          <a routerLink="/leads" class="group rounded-2xl border border-slate-200/80 bg-white p-5 shadow-xs transition-all duration-300 hover:-translate-y-1 hover:border-blue-200 hover:shadow-lg hover:shadow-blue-950/5">
            <div class="flex items-start justify-between">
              <div>
                <p class="text-xs font-semibold uppercase tracking-wide text-slate-500">Total Leads</p>
                <p class="mt-2 text-3xl font-bold tracking-tight text-slate-950">{{ data.kpis.totalLeads | number }}</p>
              </div>
              <span class="material-symbols-outlined rounded-xl bg-blue-50 p-2.5 text-blue-700 transition-transform duration-300 group-hover:scale-110 group-hover:bg-blue-600 group-hover:text-white">person_search</span>
            </div>
            <div class="mt-4">
              <div class="flex items-center justify-between text-xs text-slate-500 mb-1.5">
                <span>{{ data.kpis.convertedLeads | number }} converted</span>
                <span class="font-semibold text-blue-700">{{ data.kpis.conversionRatePercent | number:'1.0-1' }}% rate</span>
              </div>
              <div class="h-1.5 overflow-hidden rounded-full bg-slate-100">
                <div class="h-full rounded-full bg-gradient-to-r from-blue-500 to-indigo-600 transition-all duration-700" [style.width.%]="clampPercent(data.kpis.conversionRatePercent)"></div>
              </div>
            </div>
          </a>

          <a routerLink="/deals" class="group rounded-2xl border border-slate-200/80 bg-white p-5 shadow-xs transition-all duration-300 hover:-translate-y-1 hover:border-indigo-200 hover:shadow-lg hover:shadow-indigo-950/5">
            <div class="flex items-start justify-between">
              <div>
                <p class="text-xs font-semibold uppercase tracking-wide text-slate-500">Open Pipeline Value</p>
                <p class="mt-2 text-3xl font-bold tracking-tight text-slate-950">{{ data.kpis.pipelineValue | currency:settingsService.activeCurrency():'symbol':'1.0-0' }}</p>
              </div>
              <span class="material-symbols-outlined rounded-xl bg-indigo-50 p-2.5 text-indigo-700 transition-transform duration-300 group-hover:scale-110 group-hover:bg-indigo-600 group-hover:text-white">trending_up</span>
            </div>
            <div class="mt-4 flex items-center justify-between text-xs text-slate-500">
              <span>{{ data.kpis.totalDeals | number }} total deals in scope</span>
              <span class="font-semibold text-indigo-700 group-hover:translate-x-0.5 transition-transform">View board →</span>
            </div>
          </a>

          <a routerLink="/deals" class="group rounded-2xl border border-emerald-200/80 bg-gradient-to-br from-white to-emerald-50/40 p-5 shadow-xs transition-all duration-300 hover:-translate-y-1 hover:border-emerald-300 hover:shadow-lg hover:shadow-emerald-950/5">
            <div class="flex items-start justify-between">
              <div>
                <p class="text-xs font-semibold uppercase tracking-wide text-slate-500">Won Revenue</p>
                <p class="mt-2 text-3xl font-bold tracking-tight text-emerald-700">{{ data.kpis.wonRevenue | currency:settingsService.activeCurrency():'symbol':'1.0-0' }}</p>
              </div>
              <span class="material-symbols-outlined rounded-xl bg-emerald-100 p-2.5 text-emerald-700 transition-transform duration-300 group-hover:scale-110 group-hover:bg-emerald-600 group-hover:text-white">paid</span>
            </div>
            <div class="mt-4">
              <div class="flex items-center justify-between text-xs text-slate-600 mb-1.5">
                <span>{{ data.kpis.wonDeals | number }} deals won</span>
                <span class="font-semibold text-emerald-700">{{ dealWinRatio(data) | number:'1.0-0' }}% of deals</span>
              </div>
              <div class="h-1.5 overflow-hidden rounded-full bg-emerald-100">
                <div class="h-full rounded-full bg-emerald-600 transition-all duration-700" [style.width.%]="dealWinRatio(data)"></div>
              </div>
            </div>
          </a>

          <a routerLink="/invoices" class="group rounded-2xl border border-slate-200/80 bg-white p-5 shadow-xs transition-all duration-300 hover:-translate-y-1 hover:border-teal-200 hover:shadow-lg hover:shadow-teal-950/5">
            <div class="flex items-start justify-between">
              <div>
                <p class="text-xs font-semibold uppercase tracking-wide text-slate-500">Collected Revenue</p>
                <p class="mt-2 text-3xl font-bold tracking-tight text-slate-950">{{ data.kpis.collectedRevenue | currency:settingsService.activeCurrency():'symbol':'1.0-0' }}</p>
              </div>
              <span class="material-symbols-outlined rounded-xl bg-teal-50 p-2.5 text-teal-700 transition-transform duration-300 group-hover:scale-110 group-hover:bg-teal-600 group-hover:text-white">account_balance_wallet</span>
            </div>
            <div class="mt-4">
              <div class="flex items-center justify-between text-xs text-slate-500 mb-1.5">
                <span>{{ data.kpis.totalInvoiced | currency:settingsService.activeCurrency():'symbol':'1.0-0' }} invoiced</span>
                <span class="font-semibold text-teal-700">{{ collectionPercent(data) | number:'1.0-0' }}% collected</span>
              </div>
              <div class="h-1.5 overflow-hidden rounded-full bg-slate-100">
                <div class="h-full rounded-full bg-teal-600 transition-all duration-700" [style.width.%]="collectionPercent(data)"></div>
              </div>
            </div>
          </a>

          <a routerLink="/companies" class="group rounded-2xl border border-slate-200/80 bg-white p-5 shadow-xs transition-all duration-300 hover:-translate-y-1 hover:border-cyan-200 hover:shadow-lg hover:shadow-cyan-950/5">
            <div class="flex items-start justify-between">
              <div>
                <p class="text-xs font-semibold uppercase tracking-wide text-slate-500">Active Companies</p>
                <p class="mt-2 text-3xl font-bold tracking-tight text-slate-950">{{ data.kpis.totalCompanies | number }}</p>
              </div>
              <span class="material-symbols-outlined rounded-xl bg-cyan-50 p-2.5 text-cyan-700 transition-transform duration-300 group-hover:scale-110 group-hover:bg-cyan-600 group-hover:text-white">domain</span>
            </div>
            <div class="mt-4 flex items-center justify-between text-xs text-slate-500">
              <span>Organizations in customer directory</span>
              <span class="font-semibold text-cyan-700 group-hover:translate-x-0.5 transition-transform">Explore →</span>
            </div>
          </a>

          <a routerLink="/tasks" class="group rounded-2xl border border-slate-200/80 bg-white p-5 shadow-xs transition-all duration-300 hover:-translate-y-1 hover:border-amber-200 hover:shadow-lg hover:shadow-amber-950/5">
            <div class="flex items-start justify-between">
              <div>
                <p class="text-xs font-semibold uppercase tracking-wide text-slate-500">Pending Tasks &amp; Meetings</p>
                <p class="mt-2 text-3xl font-bold tracking-tight text-slate-950">
                  {{ data.kpis.pendingTasks | number }}
                  <span class="text-base font-medium text-slate-400">/</span>
                  {{ data.kpis.upcomingMeetings | number }}
                </p>
              </div>
              <span class="material-symbols-outlined rounded-xl bg-amber-50 p-2.5 text-amber-700 transition-transform duration-300 group-hover:scale-110 group-hover:bg-amber-600 group-hover:text-white">event_available</span>
            </div>
            <div class="mt-4 flex items-center justify-between text-xs text-slate-500">
              <span>Live pending tasks · upcoming meetings</span>
              <span class="font-semibold text-amber-700 group-hover:translate-x-0.5 transition-transform">Open tasks →</span>
            </div>
          </a>
        </div>

        <!-- ANALYTICS CHARTS ROW 1: PIPELINE COLUMN CHART + LEAD STATUS DONUT -->
        <div class="dash-enter-2 grid gap-5 lg:grid-cols-5">
          <!-- Interactive Pipeline Column Chart -->
          <article class="lg:col-span-3 rounded-2xl border border-slate-200/80 bg-white p-6 shadow-xs transition hover:shadow-md overflow-hidden">
            <div class="flex flex-col sm:flex-row sm:items-center sm:justify-between gap-3 mb-5">
              <div class="min-w-0">
                <h2 class="text-base font-bold text-slate-900 truncate">Sales Pipeline by Stage</h2>
                <p class="mt-0.5 text-xs text-slate-500 truncate">Hover any column to inspect stage metrics</p>
              </div>
              <div
                class="rounded-xl border px-3 py-1.5 text-xs font-semibold transition-colors duration-200 shrink-0 whitespace-nowrap tabular-nums self-start sm:self-auto"
                [class]="hoveredStageIndex() !== null
                  ? 'border-blue-300 bg-blue-50 text-blue-900'
                  : 'border-slate-200 bg-slate-50 text-slate-600'"
              >
                <ng-container *ngIf="hoveredStageIndex() !== null && data.pipelineByStage.labels[hoveredStageIndex()!]; else defaultStageSummary">
                  {{ data.pipelineByStage.labels[hoveredStageIndex()!] }}:
                  {{ data.pipelineByStage.counts[hoveredStageIndex()!] || 0 }}
                  {{ (data.pipelineByStage.counts[hoveredStageIndex()!] || 0) === 1 ? 'deal' : 'deals' }} ·
                  {{ (data.pipelineByStage.values[hoveredStageIndex()!] || 0) | currency:settingsService.activeCurrency():'symbol':'1.0-0' }}
                </ng-container>
                <ng-template #defaultStageSummary>
                  Open Pipeline: {{ (data.kpis.pipelineValue || 0) | currency:settingsService.activeCurrency():'symbol':'1.0-0' }}
                </ng-template>
              </div>
            </div>

            <div *ngIf="data.pipelineByStage.labels.length; else emptyPipelineChart" class="relative">
              <!-- Reference horizontal gridlines -->
              <div class="flex h-56 items-end gap-2 sm:gap-3 border-b border-slate-200 px-2 pt-6 pb-2 bg-[linear-gradient(to_top,rgba(226,232,240,0.45)_1px,transparent_1px)] bg-[length:100%_25%]">
                <div
                  *ngFor="let label of data.pipelineByStage.labels; let i = index"
                  (mouseenter)="hoveredStageIndex.set(i)"
                  (mouseleave)="hoveredStageIndex.set(null)"
                  class="group flex-1 h-full flex flex-col items-center justify-end gap-1.5 cursor-pointer"
                >
                  <span class="text-[10px] font-bold text-slate-500 transition-colors group-hover:text-blue-700">
                    {{ data.pipelineByStage.counts[i] || 0 }}
                  </span>
                  <div
                    class="bar-grow w-full max-w-[46px] rounded-t-xl transition-all duration-200 group-hover:brightness-110 group-hover:shadow-md"
                    [class.ring-2]="hoveredStageIndex() === i"
                    [class.ring-blue-400]="hoveredStageIndex() === i"
                    [style.height.%]="valueWidth(data.pipelineByStage, i)"
                    [style.animation-delay.ms]="i * 60"
                    [style.background]="stageGradient(label)"
                  ></div>
                </div>
              </div>

              <div class="mt-2.5 flex items-center gap-2 sm:gap-3 px-2">
                <div *ngFor="let label of data.pipelineByStage.labels; let i = index" class="flex-1 min-w-0 text-center">
                  <p class="truncate text-[10px] font-semibold text-slate-600">{{ label }}</p>
                  <p class="truncate text-[10px] text-slate-400">{{ (data.pipelineByStage.values[i] || 0) | currency:settingsService.activeCurrency():'symbol':'1.0-0' }}</p>
                </div>
              </div>
            </div>
            <ng-template #emptyPipelineChart>
              <p class="py-14 text-center text-sm text-slate-400">No pipeline stage data available yet.</p>
            </ng-template>
          </article>

          <!-- Interactive SVG Donut Chart: Leads by Status -->
          <article class="lg:col-span-2 rounded-2xl border border-slate-200/80 bg-white p-6 shadow-xs transition hover:shadow-md overflow-hidden">
            <div class="flex items-start justify-between mb-4">
              <div>
                <h2 class="text-base font-bold text-slate-900">Leads by Status</h2>
                <p class="mt-0.5 text-xs text-slate-500">Interactive funnel distribution</p>
              </div>
              <span class="material-symbols-outlined text-indigo-500">donut_small</span>
            </div>

            <div *ngIf="leadDonutSlices(data.leadsByStatus) as slices; else emptyStatus">
              <div *ngIf="slices.length; else emptyStatus" class="flex flex-col items-center gap-5">
                <div class="relative h-40 w-40 shrink-0">
                  <svg viewBox="0 0 140 140" class="h-full w-full -rotate-90">
                    <circle cx="70" cy="70" r="52" fill="none" stroke="#f1f5f9" stroke-width="15"></circle>
                    <circle
                      *ngFor="let slice of slices"
                      cx="70"
                      cy="70"
                      r="52"
                      fill="none"
                      [attr.stroke]="slice.color"
                      [attr.stroke-width]="hoveredStatus() === slice.label ? 19 : 15"
                      [attr.stroke-dasharray]="slice.dashArray"
                      [attr.stroke-dashoffset]="slice.dashOffset"
                      stroke-linecap="butt"
                      class="cursor-pointer transition-all duration-300"
                      (mouseenter)="hoveredStatus.set(slice.label)"
                      (mouseleave)="hoveredStatus.set(null)"
                    ></circle>
                  </svg>
                  <div class="pointer-events-none absolute inset-0 flex flex-col items-center justify-center text-center px-2">
                    <ng-container *ngIf="activeDonutSlice(slices) as active; else defaultCenter">
                      <span class="text-xl font-bold text-slate-900">{{ active.count | number }}</span>
                      <span class="text-[10px] font-semibold text-slate-500 truncate max-w-[84px]">{{ active.label }}</span>
                    </ng-container>
                    <ng-template #defaultCenter>
                      <span class="text-2xl font-bold text-slate-950">{{ data.kpis.totalLeads | number }}</span>
                      <span class="text-[10px] font-semibold uppercase tracking-wide text-slate-400">Total Leads</span>
                    </ng-template>
                  </div>
                </div>

                <div class="grid w-full grid-cols-1 sm:grid-cols-2 gap-2">
                  <div
                    *ngFor="let slice of slices"
                    (mouseenter)="hoveredStatus.set(slice.label)"
                    (mouseleave)="hoveredStatus.set(null)"
                    class="flex items-center justify-between gap-2 rounded-xl border border-slate-100 px-3 py-2 text-xs transition cursor-pointer"
                    [class.bg-slate-100]="hoveredStatus() === slice.label"
                    [class.border-slate-300]="hoveredStatus() === slice.label"
                  >
                    <span class="flex items-center gap-2 min-w-0 font-medium text-slate-700">
                      <span class="h-2.5 w-2.5 rounded-full shrink-0" [style.background]="slice.color"></span>
                      <span class="truncate">{{ slice.label }}</span>
                    </span>
                    <span class="shrink-0 font-semibold text-slate-900">
                      {{ slice.count | number }}
                      <span class="text-slate-400 font-normal">({{ slice.percent | number:'1.0-0' }}%)</span>
                    </span>
                  </div>
                </div>
              </div>
            </div>
            <ng-template #emptyStatus>
              <p class="py-14 text-center text-sm text-slate-400">No lead status data available.</p>
            </ng-template>
          </article>
        </div>

        <!-- ANALYTICS CHARTS ROW 2: REVENUE COLLECTION GAUGE + LEAD SOURCES -->
        <div class="dash-enter-2 grid gap-5 lg:grid-cols-2">
          <!-- Revenue Collection Ring Gauge & Mix -->
          <article class="rounded-2xl border border-slate-200/80 bg-white p-6 shadow-xs transition hover:shadow-md">
            <div class="flex items-start justify-between mb-5">
              <div>
                <h2 class="text-base font-bold text-slate-900">Revenue &amp; Collection Health</h2>
                <p class="mt-0.5 text-xs text-slate-500">Collected invoices vs. total invoiced &amp; pipeline</p>
              </div>
              <span class="material-symbols-outlined text-teal-600">donut_large</span>
            </div>

            <div class="flex flex-col sm:flex-row items-center gap-6">
              <div class="relative h-36 w-36 shrink-0">
                <svg viewBox="0 0 120 120" class="h-full w-full -rotate-90">
                  <circle cx="60" cy="60" r="46" fill="none" stroke="#e2e8f0" stroke-width="12"></circle>
                  <circle
                    cx="60"
                    cy="60"
                    r="46"
                    fill="none"
                    stroke="url(#revenueGrad)"
                    stroke-width="12"
                    stroke-linecap="round"
                    [attr.stroke-dasharray]="289.03"
                    [attr.stroke-dashoffset]="289.03 - (289.03 * collectionPercent(data)) / 100"
                    class="transition-all duration-700"
                  ></circle>
                  <defs>
                    <linearGradient id="revenueGrad" x1="0%" y1="0%" x2="100%" y2="0%">
                      <stop offset="0%" stop-color="#0d9488" />
                      <stop offset="100%" stop-color="#2563eb" />
                    </linearGradient>
                  </defs>
                </svg>
                <div class="absolute inset-0 flex flex-col items-center justify-center text-center">
                  <span class="text-2xl font-bold text-slate-950">{{ collectionPercent(data) | number:'1.0-0' }}%</span>
                  <span class="text-[10px] font-semibold text-slate-500">Collected</span>
                </div>
              </div>

              <div class="w-full space-y-3.5">
                <div>
                  <div class="flex justify-between text-xs mb-1">
                    <span class="font-medium text-slate-600">Open Pipeline</span>
                    <span class="font-bold text-indigo-700">{{ data.kpis.pipelineValue | currency:settingsService.activeCurrency():'symbol':'1.0-0' }}</span>
                  </div>
                  <div class="h-2 rounded-full bg-slate-100 overflow-hidden">
                    <div class="h-full rounded-full bg-indigo-500 transition-all duration-700" [style.width.%]="revenueMixWidth(data.kpis.pipelineValue, data)"></div>
                  </div>
                </div>

                <div>
                  <div class="flex justify-between text-xs mb-1">
                    <span class="font-medium text-slate-600">Won Deals Value</span>
                    <span class="font-bold text-emerald-700">{{ data.kpis.wonRevenue | currency:settingsService.activeCurrency():'symbol':'1.0-0' }}</span>
                  </div>
                  <div class="h-2 rounded-full bg-slate-100 overflow-hidden">
                    <div class="h-full rounded-full bg-emerald-500 transition-all duration-700" [style.width.%]="revenueMixWidth(data.kpis.wonRevenue, data)"></div>
                  </div>
                </div>

                <div>
                  <div class="flex justify-between text-xs mb-1">
                    <span class="font-medium text-slate-600">Collected Invoices</span>
                    <span class="font-bold text-teal-700">{{ data.kpis.collectedRevenue | currency:settingsService.activeCurrency():'symbol':'1.0-0' }}</span>
                  </div>
                  <div class="h-2 rounded-full bg-slate-100 overflow-hidden">
                    <div class="h-full rounded-full bg-teal-500 transition-all duration-700" [style.width.%]="revenueMixWidth(data.kpis.collectedRevenue, data)"></div>
                  </div>
                </div>
              </div>
            </div>
          </article>

          <!-- Leads by Source Ranked Chart -->
          <article class="rounded-2xl border border-slate-200/80 bg-white p-6 shadow-xs transition hover:shadow-md">
            <div class="mb-5 flex items-start justify-between">
              <div>
                <h2 class="text-base font-bold text-slate-900">Leads by Acquisition Source</h2>
                <p class="mt-0.5 text-xs text-slate-500">Channel volume &amp; share percentage</p>
              </div>
              <span class="material-symbols-outlined text-cyan-600">campaign</span>
            </div>

            <div class="space-y-3.5">
              <div *ngFor="let label of data.leadsBySource.labels; let i = index"
                   class="group rounded-lg p-1.5 -mx-1.5 transition hover:bg-slate-50">
                <div class="mb-1.5 flex items-center justify-between text-xs">
                  <span class="font-semibold text-slate-700 group-hover:text-blue-700 transition-colors">{{ label }}</span>
                  <span class="text-slate-500 font-medium">
                    {{ data.leadsBySource.counts[i] || 0 | number }}
                    <span class="text-slate-400">({{ sharePercent(data.leadsBySource, i) | number:'1.0-0' }}%)</span>
                  </span>
                </div>
                <div class="h-2.5 overflow-hidden rounded-full bg-slate-100">
                  <div
                    class="h-full rounded-full bg-gradient-to-r from-cyan-500 to-blue-600 transition-all duration-500 group-hover:brightness-110"
                    [style.width.%]="countWidth(data.leadsBySource, i)"
                  ></div>
                </div>
              </div>
              <p *ngIf="!data.leadsBySource.labels.length" class="py-10 text-center text-sm text-slate-400">
                No lead source data available.
              </p>
            </div>
          </article>
        </div>

        <!-- TOP PERFORMERS & RECENT ACTIVITY -->
        <div class="dash-enter-3 grid gap-5 2xl:grid-cols-2">
          <article *ngIf="data.role !== 'EMPLOYEE' && data.topPerformers.length" class="overflow-hidden rounded-2xl border border-slate-200/80 bg-white shadow-xs transition hover:shadow-md">
            <div class="flex items-center justify-between border-b border-slate-100 px-6 py-4">
              <div>
                <h2 class="text-base font-bold text-slate-900">Top Performers</h2>
                <p class="mt-0.5 text-xs text-slate-500">Revenue &amp; conversion leaderboard in your scope</p>
              </div>
              <span class="material-symbols-outlined text-amber-500">workspace_premium</span>
            </div>
            <div class="overflow-x-auto">
              <table class="w-full text-left text-sm">
                <thead class="bg-slate-50 text-xs uppercase tracking-wide text-slate-500">
                  <tr>
                    <th class="px-6 py-3 font-semibold">Rank &amp; Employee</th>
                    <th class="px-4 py-3 font-semibold">Leads</th>
                    <th class="px-4 py-3 font-semibold">Converted</th>
                    <th class="px-4 py-3 font-semibold">Won</th>
                    <th class="px-6 py-3 text-right font-semibold">Revenue</th>
                  </tr>
                </thead>
                <tbody>
                  <tr *ngFor="let person of data.topPerformers; let idx = index" class="border-t border-slate-100 transition hover:bg-blue-50/40">
                    <td class="px-6 py-3.5">
                      <div class="flex items-center gap-3">
                        <span [class]="rankBadgeClass(idx)">#{{ idx + 1 }}</span>
                        <div>
                          <p class="font-semibold text-slate-800">{{ person.fullName }}</p>
                          <p class="text-xs text-slate-400">{{ roleLabel(person.role) }}</p>
                        </div>
                      </div>
                    </td>
                    <td class="px-4 py-3.5 text-slate-600">{{ person.leadsHandled | number }}</td>
                    <td class="px-4 py-3.5 text-slate-600">{{ person.convertedLeads | number }}</td>
                    <td class="px-4 py-3.5 font-medium text-blue-700">{{ person.dealsWon | number }}</td>
                    <td class="px-6 py-3.5 text-right font-bold text-emerald-700">{{ person.wonRevenue | currency:settingsService.activeCurrency():'symbol':'1.0-0' }}</td>
                  </tr>
                </tbody>
              </table>
            </div>
          </article>

          <article class="overflow-hidden rounded-2xl border border-slate-200/80 bg-white shadow-xs transition hover:shadow-md">
            <div class="flex items-center justify-between border-b border-slate-100 px-6 py-4">
              <div>
                <h2 class="text-base font-bold text-slate-900">Recent Activity</h2>
                <p class="mt-0.5 text-xs text-slate-500">Latest audit updates across your workspace</p>
              </div>
              <span class="material-symbols-outlined text-blue-600">history</span>
            </div>
            <div *ngIf="!data.recentActivities.length" class="px-6 py-10 text-center text-sm text-slate-400">
              No recent activity to show.
            </div>
            <ol *ngIf="data.recentActivities.length" class="divide-y divide-slate-100">
              <li *ngFor="let activity of data.recentActivities" class="flex gap-3.5 px-6 py-4 transition hover:bg-slate-50/80">
                <span class="mt-1.5 h-2.5 w-2.5 shrink-0 rounded-full bg-blue-500 ring-4 ring-blue-50"></span>
                <div class="min-w-0 flex-1">
                  <div class="flex flex-wrap items-center gap-2">
                    <span class="text-sm font-semibold text-slate-900">{{ activity.actorName }}</span>
                    <span [class]="actionBadge(activity.action)">{{ activity.action }}</span>
                  </div>
                  <p class="mt-1 text-xs text-slate-600">
                    {{ activity.entityType }}
                    <span *ngIf="activity.entityId !== null" class="font-semibold text-slate-800">#{{ activity.entityId }}</span>
                  </p>
                  <p class="mt-1 text-[11px] text-slate-400">{{ relativeTime(activity.createdAt) }}</p>
                </div>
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
  readonly settingsService = inject(SettingsService);
  readonly userContext = inject(UserContextService);
  private readonly snack = inject(MatSnackBar);

  readonly dashboard = signal<DashboardResponse | null>(null);
  readonly loading = signal(false);
  readonly errorMessage = signal('');
  readonly hoveredStageIndex = signal<number | null>(null);
  readonly hoveredStatus = signal<string | null>(null);

  private readonly donutColors = ['#2563eb', '#06b6d4', '#8b5cf6', '#059669', '#f59e0b', '#e11d48'];

  get greetingText(): string {
    const hour = new Date().getHours();
    if (hour < 12) return 'Good morning';
    if (hour < 17) return 'Good afternoon';
    return 'Good evening';
  }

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

  leadDonutSlices(series: ChartSeriesResponse): DonutSlice[] {
    if (!series.labels.length) return [];
    const total = series.counts.reduce((sum, n) => sum + (n || 0), 0);
    if (total <= 0) return [];

    const circumference = 2 * Math.PI * 52;
    let cumulative = 0;

    return series.labels.map((label, idx) => {
      const count = series.counts[idx] || 0;
      const ratio = count / total;
      const segmentLen = ratio * circumference;
      const slice: DonutSlice = {
        label,
        count,
        percent: ratio * 100,
        color: this.donutColors[idx % this.donutColors.length],
        dashArray: `${segmentLen.toFixed(2)} ${(circumference - segmentLen).toFixed(2)}`,
        dashOffset: -cumulative
      };
      cumulative += segmentLen;
      return slice;
    });
  }

  activeDonutSlice(slices: DonutSlice[]): DonutSlice | undefined {
    const label = this.hoveredStatus();
    return label ? slices.find(s => s.label === label) : undefined;
  }

  stageGradient(label: string): string {
    const upper = label.toUpperCase();
    if (upper === 'WON') return 'linear-gradient(180deg, #10b981 0%, #059669 100%)';
    if (upper === 'LOST') return 'linear-gradient(180deg, #fb7185 0%, #e11d48 100%)';
    if (upper === 'NEGOTIATION' || upper === 'PROPOSAL') return 'linear-gradient(180deg, #6366f1 0%, #4338ca 100%)';
    return 'linear-gradient(180deg, #38bdf8 0%, #2563eb 100%)';
  }

  countWidth(series: ChartSeriesResponse, index: number): number {
    const count = series.counts[index] || 0;
    const maximum = Math.max(...series.counts, 0);
    return maximum ? Math.max(4, (count / maximum) * 100) : 0;
  }

  valueWidth(series: ChartSeriesResponse, index: number): number {
    const value = series.values[index] || 0;
    const maximum = Math.max(...series.values, 0);
    return maximum ? Math.max(8, (value / maximum) * 100) : 8;
  }

  sharePercent(series: ChartSeriesResponse, index: number): number {
    const total = series.counts.reduce((sum, n) => sum + (n || 0), 0);
    return total ? ((series.counts[index] || 0) / total) * 100 : 0;
  }

  clampPercent(value: number): number {
    return Math.min(100, Math.max(0, value || 0));
  }

  dealWinRatio(data: DashboardResponse): number {
    if (!data.kpis.totalDeals) return 0;
    return Math.min(100, Math.round((data.kpis.wonDeals / data.kpis.totalDeals) * 100));
  }

  collectionPercent(data: DashboardResponse): number {
    if (!data.kpis.totalInvoiced || data.kpis.totalInvoiced <= 0) return 0;
    return Math.min(100, (data.kpis.collectedRevenue / data.kpis.totalInvoiced) * 100);
  }

  revenueMixWidth(amount: number, data: DashboardResponse): number {
    const maxVal = Math.max(data.kpis.pipelineValue || 0, data.kpis.wonRevenue || 0, data.kpis.collectedRevenue || 0, 1);
    return Math.min(100, Math.max(4, ((amount || 0) / maxVal) * 100));
  }

  rankBadgeClass(idx: number): string {
    const base = 'grid h-7 w-7 place-items-center rounded-lg text-xs font-bold ';
    if (idx === 0) return base + 'bg-amber-100 text-amber-800';
    if (idx === 1) return base + 'bg-slate-200 text-slate-700';
    if (idx === 2) return base + 'bg-orange-100 text-orange-800';
    return base + 'bg-blue-50 text-blue-700';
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
