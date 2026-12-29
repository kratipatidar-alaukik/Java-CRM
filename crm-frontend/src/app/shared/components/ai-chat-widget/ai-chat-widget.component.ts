import { CommonModule } from '@angular/common';
import { ChangeDetectionStrategy, Component, ElementRef, ViewChild, inject } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { Router, RouterModule } from '@angular/router';
import { finalize } from 'rxjs';
import { AiService } from '../../../core/services/ai.service';
import { UserContextService } from '../../../core/services/user-context.service';

interface ChatThreadMessage {
  sender: 'user' | 'ai';
  text: string;
  meta?: string;
  suggestions?: string[];
  timestamp: Date;
}

@Component({
  changeDetection: ChangeDetectionStrategy.Eager,
  selector: 'app-ai-chat-widget',
  standalone: true,
  imports: [CommonModule, FormsModule, RouterModule],
  template: `
    <div class="fixed bottom-6 right-6 z-50 flex flex-col items-end gap-3">

      <!-- FLOATING CHAT POPOVER -->
      <section
        *ngIf="isOpen"
        aria-label="CRM AI Assistant Chatbot"
        class="w-[calc(100vw-2rem)] sm:w-[390px] h-[520px] max-h-[78vh] rounded-2xl border border-slate-200 bg-white shadow-2xl flex flex-col overflow-hidden"
      >
        <!-- Header -->
        <header class="bg-[#12345b] px-4 py-3.5 text-white flex items-center justify-between gap-2">
          <div class="flex items-center gap-2.5 min-w-0">
            <div class="w-9 h-9 rounded-xl bg-blue-500/30 border border-blue-300/30 flex items-center justify-center shrink-0">
              <span class="material-symbols-outlined text-lg text-white">smart_toy</span>
            </div>
            <div class="min-w-0">
              <div class="flex items-center gap-2">
                <h2 class="text-sm font-bold leading-tight truncate">CRM AI Co-Pilot</h2>
                <span class="h-2 w-2 rounded-full bg-emerald-400"></span>
              </div>
              <p class="text-[11px] text-blue-200 truncate">
                RBAC Scope · {{ userContext.currentRole() }}
              </p>
            </div>
          </div>

          <div class="flex items-center gap-1 shrink-0">
            <a
              routerLink="/ai-assistant"
              (click)="isOpen = false"
              title="Open full AI Tools (Lead Score, Email Drafts, Summaries)"
              class="rounded-lg px-2 py-1 text-[11px] font-semibold text-blue-100 hover:bg-[#1e4f80] hover:text-white transition"
            >
              Tools
            </a>
            <button
              type="button"
              (click)="isOpen = false"
              aria-label="Minimize chat"
              class="w-7 h-7 rounded-lg flex items-center justify-center text-blue-100 hover:bg-[#1e4f80] hover:text-white transition"
            >
              <span class="material-symbols-outlined text-lg">close</span>
            </button>
          </div>
        </header>

        <!-- Message Thread -->
        <div #scrollContainer class="flex-1 overflow-y-auto bg-slate-50 p-4 space-y-3">
          <div
            *ngFor="let msg of messages; let isLast = last"
            class="flex flex-col"
            [class.items-end]="msg.sender === 'user'"
            [class.items-start]="msg.sender === 'ai'"
          >
            <div
              class="max-w-[85%] rounded-2xl px-3.5 py-2.5 text-xs leading-relaxed shadow-xs"
              [class]="msg.sender === 'user'
                ? 'bg-blue-600 text-white rounded-br-sm'
                : 'bg-white border border-slate-200 text-slate-800 rounded-bl-sm'"
            >
              <p class="whitespace-pre-line">{{ msg.text }}</p>
              <p *ngIf="msg.meta" class="mt-1.5 text-[10px] font-medium" [class]="msg.sender === 'user' ? 'text-blue-100' : 'text-slate-400'">
                {{ msg.meta }}
              </p>
            </div>

            <!-- Suggestion chips shown on latest AI message -->
            <div *ngIf="isLast && msg.sender === 'ai' && msg.suggestions?.length" class="mt-2 flex flex-wrap gap-1.5 max-w-[92%]">
              <button
                *ngFor="let chip of msg.suggestions"
                type="button"
                (click)="sendPrompt(chip)"
                [disabled]="loading"
                class="rounded-full border border-blue-200 bg-white px-2.5 py-1 text-[11px] font-medium text-blue-700 hover:bg-blue-50 transition disabled:opacity-50"
              >
                {{ chip }}
              </button>
            </div>
          </div>

          <div *ngIf="loading" class="flex items-start">
            <div class="rounded-2xl rounded-bl-sm border border-slate-200 bg-white px-3.5 py-2.5 text-xs text-slate-500 flex items-center gap-2 shadow-xs">
              <span class="w-2 h-2 rounded-full bg-blue-600 animate-bounce"></span>
              <span>Analyzing CRM data…</span>
            </div>
          </div>
        </div>

        <!-- Input Composer -->
        <footer class="border-t border-slate-200 bg-white p-3">
          <div class="flex items-end gap-2">
            <textarea
              [(ngModel)]="draft"
              (keydown.enter)="handleEnterKey($event)"
              rows="1"
              placeholder="Ask about leads, pipeline, overdue tasks..."
              class="flex-1 resize-none rounded-xl border border-slate-300 bg-slate-50 px-3 py-2 text-xs text-slate-900 placeholder-slate-400 focus:border-blue-600 focus:bg-white focus:outline-none max-h-24"
            ></textarea>

            <button
              type="button"
              (click)="sendPrompt()"
              [disabled]="loading || !draft.trim()"
              aria-label="Send message"
              class="h-9 w-9 shrink-0 rounded-xl bg-blue-600 text-white flex items-center justify-center hover:bg-blue-700 disabled:opacity-45 transition"
            >
              <span class="material-symbols-outlined text-lg">send</span>
            </button>
          </div>
        </footer>
      </section>

      <!-- FLOATING BUBBLE LAUNCHER -->
      <button
        type="button"
        (click)="toggleOpen()"
        [attr.aria-label]="isOpen ? 'Close AI Assistant' : 'Open AI Assistant'"
        class="group relative flex h-14 w-14 items-center justify-center rounded-full bg-[#12345b] text-white shadow-xl shadow-blue-950/30 ring-4 ring-white hover:bg-blue-700 hover:scale-105 active:scale-95 transition-all"
      >
        <span class="material-symbols-outlined text-2xl">
          {{ isOpen ? 'close' : 'smart_toy' }}
        </span>

        <span
          *ngIf="!isOpen"
          class="absolute -top-1 -right-1 rounded-full bg-blue-600 px-1.5 py-0.5 text-[9px] font-bold tracking-wider text-white ring-2 ring-white"
        >
          AI
        </span>
      </button>
    </div>
  `
})
export class AiChatWidgetComponent {
  private readonly aiService = inject(AiService);
  private readonly router = inject(Router);
  readonly userContext = inject(UserContextService);

  @ViewChild('scrollContainer') private scrollContainer?: ElementRef<HTMLDivElement>;

  isOpen = false;
  loading = false;
  draft = '';
  private readonly usedQuestions = new Set<string>();

  messages: ChatThreadMessage[] = [
    {
      sender: 'ai',
      text: 'Hi! I am your CRM AI Assistant. Ask me about your leads, sales pipeline, overdue tasks, or support tickets.',
      suggestions: [
        'Summarize my pipeline & win rate',
        'How is our lead conversion performing?',
        'What overdue tasks or tickets need attention?'
      ],
      timestamp: new Date()
    }
  ];

  constructor() {
    this.messages[0].suggestions?.forEach(s => this.usedQuestions.add(s.trim().toLowerCase()));
  }

  toggleOpen(): void {
    this.isOpen = !this.isOpen;
    if (this.isOpen) {
      this.scrollToBottom();
    }
  }

  handleEnterKey(event: Event): void {
    const keyEvent = event as KeyboardEvent;
    if (keyEvent.shiftKey) {
      return;
    }
    keyEvent.preventDefault();
    this.sendPrompt();
  }

  sendPrompt(prefilled?: string): void {
    const text = (prefilled ?? this.draft).trim();
    if (!text || this.loading) return;

    this.usedQuestions.add(text.toLowerCase());

    this.messages.push({
      sender: 'user',
      text,
      timestamp: new Date()
    });

    if (!prefilled) {
      this.draft = '';
    }
    this.scrollToBottom();
    this.loading = true;

    this.aiService
      .chat({
        message: text,
        context: `Active CRM route: ${this.router.url}`,
        excludeQuestions: Array.from(this.usedQuestions)
      })
      .pipe(finalize(() => {
        this.loading = false;
        this.scrollToBottom();
      }))
      .subscribe({
        next: res => {
          const data = res.data;
          const freshSuggestions = (data.suggestions || []).filter(
            s => !this.usedQuestions.has(s.trim().toLowerCase())
          );
          if (freshSuggestions.length === 0) {
            this.usedQuestions.clear();
            this.usedQuestions.add(text.toLowerCase());
          }
          const displaySuggestions = freshSuggestions.length > 0 ? freshSuggestions : (data.suggestions || []);
          displaySuggestions.forEach(s => this.usedQuestions.add(s.trim().toLowerCase()));

          this.messages.push({
            sender: 'ai',
            text: data.answer,
            meta: `${data.scopeApplied} · ${data.providerMode}`,
            suggestions: displaySuggestions,
            timestamp: new Date()
          });
        },
        error: err => {
          this.messages.push({
            sender: 'ai',
            text: err?.error?.message || 'Unable to reach AI Assistant right now. Please make sure the backend is running.',
            timestamp: new Date()
          });
        }
      });
  }

  private scrollToBottom(): void {
    setTimeout(() => {
      const el = this.scrollContainer?.nativeElement;
      if (el) {
        el.scrollTop = el.scrollHeight;
      }
    }, 30);
  }
}
