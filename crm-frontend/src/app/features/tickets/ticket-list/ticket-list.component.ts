import { Component, OnInit, inject, signal, ChangeDetectionStrategy } from '@angular/core';
import { CommonModule } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { ActivatedRoute } from '@angular/router';
import { TicketService } from '../../../core/services/ticket.service';
import { ContactService } from '../../../core/services/contact.service';
import { UserService } from '../../../core/services/user.service';
import { UserContextService } from '../../../core/services/user-context.service';
import { ContactResponse } from '../../../core/models/contact.model';
import { User } from '../../../core/models/user.model';
import {
  CreateTicketRequest,
  TicketCategory,
  TicketPriority,
  TicketResponse,
  TicketSource,
  TicketStatus,
  TicketSummaryResponse,
  UpdateTicketRequest
} from '../../../core/models/ticket.model';

@Component({
  changeDetection: ChangeDetectionStrategy.Eager,
  selector: 'app-ticket-list',
  standalone: true,
  imports: [CommonModule, FormsModule],
  template: `
    <div class="space-y-6 max-w-[1400px] mx-auto text-slate-900">

      <!-- HEADER -->
      <div class="flex flex-col md:flex-row md:items-end md:justify-between gap-4">
        <div>
          <p class="text-sm font-medium text-blue-700">Service</p>
          <h1 class="mt-1 text-2xl font-semibold tracking-tight text-slate-950">Customer Support &amp; Tickets</h1>
          <p class="text-sm text-slate-500 mt-1">
            Triage support requests, track SLA targets, assign agents, and manage customer &amp; internal replies.
          </p>
        </div>

        <button
          (click)="openCreateModal()"
          class="inline-flex items-center gap-2 px-4 py-2.5 rounded-xl bg-blue-700 hover:bg-blue-800 text-white text-sm font-semibold shadow-sm transition">
          <span class="material-symbols-outlined text-lg">add</span>
          New Ticket
        </button>
      </div>

      <!-- ALERTS -->
      @if (errorMessage()) {
        <div class="p-3.5 rounded-xl bg-rose-50 border border-rose-200 text-rose-700 text-sm flex items-center justify-between">
          <span>{{ errorMessage() }}</span>
          <button (click)="errorMessage.set('')" class="text-rose-600 hover:text-rose-900 text-xs font-semibold">Dismiss</button>
        </div>
      }
      @if (successMessage()) {
        <div class="p-3.5 rounded-xl bg-emerald-50 border border-emerald-200 text-emerald-800 text-sm flex items-center justify-between">
          <span>{{ successMessage() }}</span>
          <button (click)="successMessage.set('')" class="text-emerald-700 hover:text-emerald-950 text-xs font-semibold">Dismiss</button>
        </div>
      }

      <!-- KPI SUMMARY CARDS -->
      <div class="grid grid-cols-2 lg:grid-cols-5 gap-4">
        <div class="bg-white border border-slate-200/80 rounded-2xl p-4 shadow-xs">
          <p class="text-xs text-slate-500 font-medium">Total Tickets</p>
          <p class="text-2xl font-bold text-slate-950 mt-1">{{ summary().totalTickets }}</p>
        </div>
        <div class="bg-white border border-slate-200/80 rounded-2xl p-4 shadow-xs">
          <p class="text-xs text-slate-500 font-medium">Open / Reopened</p>
          <p class="text-2xl font-bold text-blue-700 mt-1">{{ summary().openTickets }}</p>
        </div>
        <div class="bg-white border border-slate-200/80 rounded-2xl p-4 shadow-xs">
          <p class="text-xs text-slate-500 font-medium">In Progress</p>
          <p class="text-2xl font-bold text-amber-700 mt-1">{{ summary().inProgressTickets }}</p>
        </div>
        <div class="bg-white border border-slate-200/80 rounded-2xl p-4 shadow-xs">
          <p class="text-xs text-slate-500 font-medium">Resolved / Closed</p>
          <p class="text-2xl font-bold text-emerald-700 mt-1">{{ summary().resolvedTickets }}</p>
        </div>
        <div class="bg-rose-50/70 border border-rose-200 rounded-2xl p-4 shadow-xs">
          <p class="text-xs text-rose-700 font-medium">SLA Breached</p>
          <p class="text-2xl font-bold text-rose-700 mt-1">{{ summary().slaBreachedTickets }}</p>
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
            (keyup.enter)="loadTickets(0)"
            placeholder="Search ticket #, subject, or details..."
            class="w-full bg-white border border-slate-200 rounded-xl pl-10 pr-3 py-2 text-sm text-slate-800 placeholder-slate-400 focus:outline-none focus:border-blue-500 focus:ring-2 focus:ring-blue-100" />
        </div>

        <select [ngModel]="statusFilter()" (ngModelChange)="statusFilter.set($event); loadTickets(0)"
                class="bg-white border border-slate-200 rounded-xl px-3 py-2 text-sm text-slate-700">
          <option value="">All Statuses</option>
          @for (st of statuses; track st) {
            <option [value]="st">{{ st }}</option>
          }
        </select>

        <select [ngModel]="priorityFilter()" (ngModelChange)="priorityFilter.set($event); loadTickets(0)"
                class="bg-white border border-slate-200 rounded-xl px-3 py-2 text-sm text-slate-700">
          <option value="">All Priorities</option>
          @for (pr of priorities; track pr) {
            <option [value]="pr">{{ pr }}</option>
          }
        </select>

        <select [ngModel]="categoryFilter()" (ngModelChange)="categoryFilter.set($event); loadTickets(0)"
                class="bg-white border border-slate-200 rounded-xl px-3 py-2 text-sm text-slate-700">
          <option value="">All Categories</option>
          @for (cat of categories; track cat) {
            <option [value]="cat">{{ cat }}</option>
          }
        </select>

        <label class="flex items-center gap-2 text-xs font-semibold text-rose-700 cursor-pointer px-2">
          <input type="checkbox" [ngModel]="slaBreachedOnly()" (ngModelChange)="slaBreachedOnly.set($event); loadTickets(0)" class="accent-rose-600">
          SLA Breached Only
        </label>

        <button (click)="loadTickets(0)"
                class="px-4 py-2 rounded-xl bg-slate-100 hover:bg-slate-200 border border-slate-200 text-xs font-semibold text-slate-700 transition">
          Apply
        </button>
      </div>

      <!-- TICKETS TABLE -->
      <div class="bg-white border border-slate-200/80 rounded-2xl overflow-hidden shadow-xs">
        <div class="overflow-x-auto">
          <table class="w-full text-left border-collapse">
            <thead>
              <tr class="border-b border-slate-200 text-[11px] font-semibold uppercase tracking-wider text-slate-500 bg-slate-50">
                <th class="py-3.5 px-4">Ticket</th>
                <th class="py-3.5 px-4">Contact &amp; Agent</th>
                <th class="py-3.5 px-4">Priority</th>
                <th class="py-3.5 px-4">Status</th>
                <th class="py-3.5 px-4">SLA Due</th>
                <th class="py-3.5 px-4 text-right">Actions</th>
              </tr>
            </thead>
            <tbody class="divide-y divide-slate-100 text-sm">
              @if (loading()) {
                <tr>
                  <td colspan="6" class="py-10 text-center text-slate-500">Loading support tickets...</td>
                </tr>
              } @else if (tickets().length === 0) {
                <tr>
                  <td colspan="6" class="py-10 text-center text-slate-500">No support tickets match your filters.</td>
                </tr>
              } @else {
                @for (t of tickets(); track t.id) {
                  <tr class="hover:bg-slate-50/80 transition">
                    <td class="py-3.5 px-4">
                      <div class="flex items-center gap-2">
                        <span class="font-mono text-xs text-blue-700 font-semibold">{{ t.ticketNumber }}</span>
                        <span class="px-2 py-0.5 rounded bg-slate-100 border border-slate-200 text-slate-700 text-[10px] font-semibold">{{ t.category }}</span>
                        <span class="text-[10px] text-slate-500">{{ t.source }}</span>
                      </div>
                      <button (click)="openDetailModal(t)" class="font-semibold text-slate-950 hover:text-blue-700 text-left mt-1">
                        {{ t.subject }}
                      </button>
                    </td>

                    <td class="py-3.5 px-4 text-xs">
                      <div class="text-slate-900 font-medium">{{ t.contactName || 'No Contact Linked' }}</div>
                      <div class="text-slate-500">Agent: {{ t.assignedToName || 'Unassigned' }}</div>
                    </td>

                    <td class="py-3.5 px-4">
                      <span [ngClass]="getPriorityBadgeClass(t.priority)" class="px-2.5 py-0.5 rounded-full text-[11px] font-semibold">
                        {{ t.priority }}
                      </span>
                    </td>

                    <td class="py-3.5 px-4">
                      <span [ngClass]="getStatusBadgeClass(t.status)" class="px-2.5 py-0.5 rounded-full text-[11px] font-semibold">
                        {{ t.status }}
                      </span>
                    </td>

                    <td class="py-3.5 px-4 text-xs">
                      @if (t.slaBreached) {
                        <span class="px-2 py-0.5 rounded bg-rose-50 text-rose-700 border border-rose-200 font-semibold text-[11px]">
                          BREACHED
                        </span>
                      } @else if (t.slaDueAt) {
                        <span class="text-slate-700">{{ t.slaDueAt | date:'short' }}</span>
                      } @else {
                        <span class="text-slate-400">—</span>
                      }
                    </td>

                    <td class="py-3.5 px-4 text-right">
                      <div class="inline-flex items-center gap-1.5">
                        <button (click)="openDetailModal(t)" title="Inspect &amp; Reply"
                                class="px-2.5 py-1.5 rounded-lg bg-blue-50 hover:bg-blue-100 border border-blue-200 text-blue-700 text-xs font-semibold">
                          Open ({{ (t.comments || []).length }})
                        </button>
                        <button (click)="openEditModal(t)" title="Edit Ticket"
                                class="p-1.5 rounded-lg bg-white border border-slate-200 hover:bg-slate-50 text-slate-600">
                          <span class="material-symbols-outlined text-base">edit</span>
                        </button>
                        <button (click)="deleteTicket(t)" title="Delete Ticket"
                                class="p-1.5 rounded-lg bg-rose-50 hover:bg-rose-100 border border-rose-200 text-rose-600">
                          <span class="material-symbols-outlined text-base">delete</span>
                        </button>
                      </div>
                    </td>
                  </tr>
                }
              }
            </tbody>
          </table>
        </div>

        @if (totalPages() > 1) {
          <div class="p-4 border-t border-slate-200 bg-slate-50 flex items-center justify-between text-xs text-slate-600">
            <span>Page {{ currentPage() + 1 }} of {{ totalPages() }} ({{ totalElements() }} tickets)</span>
            <div class="flex items-center gap-2">
              <button [disabled]="currentPage() === 0" (click)="loadTickets(currentPage() - 1)"
                      class="px-3 py-1.5 rounded-lg bg-white border border-slate-200 disabled:opacity-40 text-slate-700 hover:bg-slate-100">
                Previous
              </button>
              <button [disabled]="currentPage() + 1 >= totalPages()" (click)="loadTickets(currentPage() + 1)"
                      class="px-3 py-1.5 rounded-lg bg-white border border-slate-200 disabled:opacity-40 text-slate-700 hover:bg-slate-100">
                Next
              </button>
            </div>
          </div>
        }
      </div>

      <!-- CREATE / EDIT MODAL -->
      @if (showFormModal()) {
        <div class="fixed inset-0 z-50 bg-slate-950/45 backdrop-blur-xs flex items-center justify-center p-4">
          <div class="w-full max-w-2xl bg-white border border-slate-200 rounded-2xl shadow-2xl overflow-hidden text-slate-900">
            <div class="px-6 py-4 border-b border-slate-200 flex items-center justify-between">
              <h3 class="text-lg font-semibold text-slate-950">{{ editingId() ? 'Edit Support Ticket' : 'Create Support Ticket' }}</h3>
              <button (click)="showFormModal.set(false)" class="text-slate-400 hover:text-slate-700">
                <span class="material-symbols-outlined">close</span>
              </button>
            </div>

            <div class="p-6 space-y-4 text-sm max-h-[75vh] overflow-y-auto">
              <div class="grid grid-cols-1 md:grid-cols-2 gap-4">
                <div class="md:col-span-2">
                  <label class="block text-xs font-semibold text-slate-700 mb-1">Subject *</label>
                  <input type="text" [(ngModel)]="form.subject" placeholder="Brief summary of the customer issue"
                         class="w-full bg-white border border-slate-300 rounded-xl px-3.5 py-2 text-slate-900 focus:outline-none focus:border-blue-600 focus:ring-2 focus:ring-blue-100" />
                </div>

                <div>
                  <label class="block text-xs font-semibold text-slate-700 mb-1">Category *</label>
                  <select [(ngModel)]="form.category" class="w-full bg-white border border-slate-300 rounded-xl px-3.5 py-2 text-slate-900">
                    @for (cat of categories; track cat) {
                      <option [value]="cat">{{ cat }}</option>
                    }
                  </select>
                </div>

                <div>
                  <label class="block text-xs font-semibold text-slate-700 mb-1">Priority *</label>
                  <select [(ngModel)]="form.priority" class="w-full bg-white border border-slate-300 rounded-xl px-3.5 py-2 text-slate-900">
                    @for (pr of priorities; track pr) {
                      <option [value]="pr">{{ pr }}</option>
                    }
                  </select>
                </div>

                <div>
                  <label class="block text-xs font-semibold text-slate-700 mb-1">Source Channel *</label>
                  <select [(ngModel)]="form.source" class="w-full bg-white border border-slate-300 rounded-xl px-3.5 py-2 text-slate-900">
                    @for (src of sources; track src) {
                      <option [value]="src">{{ src }}</option>
                    }
                  </select>
                </div>

                @if (editingId()) {
                  <div>
                    <label class="block text-xs font-semibold text-slate-700 mb-1">Status *</label>
                    <select [(ngModel)]="form.status" class="w-full bg-white border border-slate-300 rounded-xl px-3.5 py-2 text-slate-900">
                      @for (st of statuses; track st) {
                        <option [value]="st">{{ st }}</option>
                      }
                    </select>
                  </div>
                } @else {
                  <div>
                    <label class="block text-xs font-semibold text-slate-700 mb-1">Custom SLA Due (optional)</label>
                    <input type="datetime-local" [(ngModel)]="form.slaDueLocal"
                           class="w-full bg-white border border-slate-300 rounded-xl px-3.5 py-2 text-slate-900" />
                  </div>
                }

                <div>
                  <label class="block text-xs font-semibold text-slate-700 mb-1">Customer Contact</label>
                  <select [(ngModel)]="form.contactId" class="w-full bg-white border border-slate-300 rounded-xl px-3.5 py-2 text-slate-900">
                    <option [ngValue]="null">None</option>
                    @for (c of contactsList(); track c.id) {
                      <option [ngValue]="c.id">{{ c.fullName }} ({{ c.email }})</option>
                    }
                  </select>
                </div>

                @if (!userContext.isEmployee()) {
                  <div>
                    <label class="block text-xs font-semibold text-slate-700 mb-1">Assign Agent</label>
                    <select [(ngModel)]="form.assignedToId" class="w-full bg-white border border-slate-300 rounded-xl px-3.5 py-2 text-slate-900">
                      <option [ngValue]="null">Unassigned</option>
                      @for (u of usersList(); track u.id) {
                        <option [ngValue]="u.id">{{ u.firstName }} {{ u.lastName }}</option>
                      }
                    </select>
                  </div>
                }

                <div class="md:col-span-2">
                  <label class="block text-xs font-semibold text-slate-700 mb-1">Description</label>
                  <textarea rows="3" [(ngModel)]="form.description" placeholder="Steps to reproduce, impact, or customer context..."
                            class="w-full bg-white border border-slate-300 rounded-xl px-3.5 py-2 text-slate-900"></textarea>
                </div>

                @if (editingId()) {
                  <div class="md:col-span-2">
                    <label class="block text-xs font-semibold text-slate-700 mb-1">Resolution Notes</label>
                    <textarea rows="2" [(ngModel)]="form.resolutionNotes" placeholder="Root cause and final fix summary..."
                              class="w-full bg-white border border-slate-300 rounded-xl px-3.5 py-2 text-slate-900"></textarea>
                  </div>
                }
              </div>
            </div>

            <div class="px-6 py-4 border-t border-slate-200 flex items-center justify-end gap-3">
              <button type="button" (click)="showFormModal.set(false)"
                      class="px-4 py-2 rounded-xl bg-white border border-slate-200 hover:bg-slate-50 text-xs font-semibold text-slate-600">
                Cancel
              </button>
              <button type="button" [disabled]="saving()" (click)="saveTicket()"
                      class="px-5 py-2 rounded-xl bg-blue-700 hover:bg-blue-800 disabled:opacity-50 text-xs font-semibold text-white">
                {{ saving() ? 'Saving...' : (editingId() ? 'Save Changes' : 'Create Ticket') }}
              </button>
            </div>
          </div>
        </div>
      }

      <!-- TICKET DETAIL & CONVERSATION MODAL -->
      @if (showDetailModal() && selectedTicket()) {
        <div class="fixed inset-0 z-50 bg-slate-950/45 backdrop-blur-xs flex items-center justify-center p-4">
          <div class="w-full max-w-3xl bg-white border border-slate-200 rounded-2xl shadow-2xl overflow-hidden flex flex-col max-h-[90vh] text-slate-900">
            <div class="px-6 py-4 border-b border-slate-200 flex items-center justify-between">
              <div>
                <div class="flex items-center gap-2">
                  <span class="font-mono text-xs font-bold text-blue-700">{{ selectedTicket()!.ticketNumber }}</span>
                  <span [ngClass]="getStatusBadgeClass(selectedTicket()!.status)" class="px-2 py-0.5 rounded-full text-[10px] font-semibold">
                    {{ selectedTicket()!.status }}
                  </span>
                  @if (selectedTicket()!.slaBreached) {
                    <span class="px-2 py-0.5 rounded bg-rose-50 text-rose-700 border border-rose-200 text-[10px] font-semibold">SLA BREACHED</span>
                  }
                </div>
                <h3 class="text-lg font-bold text-slate-950 mt-1">{{ selectedTicket()!.subject }}</h3>
              </div>
              <button (click)="showDetailModal.set(false)" class="text-slate-400 hover:text-slate-700">
                <span class="material-symbols-outlined">close</span>
              </button>
            </div>

            <div class="p-6 space-y-5 overflow-y-auto text-sm">
              @if (selectedTicket()!.description) {
                <div class="p-4 rounded-xl bg-slate-50 border border-slate-200 text-slate-700 whitespace-pre-line">
                  {{ selectedTicket()!.description }}
                </div>
              }

              <!-- QUICK WORKFLOW CONTROLS -->
              <div class="grid grid-cols-1 md:grid-cols-2 gap-3 bg-slate-50 border border-slate-200 rounded-xl p-4">
                <div>
                  <label class="block text-[11px] uppercase text-slate-500 font-semibold mb-1">Update Status</label>
                  <div class="flex gap-2">
                    <select [(ngModel)]="detailStatusDraft" class="flex-1 bg-white border border-slate-300 rounded-lg px-3 py-1.5 text-xs text-slate-900">
                      @for (st of statuses; track st) {
                        <option [value]="st">{{ st }}</option>
                      }
                    </select>
                    <button (click)="applyDetailStatus()" class="px-3 py-1.5 rounded-lg bg-blue-700 hover:bg-blue-800 text-xs font-semibold text-white">
                      Update
                    </button>
                  </div>
                </div>

                @if (!userContext.isEmployee()) {
                  <div>
                    <label class="block text-[11px] uppercase text-slate-500 font-semibold mb-1">Assign Agent</label>
                    <div class="flex gap-2">
                      <select [(ngModel)]="detailAssigneeDraft" class="flex-1 bg-white border border-slate-300 rounded-lg px-3 py-1.5 text-xs text-slate-900">
                        <option [ngValue]="null">Select agent...</option>
                        @for (u of usersList(); track u.id) {
                          <option [ngValue]="u.id">{{ u.firstName }} {{ u.lastName }}</option>
                        }
                      </select>
                      <button (click)="applyDetailAssign()" [disabled]="!detailAssigneeDraft"
                              class="px-3 py-1.5 rounded-lg bg-slate-200 hover:bg-slate-300 disabled:opacity-40 text-xs font-semibold text-slate-800">
                        Assign
                      </button>
                    </div>
                  </div>
                }
              </div>

              <!-- COMMENTS THREAD -->
              <div class="space-y-3">
                <h4 class="text-xs font-semibold uppercase tracking-wider text-slate-500">
                  Replies &amp; Internal Notes ({{ (selectedTicket()!.comments || []).length }})
                </h4>

                @if ((selectedTicket()!.comments || []).length === 0) {
                  <p class="text-xs text-slate-500">No replies yet. Post a public reply or an internal note below.</p>
                } @else {
                  <div class="space-y-2.5">
                    @for (c of selectedTicket()!.comments; track c.id) {
                      <div
                        [ngClass]="c.isInternal ? 'bg-amber-50 border-amber-200' : 'bg-slate-50 border-slate-200'"
                        class="p-3.5 rounded-xl border space-y-1">
                        <div class="flex items-center justify-between text-xs">
                          <div class="flex items-center gap-2">
                            <span class="font-semibold text-slate-950">{{ c.authorName }}</span>
                            @if (c.isInternal) {
                              <span class="px-2 py-0.5 rounded bg-amber-100 text-amber-800 border border-amber-200 text-[10px] font-semibold">INTERNAL NOTE</span>
                            } @else {
                              <span class="px-2 py-0.5 rounded bg-blue-50 text-blue-700 border border-blue-200 text-[10px] font-semibold">PUBLIC REPLY</span>
                            }
                          </div>
                          <span class="text-slate-500">{{ c.createdAt | date:'short' }}</span>
                        </div>
                        <p class="text-sm text-slate-700 whitespace-pre-line">{{ c.body }}</p>
                      </div>
                    }
                  </div>
                }

                <!-- ADD REPLY FORM -->
                <div class="bg-slate-50 border border-slate-200 rounded-xl p-3.5 space-y-3">
                  <textarea rows="2" [(ngModel)]="commentBody" placeholder="Write a response or internal agent note..."
                            class="w-full bg-white border border-slate-300 rounded-lg px-3 py-2 text-xs text-slate-900 focus:outline-none focus:border-blue-600"></textarea>
                  <div class="flex items-center justify-between">
                    <label class="flex items-center gap-2 text-xs font-medium text-amber-700 cursor-pointer">
                      <input type="checkbox" [(ngModel)]="commentIsInternal" class="accent-amber-600">
                      Internal Note (hidden from customer SLA first-response)
                    </label>
                    <button (click)="submitReply()" [disabled]="!commentBody.trim()"
                            class="px-4 py-1.5 rounded-lg bg-blue-700 hover:bg-blue-800 disabled:opacity-40 text-xs font-semibold text-white">
                      Post {{ commentIsInternal ? 'Note' : 'Reply' }}
                    </button>
                  </div>
                </div>
              </div>
            </div>
          </div>
        </div>
      }
    </div>
  `
})
export class TicketListComponent implements OnInit {
  private readonly ticketService = inject(TicketService);
  private readonly contactService = inject(ContactService);
  private readonly userService = inject(UserService);
  private readonly route = inject(ActivatedRoute);
  readonly userContext = inject(UserContextService);

  readonly categories: TicketCategory[] = [
    'GENERAL', 'TECHNICAL', 'BUG', 'BILLING', 'ACCOUNT_ACCESS', 'ONBOARDING', 'FEATURE_REQUEST'
  ];
  readonly priorities: TicketPriority[] = ['URGENT', 'HIGH', 'MEDIUM', 'LOW'];
  readonly statuses: TicketStatus[] = [
    'OPEN', 'IN_PROGRESS', 'WAITING_ON_CUSTOMER', 'RESOLVED', 'CLOSED', 'REOPENED'
  ];
  readonly sources: TicketSource[] = ['PORTAL', 'EMAIL', 'PHONE', 'WHATSAPP', 'CHAT'];

  readonly errorMessage = signal<string>('');
  readonly successMessage = signal<string>('');
  readonly loading = signal<boolean>(false);

  readonly summary = signal<TicketSummaryResponse>({
    totalTickets: 0,
    openTickets: 0,
    inProgressTickets: 0,
    resolvedTickets: 0,
    slaBreachedTickets: 0
  });

  readonly tickets = signal<TicketResponse[]>([]);
  readonly searchQuery = signal<string>('');
  readonly statusFilter = signal<TicketStatus | ''>('');
  readonly priorityFilter = signal<TicketPriority | ''>('');
  readonly categoryFilter = signal<TicketCategory | ''>('');
  readonly slaBreachedOnly = signal<boolean>(false);
  readonly currentPage = signal<number>(0);
  readonly totalPages = signal<number>(0);
  readonly totalElements = signal<number>(0);

  readonly contactsList = signal<ContactResponse[]>([]);
  readonly usersList = signal<User[]>([]);

  readonly showFormModal = signal<boolean>(false);
  readonly editingId = signal<number | null>(null);
  readonly saving = signal<boolean>(false);

  readonly showDetailModal = signal<boolean>(false);
  readonly selectedTicket = signal<TicketResponse | null>(null);
  detailStatusDraft: TicketStatus = 'OPEN';
  detailAssigneeDraft: number | null = null;
  commentBody = '';
  commentIsInternal = false;

  form = {
    subject: '',
    description: '',
    category: 'GENERAL' as TicketCategory,
    priority: 'MEDIUM' as TicketPriority,
    status: 'OPEN' as TicketStatus,
    source: 'PORTAL' as TicketSource,
    slaDueLocal: '',
    resolutionNotes: '',
    contactId: null as number | null,
    assignedToId: null as number | null
  };

  ngOnInit(): void {
    this.loadSummary();
    this.route.queryParamMap.subscribe(params => {
      const q = params.get('search');
      if (q !== null) {
        this.searchQuery.set(q);
      }
      this.loadTickets(0);
    });
    this.contactService.getContacts(0, 100).subscribe({
      next: res => this.contactsList.set(res.data?.content || [])
    });
    if (!this.userContext.isEmployee()) {
      this.userService.getUsers(0, 100, undefined, undefined, undefined, true).subscribe({
        next: res => this.usersList.set(res.data?.content || [])
      });
    }
  }

  loadSummary(): void {
    this.ticketService.getSummary().subscribe({
      next: res => {
        if (res.data) this.summary.set(res.data);
      }
    });
  }

  loadTickets(page: number = 0): void {
    this.loading.set(true);
    this.ticketService
      .getTickets(
        page,
        15,
        this.searchQuery(),
        this.statusFilter(),
        this.priorityFilter(),
        this.categoryFilter(),
        this.slaBreachedOnly()
      )
      .subscribe({
        next: res => {
          this.tickets.set(res.data.content || []);
          this.currentPage.set(res.data.pageNumber);
          this.totalPages.set(res.data.totalPages);
          this.totalElements.set(res.data.totalElements);
          this.loading.set(false);
        },
        error: err => {
          this.errorMessage.set(err?.error?.message || 'Failed to load support tickets');
          this.loading.set(false);
        }
      });
  }

  openCreateModal(): void {
    this.editingId.set(null);
    this.form = {
      subject: '',
      description: '',
      category: 'GENERAL',
      priority: 'MEDIUM',
      status: 'OPEN',
      source: 'PORTAL',
      slaDueLocal: '',
      resolutionNotes: '',
      contactId: null,
      assignedToId: null
    };
    this.showFormModal.set(true);
  }

  openEditModal(t: TicketResponse): void {
    this.editingId.set(t.id);
    this.form = {
      subject: t.subject,
      description: t.description || '',
      category: t.category,
      priority: t.priority,
      status: t.status,
      source: t.source,
      slaDueLocal: t.slaDueAt ? this.toLocalInputValue(t.slaDueAt) : '',
      resolutionNotes: t.resolutionNotes || '',
      contactId: t.contactId ?? null,
      assignedToId: t.assignedToId ?? null
    };
    this.showFormModal.set(true);
  }

  saveTicket(): void {
    if (!this.form.subject.trim()) {
      this.errorMessage.set('Ticket subject is required');
      return;
    }

    const slaIso = this.form.slaDueLocal ? new Date(this.form.slaDueLocal).toISOString() : null;
    this.saving.set(true);
    const id = this.editingId();

    if (id) {
      const payload: UpdateTicketRequest = {
        subject: this.form.subject.trim(),
        description: this.form.description || undefined,
        category: this.form.category,
        priority: this.form.priority,
        status: this.form.status,
        source: this.form.source,
        slaDueAt: slaIso,
        resolutionNotes: this.form.resolutionNotes || undefined,
        contactId: this.form.contactId,
        assignedToId: this.form.assignedToId
      };
      this.ticketService.updateTicket(id, payload).subscribe({
        next: () => {
          this.saving.set(false);
          this.showFormModal.set(false);
          this.successMessage.set('Support ticket updated');
          this.refreshAll();
        },
        error: err => {
          this.saving.set(false);
          this.errorMessage.set(err?.error?.message || 'Failed to update ticket');
        }
      });
    } else {
      const payload: CreateTicketRequest = {
        subject: this.form.subject.trim(),
        description: this.form.description || undefined,
        category: this.form.category,
        priority: this.form.priority,
        source: this.form.source,
        slaDueAt: slaIso,
        contactId: this.form.contactId,
        assignedToId: this.form.assignedToId
      };
      this.ticketService.createTicket(payload).subscribe({
        next: () => {
          this.saving.set(false);
          this.showFormModal.set(false);
          this.successMessage.set('Support ticket created');
          this.refreshAll();
        },
        error: err => {
          this.saving.set(false);
          this.errorMessage.set(err?.error?.message || 'Failed to create ticket');
        }
      });
    }
  }

  openDetailModal(t: TicketResponse): void {
    this.commentBody = '';
    this.commentIsInternal = false;
    this.ticketService.getTicketById(t.id).subscribe({
      next: res => {
        if (res.data) {
          this.selectedTicket.set(res.data);
          this.detailStatusDraft = res.data.status;
          this.detailAssigneeDraft = res.data.assignedToId ?? null;
          this.showDetailModal.set(true);
        }
      },
      error: err => this.errorMessage.set(err?.error?.message || 'Unable to load ticket details')
    });
  }

  applyDetailStatus(): void {
    const t = this.selectedTicket();
    if (!t) return;
    this.ticketService.updateStatus(t.id, this.detailStatusDraft).subscribe({
      next: res => {
        if (res.data) this.selectedTicket.set(res.data);
        this.successMessage.set('Ticket status updated');
        this.refreshAll();
      },
      error: err => this.errorMessage.set(err?.error?.message || 'Failed to update status')
    });
  }

  applyDetailAssign(): void {
    const t = this.selectedTicket();
    if (!t || !this.detailAssigneeDraft) return;
    this.ticketService.assignTicket(t.id, this.detailAssigneeDraft).subscribe({
      next: res => {
        if (res.data) this.selectedTicket.set(res.data);
        this.successMessage.set('Ticket assigned');
        this.refreshAll();
      },
      error: err => this.errorMessage.set(err?.error?.message || 'Failed to assign ticket')
    });
  }

  submitReply(): void {
    const t = this.selectedTicket();
    const body = this.commentBody.trim();
    if (!t || !body) return;

    this.ticketService.addComment(t.id, body, this.commentIsInternal).subscribe({
      next: res => {
        this.commentBody = '';
        if (res.data) this.selectedTicket.set(res.data);
        this.refreshAll();
      },
      error: err => this.errorMessage.set(err?.error?.message || 'Failed to add reply')
    });
  }

  deleteTicket(t: TicketResponse): void {
    if (!confirm(`Delete support ticket ${t.ticketNumber}?`)) return;
    this.ticketService.deleteTicket(t.id).subscribe({
      next: () => {
        this.successMessage.set('Support ticket deleted');
        this.refreshAll();
      },
      error: err => this.errorMessage.set(err?.error?.message || 'Failed to delete ticket')
    });
  }

  refreshAll(): void {
    this.loadSummary();
    this.loadTickets(this.currentPage());
  }

  getPriorityBadgeClass(priority: TicketPriority): string {
    switch (priority) {
      case 'URGENT':
        return 'bg-rose-50 text-rose-700 border border-rose-200';
      case 'HIGH':
        return 'bg-amber-50 text-amber-700 border border-amber-200';
      case 'MEDIUM':
        return 'bg-blue-50 text-blue-700 border border-blue-200';
      default:
        return 'bg-slate-100 text-slate-700 border border-slate-200';
    }
  }

  getStatusBadgeClass(status: TicketStatus): string {
    switch (status) {
      case 'RESOLVED':
      case 'CLOSED':
        return 'bg-emerald-50 text-emerald-700 border border-emerald-200';
      case 'IN_PROGRESS':
      case 'WAITING_ON_CUSTOMER':
        return 'bg-amber-50 text-amber-700 border border-amber-200';
      case 'REOPENED':
        return 'bg-rose-50 text-rose-700 border border-rose-200';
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
