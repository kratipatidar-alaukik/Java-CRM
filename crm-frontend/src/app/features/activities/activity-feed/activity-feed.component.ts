import { Component, OnInit, inject, signal, ChangeDetectionStrategy } from '@angular/core';
import { CommonModule } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { finalize } from 'rxjs';
import { ActivityService } from '../../../core/services/activity.service';
import { ContactService } from '../../../core/services/contact.service';
import { UserContextService } from '../../../core/services/user-context.service';
import { ContactResponse } from '../../../core/models/contact.model';
import {
  ActivityDirection,
  ActivityResponse,
  ActivitySummaryResponse,
  ActivityType,
  CreateActivityRequest,
  TimelineItemResponse,
  UpdateActivityRequest
} from '../../../core/models/activity.model';

@Component({
  changeDetection: ChangeDetectionStrategy.Eager,
  selector: 'app-activity-feed',
  standalone: true,
  imports: [CommonModule, FormsModule],
  template: `
    <div class="space-y-6 max-w-[1400px] mx-auto text-slate-900">

      <!-- HEADER -->
      <div class="flex flex-wrap items-end justify-between gap-4">
        <div>
          <p class="text-sm font-medium text-blue-700">Engagement</p>
          <h2 class="mt-1 text-2xl font-semibold tracking-tight text-slate-950">Activity Log &amp; Unified Timeline</h2>
          <p class="mt-1 text-sm text-slate-500">
            Record calls, emails, and notes, and review a chronological feed across contacts, tasks, and meetings.
          </p>
        </div>

        <div class="flex items-center gap-3">
          <div class="inline-flex rounded-xl bg-slate-100 border border-slate-200 p-1">
            <button
              (click)="switchTab('LOG')"
              [ngClass]="activeTab() === 'LOG' ? 'bg-white text-blue-700 shadow-xs' : 'text-slate-600 hover:text-slate-900'"
              class="px-3.5 py-1.5 rounded-lg text-xs font-semibold transition">
              Activity Log
            </button>
            <button
              (click)="switchTab('TIMELINE')"
              [ngClass]="activeTab() === 'TIMELINE' ? 'bg-white text-blue-700 shadow-xs' : 'text-slate-600 hover:text-slate-900'"
              class="px-3.5 py-1.5 rounded-lg text-xs font-semibold transition">
              Unified Timeline
            </button>
          </div>

          <button
            (click)="openCreateModal()"
            class="inline-flex items-center gap-2 px-4 py-2.5 rounded-xl bg-blue-700 hover:bg-blue-800 text-white text-sm font-semibold shadow-sm transition">
            <span class="material-symbols-outlined text-base">add</span>
            Log Activity
          </button>
        </div>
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
          <p class="text-xs text-slate-500 font-medium">Total Logged</p>
          <p class="text-2xl font-bold text-slate-950 mt-1">{{ summary().totalActivities }}</p>
        </div>
        <div class="bg-white border border-slate-200/80 rounded-2xl p-4 shadow-xs">
          <p class="text-xs text-slate-500 font-medium">Calls</p>
          <p class="text-2xl font-bold text-blue-700 mt-1">{{ summary().callCount }}</p>
        </div>
        <div class="bg-white border border-slate-200/80 rounded-2xl p-4 shadow-xs">
          <p class="text-xs text-slate-500 font-medium">Emails</p>
          <p class="text-2xl font-bold text-sky-700 mt-1">{{ summary().emailCount }}</p>
        </div>
        <div class="bg-white border border-slate-200/80 rounded-2xl p-4 shadow-xs">
          <p class="text-xs text-slate-500 font-medium">Meetings</p>
          <p class="text-2xl font-bold text-emerald-700 mt-1">{{ summary().meetingCount }}</p>
        </div>
        <div class="bg-white border border-slate-200/80 rounded-2xl p-4 shadow-xs">
          <p class="text-xs text-slate-500 font-medium">Notes</p>
          <p class="text-2xl font-bold text-slate-800 mt-1">{{ summary().noteCount }}</p>
        </div>
        <div class="bg-white border border-slate-200/80 rounded-2xl p-4 shadow-xs">
          <p class="text-xs text-slate-500 font-medium">Pinned</p>
          <p class="text-2xl font-bold text-amber-600 mt-1">{{ summary().pinnedCount }}</p>
        </div>
      </div>

      <!-- TAB 1: ACTIVITY LOG -->
      @if (activeTab() === 'LOG') {
        <div class="space-y-4">
          <div class="bg-white border border-slate-200/80 rounded-2xl p-4 shadow-xs flex flex-wrap items-center gap-3">
            <div class="relative flex-1 min-w-[220px]">
              <span class="material-symbols-outlined absolute left-3 top-1/2 -translate-y-1/2 text-slate-400 text-lg">search</span>
              <input
                type="text"
                [ngModel]="searchQuery()"
                (ngModelChange)="searchQuery.set($event)"
                (keyup.enter)="loadActivities(0)"
                placeholder="Search subject, notes, or outcome..."
                class="w-full bg-white border border-slate-200 rounded-xl pl-10 pr-3 py-2 text-xs text-slate-800 placeholder-slate-400 focus:outline-none focus:border-blue-500 focus:ring-2 focus:ring-blue-100" />
            </div>

            <select
              [ngModel]="typeFilter()"
              (ngModelChange)="typeFilter.set($event); loadActivities(0)"
              class="bg-white border border-slate-200 rounded-xl px-3 py-2 text-xs text-slate-700">
              <option value="">All Types</option>
              @for (tp of activityTypes; track tp) {
                <option [value]="tp">{{ formatLabel(tp) }}</option>
              }
            </select>

            <select
              [ngModel]="contactFilterId()"
              (ngModelChange)="contactFilterId.set($event); loadActivities(0)"
              class="bg-white border border-slate-200 rounded-xl px-3 py-2 text-xs text-slate-700">
              <option [ngValue]="null">All Contacts</option>
              @for (c of contactsList(); track c.id) {
                <option [ngValue]="c.id">{{ c.fullName }}</option>
              }
            </select>

            <label class="flex items-center gap-2 text-xs font-semibold text-amber-700 cursor-pointer px-2">
              <input type="checkbox" [ngModel]="pinnedOnly()" (ngModelChange)="pinnedOnly.set($event); loadActivities(0)" class="accent-amber-600">
              Pinned Only
            </label>

            <button (click)="loadActivities(0)" class="px-4 py-2 rounded-xl bg-slate-100 hover:bg-slate-200 border border-slate-200 text-xs font-semibold text-slate-700 transition">
              Apply
            </button>
          </div>

          @if (loadingLog()) {
            <div class="bg-white border border-slate-200/80 rounded-2xl p-10 text-center text-sm text-slate-500 shadow-xs">
              Loading activities...
            </div>
          } @else if (activities().length === 0) {
            <div class="bg-white border border-slate-200/80 rounded-2xl p-10 text-center text-sm text-slate-500 shadow-xs">
              No logged activities match your filters.
            </div>
          } @else {
            <div class="space-y-3">
              @for (act of activities(); track act.id) {
                <div
                  [ngClass]="act.isPinned ? 'border-amber-300 bg-amber-50/30' : 'border-slate-200/80 bg-white'"
                  class="border rounded-2xl p-5 space-y-3 shadow-xs hover:shadow-sm transition">
                  <div class="flex flex-wrap items-start justify-between gap-3">
                    <div class="space-y-1">
                      <div class="flex flex-wrap items-center gap-2">
                        <span [ngClass]="getTypeBadgeClass(act.activityType)" class="px-2.5 py-0.5 rounded-full text-[11px] font-semibold">
                          {{ formatLabel(act.activityType) }}
                        </span>
                        @if (act.direction) {
                          <span class="px-2 py-0.5 rounded-md bg-slate-100 border border-slate-200 text-slate-600 text-[10px] font-semibold">
                            {{ formatLabel(act.direction) }}
                          </span>
                        }
                        @if (act.isPinned) {
                          <span class="px-2 py-0.5 rounded-md bg-amber-50 text-amber-700 border border-amber-200 text-[10px] font-semibold">
                            Pinned
                          </span>
                        }
                        @if (act.durationMinutes !== null && act.durationMinutes !== undefined) {
                          <span class="text-xs text-slate-500">{{ act.durationMinutes }} min</span>
                        }
                      </div>
                      <h3 class="text-sm font-semibold text-slate-950">{{ act.subject }}</h3>
                    </div>

                    <div class="flex items-center gap-1.5">
                      <button
                        (click)="togglePin(act)"
                        [title]="act.isPinned ? 'Unpin' : 'Pin'"
                        [ngClass]="act.isPinned ? 'text-amber-700 bg-amber-50 border-amber-200' : 'text-slate-500 bg-white border-slate-200 hover:text-slate-800 hover:bg-slate-50'"
                        class="p-1.5 rounded-lg border transition">
                        <span class="material-symbols-outlined text-base">push_pin</span>
                      </button>
                      <button (click)="openEditModal(act)" title="Edit Activity"
                              class="p-1.5 rounded-lg bg-white border border-slate-200 text-slate-600 hover:text-blue-700 hover:bg-slate-50 transition">
                        <span class="material-symbols-outlined text-base">edit</span>
                      </button>
                      <button (click)="deleteActivity(act)" title="Delete Activity"
                              class="p-1.5 rounded-lg bg-rose-50 border border-rose-200 text-rose-600 hover:bg-rose-100 transition">
                        <span class="material-symbols-outlined text-base">delete</span>
                      </button>
                    </div>
                  </div>

                  @if (act.description) {
                    <p class="text-xs text-slate-600 whitespace-pre-line leading-relaxed">{{ act.description }}</p>
                  }

                  <div class="flex flex-wrap items-center justify-between gap-2 pt-2.5 border-t border-slate-100 text-xs text-slate-500">
                    <div class="flex flex-wrap items-center gap-4">
                      <span>Logged by <strong class="text-slate-800">{{ act.performedByName }}</strong></span>
                      @if (act.contactName) {
                        <span>Contact: <strong class="text-blue-700">{{ act.contactName }}</strong></span>
                      }
                      @if (act.outcome) {
                        <span class="text-emerald-700 font-medium">Outcome: {{ act.outcome }}</span>
                      }
                    </div>
                    <span>{{ act.occurredAt | date:'medium' }}</span>
                  </div>

                  <!-- COMMENTS -->
                  <div class="pt-1 space-y-2">
                    <button (click)="toggleComments(act.id)" class="text-xs font-semibold text-blue-700 hover:text-blue-900 flex items-center gap-1">
                      <span class="material-symbols-outlined text-sm">comment</span>
                      {{ (act.comments || []).length }} Comment(s)
                    </button>

                    @if (expandedActivityId() === act.id) {
                      <div class="bg-slate-50 border border-slate-200 rounded-xl p-3.5 space-y-3">
                        @if ((act.comments || []).length === 0) {
                          <p class="text-xs text-slate-500">No comments yet.</p>
                        } @else {
                          <div class="space-y-2">
                            @for (c of act.comments; track c.id) {
                              <div class="flex items-start justify-between gap-2 text-xs border-b border-slate-200 pb-2 last:border-none last:pb-0">
                                <div>
                                  <span class="font-semibold text-slate-800">{{ c.authorName }}</span>
                                  <span class="text-slate-400 ml-2">{{ c.createdAt | date:'short' }}</span>
                                  <p class="text-slate-600 mt-0.5">{{ c.body }}</p>
                                </div>
                                @if (canDeleteComment(c.authorId)) {
                                  <button (click)="deleteComment(act.id, c.id)" class="text-rose-600 hover:text-rose-800 text-[11px] font-medium">Delete</button>
                                }
                              </div>
                            }
                          </div>
                        }

                        <div class="flex gap-2">
                          <input type="text" [(ngModel)]="commentDraft" (keyup.enter)="submitComment(act.id)"
                                 placeholder="Write an internal comment..."
                                 class="flex-1 bg-white border border-slate-300 rounded-xl px-3 py-1.5 text-xs text-slate-900 focus:outline-none focus:border-blue-600" />
                          <button (click)="submitComment(act.id)" class="px-3.5 py-1.5 rounded-xl bg-blue-700 hover:bg-blue-800 text-white text-xs font-semibold">
                            Post
                          </button>
                        </div>
                      </div>
                    }
                  </div>
                </div>
              }
            </div>

            @if (totalPages() > 1) {
              <div class="flex items-center justify-between text-xs text-slate-600 pt-2">
                <span>Page {{ currentPage() + 1 }} of {{ totalPages() }} ({{ totalElements() }} activities)</span>
                <div class="flex items-center gap-2">
                  <button [disabled]="currentPage() === 0" (click)="loadActivities(currentPage() - 1)" class="px-3 py-1.5 rounded-lg bg-white border border-slate-200 disabled:opacity-40 text-slate-700 hover:bg-slate-50">Previous</button>
                  <button [disabled]="currentPage() + 1 >= totalPages()" (click)="loadActivities(currentPage() + 1)" class="px-3 py-1.5 rounded-lg bg-white border border-slate-200 disabled:opacity-40 text-slate-700 hover:bg-slate-50">Next</button>
                </div>
              </div>
            }
          }
        </div>
      }

      <!-- TAB 2: UNIFIED CRM TIMELINE -->
      @if (activeTab() === 'TIMELINE') {
        <div class="bg-white border border-slate-200/80 rounded-2xl p-5 shadow-xs space-y-4">
          <div class="flex flex-wrap items-center justify-between gap-3 pb-3 border-b border-slate-200">
            <div>
              <h3 class="text-sm font-bold text-slate-950">Unified Chronological Timeline</h3>
              <p class="text-xs text-slate-500">Combines Activities, Tasks, Follow-Ups, and Meetings for full customer visibility.</p>
            </div>
            <select [ngModel]="timelineContactId()" (ngModelChange)="timelineContactId.set($event); loadTimeline()"
                    class="bg-white border border-slate-200 rounded-xl px-3 py-2 text-xs text-slate-700">
              <option [ngValue]="null">All Contacts</option>
              @for (c of contactsList(); track c.id) {
                <option [ngValue]="c.id">{{ c.fullName }}</option>
              }
            </select>
          </div>

          @if (loadingTimeline()) {
            <p class="py-10 text-center text-sm text-slate-500">Loading unified timeline...</p>
          } @else if (timelineItems().length === 0) {
            <p class="py-10 text-center text-sm text-slate-500">No timeline items found.</p>
          } @else {
            <div class="space-y-3 border-l-2 border-slate-200 ml-3 pl-5">
              @for (item of timelineItems(); track item.itemKey) {
                <div class="relative p-4 rounded-xl bg-slate-50/70 border border-slate-200 space-y-1.5">
                  <span class="absolute -left-[29px] top-5 w-3 h-3 rounded-full bg-blue-600 border-2 border-white"></span>
                  <div class="flex flex-wrap items-center justify-between gap-2">
                    <div class="flex items-center gap-2">
                      <span [ngClass]="getTimelineSourceClass(item.sourceType)" class="px-2 py-0.5 rounded-full text-[10px] font-semibold">
                        {{ formatLabel(item.sourceType) }} · {{ formatLabel(item.category) }}
                      </span>
                      @if (item.pinned) {
                        <span class="px-2 py-0.5 rounded bg-amber-50 text-amber-700 border border-amber-200 text-[10px] font-semibold">Pinned</span>
                      }
                    </div>
                    <span class="text-xs text-slate-500">{{ item.occurredAt | date:'medium' }}</span>
                  </div>
                  <p class="text-sm font-semibold text-slate-950">{{ item.title }}</p>
                  @if (item.description) {
                    <p class="text-xs text-slate-600">{{ item.description }}</p>
                  }
                  <div class="flex flex-wrap items-center gap-4 text-[11px] text-slate-500 pt-1">
                    <span>Owner: {{ item.actorName || '—' }}</span>
                    @if (item.contactName) {
                      <span>Contact: <strong class="text-blue-700">{{ item.contactName }}</strong></span>
                    }
                    @if (item.statusOrOutcome) {
                      <span>Outcome: <strong class="text-slate-800">{{ formatLabel(item.statusOrOutcome) }}</strong></span>
                    }
                  </div>
                </div>
              }
            </div>
          }
        </div>
      }

      <!-- CREATE / EDIT ACTIVITY MODAL -->
      @if (showModal()) {
        <div class="fixed inset-0 z-50 bg-slate-950/45 backdrop-blur-xs flex items-center justify-center p-4">
          <div class="w-full max-w-xl bg-white border border-slate-200 rounded-2xl shadow-2xl overflow-hidden text-slate-900">
            <div class="px-6 py-4 border-b border-slate-200 flex items-center justify-between">
              <h3 class="text-lg font-semibold text-slate-950">{{ editingId() ? 'Edit Activity' : 'Log CRM Activity' }}</h3>
              <button (click)="showModal.set(false)" class="text-slate-400 hover:text-slate-700">✕</button>
            </div>

            <div class="p-6 space-y-4 text-xs max-h-[75vh] overflow-y-auto">
              @if (modalError()) {
                <div class="p-3 rounded-xl bg-rose-50 border border-rose-200 text-rose-700">
                  {{ modalError() }}
                </div>
              }

              <div class="grid grid-cols-1 md:grid-cols-2 gap-3.5">
                <div>
                  <label class="block text-slate-700 font-medium mb-1">Activity Type *</label>
                  <select [(ngModel)]="form.activityType" class="w-full bg-white border border-slate-300 rounded-xl px-3.5 py-2 text-slate-900 focus:outline-none focus:border-blue-600">
                    @for (tp of activityTypes; track tp) {
                      <option [value]="tp">{{ formatLabel(tp) }}</option>
                    }
                  </select>
                </div>

                <div>
                  <label class="block text-slate-700 font-medium mb-1">Direction</label>
                  <select [(ngModel)]="form.direction" class="w-full bg-white border border-slate-300 rounded-xl px-3.5 py-2 text-slate-900 focus:outline-none focus:border-blue-600">
                    <option [ngValue]="null">Internal / N/A</option>
                    @for (dir of directions; track dir) {
                      <option [value]="dir">{{ formatLabel(dir) }}</option>
                    }
                  </select>
                </div>

                <div class="md:col-span-2">
                  <label class="block text-slate-700 font-medium mb-1">Subject / Summary *</label>
                  <input type="text" [(ngModel)]="form.subject" placeholder="e.g. Follow-up call regarding annual contract"
                         class="w-full bg-white border border-slate-300 rounded-xl px-3.5 py-2 text-slate-900 focus:outline-none focus:border-blue-600 focus:ring-2 focus:ring-blue-100" />
                </div>

                <div>
                  <label class="block text-slate-700 font-medium mb-1">Linked Contact</label>
                  <select [(ngModel)]="form.contactId" class="w-full bg-white border border-slate-300 rounded-xl px-3.5 py-2 text-slate-900 focus:outline-none focus:border-blue-600">
                    <option [ngValue]="null">None</option>
                    @for (c of contactsList(); track c.id) {
                      <option [ngValue]="c.id">{{ c.fullName }} ({{ c.email }})</option>
                    }
                  </select>
                </div>

                <div>
                  <label class="block text-slate-700 font-medium mb-1">Occurred At *</label>
                  <input type="datetime-local" [(ngModel)]="form.occurredLocal" class="w-full bg-white border border-slate-300 rounded-xl px-3.5 py-2 text-slate-900 focus:outline-none focus:border-blue-600" />
                </div>

                <div>
                  <label class="block text-slate-700 font-medium mb-1">Outcome</label>
                  <input type="text" [(ngModel)]="form.outcome" placeholder="e.g. Connected - Next step agreed"
                         class="w-full bg-white border border-slate-300 rounded-xl px-3.5 py-2 text-slate-900 focus:outline-none focus:border-blue-600" />
                </div>

                <div>
                  <label class="block text-slate-700 font-medium mb-1">Duration (minutes)</label>
                  <input type="number" [(ngModel)]="form.durationMinutes" min="0" max="1440"
                         class="w-full bg-white border border-slate-300 rounded-xl px-3.5 py-2 text-slate-900 focus:outline-none focus:border-blue-600" />
                </div>

                <div class="md:col-span-2">
                  <label class="block text-slate-700 font-medium mb-1">Detailed Notes</label>
                  <textarea rows="3" [(ngModel)]="form.description" placeholder="Capture call notes, client feedback, or summary..."
                            class="w-full bg-white border border-slate-300 rounded-xl px-3.5 py-2 text-slate-900 focus:outline-none focus:border-blue-600"></textarea>
                </div>

                <label class="md:col-span-2 flex items-center gap-2 text-slate-700 cursor-pointer pt-1">
                  <input type="checkbox" [(ngModel)]="form.isPinned" class="accent-amber-600">
                  <span>Pin this activity to the top of timelines</span>
                </label>
              </div>
            </div>

            <div class="px-6 py-4 border-t border-slate-200 flex items-center justify-end gap-3">
              <button type="button" (click)="showModal.set(false)" class="px-4 py-2 rounded-xl bg-white border border-slate-200 hover:bg-slate-50 text-xs font-semibold text-slate-600">
                Cancel
              </button>
              <button type="button" [disabled]="saving()" (click)="saveActivity()"
                      class="px-5 py-2 rounded-xl bg-blue-700 hover:bg-blue-800 disabled:opacity-50 text-xs font-semibold text-white">
                {{ saving() ? 'Saving...' : (editingId() ? 'Save Changes' : 'Log Activity') }}
              </button>
            </div>
          </div>
        </div>
      }
    </div>
  `
})
export class ActivityFeedComponent implements OnInit {
  private readonly activityService = inject(ActivityService);
  private readonly contactService = inject(ContactService);
  readonly userContext = inject(UserContextService);

  readonly activityTypes: ActivityType[] = [
    'CALL', 'EMAIL', 'MEETING', 'NOTE', 'WHATSAPP', 'SMS', 'FOLLOW_UP', 'TASK', 'DEAL_STAGE_CHANGE', 'SYSTEM'
  ];
  readonly directions: ActivityDirection[] = ['OUTBOUND', 'INBOUND', 'INTERNAL'];

  readonly activeTab = signal<'LOG' | 'TIMELINE'>('LOG');
  readonly errorMessage = signal<string>('');
  readonly successMessage = signal<string>('');
  readonly modalError = signal<string>('');

  readonly summary = signal<ActivitySummaryResponse>({
    totalActivities: 0,
    callCount: 0,
    emailCount: 0,
    meetingCount: 0,
    noteCount: 0,
    pinnedCount: 0
  });

  readonly activities = signal<ActivityResponse[]>([]);
  readonly loadingLog = signal<boolean>(false);
  readonly searchQuery = signal<string>('');
  readonly typeFilter = signal<ActivityType | ''>('');
  readonly contactFilterId = signal<number | null>(null);
  readonly pinnedOnly = signal<boolean>(false);
  readonly currentPage = signal<number>(0);
  readonly totalPages = signal<number>(0);
  readonly totalElements = signal<number>(0);

  readonly timelineItems = signal<TimelineItemResponse[]>([]);
  readonly loadingTimeline = signal<boolean>(false);
  readonly timelineContactId = signal<number | null>(null);

  readonly contactsList = signal<ContactResponse[]>([]);
  readonly expandedActivityId = signal<number | null>(null);
  commentDraft = '';

  readonly showModal = signal<boolean>(false);
  readonly editingId = signal<number | null>(null);
  readonly saving = signal<boolean>(false);

  form = {
    activityType: 'CALL' as ActivityType,
    direction: 'OUTBOUND' as ActivityDirection | null,
    subject: '',
    description: '',
    outcome: '',
    durationMinutes: null as number | null,
    occurredLocal: '',
    isPinned: false,
    contactId: null as number | null
  };

  ngOnInit(): void {
    this.loadSummary();
    this.loadActivities(0);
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

  switchTab(tab: 'LOG' | 'TIMELINE'): void {
    this.activeTab.set(tab);
    if (tab === 'TIMELINE') {
      this.loadTimeline();
    } else {
      this.loadActivities(this.currentPage());
    }
  }

  loadSummary(): void {
    this.activityService.getSummary().subscribe({
      next: res => {
        if (res.data) this.summary.set(res.data);
      }
    });
  }

  loadActivities(page: number = 0): void {
    this.loadingLog.set(true);
    this.activityService
      .getActivities(page, 20, this.searchQuery(), this.typeFilter(), this.contactFilterId(), this.pinnedOnly())
      .pipe(finalize(() => this.loadingLog.set(false)))
      .subscribe({
        next: res => {
          this.activities.set(res.data.content || []);
          this.currentPage.set(res.data.pageNumber);
          this.totalPages.set(res.data.totalPages);
          this.totalElements.set(res.data.totalElements);
        },
        error: err => this.errorMessage.set(err?.error?.message || 'Failed to load activities')
      });
  }

  loadTimeline(): void {
    this.loadingTimeline.set(true);
    this.activityService
      .getUnifiedTimeline(this.timelineContactId(), null, null, 50)
      .pipe(finalize(() => this.loadingTimeline.set(false)))
      .subscribe({
        next: res => this.timelineItems.set(res.data || []),
        error: err => this.errorMessage.set(err?.error?.message || 'Failed to load unified timeline')
      });
  }

  openCreateModal(): void {
    this.editingId.set(null);
    this.modalError.set('');
    this.form = {
      activityType: 'CALL',
      direction: 'OUTBOUND',
      subject: '',
      description: '',
      outcome: '',
      durationMinutes: null,
      occurredLocal: this.toLocalInputValue(new Date().toISOString()),
      isPinned: false,
      contactId: null
    };
    this.showModal.set(true);
  }

  openEditModal(act: ActivityResponse): void {
    this.editingId.set(act.id);
    this.modalError.set('');
    this.form = {
      activityType: act.activityType,
      direction: act.direction ?? null,
      subject: act.subject,
      description: act.description || '',
      outcome: act.outcome || '',
      durationMinutes: act.durationMinutes ?? null,
      occurredLocal: this.toLocalInputValue(act.occurredAt),
      isPinned: act.isPinned,
      contactId: act.contactId ?? null
    };
    this.showModal.set(true);
  }

  saveActivity(): void {
    this.modalError.set('');
    if (!this.form.subject.trim() || !this.form.occurredLocal) {
      this.modalError.set('Subject and timestamp are required.');
      return;
    }

    const occurredIso = new Date(this.form.occurredLocal).toISOString();
    this.saving.set(true);
    const id = this.editingId();

    const req$ = id
      ? this.activityService.updateActivity(id, {
          activityType: this.form.activityType,
          direction: this.form.direction,
          subject: this.form.subject.trim(),
          description: this.form.description || undefined,
          outcome: this.form.outcome || undefined,
          durationMinutes: this.form.durationMinutes,
          occurredAt: occurredIso,
          isPinned: this.form.isPinned,
          contactId: this.form.contactId
        } as UpdateActivityRequest)
      : this.activityService.createActivity({
          activityType: this.form.activityType,
          direction: this.form.direction,
          subject: this.form.subject.trim(),
          description: this.form.description || undefined,
          outcome: this.form.outcome || undefined,
          durationMinutes: this.form.durationMinutes,
          occurredAt: occurredIso,
          isPinned: this.form.isPinned,
          contactId: this.form.contactId
        } as CreateActivityRequest);

    req$.pipe(finalize(() => this.saving.set(false))).subscribe({
      next: () => {
        this.showModal.set(false);
        this.successMessage.set(id ? 'Activity updated.' : 'Activity logged.');
        this.refreshAll();
      },
      error: err => this.modalError.set(err?.error?.message || 'Failed to save activity.')
    });
  }

  togglePin(act: ActivityResponse): void {
    this.activityService.togglePin(act.id).subscribe({
      next: () => {
        this.successMessage.set(act.isPinned ? 'Activity unpinned.' : 'Activity pinned.');
        this.refreshAll();
      },
      error: err => this.errorMessage.set(err?.error?.message || 'Failed to update pin state')
    });
  }

  toggleComments(activityId: number): void {
    this.commentDraft = '';
    this.expandedActivityId.set(this.expandedActivityId() === activityId ? null : activityId);
  }

  submitComment(activityId: number): void {
    const body = this.commentDraft.trim();
    if (!body) return;
    this.activityService.addComment(activityId, { body }).subscribe({
      next: () => {
        this.commentDraft = '';
        this.loadActivities(this.currentPage());
      },
      error: err => this.errorMessage.set(err?.error?.message || 'Failed to add comment')
    });
  }

  canDeleteComment(authorId: number): boolean {
    const me = this.userContext.currentUser()?.id;
    return this.userContext.isSuperAdmin() || this.userContext.isAdmin() || me === authorId;
  }

  deleteComment(activityId: number, commentId: number): void {
    this.activityService.deleteComment(activityId, commentId).subscribe({
      next: () => this.loadActivities(this.currentPage()),
      error: err => this.errorMessage.set(err?.error?.message || 'Failed to delete comment')
    });
  }

  deleteActivity(act: ActivityResponse): void {
    if (!confirm(`Delete activity "${act.subject}"?`)) return;
    this.activityService.deleteActivity(act.id).subscribe({
      next: () => {
        this.successMessage.set('Activity deleted.');
        this.refreshAll();
      },
      error: err => this.errorMessage.set(err?.error?.message || 'Failed to delete activity')
    });
  }

  refreshAll(): void {
    this.loadSummary();
    this.loadActivities(this.currentPage());
    if (this.activeTab() === 'TIMELINE') {
      this.loadTimeline();
    }
  }

  getTypeBadgeClass(type: ActivityType): string {
    switch (type) {
      case 'CALL':
        return 'bg-blue-50 text-blue-700 border border-blue-200';
      case 'EMAIL':
        return 'bg-sky-50 text-sky-700 border border-sky-200';
      case 'MEETING':
        return 'bg-emerald-50 text-emerald-700 border border-emerald-200';
      case 'WHATSAPP':
      case 'SMS':
        return 'bg-teal-50 text-teal-700 border border-teal-200';
      default:
        return 'bg-slate-100 text-slate-700 border border-slate-200';
    }
  }

  getTimelineSourceClass(sourceType: string): string {
    switch (sourceType) {
      case 'TASK':
        return 'bg-amber-50 text-amber-700 border border-amber-200';
      case 'FOLLOW_UP':
        return 'bg-emerald-50 text-emerald-700 border border-emerald-200';
      case 'MEETING':
        return 'bg-sky-50 text-sky-700 border border-sky-200';
      default:
        return 'bg-blue-50 text-blue-700 border border-blue-200';
    }
  }

  private toLocalInputValue(iso: string): string {
    const d = new Date(iso);
    const pad = (n: number) => String(n).padStart(2, '0');
    return `${d.getFullYear()}-${pad(d.getMonth() + 1)}-${pad(d.getDate())}T${pad(d.getHours())}:${pad(d.getMinutes())}`;
  }
}
