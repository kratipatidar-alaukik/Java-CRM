import { Component, inject } from '@angular/core';
import { CommonModule } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { UserContextService } from '../../../core/services/user-context.service';

export type DealStage = 'NEW' | 'QUALIFIED' | 'PROPOSAL' | 'NEGOTIATION' | 'WON' | 'LOST';

export interface DealItem {
  id: number;
  name: string;
  companyName: string;
  amount: number;
  probability: number;
  stage: DealStage;
  expectedCloseDate: string;
  assigneeName: string;
}

@Component({
  selector: 'app-deal-pipeline',
  standalone: true,
  imports: [CommonModule, FormsModule],
  template: `
    <div class="space-y-6">

      <!-- Top Header & Summary -->
      <div class="flex flex-wrap items-center justify-between gap-4">
        <div>
          <h2 class="text-2xl font-bold text-white tracking-tight">Sales Pipeline</h2>
          <p class="text-sm text-slate-400">Manage deal stages, forecast revenue, and track sales velocity</p>
        </div>

        <div class="flex items-center gap-4">
          <div class="bg-[#111c38] border border-[#1d2d57] px-4 py-2 rounded-xl text-xs text-slate-300">
            Total Pipeline: <strong class="text-emerald-400 text-sm ml-1">{{ getTotalPipelineValue() | currency:'USD':'symbol':'1.0-0' }}</strong>
          </div>
          <button
            (click)="openAddDealModal()"
            class="bg-blue-600 hover:bg-blue-500 text-white font-semibold text-sm px-4 py-2.5 rounded-xl shadow-lg shadow-blue-500/20 flex items-center gap-2 transition">
            <span class="material-symbols-outlined text-lg">add</span>
            New Deal
          </button>
        </div>
      </div>

      <!-- KANBAN BOARD COLUMNS -->
      <div class="grid grid-cols-1 md:grid-cols-2 lg:grid-cols-5 gap-4 overflow-x-auto pb-4">

        <!-- Column 1: QUALIFIED -->
        <div class="bg-[#0b1329] border border-[#1a2649] rounded-2xl p-4 flex flex-col min-w-[260px]">
          <div class="flex items-center justify-between pb-3 border-b border-[#1a2649] mb-3">
            <div class="flex items-center gap-2">
              <span class="w-2.5 h-2.5 rounded-full bg-blue-400"></span>
              <h3 class="font-semibold text-xs text-white uppercase tracking-wider">Qualified</h3>
            </div>
            <span class="bg-[#16223f] text-slate-300 text-xs px-2 py-0.5 rounded-full font-bold">
              {{ getDealsByStage('QUALIFIED').length }}
            </span>
          </div>

          <div class="space-y-3 flex-1">
            <div *ngFor="let deal of getDealsByStage('QUALIFIED')" class="bg-[#111c38] border border-[#1d2d57] hover:border-blue-500/50 rounded-xl p-4 transition shadow-sm group">
              <div class="flex items-center justify-between text-xs text-slate-400 mb-1.5">
                <span class="truncate">{{ deal.companyName }}</span>
                <span class="text-blue-400 font-semibold">{{ deal.probability }}%</span>
              </div>
              <h4 class="text-sm font-semibold text-white mb-2 group-hover:text-blue-300 transition">{{ deal.name }}</h4>
              <div class="flex items-center justify-between text-xs pt-2 border-t border-[#1d2d57]/60">
                <span class="font-bold text-emerald-400">{{ deal.amount | currency:'USD':'symbol':'1.0-0' }}</span>
                <button (click)="moveDeal(deal, 'PROPOSAL')" class="text-slate-400 hover:text-white text-xs flex items-center gap-1 bg-[#16223f] px-2 py-0.5 rounded">
                  Next →
                </button>
              </div>
            </div>
          </div>
        </div>

        <!-- Column 2: PROPOSAL -->
        <div class="bg-[#0b1329] border border-[#1a2649] rounded-2xl p-4 flex flex-col min-w-[260px]">
          <div class="flex items-center justify-between pb-3 border-b border-[#1a2649] mb-3">
            <div class="flex items-center gap-2">
              <span class="w-2.5 h-2.5 rounded-full bg-indigo-400"></span>
              <h3 class="font-semibold text-xs text-white uppercase tracking-wider">Proposal</h3>
            </div>
            <span class="bg-[#16223f] text-slate-300 text-xs px-2 py-0.5 rounded-full font-bold">
              {{ getDealsByStage('PROPOSAL').length }}
            </span>
          </div>

          <div class="space-y-3 flex-1">
            <div *ngFor="let deal of getDealsByStage('PROPOSAL')" class="bg-[#111c38] border border-[#1d2d57] hover:border-indigo-500/50 rounded-xl p-4 transition shadow-sm group">
              <div class="flex items-center justify-between text-xs text-slate-400 mb-1.5">
                <span class="truncate">{{ deal.companyName }}</span>
                <span class="text-indigo-400 font-semibold">{{ deal.probability }}%</span>
              </div>
              <h4 class="text-sm font-semibold text-white mb-2 group-hover:text-indigo-300 transition">{{ deal.name }}</h4>
              <div class="flex items-center justify-between text-xs pt-2 border-t border-[#1d2d57]/60">
                <span class="font-bold text-emerald-400">{{ deal.amount | currency:'USD':'symbol':'1.0-0' }}</span>
                <button (click)="moveDeal(deal, 'NEGOTIATION')" class="text-slate-400 hover:text-white text-xs flex items-center gap-1 bg-[#16223f] px-2 py-0.5 rounded">
                  Next →
                </button>
              </div>
            </div>
          </div>
        </div>

        <!-- Column 3: NEGOTIATION -->
        <div class="bg-[#0b1329] border border-[#1a2649] rounded-2xl p-4 flex flex-col min-w-[260px]">
          <div class="flex items-center justify-between pb-3 border-b border-[#1a2649] mb-3">
            <div class="flex items-center gap-2">
              <span class="w-2.5 h-2.5 rounded-full bg-amber-400"></span>
              <h3 class="font-semibold text-xs text-white uppercase tracking-wider">Negotiation</h3>
            </div>
            <span class="bg-[#16223f] text-slate-300 text-xs px-2 py-0.5 rounded-full font-bold">
              {{ getDealsByStage('NEGOTIATION').length }}
            </span>
          </div>

          <div class="space-y-3 flex-1">
            <div *ngFor="let deal of getDealsByStage('NEGOTIATION')" class="bg-[#111c38] border border-[#1d2d57] hover:border-amber-500/50 rounded-xl p-4 transition shadow-sm group">
              <div class="flex items-center justify-between text-xs text-slate-400 mb-1.5">
                <span class="truncate">{{ deal.companyName }}</span>
                <span class="text-amber-400 font-semibold">{{ deal.probability }}%</span>
              </div>
              <h4 class="text-sm font-semibold text-white mb-2 group-hover:text-amber-300 transition">{{ deal.name }}</h4>
              <div class="flex items-center justify-between text-xs pt-2 border-t border-[#1d2d57]/60">
                <span class="font-bold text-emerald-400">{{ deal.amount | currency:'USD':'symbol':'1.0-0' }}</span>
                <button (click)="moveDeal(deal, 'WON')" class="text-emerald-400 hover:text-emerald-300 text-xs flex items-center gap-1 bg-emerald-500/10 px-2 py-0.5 rounded font-semibold">
                  Win ✓
                </button>
              </div>
            </div>
          </div>
        </div>

        <!-- Column 4: WON -->
        <div class="bg-[#0b1329] border border-emerald-900/40 rounded-2xl p-4 flex flex-col min-w-[260px]">
          <div class="flex items-center justify-between pb-3 border-b border-[#1a2649] mb-3">
            <div class="flex items-center gap-2">
              <span class="w-2.5 h-2.5 rounded-full bg-emerald-400"></span>
              <h3 class="font-semibold text-xs text-emerald-400 uppercase tracking-wider">Closed Won</h3>
            </div>
            <span class="bg-emerald-500/20 text-emerald-300 text-xs px-2 py-0.5 rounded-full font-bold">
              {{ getDealsByStage('WON').length }}
            </span>
          </div>

          <div class="space-y-3 flex-1">
            <div *ngFor="let deal of getDealsByStage('WON')" class="bg-[#111c38] border border-emerald-500/30 rounded-xl p-4 transition shadow-sm">
              <div class="flex items-center justify-between text-xs text-slate-400 mb-1.5">
                <span class="truncate">{{ deal.companyName }}</span>
                <span class="text-emerald-400 font-semibold">Won 100%</span>
              </div>
              <h4 class="text-sm font-semibold text-white mb-2">{{ deal.name }}</h4>
              <div class="flex items-center justify-between text-xs pt-2 border-t border-[#1d2d57]/60">
                <span class="font-bold text-emerald-400">{{ deal.amount | currency:'USD':'symbol':'1.0-0' }}</span>
                <span class="text-slate-400 text-[11px]">{{ deal.expectedCloseDate }}</span>
              </div>
            </div>
          </div>
        </div>

        <!-- Column 5: LOST -->
        <div class="bg-[#0b1329] border border-rose-900/40 rounded-2xl p-4 flex flex-col min-w-[260px]">
          <div class="flex items-center justify-between pb-3 border-b border-[#1a2649] mb-3">
            <div class="flex items-center gap-2">
              <span class="w-2.5 h-2.5 rounded-full bg-rose-400"></span>
              <h3 class="font-semibold text-xs text-rose-400 uppercase tracking-wider">Closed Lost</h3>
            </div>
            <span class="bg-rose-500/20 text-rose-300 text-xs px-2 py-0.5 rounded-full font-bold">
              {{ getDealsByStage('LOST').length }}
            </span>
          </div>

          <div class="space-y-3 flex-1">
            <div *ngFor="let deal of getDealsByStage('LOST')" class="bg-[#111c38] border border-rose-500/20 rounded-xl p-4 transition shadow-sm opacity-70">
              <div class="flex items-center justify-between text-xs text-slate-400 mb-1.5">
                <span class="truncate">{{ deal.companyName }}</span>
                <span class="text-rose-400 font-semibold">Lost</span>
              </div>
              <h4 class="text-sm font-semibold text-slate-300 mb-2">{{ deal.name }}</h4>
              <div class="flex items-center justify-between text-xs pt-2 border-t border-[#1d2d57]/60">
                <span class="font-bold text-slate-400">{{ deal.amount | currency:'USD':'symbol':'1.0-0' }}</span>
              </div>
            </div>
          </div>
        </div>

      </div>

      <!-- Add Deal Modal -->
      <div *ngIf="showModal" class="fixed inset-0 z-50 flex items-center justify-center bg-black/70 backdrop-blur-sm p-4">
        <div class="bg-[#111c38] border border-[#1d2d57] rounded-2xl w-full max-w-md p-6 shadow-2xl">
          <div class="flex items-center justify-between mb-5">
            <h3 class="text-lg font-bold text-white">Create Pipeline Deal</h3>
            <button (click)="showModal = false" class="text-slate-400 hover:text-white">✕</button>
          </div>

          <form (ngSubmit)="saveDeal()" class="space-y-4">
            <div>
              <label class="block text-xs text-slate-400 mb-1">Deal Title</label>
              <input type="text" [(ngModel)]="newDeal.name" name="name" required class="w-full bg-[#0b1329] border border-[#1d2d57] rounded-xl px-3 py-2 text-sm text-white focus:outline-none focus:border-blue-500">
            </div>

            <div>
              <label class="block text-xs text-slate-400 mb-1">Target Company</label>
              <input type="text" [(ngModel)]="newDeal.companyName" name="companyName" required class="w-full bg-[#0b1329] border border-[#1d2d57] rounded-xl px-3 py-2 text-sm text-white focus:outline-none focus:border-blue-500">
            </div>

            <div class="grid grid-cols-2 gap-3">
              <div>
                <label class="block text-xs text-slate-400 mb-1">Amount ($)</label>
                <input type="number" [(ngModel)]="newDeal.amount" name="amount" required class="w-full bg-[#0b1329] border border-[#1d2d57] rounded-xl px-3 py-2 text-sm text-white focus:outline-none focus:border-blue-500">
              </div>
              <div>
                <label class="block text-xs text-slate-400 mb-1">Initial Stage</label>
                <select [(ngModel)]="newDeal.stage" name="stage" class="w-full bg-[#0b1329] border border-[#1d2d57] rounded-xl px-3 py-2 text-sm text-white focus:outline-none focus:border-blue-500">
                  <option value="QUALIFIED">Qualified</option>
                  <option value="PROPOSAL">Proposal</option>
                  <option value="NEGOTIATION">Negotiation</option>
                </select>
              </div>
            </div>

            <div class="flex items-center justify-end gap-3 pt-3">
              <button type="button" (click)="showModal = false" class="px-4 py-2 text-xs font-semibold text-slate-400 hover:text-white">Cancel</button>
              <button type="submit" class="bg-blue-600 hover:bg-blue-500 text-white text-xs font-semibold px-4 py-2 rounded-xl">Save Deal</button>
            </div>
          </form>
        </div>
      </div>

    </div>
  `
})
export class DealPipelineComponent {
  userContext = inject(UserContextService);

  showModal = false;

  deals: DealItem[] = [
    { id: 1, name: 'Cloud Infrastructure Expansion', companyName: 'CloudScale Inc', amount: 48000, probability: 90, stage: 'NEGOTIATION', expectedCloseDate: '2026-11-28', assigneeName: 'Sarah Chen' },
    { id: 2, name: 'Enterprise CRM Migration', companyName: 'Nova Tech', amount: 36000, probability: 85, stage: 'NEGOTIATION', expectedCloseDate: '2026-11-30', assigneeName: 'Marcus Vance' },
    { id: 3, name: 'AI Analytics Platform', companyName: 'Vertex AI Labs', amount: 28000, probability: 70, stage: 'PROPOSAL', expectedCloseDate: '2026-12-05', assigneeName: 'Elena Rostova' },
    { id: 4, name: 'Cybersecurity Suite Pilot', companyName: 'Quantum Systems', amount: 95000, probability: 50, stage: 'QUALIFIED', expectedCloseDate: '2026-12-15', assigneeName: 'David Kim' },
    { id: 5, name: 'Global Support Desk Software', companyName: 'Acme Global', amount: 120000, probability: 100, stage: 'WON', expectedCloseDate: '2026-11-20', assigneeName: 'Sarah Chen' }
  ];

  newDeal: Partial<DealItem> = {
    name: '',
    companyName: '',
    amount: 10000,
    stage: 'QUALIFIED',
    probability: 50
  };

  getDealsByStage(stage: DealStage): DealItem[] {
    return this.deals.filter(d => d.stage === stage);
  }

  getTotalPipelineValue(): number {
    return this.deals.reduce((sum, d) => sum + d.amount, 0);
  }

  moveDeal(deal: DealItem, targetStage: DealStage) {
    deal.stage = targetStage;
    if (targetStage === 'WON') deal.probability = 100;
  }

  openAddDealModal() {
    this.newDeal = { name: '', companyName: '', amount: 15000, stage: 'QUALIFIED', probability: 50 };
    this.showModal = true;
  }

  saveDeal() {
    if (!this.newDeal.name || !this.newDeal.companyName) return;
    this.deals.unshift({
      id: this.deals.length + 1,
      name: this.newDeal.name,
      companyName: this.newDeal.companyName,
      amount: Number(this.newDeal.amount) || 0,
      probability: Number(this.newDeal.probability) || 50,
      stage: (this.newDeal.stage as DealStage) || 'QUALIFIED',
      expectedCloseDate: '2026-12-31',
      assigneeName: this.userContext.currentUser()?.firstName || 'Current User'
    });
    this.showModal = false;
  }
}
