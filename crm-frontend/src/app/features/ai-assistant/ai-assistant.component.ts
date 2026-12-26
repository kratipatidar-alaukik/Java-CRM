import { CommonModule } from '@angular/common';
import { ChangeDetectionStrategy, Component, OnInit, inject } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { MatSnackBar, MatSnackBarModule } from '@angular/material/snack-bar';
import { finalize } from 'rxjs';
import {
  AiChatResponse,
  AiInteractionHistoryResponse,
  AiSummaryResponse,
  EmailDraftResponse,
  FollowUpSuggestionResponse,
  LeadScoreResponse
} from '../../core/models/ai.model';
import { ContactSummaryResponse } from '../../core/models/contact.model';
import { Deal } from '../../core/models/deal.model';
import { Lead } from '../../core/models/lead.model';
import { MeetingResponse } from '../../core/models/meeting.model';
import { TicketResponse } from '../../core/models/ticket.model';
import { AiService } from '../../core/services/ai.service';
import { ContactService } from '../../core/services/contact.service';
import { DealService } from '../../core/services/deal.service';
import { LeadService } from '../../core/services/lead.service';
import { MeetingService } from '../../core/services/meeting.service';
import { TicketService } from '../../core/services/ticket.service';
import { UserContextService } from '../../core/services/user-context.service';

type AiTab = 'chat' | 'lead-score' | 'follow-up' | 'email-draft' | 'summaries' | 'history';

@Component({
  changeDetection: ChangeDetectionStrategy.Eager,
  selector: 'app-ai-assistant',
  standalone: true,
  imports: [CommonModule, FormsModule, MatSnackBarModule],
  template: `
    <section class="space-y-6 text-slate-900">
      <!-- Header -->
      <header class="flex flex-wrap items-end justify-between gap-4">
        <div>
          <p class="text-sm font-medium text-blue-700">CRM Co-Pilot</p>
          <div class="mt-1 flex flex-wrap items-center gap-3">
            <h1 class="text-2xl font-semibold tracking-tight text-slate-950">AI Assistant</h1>
            <span class="rounded-full border border-indigo-200 bg-indigo-50 px-3 py-1 text-xs font-semibold text-indigo-800">
              RBAC-Scoped · {{ userContext.currentRole() }}
            </span>
          </div>
        </div>
      </header>

      <!-- Navigation Tabs -->
      <div class="rounded-xl border border-slate-200/80 bg-white p-3 shadow-xs flex flex-wrap gap-2">
        <button type="button" (click)="switchTab('chat')" [class]="tabClass('chat')">
          <span class="material-symbols-outlined text-base">smart_toy</span>
          CRM Chatbot
        </button>
        <button type="button" (click)="switchTab('lead-score')" [class]="tabClass('lead-score')">
          <span class="material-symbols-outlined text-base">analytics</span>
          Lead Scoring
        </button>
        <button type="button" (click)="switchTab('follow-up')" [class]="tabClass('follow-up')">
          <span class="material-symbols-outlined text-base">next_plan</span>
          Follow-Up Coach
        </button>
        <button type="button" (click)="switchTab('email-draft')" [class]="tabClass('email-draft')">
          <span class="material-symbols-outlined text-base">mail</span>
          Email Drafts
        </button>
        <button type="button" (click)="switchTab('summaries')" [class]="tabClass('summaries')">
          <span class="material-symbols-outlined text-base">summarize</span>
          Summaries &amp; Ticket Reply
        </button>
        <button type="button" (click)="switchTab('history')" [class]="tabClass('history')">
          <span class="material-symbols-outlined text-base">history</span>
          AI History
        </button>
      </div>

      <!-- TAB 1: CRM CHATBOT -->
      <div *ngIf="activeTab === 'chat'" class="grid gap-5 lg:grid-cols-3">
        <div class="lg:col-span-2 rounded-xl border border-slate-200/80 bg-white p-5 shadow-xs space-y-4">
          <div class="flex items-center justify-between">
            <h2 class="text-base font-semibold text-slate-900">Ask Your CRM Co-Pilot</h2>
            <span *ngIf="chatResponse" class="rounded-full bg-slate-100 px-2.5 py-1 text-[11px] font-semibold text-slate-600">
              {{ chatResponse.providerMode }}
            </span>
          </div>

          <textarea
            [(ngModel)]="chatMessage"
            rows="3"
            placeholder="Ask about your pipeline revenue, lead conversion, overdue tasks, or meetings..."
            class="w-full rounded-xl border border-slate-300 bg-white px-4 py-3 text-sm text-slate-900 focus:border-blue-600 focus:outline-none"
          ></textarea>

          <div class="flex flex-wrap items-center justify-between gap-3">
            <div class="flex flex-wrap gap-2">
              <button
                *ngFor="let prompt of quickPrompts"
                type="button"
                (click)="chatMessage = prompt; sendChat()"
                class="rounded-full border border-slate-200 bg-slate-50 px-3 py-1 text-xs font-medium text-slate-700 hover:bg-blue-50 hover:text-blue-800"
              >
                {{ prompt }}
              </button>
            </div>

            <button
              type="button"
              (click)="sendChat()"
              [disabled]="loadingChat || !chatMessage.trim()"
              class="inline-flex items-center gap-2 rounded-xl bg-blue-600 px-4 py-2 text-sm font-semibold text-white hover:bg-blue-700 disabled:opacity-50"
            >
              <span class="material-symbols-outlined text-base">send</span>
              {{ loadingChat ? 'Thinking…' : 'Ask AI' }}
            </button>
          </div>

          <div *ngIf="chatResponse" class="rounded-xl border border-blue-200 bg-blue-50/70 p-4 space-y-2">
            <div class="flex items-center justify-between text-xs text-blue-800 font-semibold">
              <span>Scope Applied: {{ chatResponse.scopeApplied }}</span>
              <span>{{ chatResponse.providerMode }}</span>
            </div>
            <p class="whitespace-pre-line text-sm text-slate-800 leading-relaxed">{{ chatResponse.answer }}</p>
          </div>
        </div>

        <aside class="rounded-xl border border-slate-200/80 bg-white p-5 shadow-xs space-y-3">
          <h3 class="text-sm font-semibold text-slate-900">How RBAC Guard Protects Data</h3>
          <p class="text-xs text-slate-600 leading-relaxed">
            Every AI query executes inside your 4-level role boundary ({{ userContext.currentRole() }}). Employees only analyze their own assigned records; Team Leads stay within their team; Admins/Super Admins cover org-wide insights.
          </p>
        </aside>
      </div>

      <!-- TAB 2: LEAD SCORING -->
      <div *ngIf="activeTab === 'lead-score'" class="rounded-xl border border-slate-200/80 bg-white p-5 shadow-xs space-y-5">
        <div class="flex flex-wrap items-end gap-3">
          <div class="flex-1 min-w-[240px]">
            <label class="block text-xs font-semibold text-slate-600 mb-1">Select Lead to Score</label>
            <select
              [(ngModel)]="selectedLeadId"
              class="w-full rounded-lg border border-slate-300 bg-white px-3 py-2 text-sm text-slate-900 focus:border-blue-600 focus:outline-none"
            >
              <option [ngValue]="null">Choose a lead…</option>
              <option *ngFor="let lead of leads" [ngValue]="lead.id">
                #{{ lead.id }} — {{ lead.firstName }} {{ lead.lastName }} ({{ lead.status }} · {{ lead.priority }})
              </option>
            </select>
          </div>

          <button
            type="button"
            (click)="runLeadScore()"
            [disabled]="loadingScore || !selectedLeadId"
            class="inline-flex items-center gap-2 rounded-xl bg-blue-600 px-4 py-2 text-sm font-semibold text-white hover:bg-blue-700 disabled:opacity-50"
          >
            <span class="material-symbols-outlined text-base">bolt</span>
            {{ loadingScore ? 'Scoring…' : 'Calculate AI Score' }}
          </button>
        </div>

        <div *ngIf="leadScoreResult" class="grid gap-4 md:grid-cols-3">
          <div class="rounded-xl border border-slate-200 bg-slate-50 p-4 flex flex-col justify-between">
            <div>
              <p class="text-xs font-semibold uppercase text-slate-500">Lead Score</p>
              <p class="mt-2 text-4xl font-bold text-slate-950">{{ leadScoreResult.score }}<span class="text-lg text-slate-400">/100</span></p>
            </div>
            <span class="mt-3 w-fit rounded-full px-3 py-1 text-xs font-bold" [class]="tierBadgeClass(leadScoreResult.tier)">
              {{ leadScoreResult.tier }} PRIORITY
            </span>
          </div>

          <div class="md:col-span-2 rounded-xl border border-slate-200 p-4 space-y-3">
            <div class="flex items-center justify-between">
              <h3 class="text-sm font-semibold text-slate-900">{{ leadScoreResult.leadName }} — Scoring Factors</h3>
              <span class="text-[11px] font-semibold text-slate-500">{{ leadScoreResult.providerMode }}</span>
            </div>
            <ul class="space-y-1.5 text-xs text-slate-700">
              <li *ngFor="let f of leadScoreResult.factors" class="flex items-center gap-2">
                <span class="material-symbols-outlined text-sm text-blue-600">check_circle</span>
                {{ f }}
              </li>
            </ul>
            <div class="rounded-lg bg-blue-50 p-3 text-xs text-blue-950">
              <strong>AI Recommendation:</strong> {{ leadScoreResult.recommendation }}
            </div>
          </div>
        </div>
      </div>

      <!-- TAB 3: FOLLOW-UP COACH -->
      <div *ngIf="activeTab === 'follow-up'" class="rounded-xl border border-slate-200/80 bg-white p-5 shadow-xs space-y-5">
        <div class="grid gap-3 sm:grid-cols-3 items-end">
          <div>
            <label class="block text-xs font-semibold text-slate-600 mb-1">Record Type</label>
            <select
              [(ngModel)]="followUpEntityType"
              (ngModelChange)="followUpEntityId = null"
              class="w-full rounded-lg border border-slate-300 bg-white px-3 py-2 text-sm text-slate-900 focus:border-blue-600 focus:outline-none"
            >
              <option value="LEAD">Lead</option>
              <option value="DEAL">Deal</option>
              <option value="CONTACT">Contact</option>
            </select>
          </div>

          <div>
            <label class="block text-xs font-semibold text-slate-600 mb-1">Select {{ followUpEntityType }}</label>
            <select
              [(ngModel)]="followUpEntityId"
              class="w-full rounded-lg border border-slate-300 bg-white px-3 py-2 text-sm text-slate-900 focus:border-blue-600 focus:outline-none"
            >
              <option [ngValue]="null">Choose record…</option>
              <ng-container *ngIf="followUpEntityType === 'LEAD'">
                <option *ngFor="let lead of leads" [ngValue]="lead.id">
                  #{{ lead.id }} — {{ lead.firstName }} {{ lead.lastName }}
                </option>
              </ng-container>
              <ng-container *ngIf="followUpEntityType === 'DEAL'">
                <option *ngFor="let deal of deals" [ngValue]="deal.id">
                  #{{ deal.id }} — {{ deal.name }} ({{ deal.stage }})
                </option>
              </ng-container>
              <ng-container *ngIf="followUpEntityType === 'CONTACT'">
                <option *ngFor="let c of contacts" [ngValue]="c.id">
                  #{{ c.id }} — {{ c.fullName }}
                </option>
              </ng-container>
            </select>
          </div>

          <div>
            <button
              type="button"
              (click)="runFollowUpSuggestion()"
              [disabled]="loadingFollowUp || !followUpEntityId"
              class="inline-flex items-center gap-2 rounded-xl bg-blue-600 px-4 py-2 text-sm font-semibold text-white hover:bg-blue-700 disabled:opacity-50"
            >
              <span class="material-symbols-outlined text-base">auto_awesome</span>
              {{ loadingFollowUp ? 'Analyzing…' : 'Get Suggestion' }}
            </button>
          </div>
        </div>

        <div *ngIf="followUpResult" class="rounded-xl border border-indigo-200 bg-indigo-50/50 p-4 space-y-2">
          <div class="flex flex-wrap items-center justify-between gap-2">
            <h3 class="text-sm font-bold text-slate-900">{{ followUpResult.entityTitle }}</h3>
            <span class="rounded-full bg-indigo-100 px-2.5 py-0.5 text-xs font-semibold text-indigo-800">
              {{ followUpResult.priority }} · {{ followUpResult.suggestedTiming }}
            </span>
          </div>
          <p class="text-sm font-semibold text-blue-900">{{ followUpResult.suggestedAction }}</p>
          <p class="text-xs text-slate-700">{{ followUpResult.reasoning }}</p>
        </div>
      </div>

      <!-- TAB 4: EMAIL DRAFTS -->
      <div *ngIf="activeTab === 'email-draft'" class="rounded-xl border border-slate-200/80 bg-white p-5 shadow-xs space-y-5">
        <div class="grid gap-3 md:grid-cols-4 items-end">
          <div>
            <label class="block text-xs font-semibold text-slate-600 mb-1">Target Type</label>
            <select
              [(ngModel)]="emailTargetType"
              (ngModelChange)="emailTargetId = null"
              class="w-full rounded-lg border border-slate-300 bg-white px-3 py-2 text-sm text-slate-900 focus:border-blue-600 focus:outline-none"
            >
              <option value="CONTACT">Contact</option>
              <option value="LEAD">Lead</option>
            </select>
          </div>

          <div>
            <label class="block text-xs font-semibold text-slate-600 mb-1">Recipient</label>
            <select
              [(ngModel)]="emailTargetId"
              class="w-full rounded-lg border border-slate-300 bg-white px-3 py-2 text-sm text-slate-900 focus:border-blue-600 focus:outline-none"
            >
              <option [ngValue]="null">Choose recipient…</option>
              <ng-container *ngIf="emailTargetType === 'CONTACT'">
                <option *ngFor="let c of contacts" [ngValue]="c.id">{{ c.fullName }} ({{ c.email }})</option>
              </ng-container>
              <ng-container *ngIf="emailTargetType === 'LEAD'">
                <option *ngFor="let lead of leads" [ngValue]="lead.id">{{ lead.firstName }} {{ lead.lastName }}</option>
              </ng-container>
            </select>
          </div>

          <div>
            <label class="block text-xs font-semibold text-slate-600 mb-1">Tone</label>
            <select
              [(ngModel)]="emailTone"
              class="w-full rounded-lg border border-slate-300 bg-white px-3 py-2 text-sm text-slate-900 focus:border-blue-600 focus:outline-none"
            >
              <option value="PROFESSIONAL">Professional</option>
              <option value="FRIENDLY">Friendly</option>
              <option value="CONCISE">Concise</option>
            </select>
          </div>

          <div>
            <button
              type="button"
              (click)="generateEmailDraft()"
              [disabled]="loadingDraft || !emailTargetId || !emailIntent.trim()"
              class="w-full inline-flex items-center justify-center gap-2 rounded-xl bg-blue-600 px-4 py-2 text-sm font-semibold text-white hover:bg-blue-700 disabled:opacity-50"
            >
              <span class="material-symbols-outlined text-base">edit_note</span>
              {{ loadingDraft ? 'Drafting…' : 'Draft Email' }}
            </button>
          </div>
        </div>

        <div>
          <label class="block text-xs font-semibold text-slate-600 mb-1">Email Goal / Intent *</label>
          <input
            type="text"
            [(ngModel)]="emailIntent"
            placeholder="e.g., Schedule a 15-minute product demo next Tuesday and review Q3 pricing"
            class="w-full rounded-lg border border-slate-300 bg-white px-3 py-2 text-sm text-slate-900 focus:border-blue-600 focus:outline-none"
          />
        </div>

        <div *ngIf="emailDraftResult" class="rounded-xl border border-slate-200 bg-slate-50 p-4 space-y-3">
          <div class="rounded-lg border border-amber-200 bg-amber-50 px-3 py-2 text-xs font-medium text-amber-800">
            {{ emailDraftResult.disclaimer }}
          </div>
          <div class="text-xs text-slate-600">
            <strong>To:</strong> {{ emailDraftResult.recipientName }} &lt;{{ emailDraftResult.recipientEmail || 'No email saved' }}&gt;
          </div>
          <div class="text-sm font-semibold text-slate-900">
            Subject: {{ emailDraftResult.subject }}
          </div>
          <pre class="whitespace-pre-wrap rounded-lg border border-slate-200 bg-white p-4 font-sans text-sm text-slate-800">{{ emailDraftResult.body }}</pre>
          <button
            type="button"
            (click)="copyDraft()"
            class="inline-flex items-center gap-1.5 rounded-lg border border-slate-300 bg-white px-3 py-1.5 text-xs font-semibold text-slate-700 hover:bg-slate-100"
          >
            <span class="material-symbols-outlined text-sm">content_copy</span>
            Copy Email Draft
          </button>
        </div>
      </div>

      <!-- TAB 5: SUMMARIES & TICKET REPLY -->
      <div *ngIf="activeTab === 'summaries'" class="space-y-5">
        <div class="grid gap-4 md:grid-cols-3">
          <!-- Report Summary -->
          <article class="rounded-xl border border-slate-200/80 bg-white p-5 shadow-xs space-y-3">
            <h3 class="text-sm font-semibold text-slate-900">Executive CRM Summary</h3>
            <p class="text-xs text-slate-500">Summarize your scoped lead conversion, pipeline value, and revenue.</p>
            <button
              type="button"
              (click)="runReportSummary()"
              [disabled]="loadingSummary"
              class="w-full rounded-lg bg-slate-900 px-3 py-2 text-xs font-semibold text-white hover:bg-slate-800 disabled:opacity-50"
            >
              Summarize CRM Metrics
            </button>
          </article>

          <!-- Meeting Summary -->
          <article class="rounded-xl border border-slate-200/80 bg-white p-5 shadow-xs space-y-3">
            <h3 class="text-sm font-semibold text-slate-900">Meeting Recap &amp; Actions</h3>
            <select
              [(ngModel)]="selectedMeetingId"
              class="w-full rounded-lg border border-slate-300 bg-white px-3 py-2 text-xs text-slate-900"
            >
              <option [ngValue]="null">Choose meeting…</option>
              <option *ngFor="let m of meetings" [ngValue]="m.id">#{{ m.id }} — {{ m.title }}</option>
            </select>
            <button
              type="button"
              (click)="runMeetingSummary()"
              [disabled]="loadingSummary || !selectedMeetingId"
              class="w-full rounded-lg bg-blue-600 px-3 py-2 text-xs font-semibold text-white hover:bg-blue-700 disabled:opacity-50"
            >
              Summarize Meeting
            </button>
          </article>

          <!-- Support Ticket Reply -->
          <article class="rounded-xl border border-slate-200/80 bg-white p-5 shadow-xs space-y-3">
            <h3 class="text-sm font-semibold text-slate-900">Support Ticket Reply Assistant</h3>
            <select
              [(ngModel)]="selectedTicketId"
              class="w-full rounded-lg border border-slate-300 bg-white px-3 py-2 text-xs text-slate-900"
            >
              <option [ngValue]="null">Choose ticket…</option>
              <option *ngFor="let t of tickets" [ngValue]="t.id">{{ t.ticketNumber }} — {{ t.subject }}</option>
            </select>
            <button
              type="button"
              (click)="runTicketSuggestion()"
              [disabled]="loadingSummary || !selectedTicketId"
              class="w-full rounded-lg bg-indigo-600 px-3 py-2 text-xs font-semibold text-white hover:bg-indigo-700 disabled:opacity-50"
            >
              Suggest Ticket Reply
            </button>
          </article>
        </div>

        <div *ngIf="summaryResult" class="rounded-xl border border-slate-200/80 bg-white p-5 shadow-xs space-y-3">
          <div class="flex items-center justify-between">
            <h3 class="text-base font-bold text-slate-900">{{ summaryResult.title }}</h3>
            <span class="rounded-full bg-slate-100 px-2.5 py-0.5 text-[11px] font-semibold text-slate-600">
              {{ summaryResult.providerMode }}
            </span>
          </div>
          <p class="whitespace-pre-line text-sm text-slate-800 leading-relaxed">{{ summaryResult.summary }}</p>
          <div class="grid gap-4 md:grid-cols-2 pt-2">
            <div class="rounded-lg bg-slate-50 p-3">
              <p class="text-xs font-semibold uppercase text-slate-500 mb-2">Key Context</p>
              <ul class="space-y-1 text-xs text-slate-700 list-disc list-inside">
                <li *ngFor="let kp of summaryResult.keyPoints">{{ kp }}</li>
              </ul>
            </div>
            <div class="rounded-lg bg-blue-50 p-3">
              <p class="text-xs font-semibold uppercase text-blue-700 mb-2">Action Items</p>
              <ul class="space-y-1 text-xs text-blue-950 list-disc list-inside">
                <li *ngFor="let ai of summaryResult.actionItems">{{ ai }}</li>
              </ul>
            </div>
          </div>
        </div>
      </div>

      <!-- TAB 6: AI HISTORY -->
      <div *ngIf="activeTab === 'history'" class="rounded-xl border border-slate-200/80 bg-white shadow-xs overflow-hidden">
        <div class="flex items-center justify-between px-5 py-4 border-b border-slate-100">
          <h2 class="text-sm font-semibold text-slate-900">Your Recent AI Activity Logs</h2>
          <button
            type="button"
            (click)="loadHistory()"
            class="rounded-lg border border-slate-200 px-3 py-1.5 text-xs font-semibold text-slate-700 hover:bg-slate-50"
          >
            Refresh
          </button>
        </div>

        <div class="divide-y divide-slate-100">
          <div *ngFor="let item of historyLogs" class="p-4 space-y-1.5">
            <div class="flex flex-wrap items-center justify-between gap-2 text-xs">
              <span class="rounded-full bg-indigo-50 px-2.5 py-0.5 font-semibold text-indigo-700">{{ item.featureType }}</span>
              <span class="text-slate-400">{{ item.createdAt | date:'medium' }} · {{ item.providerMode }}</span>
            </div>
            <p class="text-xs font-semibold text-slate-800">{{ item.promptText }}</p>
            <p class="whitespace-pre-line text-xs text-slate-600">{{ item.responseText }}</p>
          </div>
          <p *ngIf="!historyLogs.length" class="p-8 text-center text-sm text-slate-400">
            No AI interactions logged yet. Run a prompt, lead score, or summary to see it here.
          </p>
        </div>
      </div>
    </section>
  `
})
export class AiAssistantComponent implements OnInit {
  private readonly aiService = inject(AiService);
  private readonly leadService = inject(LeadService);
  private readonly dealService = inject(DealService);
  private readonly contactService = inject(ContactService);
  private readonly meetingService = inject(MeetingService);
  private readonly ticketService = inject(TicketService);
  readonly userContext = inject(UserContextService);
  private readonly snack = inject(MatSnackBar);

  activeTab: AiTab = 'chat';

  leads: Lead[] = [];
  deals: Deal[] = [];
  contacts: ContactSummaryResponse[] = [];
  meetings: MeetingResponse[] = [];
  tickets: TicketResponse[] = [];

  // Chat
  chatMessage = '';
  loadingChat = false;
  chatResponse: AiChatResponse | null = null;
  private readonly usedChatQuestions = new Set<string>([
    'summarize my pipeline & win rate',
    'how are my leads converting?',
    'any overdue tasks or sla tickets?'
  ]);
  quickPrompts = [
    'Summarize my pipeline & win rate',
    'How are my leads converting?',
    'Any overdue tasks or SLA tickets?'
  ];

  // Lead score
  selectedLeadId: number | null = null;
  loadingScore = false;
  leadScoreResult: LeadScoreResponse | null = null;

  // Follow-up
  followUpEntityType: 'LEAD' | 'DEAL' | 'CONTACT' = 'LEAD';
  followUpEntityId: number | null = null;
  loadingFollowUp = false;
  followUpResult: FollowUpSuggestionResponse | null = null;

  // Email draft
  emailTargetType: 'CONTACT' | 'LEAD' = 'CONTACT';
  emailTargetId: number | null = null;
  emailTone = 'PROFESSIONAL';
  emailIntent = '';
  loadingDraft = false;
  emailDraftResult: EmailDraftResponse | null = null;

  // Summaries
  selectedMeetingId: number | null = null;
  selectedTicketId: number | null = null;
  loadingSummary = false;
  summaryResult: AiSummaryResponse | null = null;

  // History
  historyLogs: AiInteractionHistoryResponse[] = [];

  ngOnInit(): void {
    this.loadPickers();
  }

  switchTab(tab: AiTab): void {
    this.activeTab = tab;
    if (tab === 'history') {
      this.loadHistory();
    }
  }

  sendChat(): void {
    const text = this.chatMessage.trim();
    if (!text) return;
    this.usedChatQuestions.add(text.toLowerCase());
    this.loadingChat = true;
    this.aiService
      .chat({
        message: text,
        excludeQuestions: Array.from(this.usedChatQuestions)
      })
      .pipe(finalize(() => (this.loadingChat = false)))
      .subscribe({
        next: res => {
          this.chatResponse = res.data;
          if (res.data.suggestions && res.data.suggestions.length > 0) {
            res.data.suggestions.forEach(s => this.usedChatQuestions.add(s.trim().toLowerCase()));
            this.quickPrompts = res.data.suggestions;
          }
        },
        error: err => this.snack.open(err?.error?.message || 'AI chat failed.', 'Dismiss', { duration: 3500 })
      });
  }

  runLeadScore(): void {
    if (!this.selectedLeadId) return;
    this.loadingScore = true;
    this.aiService
      .scoreLead(this.selectedLeadId)
      .pipe(finalize(() => (this.loadingScore = false)))
      .subscribe({
        next: res => (this.leadScoreResult = res.data),
        error: err => this.snack.open(err?.error?.message || 'Unable to score lead.', 'Dismiss', { duration: 3500 })
      });
  }

  runFollowUpSuggestion(): void {
    if (!this.followUpEntityId) return;
    this.loadingFollowUp = true;
    this.aiService
      .suggestFollowUp(this.followUpEntityType, this.followUpEntityId)
      .pipe(finalize(() => (this.loadingFollowUp = false)))
      .subscribe({
        next: res => (this.followUpResult = res.data),
        error: err => this.snack.open(err?.error?.message || 'Unable to generate suggestion.', 'Dismiss', { duration: 3500 })
      });
  }

  generateEmailDraft(): void {
    if (!this.emailTargetId || !this.emailIntent.trim()) return;
    this.loadingDraft = true;
    this.aiService
      .draftEmail({
        contactId: this.emailTargetType === 'CONTACT' ? this.emailTargetId : null,
        leadId: this.emailTargetType === 'LEAD' ? this.emailTargetId : null,
        tone: this.emailTone,
        intent: this.emailIntent.trim()
      })
      .pipe(finalize(() => (this.loadingDraft = false)))
      .subscribe({
        next: res => (this.emailDraftResult = res.data),
        error: err => this.snack.open(err?.error?.message || 'Unable to draft email.', 'Dismiss', { duration: 3500 })
      });
  }

  copyDraft(): void {
    if (!this.emailDraftResult) return;
    const text = `Subject: ${this.emailDraftResult.subject}\n\n${this.emailDraftResult.body}`;
    navigator.clipboard?.writeText(text);
    this.snack.open('Email draft copied to clipboard.', 'OK', { duration: 2500 });
  }

  runReportSummary(): void {
    this.loadingSummary = true;
    this.aiService
      .summarizeReports()
      .pipe(finalize(() => (this.loadingSummary = false)))
      .subscribe({
        next: res => (this.summaryResult = res.data),
        error: err => this.snack.open(err?.error?.message || 'Unable to summarize reports.', 'Dismiss', { duration: 3500 })
      });
  }

  runMeetingSummary(): void {
    if (!this.selectedMeetingId) return;
    this.loadingSummary = true;
    this.aiService
      .summarizeMeeting(this.selectedMeetingId)
      .pipe(finalize(() => (this.loadingSummary = false)))
      .subscribe({
        next: res => (this.summaryResult = res.data),
        error: err => this.snack.open(err?.error?.message || 'Unable to summarize meeting.', 'Dismiss', { duration: 3500 })
      });
  }

  runTicketSuggestion(): void {
    if (!this.selectedTicketId) return;
    this.loadingSummary = true;
    this.aiService
      .suggestTicketReply(this.selectedTicketId)
      .pipe(finalize(() => (this.loadingSummary = false)))
      .subscribe({
        next: res => (this.summaryResult = res.data),
        error: err => this.snack.open(err?.error?.message || 'Unable to suggest reply.', 'Dismiss', { duration: 3500 })
      });
  }

  loadHistory(): void {
    this.aiService.getHistory(20).subscribe({
      next: res => (this.historyLogs = res.data || []),
      error: () => {}
    });
  }

  tabClass(tab: AiTab): string {
    const base = 'inline-flex items-center gap-2 rounded-lg px-3 py-2 text-xs sm:text-sm font-semibold transition ';
    return this.activeTab === tab
      ? base + 'bg-blue-600 text-white shadow-xs'
      : base + 'text-slate-600 hover:bg-slate-100 hover:text-slate-900';
  }

  tierBadgeClass(tier: string): string {
    if (tier === 'HOT') return 'bg-rose-100 text-rose-800';
    if (tier === 'WARM') return 'bg-amber-100 text-amber-800';
    return 'bg-slate-200 text-slate-700';
  }

  private loadPickers(): void {
    this.leadService.list({ page: 0, size: 50, archived: false }).subscribe({
      next: res => (this.leads = res.data?.content || []),
      error: () => {}
    });
    this.dealService.list({ page: 0, size: 50, archived: false }).subscribe({
      next: res => (this.deals = res.data?.content || []),
      error: () => {}
    });
    this.contactService.getContactSummaries().subscribe({
      next: res => (this.contacts = res.data || []),
      error: () => {}
    });
    this.meetingService.getMeetings(0, 50).subscribe({
      next: res => (this.meetings = res.data?.content || []),
      error: () => {}
    });
    this.ticketService.getTickets(0, 50).subscribe({
      next: res => (this.tickets = res.data?.content || []),
      error: () => {}
    });
  }
}
