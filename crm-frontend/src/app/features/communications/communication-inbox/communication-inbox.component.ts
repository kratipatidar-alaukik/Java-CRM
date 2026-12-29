import { Component, OnInit, inject, signal, computed } from '@angular/core';
import { CommonModule } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { MatSnackBar, MatSnackBarModule } from '@angular/material/snack-bar';
import { CommunicationService } from '../../../core/services/communication.service';
import { ContactService } from '../../../core/services/contact.service';
import { UserService } from '../../../core/services/user.service';
import { UserContextService } from '../../../core/services/user-context.service';
import {
  CommunicationChannel,
  CommunicationMessageResponse,
  CommunicationSummaryResponse,
  DeliveryStatus,
  MessageDirection,
  WebhookLogResponse
} from '../../../core/models/communication.model';
import { ContactResponse } from '../../../core/models/contact.model';
import { User } from '../../../core/models/user.model';

@Component({
  selector: 'app-communication-inbox',
  standalone: true,
  imports: [CommonModule, FormsModule, MatSnackBarModule],
  template: `
    <div class="space-y-6">
      <!-- Page Header -->
      <div class="flex flex-col lg:flex-row lg:items-center lg:justify-between gap-4">
        <div>
          <div class="flex items-center gap-2.5">
            <h1 class="text-2xl font-bold tracking-tight text-slate-900">Omnichannel Communications</h1>
            <span *ngIf="summary()"
                  class="inline-flex items-center gap-1.5 px-2.5 py-1 rounded-full text-xs font-semibold bg-blue-50 text-blue-700 border border-blue-200">
              <span class="w-1.5 h-1.5 rounded-full bg-blue-600"></span>
              Gateway: {{ summary()!.gatewayMode }}
            </span>
          </div>
          <p class="text-sm text-slate-500 mt-1">
            Dispatch WhatsApp, Email, SMS, and Phone logs with HMAC-SHA256 webhook verification &amp; delivery receipts.
          </p>
        </div>

        <div class="flex flex-wrap items-center gap-2.5">
          <button (click)="openSimulateInbound()"
                  class="inline-flex items-center gap-2 px-4 py-2.5 rounded-xl text-sm font-medium bg-white border border-slate-200 text-slate-700 hover:bg-slate-50 shadow-sm transition">
            <span class="material-symbols-outlined text-[18px] text-emerald-600">webhook</span>
            Simulate Inbound
          </button>
          <button (click)="openCompose()"
                  class="inline-flex items-center gap-2 px-4 py-2.5 rounded-xl text-sm font-semibold bg-blue-600 text-white hover:bg-blue-700 shadow-sm transition">
            <span class="material-symbols-outlined text-[18px]">send</span>
            Compose Message
          </button>
        </div>
      </div>

      <!-- KPI Cards -->
      <div *ngIf="summary()" class="grid grid-cols-2 sm:grid-cols-3 lg:grid-cols-5 gap-4">
        <div class="bg-white border border-slate-200 rounded-2xl p-4 shadow-sm">
          <p class="text-xs font-medium text-slate-500 uppercase tracking-wider">Total Threads</p>
          <p class="text-2xl font-bold text-slate-900 mt-1">{{ summary()!.totalMessages }}</p>
          <p class="text-xs text-slate-400 mt-1">WA {{ summary()!.whatsappCount }} · Email {{ summary()!.emailCount }}</p>
        </div>
        <div class="bg-white border border-slate-200 rounded-2xl p-4 shadow-sm">
          <p class="text-xs font-medium text-slate-500 uppercase tracking-wider">Outbound</p>
          <p class="text-2xl font-bold text-blue-600 mt-1">{{ summary()!.outboundCount }}</p>
          <p class="text-xs text-slate-400 mt-1">SMS {{ summary()!.smsCount }} · Calls {{ summary()!.phoneCount }}</p>
        </div>
        <div class="bg-white border border-slate-200 rounded-2xl p-4 shadow-sm">
          <p class="text-xs font-medium text-slate-500 uppercase tracking-wider">Inbound Replies</p>
          <p class="text-2xl font-bold text-emerald-600 mt-1">{{ summary()!.inboundCount }}</p>
          <p class="text-xs text-slate-400 mt-1">HMAC webhook verified</p>
        </div>
        <div class="bg-white border border-slate-200 rounded-2xl p-4 shadow-sm">
          <p class="text-xs font-medium text-slate-500 uppercase tracking-wider">Delivered / Read</p>
          <p class="text-2xl font-bold text-indigo-600 mt-1">{{ summary()!.deliveredOrReadCount }}</p>
          <p class="text-xs text-slate-400 mt-1">Confirmed receipts</p>
        </div>
        <div class="bg-white border border-slate-200 rounded-2xl p-4 shadow-sm">
          <p class="text-xs font-medium text-slate-500 uppercase tracking-wider">Failed</p>
          <p class="text-2xl font-bold text-rose-600 mt-1">{{ summary()!.failedCount }}</p>
          <p class="text-xs text-slate-400 mt-1">Delivery errors</p>
        </div>
      </div>

      <!-- Tabs (Inbox vs Admin Webhook Audit Logs) -->
      <div class="flex items-center gap-2 border-b border-slate-200">
        <button (click)="switchTab('messages')"
                [ngClass]="activeTab() === 'messages'
                  ? 'border-blue-600 text-blue-600 font-semibold'
                  : 'border-transparent text-slate-500 hover:text-slate-800'"
                class="px-4 py-2.5 text-sm border-b-2 transition">
          Omnichannel Inbox
        </button>
        <button *ngIf="canViewWebhookLogs()"
                (click)="switchTab('webhooks')"
                [ngClass]="activeTab() === 'webhooks'
                  ? 'border-blue-600 text-blue-600 font-semibold'
                  : 'border-transparent text-slate-500 hover:text-slate-800'"
                class="px-4 py-2.5 text-sm border-b-2 transition">
          Webhook Audit Logs
        </button>
      </div>

      <!-- TAB 1: MESSAGES INBOX -->
      <div *ngIf="activeTab() === 'messages'" class="space-y-4">
        <!-- Filters -->
        <div class="bg-white border border-slate-200 rounded-2xl p-4 shadow-sm flex flex-col md:flex-row gap-3">
          <div class="relative flex-1">
            <span class="material-symbols-outlined text-[18px] text-slate-400 absolute left-3 top-1/2 -translate-y-1/2">search</span>
            <input type="text"
                   [(ngModel)]="searchTerm"
                   (keyup.enter)="loadMessages(0)"
                   placeholder="Search recipient, sender, subject, contact, or body..."
                   class="w-full pl-9 pr-3 py-2 text-sm bg-slate-50 border border-slate-200 rounded-xl text-slate-900 focus:outline-none focus:ring-2 focus:ring-blue-500/20 focus:border-blue-500" />
          </div>

          <select [(ngModel)]="channelFilter" (ngModelChange)="loadMessages(0)"
                  class="px-3 py-2 text-sm bg-slate-50 border border-slate-200 rounded-xl text-slate-700 focus:outline-none focus:border-blue-500">
            <option value="">All Channels</option>
            <option value="WHATSAPP">WhatsApp</option>
            <option value="EMAIL">Email</option>
            <option value="SMS">SMS</option>
            <option value="PHONE">Phone Call</option>
          </select>

          <select [(ngModel)]="directionFilter" (ngModelChange)="loadMessages(0)"
                  class="px-3 py-2 text-sm bg-slate-50 border border-slate-200 rounded-xl text-slate-700 focus:outline-none focus:border-blue-500">
            <option value="">All Directions</option>
            <option value="OUTBOUND">Outbound</option>
            <option value="INBOUND">Inbound</option>
          </select>

          <select [(ngModel)]="statusFilter" (ngModelChange)="loadMessages(0)"
                  class="px-3 py-2 text-sm bg-slate-50 border border-slate-200 rounded-xl text-slate-700 focus:outline-none focus:border-blue-500">
            <option value="">All Statuses</option>
            <option value="PENDING">Pending</option>
            <option value="SENT">Sent</option>
            <option value="DELIVERED">Delivered</option>
            <option value="READ">Read</option>
            <option value="RECEIVED">Received</option>
            <option value="FAILED">Failed</option>
          </select>

          <button (click)="resetFilters()"
                  class="px-3.5 py-2 text-sm font-medium text-slate-600 bg-slate-100 hover:bg-slate-200 rounded-xl transition">
            Reset
          </button>
        </div>

        <!-- Messages List -->
        <div class="bg-white border border-slate-200 rounded-2xl shadow-sm overflow-hidden">
          <div *ngIf="loading()" class="p-10 text-center text-sm text-slate-500">
            Loading omnichannel messages...
          </div>

          <div *ngIf="!loading() && messages().length === 0" class="p-12 text-center">
            <span class="material-symbols-outlined text-4xl text-slate-300">forum</span>
            <h3 class="text-base font-semibold text-slate-800 mt-2">No communications yet</h3>
            <p class="text-sm text-slate-500 mt-1">
              Compose an outbound message or simulate an inbound webhook reply to populate the inbox.
            </p>
          </div>

          <div *ngIf="!loading() && messages().length > 0" class="divide-y divide-slate-100">
            <div *ngFor="let msg of messages()" class="p-4 sm:p-5 hover:bg-slate-50/70 transition">
              <div class="flex flex-col lg:flex-row lg:items-start lg:justify-between gap-4">
                <div class="space-y-2 flex-1 min-w-0">
                  <!-- Badges -->
                  <div class="flex flex-wrap items-center gap-2">
                    <span [ngClass]="channelBadgeClass(msg.channel)"
                          class="inline-flex items-center gap-1 px-2.5 py-0.5 rounded-full text-xs font-semibold">
                      <span class="material-symbols-outlined text-[14px]">{{ channelIcon(msg.channel) }}</span>
                      {{ msg.channel }}
                    </span>

                    <span [ngClass]="msg.direction === 'INBOUND'
                            ? 'bg-emerald-50 text-emerald-700 border border-emerald-200'
                            : 'bg-slate-100 text-slate-700 border border-slate-200'"
                          class="inline-flex items-center gap-1 px-2 py-0.5 rounded-full text-xs font-medium">
                      <span class="material-symbols-outlined text-[13px]">
                        {{ msg.direction === 'INBOUND' ? 'call_received' : 'call_made' }}
                      </span>
                      {{ msg.direction }}
                    </span>

                    <span [ngClass]="statusBadgeClass(msg.status)"
                          class="px-2.5 py-0.5 rounded-full text-xs font-semibold">
                      {{ msg.status }}
                    </span>

                    <span *ngIf="msg.webhookSignatureValid"
                          class="inline-flex items-center gap-1 px-2 py-0.5 rounded-full text-[11px] font-medium bg-indigo-50 text-indigo-700 border border-indigo-200">
                      <span class="material-symbols-outlined text-[13px]">verified_user</span>
                      HMAC Verified
                    </span>

                    <span *ngIf="msg.contactName"
                          class="inline-flex items-center gap-1 px-2 py-0.5 rounded-full text-xs font-medium bg-blue-50 text-blue-700">
                      Contact: {{ msg.contactName }}
                    </span>
                  </div>

                  <!-- Addresses & Subject -->
                  <div class="text-sm text-slate-800 flex flex-wrap items-center gap-x-3 gap-y-1">
                    <span class="font-semibold">{{ msg.direction === 'INBOUND' ? msg.senderAddress : msg.recipientAddress }}</span>
                    <span *ngIf="msg.subject" class="text-slate-500">· {{ msg.subject }}</span>
                    <span *ngIf="msg.durationSeconds !== null && msg.durationSeconds !== undefined" class="text-xs text-slate-500">
                      ({{ msg.durationSeconds }}s call)
                    </span>
                  </div>

                  <!-- Body -->
                  <p class="text-sm text-slate-600 whitespace-pre-line break-words">{{ msg.body }}</p>

                  <!-- Error Banner (if FAILED) -->
                  <p *ngIf="msg.errorMessage"
                     class="text-xs font-medium text-rose-700 bg-rose-50 border border-rose-200 rounded-lg px-2.5 py-1.5">
                    Error: {{ msg.errorMessage }}
                  </p>

                  <!-- Meta Row -->
                  <div class="flex flex-wrap items-center gap-x-4 gap-y-1 text-xs text-slate-400 pt-1">
                    <span>Created {{ msg.createdAt | date:'medium' }}</span>
                    <span *ngIf="msg.providerMessageId">Provider ID: <code class="text-slate-500">{{ msg.providerMessageId }}</code></span>
                    <span *ngIf="msg.assignedToName">Owner: <strong class="text-slate-600">{{ msg.assignedToName }}</strong></span>
                    <span *ngIf="msg.deliveredAt">Delivered {{ msg.deliveredAt | date:'shortTime' }}</span>
                    <span *ngIf="msg.readAt">Read {{ msg.readAt | date:'shortTime' }}</span>
                  </div>
                </div>

                <!-- Actions -->
                <div class="flex flex-wrap lg:flex-col items-end gap-2 shrink-0">
                  <div *ngIf="msg.direction === 'OUTBOUND' && msg.providerMessageId" class="flex items-center gap-1.5">
                    <button *ngIf="msg.status === 'SENT' || msg.status === 'PENDING'"
                            (click)="triggerReceipt(msg, 'DELIVERED')"
                            class="px-2.5 py-1 text-xs font-medium rounded-lg bg-indigo-50 text-indigo-700 hover:bg-indigo-100 transition">
                      Receipt: Delivered
                    </button>
                    <button *ngIf="msg.status === 'SENT' || msg.status === 'DELIVERED'"
                            (click)="triggerReceipt(msg, 'READ')"
                            class="px-2.5 py-1 text-xs font-medium rounded-lg bg-emerald-50 text-emerald-700 hover:bg-emerald-100 transition">
                      Receipt: Read
                    </button>
                  </div>

                  <button *ngIf="canAssign()"
                          (click)="openAssignModal(msg)"
                          class="inline-flex items-center gap-1 px-2.5 py-1.5 text-xs font-medium rounded-lg border border-slate-200 bg-white text-slate-700 hover:bg-slate-50 transition">
                    <span class="material-symbols-outlined text-[14px]">person_add</span>
                    Assign Thread
                  </button>
                </div>
              </div>
            </div>
          </div>

          <!-- Pagination -->
          <div *ngIf="totalPages() > 1"
               class="px-5 py-3 bg-slate-50 border-t border-slate-200 flex items-center justify-between text-xs text-slate-600">
            <span>Page {{ currentPage() + 1 }} of {{ totalPages() }}</span>
            <div class="flex gap-2">
              <button [disabled]="currentPage() === 0"
                      (click)="loadMessages(currentPage() - 1)"
                      class="px-3 py-1.5 rounded-lg bg-white border border-slate-200 disabled:opacity-40">
                Previous
              </button>
              <button [disabled]="currentPage() + 1 >= totalPages()"
                      (click)="loadMessages(currentPage() + 1)"
                      class="px-3 py-1.5 rounded-lg bg-white border border-slate-200 disabled:opacity-40">
                Next
              </button>
            </div>
          </div>
        </div>
      </div>

      <!-- TAB 2: WEBHOOK AUDIT LOGS -->
      <div *ngIf="activeTab() === 'webhooks'" class="bg-white border border-slate-200 rounded-2xl shadow-sm overflow-hidden">
        <div class="px-5 py-4 border-b border-slate-200 flex items-center justify-between">
          <div>
            <h2 class="text-sm font-semibold text-slate-900">Webhook Verification &amp; Idempotency Log</h2>
            <p class="text-xs text-slate-500">Every inbound payload and delivery receipt verified via HMAC-SHA256.</p>
          </div>
          <button (click)="loadWebhookLogs(0)"
                  class="px-3 py-1.5 text-xs font-medium bg-slate-100 hover:bg-slate-200 text-slate-700 rounded-lg transition">
            Refresh
          </button>
        </div>

        <div *ngIf="webhookLogs().length === 0" class="p-10 text-center text-sm text-slate-500">
          No webhook events recorded yet.
        </div>

        <div *ngIf="webhookLogs().length > 0" class="overflow-x-auto">
          <table class="w-full text-left text-sm">
            <thead class="bg-slate-50 border-b border-slate-200 text-xs uppercase text-slate-500">
              <tr>
                <th class="px-4 py-3">Timestamp</th>
                <th class="px-4 py-3">Provider</th>
                <th class="px-4 py-3">Event Type</th>
                <th class="px-4 py-3">External Event ID</th>
                <th class="px-4 py-3">HMAC</th>
                <th class="px-4 py-3">Status</th>
                <th class="px-4 py-3">Detail</th>
              </tr>
            </thead>
            <tbody class="divide-y divide-slate-100">
              <tr *ngFor="let w of webhookLogs()" class="hover:bg-slate-50/60">
                <td class="px-4 py-3 text-xs text-slate-500 whitespace-nowrap">{{ w.createdAt | date:'medium' }}</td>
                <td class="px-4 py-3 font-medium text-slate-800">{{ w.provider }}</td>
                <td class="px-4 py-3 text-xs font-mono text-slate-600">{{ w.eventType }}</td>
                <td class="px-4 py-3 text-xs font-mono text-slate-500">{{ w.externalEventId || '-' }}</td>
                <td class="px-4 py-3">
                  <span [ngClass]="w.signatureValid ? 'bg-emerald-50 text-emerald-700' : 'bg-rose-50 text-rose-700'"
                        class="px-2 py-0.5 rounded-full text-xs font-semibold">
                    {{ w.signatureValid ? 'VALID' : 'INVALID' }}
                  </span>
                </td>
                <td class="px-4 py-3">
                  <span [ngClass]="w.processingStatus === 'PROCESSED'
                          ? 'bg-blue-50 text-blue-700'
                          : 'bg-rose-50 text-rose-700'"
                        class="px-2 py-0.5 rounded-full text-xs font-semibold">
                    {{ w.processingStatus }}
                  </span>
                </td>
                <td class="px-4 py-3 text-xs text-slate-500">{{ w.errorDetail || 'Processed' }}</td>
              </tr>
            </tbody>
          </table>
        </div>
      </div>
    </div>

    <!-- COMPOSE MODAL -->
    <div *ngIf="composeOpen" class="fixed inset-0 z-50 flex items-center justify-center bg-slate-900/40 backdrop-blur-xs p-4">
      <div class="bg-white border border-slate-200 rounded-2xl shadow-xl w-full max-w-lg p-6 space-y-4">
        <div class="flex items-center justify-between">
          <h2 class="text-lg font-bold text-slate-900">Compose Omnichannel Message</h2>
          <button (click)="composeOpen = false" class="text-slate-400 hover:text-slate-700">
            <span class="material-symbols-outlined">close</span>
          </button>
        </div>

        <div class="space-y-3">
          <div class="grid grid-cols-2 gap-3">
            <div>
              <label class="block text-xs font-semibold text-slate-600 mb-1">Channel *</label>
              <select [(ngModel)]="composeForm.channel" (ngModelChange)="onComposeContactOrChannelChange()"
                      class="w-full px-3 py-2 text-sm border border-slate-200 rounded-xl bg-slate-50 text-slate-900">
                <option value="WHATSAPP">WhatsApp</option>
                <option value="EMAIL">Email</option>
                <option value="SMS">SMS</option>
                <option value="PHONE">Phone Call Log</option>
              </select>
            </div>
            <div>
              <label class="block text-xs font-semibold text-slate-600 mb-1">Link Contact (Optional)</label>
              <select [(ngModel)]="composeForm.contactId" (ngModelChange)="onComposeContactOrChannelChange()"
                      class="w-full px-3 py-2 text-sm border border-slate-200 rounded-xl bg-slate-50 text-slate-900">
                <option [ngValue]="null">None / Manual</option>
                <option *ngFor="let c of contacts()" [ngValue]="c.id">{{ c.fullName }}</option>
              </select>
            </div>
          </div>

          <div *ngIf="composeForm.channel === 'WHATSAPP'"
               class="rounded-xl border border-emerald-200 bg-emerald-50/70 p-3 space-y-2">
            <label class="block text-xs font-semibold text-emerald-900">WhatsApp Delivery Type</label>
            <select [(ngModel)]="composeForm.templateName" (ngModelChange)="onWhatsAppTemplateChange()"
                    class="w-full px-3 py-2 text-sm border border-emerald-200 rounded-xl bg-white text-slate-900">
              <option value="">Free-Form Text (Twilio Sandbox or active 24h Meta chat)</option>
              <option value="hello_world">Meta Free Test Starter Template (hello_world)</option>
            </select>
            <p class="text-[11px] text-emerald-800 leading-relaxed">
              <strong>Twilio Sandbox:</strong> Send <strong>"Hi"</strong> once from your phone to the Twilio sandbox number after joining so 24h Free-Form Text opens cleanly (otherwise Twilio asks for a <code>ContentSid</code>). <strong>Meta Cloud API:</strong> Send <strong>hello_world</strong> first.
            </p>
            <input *ngIf="summary()?.gatewayMode?.includes('LIVE_TWILIO_WHATSAPP') && composeForm.templateName !== 'hello_world'"
                   type="text"
                   [(ngModel)]="composeForm.templateName"
                   placeholder="Optional Twilio ContentSid (e.g. HXb5b6... if outside 24h window)"
                   class="w-full px-3 py-1.5 text-xs border border-emerald-200 rounded-lg bg-white text-slate-800" />
          </div>

          <div *ngIf="composeForm.channel === 'EMAIL'"
               class="rounded-xl border px-3 py-2 text-[11px] leading-relaxed"
               [ngClass]="summary()?.gatewayMode?.includes('LIVE_SMTP_EMAIL')
                 ? 'border-indigo-200 bg-indigo-50/70 text-indigo-900'
                 : 'border-amber-200 bg-amber-50/70 text-amber-900'">
            <ng-container *ngIf="summary()?.gatewayMode?.includes('LIVE_SMTP_EMAIL'); else emailMockHint">
              <strong>Live SMTP Email Active:</strong> Messages sent here will be delivered directly to the recipient's inbox via SMTP.
            </ng-container>
            <ng-template #emailMockHint>
              <strong>SMTP Mock Fallback:</strong> Email sending is currently simulated in logs until Gmail/SMTP credentials and <code>app.communications.email.enabled: true</code> are set in backend config.
            </ng-template>
          </div>

          <div>
            <label class="block text-xs font-semibold text-slate-600 mb-1">Recipient Address (Phone or Email) *</label>
            <input type="text" [(ngModel)]="composeForm.recipientAddress"
                   placeholder="+919876543210 or client@company.com"
                   class="w-full px-3 py-2 text-sm border border-slate-200 rounded-xl bg-slate-50 text-slate-900" />
          </div>

          <div *ngIf="composeForm.channel === 'EMAIL'">
            <label class="block text-xs font-semibold text-slate-600 mb-1">Email Subject</label>
            <input type="text" [(ngModel)]="composeForm.subject"
                   placeholder="Follow-up on enterprise quotation"
                   class="w-full px-3 py-2 text-sm border border-slate-200 rounded-xl bg-slate-50 text-slate-900" />
          </div>

          <div *ngIf="composeForm.channel === 'PHONE'">
            <label class="block text-xs font-semibold text-slate-600 mb-1">Call Duration (Seconds)</label>
            <input type="number" min="0" [(ngModel)]="composeForm.durationSeconds"
                   class="w-full px-3 py-2 text-sm border border-slate-200 rounded-xl bg-slate-50 text-slate-900" />
          </div>

          <div>
            <label class="block text-xs font-semibold text-slate-600 mb-1">Message / Call Notes *</label>
            <textarea rows="4" [(ngModel)]="composeForm.body"
                      placeholder="Write your message or call summary..."
                      class="w-full px-3 py-2 text-sm border border-slate-200 rounded-xl bg-slate-50 text-slate-900"></textarea>
          </div>
        </div>

        <div class="flex justify-end gap-2 pt-2">
          <button (click)="composeOpen = false"
                  class="px-4 py-2 text-sm font-medium text-slate-600 bg-slate-100 rounded-xl hover:bg-slate-200">
            Cancel
          </button>
          <button (click)="submitCompose()" [disabled]="submitting()"
                  class="px-4 py-2 text-sm font-semibold text-white bg-blue-600 rounded-xl hover:bg-blue-700 disabled:opacity-50">
            {{ submitting() ? 'Dispatching...' : 'Send Now' }}
          </button>
        </div>
      </div>
    </div>

    <!-- SIMULATE INBOUND MODAL -->
    <div *ngIf="simulateOpen" class="fixed inset-0 z-50 flex items-center justify-center bg-slate-900/40 backdrop-blur-xs p-4">
      <div class="bg-white border border-slate-200 rounded-2xl shadow-xl w-full max-w-lg p-6 space-y-4">
        <div class="flex items-center justify-between">
          <div>
            <h2 class="text-lg font-bold text-slate-900">Simulate HMAC-Signed Inbound Reply</h2>
            <p class="text-xs text-slate-500">Tests signature verification, contact auto-matching &amp; notifications.</p>
          </div>
          <button (click)="simulateOpen = false" class="text-slate-400 hover:text-slate-700">
            <span class="material-symbols-outlined">close</span>
          </button>
        </div>

        <div class="space-y-3">
          <div class="grid grid-cols-2 gap-3">
            <div>
              <label class="block text-xs font-semibold text-slate-600 mb-1">Channel *</label>
              <select [(ngModel)]="simulateForm.channel"
                      class="w-full px-3 py-2 text-sm border border-slate-200 rounded-xl bg-slate-50 text-slate-900">
                <option value="WHATSAPP">WhatsApp</option>
                <option value="EMAIL">Email</option>
                <option value="SMS">SMS</option>
              </select>
            </div>
            <div>
              <label class="block text-xs font-semibold text-slate-600 mb-1">From Contact (Auto-fill)</label>
              <select [(ngModel)]="simulateForm.contactId" (ngModelChange)="onSimulateContactChange()"
                      class="w-full px-3 py-2 text-sm border border-slate-200 rounded-xl bg-slate-50 text-slate-900">
                <option [ngValue]="null">Custom Sender</option>
                <option *ngFor="let c of contacts()" [ngValue]="c.id">{{ c.fullName }}</option>
              </select>
            </div>
          </div>

          <div>
            <label class="block text-xs font-semibold text-slate-600 mb-1">Sender Address *</label>
            <input type="text" [(ngModel)]="simulateForm.senderAddress"
                   placeholder="+919876543210 or neha@acme.com"
                   class="w-full px-3 py-2 text-sm border border-slate-200 rounded-xl bg-slate-50 text-slate-900" />
          </div>

          <div>
            <label class="block text-xs font-semibold text-slate-600 mb-1">Inbound Message Body *</label>
            <textarea rows="3" [(ngModel)]="simulateForm.body"
                      placeholder="Yes, please share the revised pricing sheet by EOD."
                      class="w-full px-3 py-2 text-sm border border-slate-200 rounded-xl bg-slate-50 text-slate-900"></textarea>
          </div>
        </div>

        <div class="flex justify-end gap-2 pt-2">
          <button (click)="simulateOpen = false"
                  class="px-4 py-2 text-sm font-medium text-slate-600 bg-slate-100 rounded-xl hover:bg-slate-200">
            Cancel
          </button>
          <button (click)="submitSimulateInbound()" [disabled]="submitting()"
                  class="px-4 py-2 text-sm font-semibold text-white bg-emerald-600 rounded-xl hover:bg-emerald-700 disabled:opacity-50">
            {{ submitting() ? 'Processing...' : 'Trigger Webhook' }}
          </button>
        </div>
      </div>
    </div>

    <!-- ASSIGN THREAD MODAL -->
    <div *ngIf="assignTarget" class="fixed inset-0 z-50 flex items-center justify-center bg-slate-900/40 backdrop-blur-xs p-4">
      <div class="bg-white border border-slate-200 rounded-2xl shadow-xl w-full max-w-md p-6 space-y-4">
        <div class="flex items-center justify-between">
          <h2 class="text-lg font-bold text-slate-900">Assign Conversation</h2>
          <button (click)="assignTarget = null" class="text-slate-400 hover:text-slate-700">
            <span class="material-symbols-outlined">close</span>
          </button>
        </div>

        <p class="text-xs text-slate-500">
          Thread #{{ assignTarget.id }} ({{ assignTarget.channel }} · {{ assignTarget.direction === 'INBOUND' ? assignTarget.senderAddress : assignTarget.recipientAddress }})
        </p>

        <div>
          <label class="block text-xs font-semibold text-slate-600 mb-1">Assign To Team Member *</label>
          <select [(ngModel)]="assignUserId"
                  class="w-full px-3 py-2 text-sm border border-slate-200 rounded-xl bg-slate-50 text-slate-900">
            <option [ngValue]="null">Select user...</option>
            <option *ngFor="let u of users()" [ngValue]="u.id">
              {{ u.firstName }} {{ u.lastName }} ({{ u.role }})
            </option>
          </select>
        </div>

        <div class="flex justify-end gap-2 pt-2">
          <button (click)="assignTarget = null"
                  class="px-4 py-2 text-sm font-medium text-slate-600 bg-slate-100 rounded-xl hover:bg-slate-200">
            Cancel
          </button>
          <button (click)="submitAssign()" [disabled]="submitting() || !assignUserId"
                  class="px-4 py-2 text-sm font-semibold text-white bg-blue-600 rounded-xl hover:bg-blue-700 disabled:opacity-50">
            Confirm Assign
          </button>
        </div>
      </div>
    </div>
  `
})
export class CommunicationInboxComponent implements OnInit {
  private readonly commService = inject(CommunicationService);
  private readonly contactService = inject(ContactService);
  private readonly userService = inject(UserService);
  private readonly userContext = inject(UserContextService);
  private readonly snack = inject(MatSnackBar);

  messages = signal<CommunicationMessageResponse[]>([]);
  summary = signal<CommunicationSummaryResponse | null>(null);
  webhookLogs = signal<WebhookLogResponse[]>([]);
  contacts = signal<ContactResponse[]>([]);
  users = signal<User[]>([]);

  loading = signal(false);
  submitting = signal(false);
  activeTab = signal<'messages' | 'webhooks'>('messages');
  currentPage = signal(0);
  totalPages = signal(0);

  searchTerm = '';
  channelFilter: CommunicationChannel | '' = '';
  directionFilter: MessageDirection | '' = '';
  statusFilter: DeliveryStatus | '' = '';

  composeOpen = false;
  simulateOpen = false;
  assignTarget: CommunicationMessageResponse | null = null;
  assignUserId: number | null = null;

  composeForm: {
    channel: CommunicationChannel;
    recipientAddress: string;
    subject: string;
    body: string;
    durationSeconds: number | null;
    templateName: string;
    contactId: number | null;
  } = {
    channel: 'WHATSAPP',
    recipientAddress: '',
    subject: '',
    body: 'Hello World (Meta WhatsApp Test Template)',
    durationSeconds: null,
    templateName: 'hello_world',
    contactId: null
  };

  simulateForm: {
    channel: CommunicationChannel;
    senderAddress: string;
    body: string;
    contactId: number | null;
  } = {
    channel: 'WHATSAPP',
    senderAddress: '',
    body: '',
    contactId: null
  };

  canViewWebhookLogs = computed(() => this.userContext.isSuperAdmin() || this.userContext.isAdmin());
  canAssign = computed(() => this.userContext.isSuperAdmin() || this.userContext.isAdmin() || this.userContext.isTeamLead());

  ngOnInit(): void {
    this.loadSummary();
    this.loadMessages(0);
    this.loadDropdownData();
  }

  switchTab(tab: 'messages' | 'webhooks'): void {
    this.activeTab.set(tab);
    if (tab === 'webhooks') {
      this.loadWebhookLogs(0);
    }
  }

  loadSummary(): void {
    this.commService.getSummary().subscribe({
      next: res => this.summary.set(res.data ?? null),
      error: () => {}
    });
  }

  loadMessages(page: number): void {
    this.loading.set(true);
    this.commService.listMessages(
      page,
      20,
      this.searchTerm,
      this.channelFilter,
      this.directionFilter,
      this.statusFilter
    ).subscribe({
      next: res => {
        this.messages.set(res.data?.content ?? []);
        this.currentPage.set(res.data?.page ?? 0);
        this.totalPages.set(res.data?.totalPages ?? 0);
        this.loading.set(false);
      },
      error: () => {
        this.loading.set(false);
        this.snack.open('Failed to load communications', 'Close', { duration: 3000 });
      }
    });
  }

  loadWebhookLogs(page: number): void {
    this.commService.listWebhookLogs(page, 30).subscribe({
      next: res => this.webhookLogs.set(res.data?.content ?? []),
      error: () => this.snack.open('Failed to load webhook audit logs', 'Close', { duration: 3000 })
    });
  }

  loadDropdownData(): void {
    this.contactService.getContacts(0, 50, undefined, false).subscribe({
      next: res => this.contacts.set(res.data?.content ?? []),
      error: () => {}
    });

    if (this.canAssign()) {
      this.userService.getUsers(0, 50, undefined, undefined, undefined, true).subscribe({
        next: res => this.users.set(res.data?.content ?? []),
        error: () => {}
      });
    }
  }

  resetFilters(): void {
    this.searchTerm = '';
    this.channelFilter = '';
    this.directionFilter = '';
    this.statusFilter = '';
    this.loadMessages(0);
  }

  openCompose(): void {
    const isMetaLive = !!this.summary()?.gatewayMode?.includes('LIVE_WHATSAPP');
    this.composeForm = {
      channel: 'WHATSAPP',
      recipientAddress: '',
      subject: '',
      body: isMetaLive ? 'Hello World (Meta WhatsApp Test Template)' : 'Hello from Enterprise CRM!',
      durationSeconds: null,
      templateName: isMetaLive ? 'hello_world' : '',
      contactId: null
    };
    this.composeOpen = true;
  }

  onWhatsAppTemplateChange(): void {
    if (this.composeForm.templateName === 'hello_world' && !this.composeForm.body.trim()) {
      this.composeForm.body = 'Hello World (Meta WhatsApp Test Template)';
    }
  }

  onComposeContactOrChannelChange(): void {
    if (this.composeForm.channel !== 'WHATSAPP' && this.composeForm.body === 'Hello World (Meta WhatsApp Test Template)') {
      this.composeForm.body = '';
    } else if (
      this.composeForm.channel === 'WHATSAPP' &&
      this.composeForm.templateName === 'hello_world' &&
      !this.composeForm.body.trim()
    ) {
      this.composeForm.body = 'Hello World (Meta WhatsApp Test Template)';
    }

    if (!this.composeForm.contactId) return;
    const contact = this.contacts().find(c => c.id === this.composeForm.contactId);
    if (!contact) return;

    if (this.composeForm.channel === 'EMAIL') {
      this.composeForm.recipientAddress = contact.email || this.composeForm.recipientAddress;
    } else if (contact.phone) {
      this.composeForm.recipientAddress = contact.phone;
    }
  }

  submitCompose(): void {
    const recipient = this.composeForm.recipientAddress.trim();
    const body = this.composeForm.body.trim();
    if (!recipient || !body) {
      this.snack.open('Recipient and message body are required', 'Close', { duration: 3000 });
      return;
    }
    if (this.composeForm.channel === 'EMAIL' && !recipient.includes('@')) {
      this.snack.open('Please enter a valid recipient email address', 'Close', { duration: 3000 });
      return;
    }

    this.submitting.set(true);
    this.commService.sendMessage({
      channel: this.composeForm.channel,
      recipientAddress: this.composeForm.recipientAddress.trim(),
      subject: this.composeForm.channel === 'EMAIL' ? this.composeForm.subject.trim() : null,
      body: this.composeForm.body.trim(),
      durationSeconds: this.composeForm.channel === 'PHONE' ? this.composeForm.durationSeconds : null,
      templateName: this.composeForm.channel === 'WHATSAPP' && this.composeForm.templateName ? this.composeForm.templateName : null,
      templateLanguage: this.composeForm.channel === 'WHATSAPP' && this.composeForm.templateName ? 'en_US' : null,
      contactId: this.composeForm.contactId
    }).subscribe({
      next: res => {
        this.submitting.set(false);
        this.composeOpen = false;
        const msg = res.data;
        if (msg?.status === 'FAILED') {
          this.snack.open(`Dispatch failed: ${msg.errorMessage || 'Gateway rejected message'}`, 'Close', { duration: 4500 });
        } else {
          this.snack.open('Message dispatched via gateway', 'Close', { duration: 2500 });
        }
        this.loadSummary();
        this.loadMessages(0);
      },
      error: () => {
        this.submitting.set(false);
        this.snack.open('Failed to dispatch message', 'Close', { duration: 3000 });
      }
    });
  }

  openSimulateInbound(): void {
    this.simulateForm = {
      channel: 'WHATSAPP',
      senderAddress: '',
      body: '',
      contactId: null
    };
    this.simulateOpen = true;
  }

  onSimulateContactChange(): void {
    if (!this.simulateForm.contactId) return;
    const contact = this.contacts().find(c => c.id === this.simulateForm.contactId);
    if (!contact) return;
    this.simulateForm.senderAddress = this.simulateForm.channel === 'EMAIL'
      ? (contact.email || '')
      : (contact.phone || contact.email || '');
  }

  submitSimulateInbound(): void {
    if (!this.simulateForm.senderAddress.trim() || !this.simulateForm.body.trim()) {
      this.snack.open('Sender address and body are required', 'Close', { duration: 3000 });
      return;
    }

    this.submitting.set(true);
    this.commService.simulateInbound({
      channel: this.simulateForm.channel,
      senderAddress: this.simulateForm.senderAddress.trim(),
      body: this.simulateForm.body.trim(),
      contactId: this.simulateForm.contactId
    }).subscribe({
      next: () => {
        this.submitting.set(false);
        this.simulateOpen = false;
        this.snack.open('Inbound webhook verified & processed', 'Close', { duration: 2500 });
        this.loadSummary();
        this.loadMessages(0);
      },
      error: () => {
        this.submitting.set(false);
        this.snack.open('Failed to simulate inbound webhook', 'Close', { duration: 3000 });
      }
    });
  }

  triggerReceipt(msg: CommunicationMessageResponse, status: DeliveryStatus): void {
    if (!msg.providerMessageId) return;
    this.commService.simulateReceipt({
      providerMessageId: msg.providerMessageId,
      status
    }).subscribe({
      next: () => {
        this.snack.open(`Delivery receipt updated to ${status}`, 'Close', { duration: 2000 });
        this.loadSummary();
        this.loadMessages(this.currentPage());
      },
      error: () => this.snack.open('Failed to update receipt', 'Close', { duration: 3000 })
    });
  }

  openAssignModal(msg: CommunicationMessageResponse): void {
    this.assignTarget = msg;
    this.assignUserId = msg.assignedToId ?? null;
  }

  submitAssign(): void {
    if (!this.assignTarget || !this.assignUserId) return;
    this.submitting.set(true);
    this.commService.assignConversation(this.assignTarget.id, this.assignUserId).subscribe({
      next: () => {
        this.submitting.set(false);
        this.assignTarget = null;
        this.snack.open('Conversation assigned & user notified', 'Close', { duration: 2500 });
        this.loadMessages(this.currentPage());
      },
      error: () => {
        this.submitting.set(false);
        this.snack.open('Failed to assign conversation', 'Close', { duration: 3000 });
      }
    });
  }

  channelIcon(channel: CommunicationChannel): string {
    switch (channel) {
      case 'WHATSAPP': return 'chat';
      case 'EMAIL': return 'mail';
      case 'SMS': return 'sms';
      case 'PHONE': return 'call';
    }
  }

  channelBadgeClass(channel: CommunicationChannel): string {
    switch (channel) {
      case 'WHATSAPP': return 'bg-emerald-50 text-emerald-700 border border-emerald-200';
      case 'EMAIL': return 'bg-blue-50 text-blue-700 border border-blue-200';
      case 'SMS': return 'bg-amber-50 text-amber-700 border border-amber-200';
      case 'PHONE': return 'bg-purple-50 text-purple-700 border border-purple-200';
    }
  }

  statusBadgeClass(status: DeliveryStatus): string {
    switch (status) {
      case 'DELIVERED':
      case 'READ':
      case 'RECEIVED':
        return 'bg-emerald-50 text-emerald-700';
      case 'SENT':
      case 'PENDING':
        return 'bg-blue-50 text-blue-700';
      case 'FAILED':
        return 'bg-rose-50 text-rose-700';
    }
  }
}
