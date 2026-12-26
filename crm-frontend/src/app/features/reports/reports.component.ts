import { CommonModule } from '@angular/common';
import { ChangeDetectionStrategy, Component, OnInit, inject } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { MatSnackBar, MatSnackBarModule } from '@angular/material/snack-bar';
import { finalize } from 'rxjs';
import {
  BillingReportResponse,
  EmployeeReportResponse,
  LeadReportResponse,
  ReportBreakdownItem,
  SalesReportResponse
} from '../../core/models/report.model';
import { User } from '../../core/models/user.model';
import { ReportService } from '../../core/services/report.service';
import { SettingsService } from '../../core/services/settings.service';
import { UserContextService } from '../../core/services/user-context.service';
import { UserService } from '../../core/services/user.service';

type ReportTab = 'leads' | 'sales' | 'employees' | 'billing';

@Component({
  changeDetection: ChangeDetectionStrategy.Eager,
  selector: 'app-reports',
  standalone: true,
  imports: [CommonModule, FormsModule, MatSnackBarModule],
  template: `
    <section class="space-y-6 text-slate-900">
      <!-- Page Header -->
      <header class="flex flex-wrap items-end justify-between gap-4">
        <div>
          <p class="text-sm font-medium text-blue-700">Module 16 · Analytics &amp; Exports</p>
          <div class="mt-1 flex flex-wrap items-center gap-3">
            <h1 class="text-2xl font-semibold tracking-tight text-slate-950">Reports &amp; Analytics</h1>
            <span class="rounded-full border border-blue-200 bg-blue-50 px-3 py-1 text-xs font-semibold text-blue-800">
              {{ scopeBadge }}
            </span>
          </div>
          <p class="mt-1 text-sm text-slate-500">
            Analyze lead funnels, deal pipeline velocity, team performance, and invoicing with CSV exports.
          </p>
        </div>

        <div class="flex flex-wrap items-center gap-2.5">
          <button
            *ngIf="activeTab !== 'billing'"
            type="button"
            (click)="exportActiveCsv()"
            [disabled]="exporting"
            class="inline-flex items-center gap-2 rounded-xl border border-slate-200 bg-white px-4 py-2.5 text-sm font-semibold text-slate-700 hover:bg-slate-50 disabled:opacity-50"
          >
            <span class="material-symbols-outlined text-lg text-emerald-700">download</span>
            {{ exporting ? 'Exporting…' : 'Export CSV' }}
          </button>

          <button
            type="button"
            (click)="loadActiveReport()"
            [disabled]="loading"
            class="inline-flex items-center gap-2 rounded-xl bg-blue-600 px-4 py-2.5 text-sm font-semibold text-white hover:bg-blue-700 disabled:opacity-60"
          >
            <span class="material-symbols-outlined text-lg" [class.animate-spin]="loading">refresh</span>
            {{ loading ? 'Loading…' : 'Refresh' }}
          </button>
        </div>
      </header>

      <!-- Tabs + Filter Bar -->
      <div class="rounded-xl border border-slate-200/80 bg-white p-4 shadow-xs space-y-4">
        <div class="flex flex-wrap items-center gap-2 border-b border-slate-100 pb-3">
          <button
            type="button"
            (click)="switchTab('leads')"
            [class]="tabClass('leads')"
          >
            <span class="material-symbols-outlined text-base">person_search</span>
            Lead Analytics
          </button>

          <button
            type="button"
            (click)="switchTab('sales')"
            [class]="tabClass('sales')"
          >
            <span class="material-symbols-outlined text-base">trending_up</span>
            Sales &amp; Pipeline
          </button>

          <button
            *ngIf="canViewEmployeeReports"
            type="button"
            (click)="switchTab('employees')"
            [class]="tabClass('employees')"
          >
            <span class="material-symbols-outlined text-base">groups</span>
            Employee Performance
          </button>

          <button
            *ngIf="canViewBillingReports"
            type="button"
            (click)="switchTab('billing')"
            [class]="tabClass('billing')"
          >
            <span class="material-symbols-outlined text-base">receipt_long</span>
            Billing &amp; Revenue
          </button>
        </div>

        <div class="grid gap-3 sm:grid-cols-2 lg:grid-cols-4 items-end">
          <div>
            <label class="block text-xs font-semibold text-slate-600 mb-1">Start Date</label>
            <input
              type="date"
              [(ngModel)]="startDate"
              class="w-full rounded-lg border border-slate-300 bg-white px-3 py-2 text-sm text-slate-900 focus:border-blue-600 focus:outline-none"
            />
          </div>

          <div>
            <label class="block text-xs font-semibold text-slate-600 mb-1">End Date</label>
            <input
              type="date"
              [(ngModel)]="endDate"
              class="w-full rounded-lg border border-slate-300 bg-white px-3 py-2 text-sm text-slate-900 focus:border-blue-600 focus:outline-none"
            />
          </div>

          <div *ngIf="canFilterByUser && (activeTab === 'leads' || activeTab === 'sales')">
            <label class="block text-xs font-semibold text-slate-600 mb-1">Filter by Owner</label>
            <select
              [(ngModel)]="selectedUserId"
              class="w-full rounded-lg border border-slate-300 bg-white px-3 py-2 text-sm text-slate-900 focus:border-blue-600 focus:outline-none"
            >
              <option [ngValue]="null">All Users in Scope</option>
              <option *ngFor="let u of users" [ngValue]="u.id">
                {{ u.fullName || (u.firstName + ' ' + u.lastName) }} ({{ u.role }})
              </option>
            </select>
          </div>

          <div class="flex items-center gap-2">
            <button
              type="button"
              (click)="loadActiveReport()"
              class="rounded-lg bg-slate-900 px-4 py-2 text-sm font-semibold text-white hover:bg-slate-800"
            >
              Apply Filters
            </button>
            <button
              type="button"
              (click)="resetFilters()"
              class="rounded-lg border border-slate-300 bg-white px-3.5 py-2 text-sm font-semibold text-slate-700 hover:bg-slate-50"
            >
              Reset
            </button>
          </div>
        </div>
      </div>

      <div *ngIf="errorMessage" role="alert" class="rounded-xl border border-rose-200 bg-rose-50 p-4 text-sm text-rose-700">
        {{ errorMessage }}
      </div>

      <div *ngIf="loading" class="rounded-xl border border-slate-200/80 bg-white p-8 text-center text-sm text-slate-500">
        Loading report analytics…
      </div>

      <!-- TAB 1: LEAD ANALYTICS -->
      <ng-container *ngIf="!loading && activeTab === 'leads' && leadReport">
        <div class="grid gap-4 sm:grid-cols-2 xl:grid-cols-4">
          <article class="rounded-xl border border-slate-200/80 bg-white p-5 shadow-xs">
            <p class="text-xs font-semibold uppercase tracking-wide text-slate-500">Total Leads</p>
            <p class="mt-2 text-2xl font-bold text-slate-950">{{ leadReport.totalLeads | number }}</p>
            <p class="mt-1 text-xs text-slate-500">{{ leadReport.newLeads | number }} new · {{ leadReport.contactedLeads | number }} contacted</p>
          </article>

          <article class="rounded-xl border border-slate-200/80 bg-white p-5 shadow-xs">
            <p class="text-xs font-semibold uppercase tracking-wide text-slate-500">Qualified Leads</p>
            <p class="mt-2 text-2xl font-bold text-blue-700">{{ leadReport.qualifiedLeads | number }}</p>
            <p class="mt-1 text-xs text-slate-500">Ready for sales opportunity conversion</p>
          </article>

          <article class="rounded-xl border border-emerald-200/80 bg-white p-5 shadow-xs">
            <p class="text-xs font-semibold uppercase tracking-wide text-slate-500">Converted Leads</p>
            <p class="mt-2 text-2xl font-bold text-emerald-700">{{ leadReport.convertedLeads | number }}</p>
            <p class="mt-1 text-xs text-slate-500">{{ leadReport.conversionRatePercent | number:'1.1-2' }}% conversion rate</p>
          </article>

          <article class="rounded-xl border border-rose-200/70 bg-white p-5 shadow-xs">
            <p class="text-xs font-semibold uppercase tracking-wide text-slate-500">Lost Leads</p>
            <p class="mt-2 text-2xl font-bold text-rose-700">{{ leadReport.lostLeads | number }}</p>
            <p class="mt-1 text-xs text-slate-500">Disqualified or closed lost</p>
          </article>
        </div>

        <div class="grid gap-5 lg:grid-cols-2">
          <!-- Interactive SVG Donut Chart: Lead Status -->
          <article class="rounded-2xl border border-slate-200/80 bg-white p-6 shadow-xs transition hover:shadow-md">
            <h2 class="text-base font-bold text-slate-900 mb-4">Leads by Status (Visual Breakdown)</h2>
            <div *ngIf="leadReport.byStatus.length; else noStatusRecords" class="flex flex-col sm:flex-row items-center gap-6">
              <div class="relative h-40 w-40 shrink-0">
                <svg viewBox="0 0 140 140" class="h-full w-full -rotate-90">
                  <circle cx="70" cy="70" r="52" fill="none" stroke="#f1f5f9" stroke-width="15"></circle>
                  <circle
                    *ngFor="let slice of statusDonutSlices(leadReport.byStatus)"
                    cx="70"
                    cy="70"
                    r="52"
                    fill="none"
                    [attr.stroke]="slice.color"
                    stroke-width="15"
                    [attr.stroke-dasharray]="slice.dashArray"
                    [attr.stroke-dashoffset]="slice.dashOffset"
                    class="transition-all duration-500"
                  ></circle>
                </svg>
                <div class="absolute inset-0 flex flex-col items-center justify-center text-center">
                  <span class="text-2xl font-bold text-slate-950">{{ leadReport.totalLeads | number }}</span>
                  <span class="text-[10px] font-semibold uppercase text-slate-400">Leads</span>
                </div>
              </div>

              <div class="w-full space-y-2.5">
                <div *ngFor="let slice of statusDonutSlices(leadReport.byStatus)" class="flex items-center justify-between text-xs">
                  <span class="flex items-center gap-2 font-semibold text-slate-700">
                    <span class="h-2.5 w-2.5 rounded-full" [style.background]="slice.color"></span>
                    {{ slice.label }}
                  </span>
                  <span class="text-slate-600 font-medium">{{ slice.count | number }} ({{ slice.percent | number:'1.0-0' }}%)</span>
                </div>
              </div>
            </div>
            <ng-template #noStatusRecords>
              <p class="py-8 text-center text-sm text-slate-400">No lead status records found for the selected filters.</p>
            </ng-template>
          </article>

          <article class="rounded-2xl border border-slate-200/80 bg-white p-6 shadow-xs transition hover:shadow-md">
            <h2 class="text-base font-bold text-slate-900 mb-4">Leads by Source</h2>
            <div class="space-y-3.5">
              <div *ngFor="let item of leadReport.bySource">
                <div class="flex items-center justify-between text-xs mb-1">
                  <span class="font-semibold text-slate-700">{{ item.label }}</span>
                  <span class="text-slate-500">{{ item.count | number }} leads</span>
                </div>
                <div class="h-2.5 overflow-hidden rounded-full bg-slate-100">
                  <div
                    class="h-full rounded-full bg-gradient-to-r from-cyan-500 to-blue-600 transition-all duration-500"
                    [style.width.%]="barPercent(item.count, maxCount(leadReport.bySource))"
                  ></div>
                </div>
              </div>
              <p *ngIf="!leadReport.bySource.length" class="py-6 text-center text-sm text-slate-400">
                No lead source records found for the selected filters.
              </p>
            </div>
          </article>
        </div>
      </ng-container>

      <!-- TAB 2: SALES & PIPELINE -->
      <ng-container *ngIf="!loading && activeTab === 'sales' && salesReport">
        <div class="grid gap-4 sm:grid-cols-2 xl:grid-cols-4">
          <article class="rounded-2xl border border-slate-200/80 bg-white p-5 shadow-xs transition hover:-translate-y-0.5 hover:shadow-md">
            <p class="text-xs font-semibold uppercase tracking-wide text-slate-500">Total Deals</p>
            <p class="mt-2 text-2xl font-bold text-slate-950">{{ salesReport.totalDeals | number }}</p>
            <p class="mt-1 text-xs text-slate-500">{{ salesReport.openDeals | number }} open · {{ salesReport.wonDeals | number }} won · {{ salesReport.lostDeals | number }} lost</p>
          </article>

          <article class="rounded-2xl border border-indigo-200/80 bg-white p-5 shadow-xs transition hover:-translate-y-0.5 hover:shadow-md">
            <p class="text-xs font-semibold uppercase tracking-wide text-slate-500">Open Pipeline</p>
            <p class="mt-2 text-2xl font-bold text-indigo-700">{{ salesReport.openPipelineValue | currency:settingsService.activeCurrency():'symbol':'1.0-0' }}</p>
            <p class="mt-1 text-xs text-slate-500">Active deals not yet closed</p>
          </article>

          <article class="rounded-2xl border border-emerald-200/80 bg-white p-5 shadow-xs transition hover:-translate-y-0.5 hover:shadow-md">
            <p class="text-xs font-semibold uppercase tracking-wide text-slate-500">Won Revenue</p>
            <p class="mt-2 text-2xl font-bold text-emerald-700">{{ salesReport.wonRevenue | currency:settingsService.activeCurrency():'symbol':'1.0-0' }}</p>
            <p class="mt-1 text-xs text-slate-500">{{ salesReport.winRatePercent | number:'1.1-2' }}% win rate</p>
          </article>

          <article class="rounded-2xl border border-slate-200/80 bg-white p-5 shadow-xs transition hover:-translate-y-0.5 hover:shadow-md">
            <p class="text-xs font-semibold uppercase tracking-wide text-slate-500">Avg. Won Deal Size</p>
            <p class="mt-2 text-2xl font-bold text-slate-950">{{ salesReport.averageWonDealSize | currency:settingsService.activeCurrency():'symbol':'1.0-0' }}</p>
            <p class="mt-1 text-xs text-slate-500">Across {{ salesReport.wonDeals | number }} won deals</p>
          </article>
        </div>

        <article class="rounded-2xl border border-slate-200/80 bg-white p-6 shadow-xs transition hover:shadow-md">
          <h2 class="text-base font-bold text-slate-900 mb-5">Pipeline Value Column Chart</h2>
          <div *ngIf="salesReport.byStage.length; else emptySalesStages">
            <div class="flex h-52 items-end gap-3 border-b border-slate-200 px-2 pt-6 pb-2 bg-[linear-gradient(to_top,rgba(226,232,240,0.45)_1px,transparent_1px)] bg-[length:100%_25%]">
              <div *ngFor="let item of salesReport.byStage" class="group flex-1 h-full flex flex-col items-center justify-end gap-1.5">
                <span class="text-[10px] font-bold text-slate-500 group-hover:text-indigo-700">{{ item.count }}</span>
                <div
                  class="w-full max-w-[46px] rounded-t-xl bg-gradient-to-t from-indigo-600 to-sky-400 transition-all duration-500 group-hover:brightness-110"
                  [style.height.%]="barPercent(item.amount, maxAmount(salesReport.byStage))"
                ></div>
              </div>
            </div>
            <div class="mt-2.5 flex items-center gap-3 px-2">
              <div *ngFor="let item of salesReport.byStage" class="flex-1 text-center">
                <p class="truncate text-[10px] font-semibold text-slate-700">{{ item.label }}</p>
                <p class="text-[10px] text-slate-400">{{ item.amount | currency:settingsService.activeCurrency():'symbol':'1.0-0' }}</p>
              </div>
            </div>
          </div>
          <ng-template #emptySalesStages>
            <p class="py-8 text-center text-sm text-slate-400">No deal pipeline records found for the selected filters.</p>
          </ng-template>
        </article>
      </ng-container>

      <!-- TAB 3: EMPLOYEE PERFORMANCE -->
      <ng-container *ngIf="!loading && activeTab === 'employees'">
        <article *ngIf="employeeReports.length" class="rounded-2xl border border-slate-200/80 bg-white p-6 shadow-xs">
          <h2 class="text-base font-bold text-slate-900 mb-4">Won Revenue by Team Member</h2>
          <div class="space-y-3">
            <div *ngFor="let row of employeeReports">
              <div class="flex items-center justify-between text-xs mb-1">
                <span class="font-semibold text-slate-700">{{ row.fullName }} <span class="text-slate-400 font-normal">({{ row.role }})</span></span>
                <span class="font-bold text-emerald-700">{{ row.wonRevenue | currency:settingsService.activeCurrency():'symbol':'1.0-0' }} · {{ row.dealsWon }} won</span>
              </div>
              <div class="h-2.5 overflow-hidden rounded-full bg-slate-100">
                <div class="h-full rounded-full bg-gradient-to-r from-emerald-500 to-teal-600 transition-all duration-500"
                     [style.width.%]="barPercent(row.wonRevenue, maxEmployeeRevenue(employeeReports))"></div>
              </div>
            </div>
          </div>
        </article>

        <div class="rounded-2xl border border-slate-200/80 bg-white shadow-xs overflow-hidden">
          <div class="overflow-x-auto">
            <table class="min-w-full divide-y divide-slate-200 text-sm">
              <thead class="bg-slate-50 text-left text-xs font-semibold uppercase tracking-wider text-slate-500">
                <tr>
                  <th class="px-5 py-3.5">Employee</th>
                  <th class="px-4 py-3.5">Role</th>
                  <th class="px-4 py-3.5 text-right">Leads Assigned</th>
                  <th class="px-4 py-3.5 text-right">Leads Converted</th>
                  <th class="px-4 py-3.5 text-right">Deals Assigned</th>
                  <th class="px-4 py-3.5 text-right">Deals Won</th>
                  <th class="px-4 py-3.5 text-right">Won Revenue</th>
                  <th class="px-5 py-3.5 text-right">Invoices</th>
                </tr>
              </thead>
              <tbody class="divide-y divide-slate-100 bg-white">
                <tr *ngFor="let row of employeeReports" class="hover:bg-slate-50/70">
                  <td class="px-5 py-3.5">
                    <p class="font-semibold text-slate-900">{{ row.fullName }}</p>
                    <p class="text-xs text-slate-500">{{ row.email }}</p>
                  </td>
                  <td class="px-4 py-3.5">
                    <span class="rounded-full bg-blue-50 px-2.5 py-0.5 text-xs font-semibold text-blue-700">
                      {{ row.role }}
                    </span>
                  </td>
                  <td class="px-4 py-3.5 text-right font-medium text-slate-700">{{ row.leadsAssigned | number }}</td>
                  <td class="px-4 py-3.5 text-right font-medium text-emerald-700">{{ row.leadsConverted | number }}</td>
                  <td class="px-4 py-3.5 text-right font-medium text-slate-700">{{ row.dealsAssigned | number }}</td>
                  <td class="px-4 py-3.5 text-right font-semibold text-blue-700">{{ row.dealsWon | number }}</td>
                  <td class="px-4 py-3.5 text-right font-semibold text-emerald-700">{{ row.wonRevenue | currency:settingsService.activeCurrency():'symbol':'1.0-0' }}</td>
                  <td class="px-5 py-3.5 text-right font-medium text-slate-700">{{ row.invoicesCreated | number }}</td>
                </tr>
                <tr *ngIf="!employeeReports.length">
                  <td colspan="8" class="px-5 py-10 text-center text-sm text-slate-400">
                    No employee performance metrics found for this period.
                  </td>
                </tr>
              </tbody>
            </table>
          </div>
        </div>
      </ng-container>

      <!-- TAB 4: BILLING & REVENUE -->
      <ng-container *ngIf="!loading && activeTab === 'billing' && billingReport">
        <div class="grid gap-4 sm:grid-cols-2 xl:grid-cols-4">
          <article class="rounded-xl border border-slate-200/80 bg-white p-5 shadow-xs">
            <p class="text-xs font-semibold uppercase tracking-wide text-slate-500">Quotations</p>
            <p class="mt-2 text-2xl font-bold text-slate-950">{{ billingReport.totalQuotations | number }}</p>
            <p class="mt-1 text-xs text-slate-500">{{ billingReport.acceptedQuotations | number }} accepted</p>
          </article>

          <article class="rounded-xl border border-slate-200/80 bg-white p-5 shadow-xs">
            <p class="text-xs font-semibold uppercase tracking-wide text-slate-500">Invoices</p>
            <p class="mt-2 text-2xl font-bold text-slate-950">{{ billingReport.totalInvoices | number }}</p>
            <p class="mt-1 text-xs text-slate-500">{{ billingReport.paidInvoices | number }} paid · {{ billingReport.overdueInvoices | number }} overdue</p>
          </article>

          <article class="rounded-xl border border-emerald-200/80 bg-white p-5 shadow-xs">
            <p class="text-xs font-semibold uppercase tracking-wide text-slate-500">Total Collected</p>
            <p class="mt-2 text-2xl font-bold text-emerald-700">{{ billingReport.totalCollectedAmount | currency:settingsService.activeCurrency():'symbol':'1.0-0' }}</p>
            <p class="mt-1 text-xs text-slate-500">Of {{ billingReport.totalInvoicedAmount | currency:settingsService.activeCurrency():'symbol':'1.0-0' }} invoiced</p>
          </article>

          <article class="rounded-xl border border-amber-200/80 bg-white p-5 shadow-xs">
            <p class="text-xs font-semibold uppercase tracking-wide text-slate-500">Outstanding Balance</p>
            <p class="mt-2 text-2xl font-bold text-amber-700">{{ billingReport.totalOutstandingAmount | currency:settingsService.activeCurrency():'symbol':'1.0-0' }}</p>
            <p class="mt-1 text-xs text-slate-500">Awaiting customer payment</p>
          </article>
        </div>

        <!-- Billing Collection SVG Ring Gauge -->
        <article class="rounded-2xl border border-slate-200/80 bg-white p-6 shadow-xs">
          <h2 class="text-base font-bold text-slate-900 mb-4">Collection &amp; Quotation Conversion Overview</h2>
          <div class="flex flex-col sm:flex-row items-center gap-6">
            <div class="relative h-36 w-36 shrink-0">
              <svg viewBox="0 0 120 120" class="h-full w-full -rotate-90">
                <circle cx="60" cy="60" r="46" fill="none" stroke="#e2e8f0" stroke-width="12"></circle>
                <circle
                  cx="60"
                  cy="60"
                  r="46"
                  fill="none"
                  stroke="#059669"
                  stroke-width="12"
                  stroke-linecap="round"
                  [attr.stroke-dasharray]="289.03"
                  [attr.stroke-dashoffset]="289.03 - (289.03 * billingCollectionPercent(billingReport)) / 100"
                  class="transition-all duration-700"
                ></circle>
              </svg>
              <div class="absolute inset-0 flex flex-col items-center justify-center text-center">
                <span class="text-2xl font-bold text-slate-950">{{ billingCollectionPercent(billingReport) | number:'1.0-0' }}%</span>
                <span class="text-[10px] font-semibold text-slate-500">Collected</span>
              </div>
            </div>

            <div class="w-full space-y-3">
              <div>
                <div class="flex justify-between text-xs mb-1">
                  <span class="font-medium text-slate-600">Quotation Acceptance Rate</span>
                  <span class="font-bold text-blue-700">{{ quotationAcceptPercent(billingReport) | number:'1.0-0' }}%</span>
                </div>
                <div class="h-2.5 rounded-full bg-slate-100 overflow-hidden">
                  <div class="h-full rounded-full bg-blue-600 transition-all duration-700" [style.width.%]="quotationAcceptPercent(billingReport)"></div>
                </div>
              </div>
              <div>
                <div class="flex justify-between text-xs mb-1">
                  <span class="font-medium text-slate-600">Paid Invoices Share</span>
                  <span class="font-bold text-emerald-700">{{ invoicePaidPercent(billingReport) | number:'1.0-0' }}%</span>
                </div>
                <div class="h-2.5 rounded-full bg-slate-100 overflow-hidden">
                  <div class="h-full rounded-full bg-emerald-600 transition-all duration-700" [style.width.%]="invoicePaidPercent(billingReport)"></div>
                </div>
              </div>
            </div>
          </div>
        </article>
      </ng-container>
    </section>
  `
})
export class ReportsComponent implements OnInit {
  private readonly reportService = inject(ReportService);
  private readonly userService = inject(UserService);
  readonly settingsService = inject(SettingsService);
  readonly userContext = inject(UserContextService);
  private readonly snack = inject(MatSnackBar);

  activeTab: ReportTab = 'leads';
  startDate = '';
  endDate = '';
  selectedUserId: number | null = null;
  users: User[] = [];

  loading = false;
  exporting = false;
  errorMessage = '';

  leadReport: LeadReportResponse | null = null;
  salesReport: SalesReportResponse | null = null;
  employeeReports: EmployeeReportResponse[] = [];
  billingReport: BillingReportResponse | null = null;

  get canViewEmployeeReports(): boolean {
    return !this.userContext.isEmployee();
  }

  get canViewBillingReports(): boolean {
    return this.userContext.isSuperAdmin() || this.userContext.isAdmin();
  }

  get canFilterByUser(): boolean {
    return !this.userContext.isEmployee();
  }

  get scopeBadge(): string {
    if (this.userContext.isSuperAdmin() || this.userContext.isAdmin()) {
      return 'Organization-wide';
    }
    if (this.userContext.isTeamLead()) {
      return 'Team & Direct Scope';
    }
    return 'My Assigned Records';
  }

  ngOnInit(): void {
    if (this.canFilterByUser) {
      this.userService.getUsers(0, 100, undefined, undefined, undefined, true).subscribe({
        next: res => {
          this.users = res.data?.content || [];
        },
        error: () => {}
      });
    }
    this.loadActiveReport();
  }

  switchTab(tab: ReportTab): void {
    this.activeTab = tab;
    this.loadActiveReport();
  }

  resetFilters(): void {
    this.startDate = '';
    this.endDate = '';
    this.selectedUserId = null;
    this.loadActiveReport();
  }

  loadActiveReport(): void {
    this.loading = true;
    this.errorMessage = '';

    if (this.activeTab === 'leads') {
      this.reportService
        .getLeadReport(this.startDate, this.endDate, this.selectedUserId)
        .pipe(finalize(() => (this.loading = false)))
        .subscribe({
          next: res => (this.leadReport = res.data),
          error: err => (this.errorMessage = err?.error?.message || 'Unable to load lead report.')
        });
      return;
    }

    if (this.activeTab === 'sales') {
      this.reportService
        .getSalesReport(this.startDate, this.endDate, this.selectedUserId)
        .pipe(finalize(() => (this.loading = false)))
        .subscribe({
          next: res => (this.salesReport = res.data),
          error: err => (this.errorMessage = err?.error?.message || 'Unable to load sales report.')
        });
      return;
    }

    if (this.activeTab === 'employees') {
      this.reportService
        .getEmployeeReport(this.startDate, this.endDate)
        .pipe(finalize(() => (this.loading = false)))
        .subscribe({
          next: res => (this.employeeReports = res.data || []),
          error: err => (this.errorMessage = err?.error?.message || 'Unable to load employee report.')
        });
      return;
    }

    this.reportService
      .getBillingReport(this.startDate, this.endDate)
      .pipe(finalize(() => (this.loading = false)))
      .subscribe({
        next: res => (this.billingReport = res.data),
        error: err => (this.errorMessage = err?.error?.message || 'Unable to load billing report.')
      });
  }

  exportActiveCsv(): void {
    if (this.activeTab === 'billing') return;
    this.exporting = true;

    const request$ =
      this.activeTab === 'leads'
        ? this.reportService.exportLeadReportCsv(this.startDate, this.endDate, this.selectedUserId)
        : this.activeTab === 'sales'
          ? this.reportService.exportSalesReportCsv(this.startDate, this.endDate, this.selectedUserId)
          : this.reportService.exportEmployeeReportCsv(this.startDate, this.endDate);

    const filename =
      this.activeTab === 'leads'
        ? 'lead-report.csv'
        : this.activeTab === 'sales'
          ? 'sales-report.csv'
          : 'employee-performance-report.csv';

    request$.pipe(finalize(() => (this.exporting = false))).subscribe({
      next: blob => {
        const url = window.URL.createObjectURL(blob);
        const link = document.createElement('a');
        link.href = url;
        link.download = filename;
        link.click();
        window.URL.revokeObjectURL(url);
        this.snack.open(`Downloaded ${filename}`, 'OK', { duration: 2500 });
      },
      error: () => this.snack.open('Failed to export CSV report.', 'Dismiss', { duration: 3500 })
    });
  }

  tabClass(tab: ReportTab): string {
    const base = 'inline-flex items-center gap-2 rounded-lg px-3.5 py-2 text-sm font-semibold transition ';
    return this.activeTab === tab
      ? base + 'bg-blue-600 text-white shadow-xs'
      : base + 'text-slate-600 hover:bg-slate-100 hover:text-slate-900';
  }

  maxCount(items: ReportBreakdownItem[]): number {
    return Math.max(...items.map(i => i.count || 0), 1);
  }

  maxAmount(items: ReportBreakdownItem[]): number {
    return Math.max(...items.map(i => Number(i.amount) || 0), 1);
  }

  barPercent(value: number, max: number): number {
    if (!max || max <= 0) return 0;
    return Math.min(100, Math.max(4, Math.round((Number(value || 0) / max) * 100)));
  }

  maxEmployeeRevenue(rows: EmployeeReportResponse[]): number {
    return Math.max(...rows.map(r => Number(r.wonRevenue) || 0), 1);
  }

  statusDonutSlices(items: ReportBreakdownItem[]) {
    const colors = ['#2563eb', '#06b6d4', '#8b5cf6', '#059669', '#f59e0b', '#e11d48'];
    const total = items.reduce((sum, i) => sum + (i.count || 0), 0);
    if (!total) return [];
    const circumference = 2 * Math.PI * 52;
    let cumulative = 0;
    return items.map((item, idx) => {
      const ratio = (item.count || 0) / total;
      const len = ratio * circumference;
      const slice = {
        label: item.label,
        count: item.count || 0,
        percent: ratio * 100,
        color: colors[idx % colors.length],
        dashArray: `${len.toFixed(2)} ${(circumference - len).toFixed(2)}`,
        dashOffset: -cumulative
      };
      cumulative += len;
      return slice;
    });
  }

  billingCollectionPercent(b: BillingReportResponse): number {
    if (!b.totalInvoicedAmount || b.totalInvoicedAmount <= 0) return 0;
    return Math.min(100, (Number(b.totalCollectedAmount) / Number(b.totalInvoicedAmount)) * 100);
  }

  quotationAcceptPercent(b: BillingReportResponse): number {
    if (!b.totalQuotations || b.totalQuotations <= 0) return 0;
    return Math.min(100, (b.acceptedQuotations / b.totalQuotations) * 100);
  }

  invoicePaidPercent(b: BillingReportResponse): number {
    if (!b.totalInvoices || b.totalInvoices <= 0) return 0;
    return Math.min(100, (b.paidInvoices / b.totalInvoices) * 100);
  }
}
