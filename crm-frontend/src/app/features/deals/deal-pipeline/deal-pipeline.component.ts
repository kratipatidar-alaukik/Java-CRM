import { Component, OnInit, inject, ChangeDetectionStrategy } from '@angular/core';
import { CommonModule } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { finalize } from 'rxjs';
import { DealService } from '../../../core/services/deal.service';
import { CompanyService } from '../../../core/services/company.service';
import { SettingsService } from '../../../core/services/settings.service';
import { UserContextService } from '../../../core/services/user-context.service';
import { Deal, DealRequest, DealStage } from '../../../core/models/deal.model';
import { CompanySummary } from '../../../core/models/company.model';

@Component({
  changeDetection: ChangeDetectionStrategy.Eager,
  selector: 'app-deal-pipeline',
  standalone: true,
  imports: [CommonModule, FormsModule],
  template: `
    <div class="space-y-6 max-w-[1400px] mx-auto text-slate-900">

      <!-- Header -->
      <div class="flex flex-wrap items-end justify-between gap-4">
        <div>
          <p class="text-sm font-medium text-blue-700">Revenue</p>
          <h2 class="mt-1 text-2xl font-semibold tracking-tight text-slate-950">Sales Pipeline</h2>
          <p class="mt-1 text-sm text-slate-500">Track opportunities across stages, forecast weighted revenue, and close deals.</p>
        </div>

        <div class="flex items-center gap-2.5">
          <button
            (click)="loadDeals()"
            class="p-2.5 rounded-xl bg-white border border-slate-200 text-slate-600 hover:text-blue-700 hover:bg-slate-50 transition"
            title="Refresh pipeline">
            <span class="material-symbols-outlined text-base" [ngClass]="{'animate-spin': isLoading}">sync</span>
          </button>
          <button
            (click)="openAddDealModal()"
            class="bg-blue-700 hover:bg-blue-800 text-white font-semibold text-sm px-4 py-2.5 rounded-xl shadow-sm flex items-center gap-2 transition">
            <span class="material-symbols-outlined text-base">add</span>
            New Deal
          </button>
        </div>
      </div>

      <!-- Feedback Banners -->
      @if (errorMessage) {
        <div class="p-3.5 rounded-xl bg-rose-50 border border-rose-200 text-rose-700 text-xs flex items-center justify-between">
          <span>{{ errorMessage }}</span>
          <button (click)="errorMessage = ''" class="font-semibold hover:text-rose-900">✕</button>
        </div>
      }
      @if (successMessage) {
        <div class="p-3.5 rounded-xl bg-emerald-50 border border-emerald-200 text-emerald-800 text-xs flex items-center justify-between">
          <span>{{ successMessage }}</span>
          <button (click)="successMessage = ''" class="font-semibold hover:text-emerald-950">✕</button>
        </div>
      }

      <!-- KPI Strip -->
      <div class="grid grid-cols-2 lg:grid-cols-4 gap-4">
        <div class="bg-white border border-slate-200/80 rounded-2xl p-4 shadow-xs">
          <p class="text-xs text-slate-500 font-medium">Open Pipeline</p>
          <p class="text-2xl font-bold text-blue-700 mt-1">{{ getOpenPipelineValue() | currency:settingsService.activeCurrency():'symbol':'1.0-0' }}</p>
        </div>
        <div class="bg-white border border-slate-200/80 rounded-2xl p-4 shadow-xs">
          <p class="text-xs text-slate-500 font-medium">Weighted Forecast</p>
          <p class="text-2xl font-bold text-indigo-700 mt-1">{{ getWeightedForecast() | currency:settingsService.activeCurrency():'symbol':'1.0-0' }}</p>
        </div>
        <div class="bg-white border border-slate-200/80 rounded-2xl p-4 shadow-xs">
          <p class="text-xs text-slate-500 font-medium">Closed Won</p>
          <p class="text-2xl font-bold text-emerald-700 mt-1">{{ getStageTotal('WON') | currency:settingsService.activeCurrency():'symbol':'1.0-0' }}</p>
        </div>
        <div class="bg-white border border-slate-200/80 rounded-2xl p-4 shadow-xs">
          <p class="text-xs text-slate-500 font-medium">Win Rate</p>
          <p class="text-2xl font-bold text-slate-950 mt-1">{{ getWinRatePercent() }}%</p>
        </div>
      </div>

      <!-- Search Bar -->
      <div class="bg-white border border-slate-200/80 rounded-2xl p-3.5 shadow-xs flex flex-wrap items-center justify-between gap-3">
        <div class="relative w-full sm:w-80">
          <span class="material-symbols-outlined absolute left-3 top-1/2 -translate-y-1/2 text-slate-400 text-lg">search</span>
          <input
            type="text"
            [(ngModel)]="searchTerm"
            placeholder="Filter deals by title, company, or owner..."
            class="w-full bg-white border border-slate-200 rounded-xl pl-10 pr-3 py-2 text-xs text-slate-800 placeholder-slate-400 focus:outline-none focus:border-blue-500 focus:ring-2 focus:ring-blue-100"
          />
        </div>
        <span class="text-xs text-slate-500">{{ filteredDeals().length }} live deals</span>
      </div>

      <!-- KANBAN BOARD COLUMNS -->
      @if (isLoading) {
        <div class="bg-white border border-slate-200/80 rounded-2xl p-12 text-center text-sm text-slate-500 shadow-xs">
          <span class="material-symbols-outlined text-2xl text-blue-700 animate-spin mb-2">progress_activity</span>
          <p>Loading live pipeline deals...</p>
        </div>
      } @else {
        <div class="flex gap-4 overflow-x-auto pb-4">
          @for (col of stageColumns; track col.stage) {
            <div class="bg-slate-100/70 border border-slate-200/80 rounded-2xl p-3.5 flex flex-col w-64 shrink-0">
              <div class="flex items-center justify-between pb-3 border-b border-slate-200 mb-3">
                <div>
                  <div class="flex items-center gap-2">
                    <span [ngClass]="col.dotClass" class="w-2.5 h-2.5 rounded-full"></span>
                    <h3 class="font-semibold text-xs text-slate-900 uppercase tracking-wider">{{ col.label }}</h3>
                  </div>
                  <p class="text-[11px] text-slate-500 mt-1 font-medium">{{ getStageTotal(col.stage) | currency:settingsService.activeCurrency():'symbol':'1.0-0' }}</p>
                </div>
                <span class="bg-white border border-slate-200 text-slate-700 text-xs px-2.5 py-0.5 rounded-full font-bold">
                  {{ getDealsByStage(col.stage).length }}
                </span>
              </div>

              <div class="space-y-3 flex-1">
                @if (getDealsByStage(col.stage).length === 0) {
                  <div class="py-8 text-center text-[11px] text-slate-400 border border-dashed border-slate-300 rounded-xl bg-white/50">
                    No deals in stage
                  </div>
                }
                @for (deal of getDealsByStage(col.stage); track deal.id) {
                  <div class="bg-white border border-slate-200/90 hover:border-blue-300 hover:shadow-md rounded-xl p-3.5 shadow-xs transition space-y-2.5">
                    <div class="flex items-center justify-between text-[11px] text-slate-500">
                      <span class="truncate max-w-[140px] font-medium">{{ deal.companyName || 'No company' }}</span>
                      <span class="text-blue-700 font-semibold">{{ deal.probability }}%</span>
                    </div>

                    <h4 class="text-sm font-semibold text-slate-950 leading-snug">{{ deal.name }}</h4>

                    <div class="flex items-center justify-between text-xs">
                      <span class="font-bold text-emerald-700">{{ deal.amount | currency:settingsService.activeCurrency():'symbol':'1.0-0' }}</span>
                      <span class="text-[11px] text-slate-500">{{ deal.expectedCloseDate ? ('Close: ' + deal.expectedCloseDate) : 'No close date' }}</span>
                    </div>

                    @if (deal.assignedToName) {
                      <p class="text-[11px] text-slate-400 truncate">Owner: {{ deal.assignedToName }}</p>
                    }

                    <div class="pt-2 border-t border-slate-100 flex items-center justify-between gap-2">
                      <select
                        [ngModel]="deal.stage"
                        (ngModelChange)="moveDeal(deal, $event)"
                        class="flex-1 bg-slate-50 border border-slate-200 rounded-lg px-2 py-1 text-[11px] text-slate-700 focus:outline-none focus:border-blue-500">
                        @for (opt of stageColumns; track opt.stage) {
                          <option [value]="opt.stage">{{ opt.label }}</option>
                        }
                      </select>

                      <button (click)="editDeal(deal)" title="Edit" class="p-1 rounded-lg bg-slate-100 hover:bg-slate-200 text-slate-600">
                        <span class="material-symbols-outlined text-sm">edit</span>
                      </button>
                      @if (!userContext.isEmployee()) {
                        <button (click)="archiveDeal(deal)" title="Archive" class="p-1 rounded-lg bg-rose-50 hover:bg-rose-100 text-rose-600">
                          <span class="material-symbols-outlined text-sm">archive</span>
                        </button>
                      }
                    </div>
                  </div>
                }
              </div>
            </div>
          }
        </div>
      }

      <!-- Add / Edit Deal Modal -->
      @if (showModal) {
        <div class="fixed inset-0 z-50 flex items-center justify-center bg-slate-950/45 backdrop-blur-xs p-4">
          <div class="bg-white border border-slate-200 rounded-2xl w-full max-w-md p-6 shadow-2xl text-slate-900">
            <div class="flex items-center justify-between mb-5 pb-3 border-b border-slate-200">
              <h3 class="text-lg font-semibold text-slate-950">{{ editingDealId ? 'Edit Pipeline Deal' : 'Create Pipeline Deal' }}</h3>
              <button (click)="showModal = false" class="text-slate-400 hover:text-slate-700">✕</button>
            </div>

            @if (modalError) {
              <div class="mb-4 p-3 rounded-xl bg-rose-50 border border-rose-200 text-rose-700 text-xs">{{ modalError }}</div>
            }

            <form (ngSubmit)="saveDeal()" class="space-y-4">
              <div>
                <label class="block text-xs font-medium text-slate-700 mb-1">Deal Title *</label>
                <input type="text" [(ngModel)]="form.name" name="name" required
                       class="w-full bg-white border border-slate-300 rounded-xl px-3.5 py-2 text-sm text-slate-900 focus:outline-none focus:border-blue-600 focus:ring-2 focus:ring-blue-100">
              </div>

              <div>
                <label class="block text-xs font-medium text-slate-700 mb-1">Company</label>
                <select [(ngModel)]="form.companyId" name="companyId"
                        class="w-full bg-white border border-slate-300 rounded-xl px-3.5 py-2 text-sm text-slate-900 focus:outline-none focus:border-blue-600">
                  <option [ngValue]="null">No company linked</option>
                  @for (c of companies; track c.id) {
                    <option [ngValue]="c.id">{{ c.name }}</option>
                  }
                </select>
              </div>

              <div class="grid grid-cols-2 gap-3">
                <div>
                  <label class="block text-xs font-medium text-slate-700 mb-1">Amount ({{ settingsService.activeCurrency() }}) *</label>
                  <input type="number" min="0" [(ngModel)]="form.amount" name="amount" required
                         class="w-full bg-white border border-slate-300 rounded-xl px-3.5 py-2 text-sm text-slate-900 focus:outline-none focus:border-blue-600 focus:ring-2 focus:ring-blue-100">
                </div>
                <div>
                  <label class="block text-xs font-medium text-slate-700 mb-1">Probability (%)</label>
                  <input type="number" min="0" max="100" [(ngModel)]="form.probability" name="probability"
                         class="w-full bg-white border border-slate-300 rounded-xl px-3.5 py-2 text-sm text-slate-900 focus:outline-none focus:border-blue-600 focus:ring-2 focus:ring-blue-100">
                </div>
              </div>

              <div class="grid grid-cols-2 gap-3">
                <div>
                  <label class="block text-xs font-medium text-slate-700 mb-1">Stage</label>
                  <select [(ngModel)]="form.stage" name="stage"
                          class="w-full bg-white border border-slate-300 rounded-xl px-3.5 py-2 text-sm text-slate-900 focus:outline-none focus:border-blue-600 focus:ring-2 focus:ring-blue-100">
                    @for (opt of stageColumns; track opt.stage) {
                      <option [value]="opt.stage">{{ opt.label }}</option>
                    }
                  </select>
                </div>
                <div>
                  <label class="block text-xs font-medium text-slate-700 mb-1">Expected Close</label>
                  <input type="date" [(ngModel)]="form.expectedCloseDate" name="expectedCloseDate"
                         class="w-full bg-white border border-slate-300 rounded-xl px-3.5 py-2 text-sm text-slate-900 focus:outline-none focus:border-blue-600 focus:ring-2 focus:ring-blue-100">
                </div>
              </div>

              <div>
                <label class="block text-xs font-medium text-slate-700 mb-1">Notes</label>
                <textarea rows="2" [(ngModel)]="form.notes" name="notes"
                          class="w-full bg-white border border-slate-300 rounded-xl px-3.5 py-2 text-sm text-slate-900 focus:outline-none focus:border-blue-600 focus:ring-2 focus:ring-blue-100"></textarea>
              </div>

              <div class="flex items-center justify-end gap-3 pt-3 border-t border-slate-200">
                <button type="button" (click)="showModal = false" class="px-4 py-2 rounded-xl border border-slate-200 text-xs font-semibold text-slate-600 hover:bg-slate-50">Cancel</button>
                <button type="submit" [disabled]="isSaving" class="bg-blue-700 hover:bg-blue-800 disabled:opacity-60 text-white text-xs font-semibold px-4 py-2 rounded-xl">
                  {{ isSaving ? 'Saving...' : (editingDealId ? 'Update Deal' : 'Save Deal') }}
                </button>
              </div>
            </form>
          </div>
        </div>
      }
    </div>
  `
})
export class DealPipelineComponent implements OnInit {
  private readonly dealService = inject(DealService);
  private readonly companyService = inject(CompanyService);
  readonly settingsService = inject(SettingsService);
  readonly userContext = inject(UserContextService);

  readonly stageColumns: Array<{ stage: DealStage; label: string; dotClass: string }> = [
    { stage: 'NEW', label: 'New', dotClass: 'bg-slate-400' },
    { stage: 'CONTACTED', label: 'Contacted', dotClass: 'bg-cyan-500' },
    { stage: 'QUALIFIED', label: 'Qualified', dotClass: 'bg-blue-500' },
    { stage: 'PROPOSAL', label: 'Proposal', dotClass: 'bg-indigo-500' },
    { stage: 'NEGOTIATION', label: 'Negotiation', dotClass: 'bg-amber-500' },
    { stage: 'WON', label: 'Closed Won', dotClass: 'bg-emerald-500' },
    { stage: 'LOST', label: 'Closed Lost', dotClass: 'bg-rose-500' }
  ];

  deals: Deal[] = [];
  companies: CompanySummary[] = [];
  searchTerm = '';
  isLoading = false;
  isSaving = false;
  showModal = false;
  editingDealId: number | null = null;
  errorMessage = '';
  successMessage = '';
  modalError = '';

  form: DealRequest = {
    name: '',
    companyId: null,
    amount: 10000,
    stage: 'QUALIFIED',
    probability: 50,
    expectedCloseDate: '',
    notes: ''
  };

  ngOnInit(): void {
    this.loadDeals();
    this.companyService.dropdown().subscribe({
      next: res => (this.companies = res?.data || [])
    });
  }

  loadDeals(): void {
    this.isLoading = true;
    this.errorMessage = '';
    this.dealService
      .list({ archived: false, size: 200, sortBy: 'updatedAt', sortDir: 'desc' })
      .pipe(finalize(() => (this.isLoading = false)))
      .subscribe({
        next: res => (this.deals = res?.data?.content || []),
        error: err => (this.errorMessage = err?.error?.message || 'Unable to load pipeline deals.')
      });
  }

  filteredDeals(): Deal[] {
    const q = this.searchTerm.trim().toLowerCase();
    if (!q) return this.deals;
    return this.deals.filter(
      d =>
        d.name.toLowerCase().includes(q) ||
        (d.companyName || '').toLowerCase().includes(q) ||
        (d.assignedToName || '').toLowerCase().includes(q)
    );
  }

  getDealsByStage(stage: DealStage): Deal[] {
    return this.filteredDeals().filter(d => d.stage === stage);
  }

  getStageTotal(stage: DealStage): number {
    return this.getDealsByStage(stage).reduce((sum, d) => sum + (d.amount || 0), 0);
  }

  getOpenPipelineValue(): number {
    return this.deals
      .filter(d => d.stage !== 'WON' && d.stage !== 'LOST')
      .reduce((sum, d) => sum + (d.amount || 0), 0);
  }

  getWeightedForecast(): number {
    return this.deals
      .filter(d => d.stage !== 'LOST')
      .reduce((sum, d) => sum + (d.amount || 0) * ((d.probability || 0) / 100), 0);
  }

  getWinRatePercent(): number {
    const closed = this.deals.filter(d => d.stage === 'WON' || d.stage === 'LOST');
    if (closed.length === 0) return 0;
    const won = closed.filter(d => d.stage === 'WON').length;
    return Math.round((won / closed.length) * 100);
  }

  moveDeal(deal: Deal, targetStage: DealStage): void {
    this.errorMessage = '';
    this.dealService.updateStage(deal.id, targetStage).subscribe({
      next: res => {
        if (res?.data) {
          const idx = this.deals.findIndex(d => d.id === deal.id);
          if (idx >= 0) this.deals[idx] = res.data;
        }
        this.successMessage = `Moved "${deal.name}" to ${targetStage}.`;
      },
      error: err => (this.errorMessage = err?.error?.message || 'Unable to move deal stage.')
    });
  }

  openAddDealModal(): void {
    this.editingDealId = null;
    this.modalError = '';
    this.form = {
      name: '',
      companyId: null,
      amount: 15000,
      stage: 'QUALIFIED',
      probability: 50,
      expectedCloseDate: '',
      notes: ''
    };
    this.showModal = true;
  }

  editDeal(deal: Deal): void {
    this.editingDealId = deal.id;
    this.modalError = '';
    this.form = {
      name: deal.name,
      companyId: deal.companyId ?? null,
      contactId: deal.contactId ?? null,
      leadId: deal.leadId ?? null,
      assignedToId: deal.assignedToId ?? null,
      amount: deal.amount,
      probability: deal.probability,
      stage: deal.stage,
      expectedCloseDate: deal.expectedCloseDate || '',
      notes: deal.notes || ''
    };
    this.showModal = true;
  }

  archiveDeal(deal: Deal): void {
    this.errorMessage = '';
    this.dealService.archive(deal.id, true).subscribe({
      next: () => {
        this.deals = this.deals.filter(d => d.id !== deal.id);
        this.successMessage = `Deal "${deal.name}" archived.`;
      },
      error: err => (this.errorMessage = err?.error?.message || 'Unable to archive deal.')
    });
  }

  saveDeal(): void {
    this.modalError = '';
    if (!this.form.name?.trim()) {
      this.modalError = 'Deal title is required.';
      return;
    }

    const payload: DealRequest = {
      ...this.form,
      name: this.form.name.trim(),
      amount: Number(this.form.amount) || 0,
      probability: Number(this.form.probability) || 0,
      expectedCloseDate: this.form.expectedCloseDate || null,
      notes: this.form.notes?.trim() || null
    };

    this.isSaving = true;
    const req$ = this.editingDealId
      ? this.dealService.update(this.editingDealId, payload)
      : this.dealService.create(payload);

    req$.pipe(finalize(() => (this.isSaving = false))).subscribe({
      next: () => {
        this.showModal = false;
        this.successMessage = this.editingDealId ? 'Deal updated successfully.' : 'Deal created successfully.';
        this.loadDeals();
      },
      error: err => {
        this.modalError = err?.error?.message || 'Failed to save deal.';
      }
    });
  }
}
