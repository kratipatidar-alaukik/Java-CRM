import { Component, OnInit, inject, signal, ChangeDetectionStrategy } from '@angular/core';
import { CommonModule } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { finalize } from 'rxjs';
import { CampaignService } from '../../../core/services/campaign.service';
import { ContactService } from '../../../core/services/contact.service';
import { ContactResponse } from '../../../core/models/contact.model';
import {
  CampaignMemberResponse,
  CampaignMemberStatus,
  CampaignResponse,
  CampaignStatus,
  CampaignSummaryResponse,
  CampaignType,
  CreateCampaignRequest,
  UpdateCampaignRequest
} from '../../../core/models/campaign.model';

@Component({
  changeDetection: ChangeDetectionStrategy.Eager,
  selector: 'app-campaign-list',
  standalone: true,
  imports: [CommonModule, FormsModule],
  template: `
    <div class="space-y-6 max-w-[1400px] mx-auto text-slate-900">

      <!-- HEADER -->
      <div class="flex flex-wrap items-end justify-between gap-4">
        <div>
          <p class="text-sm font-medium text-blue-700">Marketing</p>
          <h2 class="mt-1 text-2xl font-semibold tracking-tight text-slate-950">Marketing &amp; Campaigns</h2>
          <p class="mt-1 text-sm text-slate-500">
            Create multi-channel outreach campaigns, manage target audiences, launch, and monitor ROI.
          </p>
        </div>

        <button
          (click)="openCreateModal()"
          class="inline-flex items-center gap-2 px-4 py-2.5 rounded-xl bg-blue-700 hover:bg-blue-800 text-white text-sm font-semibold shadow-sm transition">
          <span class="material-symbols-outlined text-base">add</span>
          New Campaign
        </button>
      </div>

      <!-- ALERTS -->
      @if (errorMessage()) {
        <div class="p-3.5 rounded-xl bg-rose-50 border border-rose-200 text-rose-700 text-xs flex items-center justify-between">
          <span>{{ errorMessage() }}</span>
          <button (click)="errorMessage.set('')" class="text-rose-600 hover:text-rose-900 font-semibold">✕</button>
        </div>
      }
      @if (successMessage()) {
        <div class="p-3.5 rounded-xl bg-emerald-50 border border-emerald-200 text-emerald-800 text-xs flex items-center justify-between">
          <span>{{ successMessage() }}</span>
          <button (click)="successMessage.set('')" class="text-emerald-700 hover:text-emerald-950 font-semibold">✕</button>
        </div>
      }

      <!-- KPI SUMMARY CARDS -->
      <div class="grid grid-cols-2 md:grid-cols-3 lg:grid-cols-6 gap-4">
        <div class="bg-white border border-slate-200/80 rounded-2xl p-4 shadow-xs">
          <p class="text-xs text-slate-500 font-medium">Total Campaigns</p>
          <p class="text-2xl font-bold text-slate-950 mt-1">{{ summary().totalCampaigns }}</p>
        </div>
        <div class="bg-white border border-slate-200/80 rounded-2xl p-4 shadow-xs">
          <p class="text-xs text-slate-500 font-medium">Active</p>
          <p class="text-2xl font-bold text-emerald-700 mt-1">{{ summary().activeCampaigns }}</p>
        </div>
        <div class="bg-white border border-slate-200/80 rounded-2xl p-4 shadow-xs">
          <p class="text-xs text-slate-500 font-medium">Drafts</p>
          <p class="text-2xl font-bold text-slate-700 mt-1">{{ summary().draftCampaigns }}</p>
        </div>
        <div class="bg-white border border-slate-200/80 rounded-2xl p-4 shadow-xs">
          <p class="text-xs text-slate-500 font-medium">Completed</p>
          <p class="text-2xl font-bold text-teal-700 mt-1">{{ summary().completedCampaigns }}</p>
        </div>
        <div class="bg-white border border-slate-200/80 rounded-2xl p-4 shadow-xs">
          <p class="text-xs text-slate-500 font-medium">Total Budget</p>
          <p class="text-xl font-bold text-amber-700 mt-1">&#36;{{ summary().totalBudget | number:'1.0-0' }}</p>
        </div>
        <div class="bg-white border border-slate-200/80 rounded-2xl p-4 shadow-xs">
          <p class="text-xs text-slate-500 font-medium">Expected Revenue</p>
          <p class="text-xl font-bold text-blue-700 mt-1">&#36;{{ summary().totalExpectedRevenue | number:'1.0-0' }}</p>
        </div>
      </div>

      <!-- FILTERS -->
      <div class="bg-white border border-slate-200/80 rounded-2xl p-4 shadow-xs flex flex-wrap items-center gap-3">
        <div class="relative flex-1 min-w-[220px]">
          <span class="material-symbols-outlined absolute left-3 top-1/2 -translate-y-1/2 text-slate-400 text-lg">search</span>
          <input
            type="text"
            [ngModel]="searchQuery()"
            (ngModelChange)="searchQuery.set($event)"
            (keyup.enter)="loadCampaigns(0)"
            placeholder="Search campaign name or subject..."
            class="w-full bg-white border border-slate-200 rounded-xl pl-10 pr-3 py-2 text-xs text-slate-800 placeholder-slate-400 focus:outline-none focus:border-blue-500 focus:ring-2 focus:ring-blue-100" />
        </div>

        <select [ngModel]="statusFilter()" (ngModelChange)="statusFilter.set($event); loadCampaigns(0)"
                class="bg-white border border-slate-200 rounded-xl px-3 py-2 text-xs text-slate-700">
          <option value="">All Statuses</option>
          @for (st of campaignStatuses; track st) {
            <option [value]="st">{{ formatLabel(st) }}</option>
          }
        </select>

        <select [ngModel]="typeFilter()" (ngModelChange)="typeFilter.set($event); loadCampaigns(0)"
                class="bg-white border border-slate-200 rounded-xl px-3 py-2 text-xs text-slate-700">
          <option value="">All Channels</option>
          @for (tp of campaignTypes; track tp) {
            <option [value]="tp">{{ formatLabel(tp) }}</option>
          }
        </select>

        <button (click)="loadCampaigns(0)" class="px-4 py-2 rounded-xl bg-slate-100 hover:bg-slate-200 border border-slate-200 text-xs font-semibold text-slate-700 transition">
          Apply
        </button>
      </div>

      <!-- CAMPAIGNS GRID -->
      @if (loading()) {
        <div class="bg-white border border-slate-200/80 rounded-2xl p-10 text-center text-sm text-slate-500 shadow-xs">
          Loading campaigns...
        </div>
      } @else if (campaigns().length === 0) {
        <div class="bg-white border border-slate-200/80 rounded-2xl p-10 text-center text-sm text-slate-500 shadow-xs">
          No campaigns found. Create your first campaign to get started.
        </div>
      } @else {
        <div class="grid grid-cols-1 lg:grid-cols-2 gap-5">
          @for (c of campaigns(); track c.id) {
            <div class="bg-white border border-slate-200/80 rounded-2xl p-5 shadow-xs hover:shadow-md transition flex flex-col justify-between space-y-4">
              <div class="space-y-3">
                <div class="flex items-start justify-between gap-3">
                  <div>
                    <div class="flex items-center gap-2">
                      <span [ngClass]="getStatusBadgeClass(c.status)" class="px-2.5 py-0.5 rounded-full text-[11px] font-semibold">
                        {{ formatLabel(c.status) }}
                      </span>
                      <span class="px-2 py-0.5 rounded-md bg-slate-100 border border-slate-200 text-slate-700 text-[10px] font-semibold">
                        {{ formatLabel(c.campaignType) }}
                      </span>
                    </div>
                    <h3 class="text-base font-bold text-slate-950 mt-2">{{ c.name }}</h3>
                    @if (c.subjectLine) {
                      <p class="text-xs text-blue-700 font-medium mt-0.5">{{ c.subjectLine }}</p>
                    }
                  </div>
                  <div class="text-right text-xs text-slate-500">
                    <div>Owner: <strong class="text-slate-800">{{ c.ownerName }}</strong></div>
                    @if (c.startDate) {
                      <div>Start: {{ c.startDate | date:'mediumDate' }}</div>
                    }
                  </div>
                </div>

                @if (c.description) {
                  <p class="text-xs text-slate-600 line-clamp-2">{{ c.description }}</p>
                }

                <div class="grid grid-cols-3 sm:grid-cols-6 gap-2 bg-slate-50 border border-slate-200/80 rounded-xl p-3 text-center">
                  <div>
                    <div class="text-[10px] text-slate-500 uppercase font-medium">Audience</div>
                    <div class="text-sm font-bold text-slate-950">{{ c.metrics.totalMembers }}</div>
                  </div>
                  <div>
                    <div class="text-[10px] text-slate-500 uppercase font-medium">Sent</div>
                    <div class="text-sm font-bold text-sky-700">{{ c.metrics.sentCount }}</div>
                  </div>
                  <div>
                    <div class="text-[10px] text-slate-500 uppercase font-medium">Responded</div>
                    <div class="text-sm font-bold text-amber-700">{{ c.metrics.respondedCount }}</div>
                  </div>
                  <div>
                    <div class="text-[10px] text-slate-500 uppercase font-medium">Converted</div>
                    <div class="text-sm font-bold text-emerald-700">{{ c.metrics.convertedCount }}</div>
                  </div>
                  <div>
                    <div class="text-[10px] text-slate-500 uppercase font-medium">Conv. %</div>
                    <div class="text-sm font-bold text-emerald-700">{{ c.metrics.conversionRatePercent }}%</div>
                  </div>
                  <div>
                    <div class="text-[10px] text-slate-500 uppercase font-medium">ROI %</div>
                    <div class="text-sm font-bold text-blue-700">{{ c.metrics.roiPercent }}%</div>
                  </div>
                </div>

                <div class="flex flex-wrap items-center gap-4 text-xs text-slate-500">
                  <span>Budget: <strong class="text-slate-900">&#36;{{ c.budgetAmount | number:'1.0-2' }}</strong></span>
                  <span>Cost: <strong class="text-slate-900">&#36;{{ c.actualCost | number:'1.0-2' }}</strong></span>
                  <span>Target Revenue: <strong class="text-blue-700">&#36;{{ c.expectedRevenue | number:'1.0-2' }}</strong></span>
                </div>
              </div>

              <div class="pt-3 border-t border-slate-100 flex flex-wrap items-center justify-between gap-2">
                <div class="flex items-center gap-2">
                  <button (click)="openAudienceModal(c)"
                          class="px-3 py-1.5 rounded-lg bg-slate-100 hover:bg-slate-200 border border-slate-200 text-xs font-semibold text-slate-700 transition flex items-center gap-1">
                    <span class="material-symbols-outlined text-sm">group</span>
                    Audience ({{ c.metrics.totalMembers }})
                  </button>

                  @if (c.status === 'DRAFT' || c.status === 'SCHEDULED' || c.status === 'PAUSED') {
                    <button (click)="launchCampaign(c)"
                            class="px-3 py-1.5 rounded-lg bg-emerald-50 hover:bg-emerald-100 border border-emerald-200 text-emerald-700 text-xs font-semibold transition flex items-center gap-1">
                      <span class="material-symbols-outlined text-sm">rocket_launch</span>
                      Launch
                    </button>
                  }
                </div>

                <div class="flex items-center gap-1.5">
                  @if (c.status === 'ACTIVE') {
                    <button (click)="quickStatus(c, 'COMPLETED')"
                            class="px-2.5 py-1.5 rounded-lg bg-teal-50 hover:bg-teal-100 border border-teal-200 text-teal-700 text-xs font-semibold">
                      Complete
                    </button>
                  }
                  <button (click)="openEditModal(c)" class="p-1.5 rounded-lg bg-white border border-slate-200 hover:bg-slate-50 text-slate-600" title="Edit">
                    <span class="material-symbols-outlined text-base">edit</span>
                  </button>
                  <button (click)="deleteCampaign(c)" class="p-1.5 rounded-lg bg-rose-50 hover:bg-rose-100 border border-rose-200 text-rose-600" title="Delete">
                    <span class="material-symbols-outlined text-base">delete</span>
                  </button>
                </div>
              </div>
            </div>
          }
        </div>

        @if (totalPages() > 1) {
          <div class="flex items-center justify-between text-xs text-slate-600 pt-2">
            <span>Page {{ currentPage() + 1 }} of {{ totalPages() }} ({{ totalElements() }} campaigns)</span>
            <div class="flex items-center gap-2">
              <button [disabled]="currentPage() === 0" (click)="loadCampaigns(currentPage() - 1)" class="px-3 py-1.5 rounded-lg bg-white border border-slate-200 disabled:opacity-40 text-slate-700 hover:bg-slate-50">Previous</button>
              <button [disabled]="currentPage() + 1 >= totalPages()" (click)="loadCampaigns(currentPage() + 1)" class="px-3 py-1.5 rounded-lg bg-white border border-slate-200 disabled:opacity-40 text-slate-700 hover:bg-slate-50">Next</button>
            </div>
          </div>
        }
      }

      <!-- CREATE / EDIT CAMPAIGN MODAL -->
      @if (showCampaignModal()) {
        <div class="fixed inset-0 z-50 bg-slate-950/45 backdrop-blur-xs flex items-center justify-center p-4">
          <div class="w-full max-w-2xl bg-white border border-slate-200 rounded-2xl shadow-2xl overflow-hidden flex flex-col max-h-[90vh] text-slate-900">
            <div class="px-6 py-4 border-b border-slate-200 flex items-center justify-between">
              <h3 class="text-lg font-semibold text-slate-950">{{ editingId() ? 'Edit Campaign' : 'Create Campaign' }}</h3>
              <button (click)="showCampaignModal.set(false)" class="text-slate-400 hover:text-slate-700">✕</button>
            </div>

            <div class="p-6 space-y-5 text-xs overflow-y-auto">
              @if (modalError()) {
                <div class="p-3 rounded-xl bg-rose-50 border border-rose-200 text-rose-700">
                  {{ modalError() }}
                </div>
              }

              <!-- Section 1 -->
              <div class="space-y-3">
                <p class="text-[11px] font-semibold uppercase tracking-wider text-slate-500">1. Campaign Details &amp; Content</p>
                <div class="grid grid-cols-1 md:grid-cols-2 gap-3.5">
                  <div class="md:col-span-2">
                    <label class="block text-slate-700 font-medium mb-1">Campaign Name *</label>
                    <input type="text" [(ngModel)]="form.name" placeholder="e.g. Q4 Cloud Migration Outreach"
                           class="w-full bg-white border border-slate-300 rounded-xl px-3.5 py-2 text-slate-900 focus:outline-none focus:border-blue-600 focus:ring-2 focus:ring-blue-100" />
                  </div>

                  <div>
                    <label class="block text-slate-700 font-medium mb-1">Channel *</label>
                    <select [(ngModel)]="form.campaignType" class="w-full bg-white border border-slate-300 rounded-xl px-3.5 py-2 text-slate-900">
                      @for (tp of campaignTypes; track tp) {
                        <option [value]="tp">{{ formatLabel(tp) }}</option>
                      }
                    </select>
                  </div>

                  @if (editingId()) {
                    <div>
                      <label class="block text-slate-700 font-medium mb-1">Status *</label>
                      <select [(ngModel)]="form.status" class="w-full bg-white border border-slate-300 rounded-xl px-3.5 py-2 text-slate-900">
                        @for (st of campaignStatuses; track st) {
                          <option [value]="st">{{ formatLabel(st) }}</option>
                        }
                      </select>
                    </div>
                  }

                  <div [ngClass]="editingId() ? 'md:col-span-2' : ''">
                    <label class="block text-slate-700 font-medium mb-1">Subject / Headline</label>
                    <input type="text" [(ngModel)]="form.subjectLine" placeholder="Campaign headline..."
                           class="w-full bg-white border border-slate-300 rounded-xl px-3.5 py-2 text-slate-900" />
                  </div>

                  <div class="md:col-span-2">
                    <label class="block text-slate-700 font-medium mb-1">Description</label>
                    <textarea rows="2" [(ngModel)]="form.description"
                              class="w-full bg-white border border-slate-300 rounded-xl px-3.5 py-2 text-slate-900"></textarea>
                  </div>

                  <div class="md:col-span-2">
                    <label class="block text-slate-700 font-medium mb-1">Message Content / Copy</label>
                    <textarea rows="3" [(ngModel)]="form.contentBody"
                              class="w-full bg-white border border-slate-300 rounded-xl px-3.5 py-2 text-slate-900"></textarea>
                  </div>
                </div>
              </div>

              <!-- Section 2 -->
              <div class="space-y-3 pt-3 border-t border-slate-200">
                <p class="text-[11px] font-semibold uppercase tracking-wider text-slate-500">2. Schedule &amp; Budget Targets</p>
                <div class="grid grid-cols-1 md:grid-cols-2 gap-3.5">
                  <div>
                    <label class="block text-slate-700 font-medium mb-1">Start Date</label>
                    <input type="datetime-local" [(ngModel)]="form.startLocal" class="w-full bg-white border border-slate-300 rounded-xl px-3.5 py-2 text-slate-900" />
                  </div>
                  <div>
                    <label class="block text-slate-700 font-medium mb-1">End Date</label>
                    <input type="datetime-local" [(ngModel)]="form.endLocal" class="w-full bg-white border border-slate-300 rounded-xl px-3.5 py-2 text-slate-900" />
                  </div>
                </div>

                <div class="grid grid-cols-1 sm:grid-cols-3 gap-3.5">
                  <div>
                    <label class="block text-slate-700 font-medium mb-1">Budget (&#36;)</label>
                    <input type="number" min="0" [(ngModel)]="form.budgetAmount" class="w-full bg-white border border-slate-300 rounded-xl px-3.5 py-2 text-slate-900" />
                  </div>
                  <div>
                    <label class="block text-slate-700 font-medium mb-1">Actual Cost (&#36;)</label>
                    <input type="number" min="0" [(ngModel)]="form.actualCost" class="w-full bg-white border border-slate-300 rounded-xl px-3.5 py-2 text-slate-900" />
                  </div>
                  <div>
                    <label class="block text-slate-700 font-medium mb-1">Expected Revenue (&#36;)</label>
                    <input type="number" min="0" [(ngModel)]="form.expectedRevenue" class="w-full bg-white border border-slate-300 rounded-xl px-3.5 py-2 text-slate-900" />
                  </div>
                </div>
              </div>
            </div>

            <div class="px-6 py-4 border-t border-slate-200 flex items-center justify-end gap-3">
              <button type="button" (click)="showCampaignModal.set(false)" class="px-4 py-2 rounded-xl bg-white border border-slate-200 hover:bg-slate-50 text-xs font-semibold text-slate-600">Cancel</button>
              <button type="button" [disabled]="saving()" (click)="saveCampaign()"
                      class="px-5 py-2 rounded-xl bg-blue-700 hover:bg-blue-800 disabled:opacity-50 text-xs font-semibold text-white">
                {{ saving() ? 'Saving...' : (editingId() ? 'Save Changes' : 'Create Campaign') }}
              </button>
            </div>
          </div>
        </div>
      }

      <!-- MANAGE AUDIENCE MODAL -->
      @if (showAudienceModal() && selectedCampaign()) {
        <div class="fixed inset-0 z-50 bg-slate-950/45 backdrop-blur-xs flex items-center justify-center p-4">
          <div class="w-full max-w-3xl bg-white border border-slate-200 rounded-2xl shadow-2xl overflow-hidden flex flex-col max-h-[90vh] text-slate-900">
            <div class="px-6 py-4 border-b border-slate-200 flex items-center justify-between">
              <div>
                <h3 class="text-lg font-semibold text-slate-950">Audience — {{ selectedCampaign()!.name }}</h3>
                <p class="text-xs text-slate-500">Add CRM contacts or external guests and track engagement stages.</p>
              </div>
              <button (click)="showAudienceModal.set(false)" class="text-slate-400 hover:text-slate-700">✕</button>
            </div>

            <div class="p-6 space-y-4 overflow-y-auto text-xs">
              @if (audienceError()) {
                <div class="p-3 rounded-xl bg-rose-50 border border-rose-200 text-rose-700">
                  {{ audienceError() }}
                </div>
              }

              <div class="grid grid-cols-1 md:grid-cols-2 gap-3 bg-slate-50 border border-slate-200 rounded-xl p-4">
                <div class="flex gap-2">
                  <select [(ngModel)]="selectedContactToAdd" class="flex-1 bg-white border border-slate-300 rounded-lg px-3 py-2 text-slate-900">
                    <option [ngValue]="null">Select CRM contact...</option>
                    @for (ct of contactsList(); track ct.id) {
                      <option [ngValue]="ct.id">{{ ct.fullName }} ({{ ct.email }})</option>
                    }
                  </select>
                  <button (click)="addContactMember()" [disabled]="!selectedContactToAdd"
                          class="px-3 py-2 rounded-lg bg-blue-700 hover:bg-blue-800 disabled:opacity-40 font-semibold text-white">
                    Add
                  </button>
                </div>

                <div class="flex gap-2">
                  <input type="email" [(ngModel)]="externalEmailInput" placeholder="External recipient email"
                         class="flex-1 bg-white border border-slate-300 rounded-lg px-3 py-2 text-slate-900" />
                  <button (click)="addExternalMember()" [disabled]="!externalEmailInput.trim()"
                          class="px-3 py-2 rounded-lg bg-slate-200 hover:bg-slate-300 disabled:opacity-40 font-semibold text-slate-800">
                    Add Guest
                  </button>
                </div>
              </div>

              @if (loadingMembers()) {
                <p class="text-center text-slate-500 py-8">Loading audience members...</p>
              } @else if (members().length === 0) {
                <p class="text-center text-slate-500 py-8">No audience members added yet.</p>
              } @else {
                <div class="divide-y divide-slate-200 border border-slate-200 rounded-xl overflow-hidden">
                  @for (m of members(); track m.id) {
                    <div class="p-3.5 bg-white hover:bg-slate-50 flex flex-wrap items-center justify-between gap-3">
                      <div>
                        <p class="text-sm font-semibold text-slate-950">
                          {{ m.contactName || m.recipientName || m.recipientEmail || m.recipientPhone }}
                        </p>
                        <p class="text-slate-500">
                          {{ m.recipientEmail || '—' }} {{ m.recipientPhone ? '· ' + m.recipientPhone : '' }}
                        </p>
                      </div>

                      <div class="flex items-center gap-2">
                        <select
                          [ngModel]="m.memberStatus"
                          (ngModelChange)="onMemberStatusChange(m.id, $event)"
                          class="bg-white border border-slate-300 rounded-lg px-2.5 py-1 text-slate-800">
                          @for (ms of memberStatuses; track ms) {
                            <option [value]="ms">{{ formatLabel(ms) }}</option>
                          }
                        </select>

                        <button (click)="removeMember(m.id)" class="p-1.5 rounded-lg bg-rose-50 hover:bg-rose-100 border border-rose-200 text-rose-600">
                          <span class="material-symbols-outlined text-base">delete</span>
                        </button>
                      </div>
                    </div>
                  }
                </div>
              }
            </div>
          </div>
        </div>
      }
    </div>
  `
})
export class CampaignListComponent implements OnInit {
  private readonly campaignService = inject(CampaignService);
  private readonly contactService = inject(ContactService);

  readonly campaignTypes: CampaignType[] = [
    'EMAIL', 'WHATSAPP', 'SMS', 'SOCIAL_MEDIA', 'WEBINAR', 'EVENT', 'MULTI_CHANNEL'
  ];
  readonly campaignStatuses: CampaignStatus[] = [
    'DRAFT', 'SCHEDULED', 'ACTIVE', 'PAUSED', 'COMPLETED', 'CANCELLED'
  ];
  readonly memberStatuses: CampaignMemberStatus[] = [
    'TARGETED', 'SENT', 'OPENED', 'CLICKED', 'RESPONDED', 'CONVERTED', 'BOUNCED', 'UNSUBSCRIBED'
  ];

  readonly errorMessage = signal<string>('');
  readonly successMessage = signal<string>('');
  readonly modalError = signal<string>('');
  readonly audienceError = signal<string>('');
  readonly loading = signal<boolean>(false);

  readonly summary = signal<CampaignSummaryResponse>({
    totalCampaigns: 0,
    activeCampaigns: 0,
    draftCampaigns: 0,
    completedCampaigns: 0,
    totalBudget: 0,
    totalExpectedRevenue: 0
  });

  readonly campaigns = signal<CampaignResponse[]>([]);
  readonly searchQuery = signal<string>('');
  readonly statusFilter = signal<CampaignStatus | ''>('');
  readonly typeFilter = signal<CampaignType | ''>('');
  readonly currentPage = signal<number>(0);
  readonly totalPages = signal<number>(0);
  readonly totalElements = signal<number>(0);

  readonly contactsList = signal<ContactResponse[]>([]);
  readonly showCampaignModal = signal<boolean>(false);
  readonly editingId = signal<number | null>(null);
  readonly saving = signal<boolean>(false);

  readonly showAudienceModal = signal<boolean>(false);
  readonly selectedCampaign = signal<CampaignResponse | null>(null);
  readonly members = signal<CampaignMemberResponse[]>([]);
  readonly loadingMembers = signal<boolean>(false);
  selectedContactToAdd: number | null = null;
  externalEmailInput = '';

  form = {
    name: '',
    description: '',
    campaignType: 'EMAIL' as CampaignType,
    status: 'DRAFT' as CampaignStatus,
    subjectLine: '',
    contentBody: '',
    startLocal: '',
    endLocal: '',
    budgetAmount: 0,
    actualCost: 0,
    expectedRevenue: 0
  };

  ngOnInit(): void {
    this.loadSummary();
    this.loadCampaigns(0);
    this.contactService.getContacts(0, 100).subscribe({
      next: res => this.contactsList.set(res.data?.content || [])
    });
  }

  formatLabel(raw?: string | null): string {
    if (!raw) return '';
    return raw
      .toLowerCase()
      .split('_')
      .map(w => w.charAt(0).toUpperCase() + w.slice(1))
      .join(' ');
  }

  loadSummary(): void {
    this.campaignService.getSummary().subscribe({
      next: res => {
        if (res.data) this.summary.set(res.data);
      }
    });
  }

  loadCampaigns(page: number = 0): void {
    this.loading.set(true);
    this.campaignService
      .getCampaigns(page, 10, this.searchQuery(), this.statusFilter(), this.typeFilter())
      .pipe(finalize(() => this.loading.set(false)))
      .subscribe({
        next: res => {
          this.campaigns.set(res.data.content || []);
          this.currentPage.set(res.data.pageNumber);
          this.totalPages.set(res.data.totalPages);
          this.totalElements.set(res.data.totalElements);
        },
        error: err => this.errorMessage.set(err?.error?.message || 'Failed to load campaigns')
      });
  }

  openCreateModal(): void {
    this.editingId.set(null);
    this.modalError.set('');
    this.form = {
      name: '',
      description: '',
      campaignType: 'EMAIL',
      status: 'DRAFT',
      subjectLine: '',
      contentBody: '',
      startLocal: '',
      endLocal: '',
      budgetAmount: 0,
      actualCost: 0,
      expectedRevenue: 0
    };
    this.showCampaignModal.set(true);
  }

  openEditModal(c: CampaignResponse): void {
    this.editingId.set(c.id);
    this.modalError.set('');
    this.form = {
      name: c.name,
      description: c.description || '',
      campaignType: c.campaignType,
      status: c.status,
      subjectLine: c.subjectLine || '',
      contentBody: c.contentBody || '',
      startLocal: c.startDate ? this.toLocalInputValue(c.startDate) : '',
      endLocal: c.endDate ? this.toLocalInputValue(c.endDate) : '',
      budgetAmount: c.budgetAmount,
      actualCost: c.actualCost,
      expectedRevenue: c.expectedRevenue
    };
    this.showCampaignModal.set(true);
  }

  saveCampaign(): void {
    this.modalError.set('');
    if (!this.form.name.trim()) {
      this.modalError.set('Campaign name is required.');
      return;
    }

    const startIso = this.form.startLocal ? new Date(this.form.startLocal).toISOString() : null;
    const endIso = this.form.endLocal ? new Date(this.form.endLocal).toISOString() : null;
    if (startIso && endIso && endIso < startIso) {
      this.modalError.set('End date cannot be before start date.');
      return;
    }

    this.saving.set(true);
    const id = this.editingId();

    const req$ = id
      ? this.campaignService.updateCampaign(id, {
          name: this.form.name.trim(),
          description: this.form.description || undefined,
          campaignType: this.form.campaignType,
          status: this.form.status,
          subjectLine: this.form.subjectLine || undefined,
          contentBody: this.form.contentBody || undefined,
          startDate: startIso,
          endDate: endIso,
          budgetAmount: this.form.budgetAmount || 0,
          actualCost: this.form.actualCost || 0,
          expectedRevenue: this.form.expectedRevenue || 0
        } as UpdateCampaignRequest)
      : this.campaignService.createCampaign({
          name: this.form.name.trim(),
          description: this.form.description || undefined,
          campaignType: this.form.campaignType,
          subjectLine: this.form.subjectLine || undefined,
          contentBody: this.form.contentBody || undefined,
          startDate: startIso,
          endDate: endIso,
          budgetAmount: this.form.budgetAmount || 0,
          actualCost: this.form.actualCost || 0,
          expectedRevenue: this.form.expectedRevenue || 0
        } as CreateCampaignRequest);

    req$.pipe(finalize(() => this.saving.set(false))).subscribe({
      next: () => {
        this.showCampaignModal.set(false);
        this.successMessage.set(id ? 'Campaign updated.' : 'Campaign created.');
        this.refreshAll();
      },
      error: err => this.modalError.set(err?.error?.message || 'Failed to save campaign.')
    });
  }

  launchCampaign(c: CampaignResponse): void {
    this.campaignService.launchCampaign(c.id).subscribe({
      next: () => {
        this.successMessage.set(`Launched "${c.name}" and dispatched targeted audience.`);
        this.refreshAll();
      },
      error: err => this.errorMessage.set(err?.error?.message || 'Failed to launch campaign')
    });
  }

  quickStatus(c: CampaignResponse, status: CampaignStatus): void {
    this.campaignService.updateStatus(c.id, status).subscribe({
      next: () => {
        this.successMessage.set(`Campaign marked ${this.formatLabel(status)}.`);
        this.refreshAll();
      },
      error: err => this.errorMessage.set(err?.error?.message || 'Failed to update status')
    });
  }

  deleteCampaign(c: CampaignResponse): void {
    if (!confirm(`Delete campaign "${c.name}"?`)) return;
    this.campaignService.deleteCampaign(c.id).subscribe({
      next: () => {
        this.successMessage.set('Campaign deleted.');
        this.refreshAll();
      },
      error: err => this.errorMessage.set(err?.error?.message || 'Failed to delete campaign')
    });
  }

  openAudienceModal(c: CampaignResponse): void {
    this.selectedCampaign.set(c);
    this.audienceError.set('');
    this.selectedContactToAdd = null;
    this.externalEmailInput = '';
    this.showAudienceModal.set(true);
    this.loadMembers(c.id);
  }

  loadMembers(campaignId: number): void {
    this.loadingMembers.set(true);
    this.campaignService
      .getMembers(campaignId, 0, 50)
      .pipe(finalize(() => this.loadingMembers.set(false)))
      .subscribe({
        next: res => this.members.set(res.data.content || []),
        error: err => this.audienceError.set(err?.error?.message || 'Failed to load members')
      });
  }

  addContactMember(): void {
    const campaign = this.selectedCampaign();
    if (!campaign || !this.selectedContactToAdd) return;
    this.audienceError.set('');
    this.campaignService.addMembers(campaign.id, { contactIds: [this.selectedContactToAdd] }).subscribe({
      next: () => {
        this.selectedContactToAdd = null;
        this.loadMembers(campaign.id);
        this.refreshAll();
      },
      error: err => this.audienceError.set(err?.error?.message || 'Failed to add contact')
    });
  }

  addExternalMember(): void {
    const campaign = this.selectedCampaign();
    const email = this.externalEmailInput.trim();
    if (!campaign || !email) return;
    this.audienceError.set('');

    this.campaignService
      .addMembers(campaign.id, {
        externalRecipients: [{ recipientEmail: email, recipientName: email.split('@')[0] }]
      })
      .subscribe({
        next: () => {
          this.externalEmailInput = '';
          this.loadMembers(campaign.id);
          this.refreshAll();
        },
        error: err => this.audienceError.set(err?.error?.message || 'Failed to add external recipient')
      });
  }

  onMemberStatusChange(memberId: number, status: CampaignMemberStatus): void {
    const campaign = this.selectedCampaign();
    if (!campaign) return;
    this.campaignService.updateMemberStatus(campaign.id, memberId, status).subscribe({
      next: () => {
        this.loadMembers(campaign.id);
        this.refreshAll();
      },
      error: err => this.audienceError.set(err?.error?.message || 'Failed to update member status')
    });
  }

  removeMember(memberId: number): void {
    const campaign = this.selectedCampaign();
    if (!campaign) return;
    this.campaignService.removeMember(campaign.id, memberId).subscribe({
      next: () => {
        this.loadMembers(campaign.id);
        this.refreshAll();
      },
      error: err => this.audienceError.set(err?.error?.message || 'Failed to remove member')
    });
  }

  refreshAll(): void {
    this.loadSummary();
    this.loadCampaigns(this.currentPage());
  }

  getStatusBadgeClass(status: CampaignStatus): string {
    switch (status) {
      case 'ACTIVE':
        return 'bg-emerald-50 text-emerald-700 border border-emerald-200';
      case 'COMPLETED':
        return 'bg-teal-50 text-teal-700 border border-teal-200';
      case 'SCHEDULED':
        return 'bg-blue-50 text-blue-700 border border-blue-200';
      case 'PAUSED':
        return 'bg-amber-50 text-amber-700 border border-amber-200';
      case 'CANCELLED':
        return 'bg-rose-50 text-rose-700 border border-rose-200';
      default:
        return 'bg-slate-100 text-slate-700 border border-slate-200';
    }
  }

  private toLocalInputValue(iso: string): string {
    const d = new Date(iso);
    const pad = (n: number) => String(n).padStart(2, '0');
    return `${d.getFullYear()}-${pad(d.getMonth() + 1)}-${pad(d.getDate())}T${pad(d.getHours())}:${pad(d.getMinutes())}`;
  }
}
