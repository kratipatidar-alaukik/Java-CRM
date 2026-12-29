import { Component, OnInit, inject, ChangeDetectionStrategy } from '@angular/core';
import { CommonModule } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { ActivatedRoute } from '@angular/router';
import { TaskService } from '../../../core/services/task.service';
import { ContactService } from '../../../core/services/contact.service';
import { UserService } from '../../../core/services/user.service';
import { UserContextService } from '../../../core/services/user-context.service';
import {
  FollowUpResponse,
  FollowUpType,
  TaskPriority,
  TaskResponse,
  TaskStatus
} from '../../../core/models/task.model';
import { ContactSummaryResponse } from '../../../core/models/contact.model';
import { User } from '../../../core/models/user.model';

@Component({
  changeDetection: ChangeDetectionStrategy.Eager,
  selector: 'app-task-list',
  standalone: true,
  imports: [CommonModule, FormsModule],
  template: `
    <div class="space-y-6 max-w-[1400px] mx-auto text-slate-900">

      <!-- Header -->
      <div class="flex flex-wrap items-end justify-between gap-4">
        <div>
          <p class="text-sm font-medium text-blue-700">Productivity</p>
          <h2 class="mt-1 text-2xl font-semibold tracking-tight text-slate-950">Tasks &amp; Follow-ups</h2>
          <p class="mt-1 text-sm text-slate-500">Track action items, overdue reminders, and customer follow-up schedules</p>
        </div>

        <div class="flex items-center gap-3">
          <div class="bg-slate-100 border border-slate-200 p-1 rounded-xl flex items-center gap-1">
            <button
              (click)="switchTab('TASKS')"
              [ngClass]="activeTab === 'TASKS' ? 'bg-white text-blue-700 font-semibold shadow-xs' : 'text-slate-600 hover:text-slate-900'"
              class="px-3.5 py-1.5 rounded-lg text-xs transition">
              Tasks
            </button>
            <button
              (click)="switchTab('FOLLOW_UPS')"
              [ngClass]="activeTab === 'FOLLOW_UPS' ? 'bg-white text-blue-700 font-semibold shadow-xs' : 'text-slate-600 hover:text-slate-900'"
              class="px-3.5 py-1.5 rounded-lg text-xs transition">
              Follow-ups
            </button>
          </div>

          <button
            *ngIf="activeTab === 'TASKS'"
            (click)="openTaskModal()"
            class="bg-blue-700 hover:bg-blue-800 text-white font-semibold text-sm px-4 py-2.5 rounded-xl shadow-sm flex items-center gap-1.5 transition">
            <span class="material-symbols-outlined text-base">add_task</span>
            New Task
          </button>

          <button
            *ngIf="activeTab === 'FOLLOW_UPS'"
            (click)="openFollowUpModal()"
            class="bg-blue-700 hover:bg-blue-800 text-white font-semibold text-sm px-4 py-2.5 rounded-xl shadow-sm flex items-center gap-1.5 transition">
            <span class="material-symbols-outlined text-base">event_repeat</span>
            Schedule Follow-up
          </button>
        </div>
      </div>

      <!-- Banners -->
      <div *ngIf="bannerError" class="p-3.5 rounded-xl bg-rose-50 border border-rose-200 text-rose-700 text-xs flex items-center justify-between">
        <span>{{ bannerError }}</span>
        <button (click)="bannerError = ''" class="font-semibold hover:text-rose-900">✕</button>
      </div>
      <div *ngIf="bannerSuccess" class="p-3.5 rounded-xl bg-emerald-50 border border-emerald-200 text-emerald-800 text-xs flex items-center justify-between">
        <span>{{ bannerSuccess }}</span>
        <button (click)="bannerSuccess = ''" class="font-semibold hover:text-emerald-950">✕</button>
      </div>

      <!-- TAB 1: TASKS -->
      <div *ngIf="activeTab === 'TASKS'" class="space-y-4">
        <div class="bg-white border border-slate-200/80 rounded-2xl p-4 shadow-xs flex flex-wrap items-center justify-between gap-3">
          <div class="flex items-center gap-2 w-full sm:w-80">
            <input
              type="text"
              [(ngModel)]="searchQuery"
              (keyup.enter)="taskPage = 0; loadTasks()"
              placeholder="Search task title..."
              class="w-full bg-white border border-slate-200 rounded-xl px-3.5 py-2 text-sm text-slate-800 placeholder-slate-400 focus:outline-none focus:border-blue-500 focus:ring-2 focus:ring-blue-100"
            />
            <button (click)="taskPage = 0; loadTasks()" class="bg-slate-100 hover:bg-slate-200 border border-slate-200 text-slate-700 font-medium text-xs px-3.5 py-2.5 rounded-xl">Search</button>
          </div>

          <div class="flex flex-wrap items-center gap-3">
            <select [(ngModel)]="statusFilter" (change)="taskPage = 0; loadTasks()" class="bg-white border border-slate-200 text-xs text-slate-700 rounded-xl px-3 py-2.5">
              <option value="">All Statuses</option>
              <option value="PENDING">PENDING</option>
              <option value="IN_PROGRESS">IN_PROGRESS</option>
              <option value="COMPLETED">COMPLETED</option>
              <option value="CANCELLED">CANCELLED</option>
            </select>

            <select [(ngModel)]="priorityFilter" (change)="taskPage = 0; loadTasks()" class="bg-white border border-slate-200 text-xs text-slate-700 rounded-xl px-3 py-2.5">
              <option value="">All Priorities</option>
              <option value="LOW">LOW</option>
              <option value="MEDIUM">MEDIUM</option>
              <option value="HIGH">HIGH</option>
              <option value="URGENT">URGENT</option>
            </select>

            <label class="flex items-center gap-2 text-xs font-medium text-rose-700 cursor-pointer bg-rose-50 border border-rose-200 px-3 py-2 rounded-xl">
              <input type="checkbox" [(ngModel)]="overdueOnly" (change)="taskPage = 0; loadTasks()" class="rounded border-rose-300 text-rose-600 accent-rose-600">
              <span>Overdue Only</span>
            </label>
          </div>
        </div>

        <div class="bg-white border border-slate-200/80 rounded-2xl overflow-hidden shadow-xs">
          <div *ngIf="isLoading" class="p-10 text-center text-sm text-slate-500">Loading tasks...</div>
          <div *ngIf="!isLoading && tasks.length === 0" class="p-12 text-center text-sm text-slate-500">No tasks found.</div>

          <div *ngIf="!isLoading && tasks.length > 0" class="overflow-x-auto">
            <table class="w-full text-left text-xs text-slate-700">
              <thead class="text-[11px] font-semibold text-slate-500 uppercase bg-slate-50 border-b border-slate-200">
                <tr>
                  <th class="py-3.5 px-5">Task</th>
                  <th class="py-3.5 px-5">Contact</th>
                  <th class="py-3.5 px-5">Assignee</th>
                  <th class="py-3.5 px-5">Priority</th>
                  <th class="py-3.5 px-5">Due Date</th>
                  <th class="py-3.5 px-5">Status</th>
                  <th class="py-3.5 px-5 text-right">Actions</th>
                </tr>
              </thead>
              <tbody class="divide-y divide-slate-100">
                <tr *ngFor="let t of tasks" class="hover:bg-slate-50/80 transition">
                  <td class="py-3.5 px-5">
                    <p class="font-semibold text-slate-900">{{ t.title }}</p>
                    <p class="text-[11px] text-slate-500 truncate max-w-xs">{{ t.description || '—' }}</p>
                  </td>
                  <td class="py-3.5 px-5 text-slate-700">{{ t.contactName || '—' }}</td>
                  <td class="py-3.5 px-5 text-slate-700">{{ t.assigneeName }}</td>
                  <td class="py-3.5 px-5">
                    <span [ngClass]="getPriorityClass(t.priority)" class="border text-[10px] px-2.5 py-0.5 rounded-full font-semibold">
                      {{ t.priority }}
                    </span>
                  </td>
                  <td class="py-3.5 px-5">
                    <span [ngClass]="t.overdue ? 'text-rose-700 font-semibold' : 'text-slate-700'">
                      {{ t.dueDate | date:'short' }}
                    </span>
                    <span *ngIf="t.overdue" class="ml-1.5 bg-rose-50 text-rose-700 border border-rose-200 text-[10px] px-1.5 py-0.5 rounded font-medium">Overdue</span>
                  </td>
                  <td class="py-3.5 px-5">
                    <span [ngClass]="getStatusClass(t.status)" class="border text-[10px] px-2.5 py-0.5 rounded-full font-semibold">
                      {{ t.status }}
                    </span>
                  </td>
                  <td class="py-3.5 px-5 text-right">
                    <div class="inline-flex items-center gap-2" *ngIf="t.status !== 'COMPLETED' && t.status !== 'CANCELLED'">
                      <button *ngIf="t.status === 'PENDING'" (click)="changeStatus(t, 'IN_PROGRESS')" class="text-blue-700 hover:bg-blue-50 border border-blue-200 px-2.5 py-1 rounded-lg text-[11px] font-semibold">
                        Start
                      </button>
                      <button (click)="changeStatus(t, 'COMPLETED')" class="text-emerald-700 hover:bg-emerald-50 border border-emerald-200 px-2.5 py-1 rounded-lg text-[11px] font-semibold">
                        Complete
                      </button>
                    </div>
                  </td>
                </tr>
              </tbody>
            </table>
          </div>
        </div>
      </div>

      <!-- TAB 2: FOLLOW-UPS -->
      <div *ngIf="activeTab === 'FOLLOW_UPS'" class="bg-white border border-slate-200/80 rounded-2xl overflow-hidden shadow-xs">
        <div *ngIf="isLoading" class="p-10 text-center text-sm text-slate-500">Loading follow-ups...</div>
        <div *ngIf="!isLoading && followUps.length === 0" class="p-12 text-center text-sm text-slate-500">No follow-ups scheduled yet.</div>

        <div *ngIf="!isLoading && followUps.length > 0" class="overflow-x-auto">
          <table class="w-full text-left text-xs text-slate-700">
            <thead class="text-[11px] font-semibold text-slate-500 uppercase bg-slate-50 border-b border-slate-200">
              <tr>
                <th class="py-3.5 px-5">Channel</th>
                <th class="py-3.5 px-5">Contact</th>
                <th class="py-3.5 px-5">Notes</th>
                <th class="py-3.5 px-5">Scheduled For</th>
                <th class="py-3.5 px-5">Assigned To</th>
                <th class="py-3.5 px-5">Status</th>
                <th class="py-3.5 px-5 text-right">Action</th>
              </tr>
            </thead>
            <tbody class="divide-y divide-slate-100">
              <tr *ngFor="let fu of followUps" class="hover:bg-slate-50/80 transition">
                <td class="py-3.5 px-5">
                  <span class="bg-blue-50 text-blue-700 border border-blue-200 text-[10px] px-2.5 py-0.5 rounded-full font-semibold">{{ fu.type }}</span>
                </td>
                <td class="py-3.5 px-5 font-medium text-slate-900">{{ fu.contactName || '—' }}</td>
                <td class="py-3.5 px-5 text-slate-500 max-w-xs truncate">{{ fu.notes || '—' }}</td>
                <td class="py-3.5 px-5 text-slate-700">{{ fu.scheduledAt | date:'short' }}</td>
                <td class="py-3.5 px-5 text-slate-700">{{ fu.assignedToName }}</td>
                <td class="py-3.5 px-5">
                  <span *ngIf="fu.completedAt" class="bg-emerald-50 text-emerald-700 border border-emerald-200 text-[10px] px-2.5 py-0.5 rounded-full font-semibold">Completed</span>
                  <span *ngIf="!fu.completedAt" class="bg-amber-50 text-amber-700 border border-amber-200 text-[10px] px-2.5 py-0.5 rounded-full font-semibold">Pending</span>
                </td>
                <td class="py-3.5 px-5 text-right">
                  <button *ngIf="!fu.completedAt" (click)="markFollowUpDone(fu)" class="text-emerald-700 hover:bg-emerald-50 border border-emerald-200 px-2.5 py-1 rounded-lg text-[11px] font-semibold">
                    Mark Done
                  </button>
                </td>
              </tr>
            </tbody>
          </table>
        </div>
      </div>

      <!-- NEW TASK MODAL -->
      <div *ngIf="showTaskModal" class="fixed inset-0 z-50 flex items-center justify-center bg-slate-950/45 backdrop-blur-xs p-4">
        <div class="bg-white border border-slate-200 rounded-2xl w-full max-w-md p-6 shadow-2xl text-slate-900">
          <div class="flex items-center justify-between mb-4 pb-3 border-b border-slate-200">
            <h3 class="text-lg font-semibold text-slate-950">Create Task</h3>
            <button (click)="showTaskModal = false" class="text-slate-400 hover:text-slate-700">✕</button>
          </div>
          <div *ngIf="modalError" class="mb-4 p-3 rounded-xl bg-rose-50 border border-rose-200 text-rose-700 text-xs">{{ modalError }}</div>

          <form (ngSubmit)="saveTask()" class="space-y-3.5">
            <div>
              <label class="block text-xs font-medium text-slate-700 mb-1">Task Title *</label>
              <input type="text" [(ngModel)]="taskForm.title" name="title" required class="w-full bg-white border border-slate-300 rounded-xl px-3 py-2 text-xs text-slate-900 focus:outline-none focus:border-blue-600 focus:ring-2 focus:ring-blue-100">
            </div>

            <div class="grid grid-cols-2 gap-3">
              <div>
                <label class="block text-xs font-medium text-slate-700 mb-1">Priority *</label>
                <select [(ngModel)]="taskForm.priority" name="priority" class="w-full bg-white border border-slate-300 rounded-xl px-3 py-2 text-xs text-slate-900 focus:outline-none focus:border-blue-600">
                  <option value="LOW">LOW</option>
                  <option value="MEDIUM">MEDIUM</option>
                  <option value="HIGH">HIGH</option>
                  <option value="URGENT">URGENT</option>
                </select>
              </div>
              <div>
                <label class="block text-xs font-medium text-slate-700 mb-1">Due Date &amp; Time *</label>
                <input type="datetime-local" [(ngModel)]="taskForm.dueDateLocal" name="dueDate" required class="w-full bg-white border border-slate-300 rounded-xl px-3 py-2 text-xs text-slate-900 focus:outline-none focus:border-blue-600">
              </div>
            </div>

            <div>
              <label class="block text-xs font-medium text-slate-700 mb-1">Link Contact</label>
              <select [(ngModel)]="taskForm.contactId" name="contactId" class="w-full bg-white border border-slate-300 rounded-xl px-3 py-2 text-xs text-slate-900 focus:outline-none focus:border-blue-600">
                <option [ngValue]="null">None</option>
                <option *ngFor="let c of contactOptions" [ngValue]="c.id">{{ c.fullName }} ({{ c.companyName || c.email }})</option>
              </select>
            </div>

            <div *ngIf="!userContext.isEmployee() && userOptions.length > 0">
              <label class="block text-xs font-medium text-slate-700 mb-1">Assign To</label>
              <select [(ngModel)]="taskForm.assigneeId" name="assigneeId" class="w-full bg-white border border-slate-300 rounded-xl px-3 py-2 text-xs text-slate-900 focus:outline-none focus:border-blue-600">
                <option [ngValue]="null">Me (Default)</option>
                <option *ngFor="let u of userOptions" [ngValue]="u.id">{{ u.fullName || (u.firstName + ' ' + u.lastName) }}</option>
              </select>
            </div>

            <div>
              <label class="block text-xs font-medium text-slate-700 mb-1">Description</label>
              <textarea [(ngModel)]="taskForm.description" name="description" rows="2" class="w-full bg-white border border-slate-300 rounded-xl px-3 py-2 text-xs text-slate-900 focus:outline-none focus:border-blue-600"></textarea>
            </div>

            <div class="flex items-center justify-end gap-3 pt-3 border-t border-slate-200">
              <button type="button" (click)="showTaskModal = false" class="px-4 py-2 rounded-xl border border-slate-200 text-xs font-semibold text-slate-600 hover:bg-slate-50">Cancel</button>
              <button type="submit" [disabled]="isSaving" class="bg-blue-700 hover:bg-blue-800 text-white text-xs font-semibold px-4 py-2 rounded-xl">
                {{ isSaving ? 'Saving...' : 'Create Task' }}
              </button>
            </div>
          </form>
        </div>
      </div>

      <!-- NEW FOLLOW-UP MODAL -->
      <div *ngIf="showFollowUpModal" class="fixed inset-0 z-50 flex items-center justify-center bg-slate-950/45 backdrop-blur-xs p-4">
        <div class="bg-white border border-slate-200 rounded-2xl w-full max-w-md p-6 shadow-2xl text-slate-900">
          <div class="flex items-center justify-between mb-4 pb-3 border-b border-slate-200">
            <h3 class="text-lg font-semibold text-slate-950">Schedule Follow-up</h3>
            <button (click)="showFollowUpModal = false" class="text-slate-400 hover:text-slate-700">✕</button>
          </div>
          <div *ngIf="modalError" class="mb-4 p-3 rounded-xl bg-rose-50 border border-rose-200 text-rose-700 text-xs">{{ modalError }}</div>

          <form (ngSubmit)="saveFollowUp()" class="space-y-3.5">
            <div class="grid grid-cols-2 gap-3">
              <div>
                <label class="block text-xs font-medium text-slate-700 mb-1">Channel *</label>
                <select [(ngModel)]="followUpForm.type" name="fuType" class="w-full bg-white border border-slate-300 rounded-xl px-3 py-2 text-xs text-slate-900 focus:outline-none focus:border-blue-600">
                  <option value="CALL">CALL</option>
                  <option value="EMAIL">EMAIL</option>
                  <option value="MEETING">MEETING</option>
                  <option value="WHATSAPP">WHATSAPP</option>
                  <option value="OTHER">OTHER</option>
                </select>
              </div>
              <div>
                <label class="block text-xs font-medium text-slate-700 mb-1">Scheduled Time *</label>
                <input type="datetime-local" [(ngModel)]="followUpForm.scheduledLocal" name="fuDate" required class="w-full bg-white border border-slate-300 rounded-xl px-3 py-2 text-xs text-slate-900 focus:outline-none focus:border-blue-600">
              </div>
            </div>

            <div>
              <label class="block text-xs font-medium text-slate-700 mb-1">Link Contact</label>
              <select [(ngModel)]="followUpForm.contactId" name="fuContact" class="w-full bg-white border border-slate-300 rounded-xl px-3 py-2 text-xs text-slate-900 focus:outline-none focus:border-blue-600">
                <option [ngValue]="null">None</option>
                <option *ngFor="let c of contactOptions" [ngValue]="c.id">{{ c.fullName }}</option>
              </select>
            </div>

            <div>
              <label class="block text-xs font-medium text-slate-700 mb-1">Notes</label>
              <textarea [(ngModel)]="followUpForm.notes" name="fuNotes" rows="2" class="w-full bg-white border border-slate-300 rounded-xl px-3 py-2 text-xs text-slate-900 focus:outline-none focus:border-blue-600"></textarea>
            </div>

            <div class="flex items-center justify-end gap-3 pt-3 border-t border-slate-200">
              <button type="button" (click)="showFollowUpModal = false" class="px-4 py-2 rounded-xl border border-slate-200 text-xs font-semibold text-slate-600 hover:bg-slate-50">Cancel</button>
              <button type="submit" [disabled]="isSaving" class="bg-blue-700 hover:bg-blue-800 text-white text-xs font-semibold px-4 py-2 rounded-xl">
                {{ isSaving ? 'Scheduling...' : 'Schedule' }}
              </button>
            </div>
          </form>
        </div>
      </div>

    </div>
  `
})
export class TaskListComponent implements OnInit {
  private taskService = inject(TaskService);
  private contactService = inject(ContactService);
  private userService = inject(UserService);
  private route = inject(ActivatedRoute);
  userContext = inject(UserContextService);

  activeTab: 'TASKS' | 'FOLLOW_UPS' = 'TASKS';
  tasks: TaskResponse[] = [];
  followUps: FollowUpResponse[] = [];
  contactOptions: ContactSummaryResponse[] = [];
  userOptions: User[] = [];

  searchQuery = '';
  statusFilter: TaskStatus | '' = '';
  priorityFilter: TaskPriority | '' = '';
  overdueOnly = false;
  taskPage = 0;

  isLoading = false;
  isSaving = false;
  showTaskModal = false;
  showFollowUpModal = false;

  bannerError = '';
  bannerSuccess = '';
  modalError = '';

  taskForm = {
    title: '',
    description: '',
    priority: 'MEDIUM' as TaskPriority,
    dueDateLocal: '',
    contactId: null as number | null,
    assigneeId: null as number | null
  };

  followUpForm = {
    type: 'CALL' as FollowUpType,
    notes: '',
    scheduledLocal: '',
    contactId: null as number | null
  };

  ngOnInit() {
    this.route.queryParamMap.subscribe(params => {
      const q = params.get('search');
      if (q !== null) {
        this.searchQuery = q;
        this.taskPage = 0;
        this.activeTab = 'TASKS';
      }
      this.loadTasks();
    });
    this.contactService.getContactSummaries().subscribe({
      next: (res) => (this.contactOptions = res?.data || [])
    });
    if (!this.userContext.isEmployee()) {
      this.userService.getUsers(0, 100, undefined, undefined, undefined, true).subscribe({
        next: (res) => (this.userOptions = res?.data?.content || [])
      });
    }
  }

  switchTab(tab: 'TASKS' | 'FOLLOW_UPS') {
    this.activeTab = tab;
    if (tab === 'TASKS') this.loadTasks();
    else this.loadFollowUps();
  }

  loadTasks() {
    this.isLoading = true;
    this.taskService.getTasks(this.taskPage, 20, this.searchQuery, this.statusFilter, this.priorityFilter, this.overdueOnly).subscribe({
      next: (res) => {
        this.isLoading = false;
        this.tasks = res?.data?.content || [];
      },
      error: (err) => {
        this.isLoading = false;
        this.bannerError = err?.error?.message || 'Failed to load tasks.';
      }
    });
  }

  loadFollowUps() {
    this.isLoading = true;
    this.taskService.getFollowUps(0, 20).subscribe({
      next: (res) => {
        this.isLoading = false;
        this.followUps = res?.data?.content || [];
      },
      error: (err) => {
        this.isLoading = false;
        this.bannerError = err?.error?.message || 'Failed to load follow-ups.';
      }
    });
  }

  openTaskModal() {
    this.modalError = '';
    const tomorrow = new Date(Date.now() + 86400000).toISOString().slice(0, 16);
    this.taskForm = { title: '', description: '', priority: 'MEDIUM', dueDateLocal: tomorrow, contactId: null, assigneeId: null };
    this.showTaskModal = true;
  }

  saveTask() {
    this.modalError = '';
    this.isSaving = true;
    const dueIso = new Date(this.taskForm.dueDateLocal).toISOString();

    this.taskService.createTask({
      title: this.taskForm.title.trim(),
      description: this.taskForm.description?.trim() || undefined,
      priority: this.taskForm.priority,
      dueDate: dueIso,
      contactId: this.taskForm.contactId,
      assigneeId: this.taskForm.assigneeId
    }).subscribe({
      next: (res) => {
        this.isSaving = false;
        this.showTaskModal = false;
        this.bannerSuccess = res?.message || 'Task created.';
        this.loadTasks();
      },
      error: (err) => {
        this.isSaving = false;
        this.modalError = err?.error?.message || 'Failed to create task.';
      }
    });
  }

  changeStatus(task: TaskResponse, status: TaskStatus) {
    this.taskService.updateTaskStatus(task.id, status).subscribe({
      next: (res) => {
        this.bannerSuccess = res?.message || 'Task updated.';
        this.loadTasks();
      },
      error: (err) => (this.bannerError = err?.error?.message || 'Failed to update status.')
    });
  }

  openFollowUpModal() {
    this.modalError = '';
    const tomorrow = new Date(Date.now() + 86400000).toISOString().slice(0, 16);
    this.followUpForm = { type: 'CALL', notes: '', scheduledLocal: tomorrow, contactId: null };
    this.showFollowUpModal = true;
  }

  saveFollowUp() {
    this.modalError = '';
    this.isSaving = true;
    const scheduledIso = new Date(this.followUpForm.scheduledLocal).toISOString();

    this.taskService.createFollowUp({
      type: this.followUpForm.type,
      notes: this.followUpForm.notes?.trim() || undefined,
      scheduledAt: scheduledIso,
      contactId: this.followUpForm.contactId
    }).subscribe({
      next: (res) => {
        this.isSaving = false;
        this.showFollowUpModal = false;
        this.bannerSuccess = res?.message || 'Follow-up scheduled.';
        this.loadFollowUps();
      },
      error: (err) => {
        this.isSaving = false;
        this.modalError = err?.error?.message || 'Failed to schedule follow-up.';
      }
    });
  }

  markFollowUpDone(fu: FollowUpResponse) {
    this.taskService.completeFollowUp(fu.id).subscribe({
      next: (res) => {
        this.bannerSuccess = res?.message || 'Follow-up completed.';
        this.loadFollowUps();
      },
      error: (err) => (this.bannerError = err?.error?.message || 'Failed to complete follow-up.')
    });
  }

  getPriorityClass(p: TaskPriority): string {
    switch (p) {
      case 'URGENT': return 'bg-rose-50 text-rose-700 border-rose-200';
      case 'HIGH': return 'bg-amber-50 text-amber-700 border-amber-200';
      case 'LOW': return 'bg-slate-100 text-slate-600 border-slate-200';
      default: return 'bg-blue-50 text-blue-700 border-blue-200';
    }
  }

  getStatusClass(s: TaskStatus): string {
    switch (s) {
      case 'COMPLETED': return 'bg-emerald-50 text-emerald-700 border-emerald-200';
      case 'CANCELLED': return 'bg-rose-50 text-rose-700 border-rose-200';
      case 'IN_PROGRESS': return 'bg-blue-50 text-blue-700 border-blue-200';
      default: return 'bg-amber-50 text-amber-700 border-amber-200';
    }
  }
}
