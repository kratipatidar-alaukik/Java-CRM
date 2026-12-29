import { CommonModule } from '@angular/common';
import { Component, Inject, OnInit, inject, ChangeDetectionStrategy } from '@angular/core';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { MatDialog, MatDialogModule, MatDialogRef, MAT_DIALOG_DATA } from '@angular/material/dialog';
import { MatPaginatorModule, PageEvent } from '@angular/material/paginator';
import { MatSlideToggleModule } from '@angular/material/slide-toggle';
import { MatSnackBar, MatSnackBarModule } from '@angular/material/snack-bar';
import { MatTableModule } from '@angular/material/table';
import { MatTabChangeEvent, MatTabsModule } from '@angular/material/tabs';
import { WorkflowExecutionLog, WorkflowRule, WorkflowRuleRequest, WorkflowTriggerType, WorkflowActionType } from '../../core/models/workflow.model';
import { NotificationService } from '../../core/services/notification.service';
import { WorkflowService } from '../../core/services/workflow.service';

const TRIGGERS: WorkflowTriggerType[] = ['LEAD_CREATED', 'LEAD_STATUS_CHANGED', 'DEAL_STAGE_CHANGED', 'INVOICE_OVERDUE'];
const ACTIONS: WorkflowActionType[] = ['SEND_NOTIFICATION', 'LOG_AUDIT'];

@Component({
  changeDetection: ChangeDetectionStrategy.Eager,
  selector: 'app-workflows',
  standalone: true,
  imports: [
    CommonModule,
    MatDialogModule,
    MatPaginatorModule,
    MatSlideToggleModule,
    MatSnackBarModule,
    MatTableModule,
    MatTabsModule
  ],
  template: `
    <section class="space-y-6 text-slate-900">
      <header class="flex flex-wrap items-end justify-between gap-4">
        <div><p class="text-sm font-medium text-blue-700">Automation</p><h1 class="mt-1 text-2xl font-semibold tracking-tight text-slate-950">Workflow Automation</h1><p class="mt-1 text-sm text-slate-500">Create rules that react to CRM events and review their execution history.</p></div>
        <button type="button" (click)="openRuleDialog()" class="rounded-xl bg-blue-700 px-4 py-2.5 text-sm font-semibold text-white hover:bg-blue-800">+ New Rule</button>
      </header>

      <mat-tab-group (selectedTabChange)="tabChanged($event)" class="workflow-tabs">
        <mat-tab label="Automation Rules">
          <div class="space-y-4 pt-5">
            <div class="flex flex-wrap items-center gap-3 rounded-xl border border-slate-200/80 bg-white p-4 shadow-xs">
              <label class="text-xs font-semibold uppercase tracking-wide text-slate-500" for="trigger-filter">Trigger</label>
              <select id="trigger-filter" class="rounded-lg border border-slate-200 bg-white px-3 py-2 text-sm" [value]="triggerFilter" (change)="setTriggerFilter($event)">
                <option value="">All triggers</option><option *ngFor="let trigger of triggers" [value]="trigger">{{ triggerLabel(trigger) }}</option>
              </select>
              <label class="text-xs font-semibold uppercase tracking-wide text-slate-500" for="active-filter">Status</label>
              <select id="active-filter" class="rounded-lg border border-slate-200 bg-white px-3 py-2 text-sm" [value]="activeFilter" (change)="setActiveFilter($event)">
                <option value="">All rules</option><option value="true">Active only</option>
              </select>
              <button type="button" (click)="loadRules()" class="ml-auto rounded-lg border border-slate-200 px-3 py-2 text-sm font-semibold text-slate-600 hover:bg-slate-50">Refresh</button>
            </div>

            <div class="overflow-hidden rounded-xl border border-slate-200/80 bg-white shadow-xs">
              <div *ngIf="rulesLoading" class="p-8 text-center text-sm text-slate-500">Loading automation rules…</div>
              <table *ngIf="!rulesLoading && rules.length" mat-table [dataSource]="rules" class="w-full">
                <ng-container matColumnDef="rule"><th mat-header-cell *matHeaderCellDef>Rule Name</th><td mat-cell *matCellDef="let row"><div class="font-medium text-slate-900">{{ row.name }}</div><div *ngIf="row.description" class="mt-0.5 max-w-xs truncate text-xs text-slate-500">{{ row.description }}</div></td></ng-container>
                <ng-container matColumnDef="trigger"><th mat-header-cell *matHeaderCellDef>Trigger</th><td mat-cell *matCellDef="let row"><span [class]="triggerBadge(row.triggerType)">{{ triggerLabel(row.triggerType) }}</span></td></ng-container>
                <ng-container matColumnDef="condition"><th mat-header-cell *matHeaderCellDef>Condition</th><td mat-cell *matCellDef="let row" class="text-slate-600">{{ conditionLabel(row) }}</td></ng-container>
                <ng-container matColumnDef="action"><th mat-header-cell *matHeaderCellDef>Action</th><td mat-cell *matCellDef="let row"><span [class]="actionBadge(row.actionType)">{{ actionLabel(row.actionType) }}</span></td></ng-container>
                <ng-container matColumnDef="active"><th mat-header-cell *matHeaderCellDef>Active</th><td mat-cell *matCellDef="let row"><mat-slide-toggle [checked]="row.isActive" [aria-label]="'Toggle ' + row.name" (change)="toggleRule(row, $event.checked)"></mat-slide-toggle><span class="ml-2 text-xs" [class.text-emerald-700]="row.isActive" [class.text-slate-500]="!row.isActive">{{ row.isActive ? 'Active' : 'Inactive' }}</span></td></ng-container>
                <ng-container matColumnDef="actions"><th mat-header-cell *matHeaderCellDef>Actions</th><td mat-cell *matCellDef="let row"><div class="flex items-center gap-3 whitespace-nowrap"><button type="button" (click)="testRun(row)" [disabled]="testingRuleId === row.id" class="text-xs font-semibold text-blue-700 hover:text-blue-900 disabled:opacity-50">{{ testingRuleId === row.id ? 'Running…' : 'Test Run' }}</button><button type="button" (click)="openRuleDialog(row)" class="text-xs font-semibold text-slate-600 hover:text-slate-900">Edit</button></div></td></ng-container>
                <tr mat-header-row *matHeaderRowDef="ruleColumns"></tr><tr mat-row *matRowDef="let row; columns: ruleColumns" class="hover:bg-slate-50"></tr>
              </table>
              <div *ngIf="!rulesLoading && !rules.length" class="px-6 py-14 text-center"><h2 class="text-sm font-semibold text-slate-900">No automation rules found</h2><p class="mt-1 text-sm text-slate-500">Create a rule or adjust the filters.</p></div>
              <mat-paginator *ngIf="ruleTotal > rulePageSize" [length]="ruleTotal" [pageIndex]="rulePage" [pageSize]="rulePageSize" [pageSizeOptions]="[10,20,50]" (page)="rulePageChanged($event)" aria-label="Automation rule pages"></mat-paginator>
            </div>
          </div>
        </mat-tab>
        <mat-tab label="Execution Logs">
          <div class="space-y-4 pt-5">
            <div class="flex flex-wrap items-center gap-3 rounded-xl border border-slate-200/80 bg-white p-4 shadow-xs">
              <label class="text-xs font-semibold uppercase tracking-wide text-slate-500" for="rule-filter">Rule</label>
              <select id="rule-filter" class="min-w-52 rounded-lg border border-slate-200 bg-white px-3 py-2 text-sm" [value]="logRuleFilter" (change)="setLogRuleFilter($event)">
                <option value="">All rules</option><option *ngFor="let rule of allRules" [value]="rule.id">{{ rule.name }}</option>
              </select>
              <button type="button" (click)="loadLogs()" class="ml-auto rounded-lg border border-slate-200 px-3 py-2 text-sm font-semibold text-slate-600 hover:bg-slate-50">Refresh</button>
            </div>
            <div class="overflow-hidden rounded-xl border border-slate-200/80 bg-white shadow-xs">
              <div *ngIf="logsLoading" class="p-8 text-center text-sm text-slate-500">Loading execution logs…</div>
              <table *ngIf="!logsLoading && logs.length" mat-table [dataSource]="logs" class="w-full">
                <ng-container matColumnDef="rule"><th mat-header-cell *matHeaderCellDef>Rule Name</th><td mat-cell *matCellDef="let row" class="font-medium text-slate-900">{{ row.ruleName }}</td></ng-container>
                <ng-container matColumnDef="trigger"><th mat-header-cell *matHeaderCellDef>Trigger</th><td mat-cell *matCellDef="let row"><span [class]="triggerBadge(row.triggerType)">{{ triggerLabel(row.triggerType) }}</span></td></ng-container>
                <ng-container matColumnDef="entity"><th mat-header-cell *matHeaderCellDef>Entity</th><td mat-cell *matCellDef="let row" class="text-slate-600">{{ row.entityType }} <span *ngIf="row.entityId !== null">#{{ row.entityId }}</span></td></ng-container>
                <ng-container matColumnDef="status"><th mat-header-cell *matHeaderCellDef>Status</th><td mat-cell *matCellDef="let row"><span [class]="statusBadge(row.status)">{{ row.status }}</span></td></ng-container>
                <ng-container matColumnDef="details"><th mat-header-cell *matHeaderCellDef>Details</th><td mat-cell *matCellDef="let row" class="max-w-sm truncate text-slate-600">{{ row.details || '—' }}</td></ng-container>
                <ng-container matColumnDef="timestamp"><th mat-header-cell *matHeaderCellDef>Timestamp</th><td mat-cell *matCellDef="let row" class="whitespace-nowrap text-slate-500">{{ row.executedAt | date:'medium' }}</td></ng-container>
                <tr mat-header-row *matHeaderRowDef="logColumns"></tr><tr mat-row *matRowDef="let row; columns: logColumns" class="hover:bg-slate-50"></tr>
              </table>
              <div *ngIf="!logsLoading && !logs.length" class="px-6 py-14 text-center"><h2 class="text-sm font-semibold text-slate-900">No execution logs found</h2><p class="mt-1 text-sm text-slate-500">Execution history will appear here after a workflow runs.</p></div>
              <mat-paginator *ngIf="logTotal > logPageSize" [length]="logTotal" [pageIndex]="logPage" [pageSize]="logPageSize" [pageSizeOptions]="[10,20,50]" (page)="logPageChanged($event)" aria-label="Execution log pages"></mat-paginator>
            </div>
          </div>
        </mat-tab>
      </mat-tab-group>
    </section>
  `
})
export class WorkflowsComponent implements OnInit {
  private readonly api = inject(WorkflowService);
  private readonly dialog = inject(MatDialog);
  private readonly snack = inject(MatSnackBar);
  private readonly notifications = inject(NotificationService);

  readonly triggers = TRIGGERS;
  readonly ruleColumns = ['rule', 'trigger', 'condition', 'action', 'active', 'actions'];
  readonly logColumns = ['rule', 'trigger', 'entity', 'status', 'details', 'timestamp'];
  rules: WorkflowRule[] = [];
  allRules: WorkflowRule[] = [];
  logs: WorkflowExecutionLog[] = [];
  triggerFilter = '';
  activeFilter = '';
  logRuleFilter = '';
  rulePage = 0;
  rulePageSize = 20;
  ruleTotal = 0;
  logPage = 0;
  logPageSize = 20;
  logTotal = 0;
  rulesLoading = false;
  logsLoading = false;
  testingRuleId: number | null = null;
  private logsTabLoaded = false;

  ngOnInit(): void {
    this.loadRules();
    this.loadAllRules();
  }

  loadRules(): void {
    this.rulesLoading = true;
    this.api.listRules({
      triggerType: this.triggerFilter as WorkflowTriggerType || undefined,
      activeOnly: this.activeFilter === 'true' ? true : undefined,
      page: this.rulePage,
      size: this.rulePageSize
    }).subscribe({
      next: response => {
        this.rules = response.data.content;
        this.ruleTotal = response.data.totalElements;
        this.rulesLoading = false;
      },
      error: () => {
        this.rulesLoading = false;
        this.snack.open('Unable to load automation rules.', 'Dismiss', { duration: 4000 });
      }
    });
  }

  loadAllRules(): void {
    this.api.listRules({ page: 0, size: 100 }).subscribe({
      next: response => this.allRules = response.data.content,
      error: () => this.snack.open('Unable to load rules for the execution log filter.', 'Dismiss', { duration: 4000 })
    });
  }

  loadLogs(): void {
    this.logsLoading = true;
    this.api.listLogs({
      ruleId: this.logRuleFilter ? Number(this.logRuleFilter) : undefined,
      page: this.logPage,
      size: this.logPageSize
    }).subscribe({
      next: response => {
        this.logs = response.data.content;
        this.logTotal = response.data.totalElements;
        this.logsLoading = false;
      },
      error: () => {
        this.logsLoading = false;
        this.snack.open('Unable to load workflow execution logs.', 'Dismiss', { duration: 4000 });
      }
    });
  }

  tabChanged(event: MatTabChangeEvent): void {
    if (event.index === 1 && !this.logsTabLoaded) {
      this.logsTabLoaded = true;
      this.loadLogs();
    }
  }

  setTriggerFilter(event: Event): void {
    this.triggerFilter = (event.target as HTMLSelectElement).value;
    this.rulePage = 0;
    this.loadRules();
  }

  setActiveFilter(event: Event): void {
    this.activeFilter = (event.target as HTMLSelectElement).value;
    this.rulePage = 0;
    this.loadRules();
  }

  setLogRuleFilter(event: Event): void {
    this.logRuleFilter = (event.target as HTMLSelectElement).value;
    this.logPage = 0;
    this.loadLogs();
  }

  rulePageChanged(event: PageEvent): void {
    this.rulePage = event.pageIndex;
    this.rulePageSize = event.pageSize;
    this.loadRules();
  }

  logPageChanged(event: PageEvent): void {
    this.logPage = event.pageIndex;
    this.logPageSize = event.pageSize;
    this.loadLogs();
  }

  toggleRule(rule: WorkflowRule, active: boolean): void {
    this.api.toggleRule(rule.id, active).subscribe({
      next: response => {
        const index = this.rules.findIndex(item => item.id === rule.id);
        if (index >= 0) this.rules[index] = response.data;
        this.rules = [...this.rules];
        this.snack.open(`Rule ${active ? 'activated' : 'deactivated'}.`, 'Dismiss', { duration: 2500 });
        this.loadAllRules();
      },
      error: () => this.snack.open('Unable to update rule status.', 'Dismiss', { duration: 4000 })
    });
  }

  testRun(rule: WorkflowRule): void {
    this.testingRuleId = rule.id;
    this.api.testRule(rule.id).subscribe({
      next: response => {
        this.testingRuleId = null;
        this.snack.open(`Test run completed: ${response.data.status}.`, 'Dismiss', { duration: 3500 });
        this.refreshUnreadCount();
        if (this.logsTabLoaded) this.loadLogs();
      },
      error: () => {
        this.testingRuleId = null;
        this.snack.open('Unable to test-run this workflow rule.', 'Dismiss', { duration: 4000 });
        this.refreshUnreadCount();
      }
    });
  }

  openRuleDialog(rule?: WorkflowRule): void {
    this.dialog.open(WorkflowRuleDialogComponent, {
      width: '620px',
      maxWidth: '95vw',
      data: rule
    }).afterClosed().subscribe(saved => {
      if (!saved) return;
      this.loadRules();
      this.loadAllRules();
    });
  }

  triggerLabel(trigger: WorkflowTriggerType): string {
    return trigger.replaceAll('_', ' ').toLowerCase().replace(/\b\w/g, character => character.toUpperCase());
  }

  actionLabel(action: WorkflowActionType): string {
    return action === 'SEND_NOTIFICATION' ? 'Send notification' : 'Log audit';
  }

  conditionLabel(rule: WorkflowRule): string {
    return rule.conditionField && rule.conditionValue
      ? `${rule.conditionField} = ${rule.conditionValue}`
      : 'Any';
  }

  triggerBadge(trigger: WorkflowTriggerType): string {
    const color = trigger.startsWith('LEAD')
      ? 'bg-blue-50 text-blue-700'
      : trigger.startsWith('DEAL')
        ? 'bg-indigo-50 text-indigo-700'
        : 'bg-amber-50 text-amber-700';
    return `inline-flex rounded-full px-2.5 py-1 text-xs font-semibold ${color}`;
  }

  actionBadge(action: WorkflowActionType): string {
    return `inline-flex rounded-full px-2.5 py-1 text-xs font-semibold ${action === 'SEND_NOTIFICATION' ? 'bg-violet-50 text-violet-700' : 'bg-slate-100 text-slate-700'}`;
  }

  statusBadge(status: string): string {
    const style = status.toUpperCase() === 'SUCCESS'
      ? 'bg-emerald-50 text-emerald-700'
      : status.toUpperCase() === 'FAILED'
        ? 'bg-rose-50 text-rose-700'
        : 'bg-slate-100 text-slate-700';
    return `inline-flex rounded-full px-2.5 py-1 text-xs font-semibold ${style}`;
  }

  private refreshUnreadCount(): void {
    this.notifications.refreshUnreadCount().subscribe({
      error: () => this.snack.open('Unable to refresh notification count.', 'Dismiss', { duration: 4000 })
    });
  }
}

@Component({
  changeDetection: ChangeDetectionStrategy.Eager,
  selector: 'app-workflow-rule-dialog',
  standalone: true,
  imports: [CommonModule, ReactiveFormsModule, MatDialogModule, MatSlideToggleModule, MatSnackBarModule],
  template: `
    <div class="p-6">
      <h2 class="text-xl font-semibold text-slate-950">{{ data ? 'Edit workflow rule' : 'Create workflow rule' }}</h2>
      <p class="mt-1 text-sm text-slate-500">Configure the event, optional condition, and action for this automation.</p>
      <form class="mt-5 space-y-4" [formGroup]="form" (ngSubmit)="save()">
        <div><label class="mb-1 block text-sm font-medium text-slate-700">Rule name *</label><input formControlName="name" maxlength="120" class="field" placeholder="e.g. Notify team on new lead"><p *ngIf="form.controls.name.touched && form.controls.name.invalid" class="mt-1 text-xs text-rose-600">Enter a rule name.</p></div>
        <div><label class="mb-1 block text-sm font-medium text-slate-700">Description</label><textarea rows="2" formControlName="description" class="field" placeholder="What does this rule do?"></textarea></div>
        <div class="grid gap-4 sm:grid-cols-2">
          <div><label class="mb-1 block text-sm font-medium text-slate-700">Trigger *</label><select formControlName="triggerType" class="field"><option *ngFor="let trigger of triggers" [value]="trigger">{{ triggerLabel(trigger) }}</option></select></div>
          <div><label class="mb-1 block text-sm font-medium text-slate-700">Action *</label><select formControlName="actionType" class="field"><option *ngFor="let action of actions" [value]="action">{{ action === 'SEND_NOTIFICATION' ? 'Send notification' : 'Log audit' }}</option></select></div>
          <div><label class="mb-1 block text-sm font-medium text-slate-700">Condition field</label><input formControlName="conditionField" class="field" placeholder="e.g. status"></div>
          <div><label class="mb-1 block text-sm font-medium text-slate-700">Condition value</label><input formControlName="conditionValue" class="field" placeholder="e.g. QUALIFIED"></div>
          <div><label class="mb-1 block text-sm font-medium text-slate-700">Target user ID <span class="font-normal text-slate-400">(optional)</span></label><input type="number" min="1" formControlName="actionTargetUserId" class="field" placeholder="Leave empty for no target"></div>
          <div class="flex items-center pt-6"><mat-slide-toggle formControlName="isActive">Rule is active</mat-slide-toggle></div>
        </div>
        <div><label class="mb-1 block text-sm font-medium text-slate-700">Action message</label><textarea rows="2" formControlName="actionMessage" class="field" placeholder="Message or audit details"></textarea></div>
        <div class="flex justify-end gap-3 border-t border-slate-100 pt-4">
          <button type="button" mat-dialog-close class="rounded-lg border border-slate-200 px-4 py-2 text-sm font-medium text-slate-700 hover:bg-slate-50">Cancel</button>
          <button type="submit" [disabled]="form.invalid || saving" class="rounded-lg bg-blue-700 px-4 py-2 text-sm font-semibold text-white hover:bg-blue-800 disabled:opacity-50">{{ saving ? 'Saving…' : 'Save rule' }}</button>
        </div>
      </form>
    </div>
  `,
  styles: [`.field{width:100%;border:1px solid #cbd5e1;border-radius:.625rem;padding:.625rem .75rem;font-size:.875rem;outline:none}.field:focus{border-color:#3b82f6}`]
})
export class WorkflowRuleDialogComponent {
  private readonly fb = inject(FormBuilder);
  private readonly api = inject(WorkflowService);
  private readonly snack = inject(MatSnackBar);
  private readonly ref = inject(MatDialogRef<WorkflowRuleDialogComponent>);
  readonly triggers = TRIGGERS;
  readonly actions = ACTIONS;
  saving = false;

  readonly form = this.fb.group({
    name: ['', [Validators.required, Validators.maxLength(120)]],
    description: [''],
    triggerType: ['LEAD_CREATED' as WorkflowTriggerType, Validators.required],
    conditionField: [''],
    conditionValue: [''],
    actionType: ['SEND_NOTIFICATION' as WorkflowActionType, Validators.required],
    actionTargetUserId: [null as number | null],
    actionMessage: [''],
    isActive: [true]
  });

  constructor(@Inject(MAT_DIALOG_DATA) readonly data: WorkflowRule | undefined) {
    if (data) {
      this.form.patchValue({
        name: data.name,
        description: data.description || '',
        triggerType: data.triggerType,
        conditionField: data.conditionField || '',
        conditionValue: data.conditionValue || '',
        actionType: data.actionType,
        actionTargetUserId: data.actionTargetUserId,
        actionMessage: data.actionMessage || '',
        isActive: data.isActive
      });
    }
  }

  triggerLabel(trigger: WorkflowTriggerType): string {
    return trigger.replaceAll('_', ' ').toLowerCase().replace(/\b\w/g, character => character.toUpperCase());
  }

  save(): void {
    if (this.form.invalid) {
      this.form.markAllAsTouched();
      return;
    }
    this.saving = true;
    const value = this.form.getRawValue();
    const name = value.name?.trim();
    if (!name || !value.triggerType || !value.actionType || value.isActive === null) {
      if (!name) this.form.controls.name.setErrors({ required: true });
      this.form.markAllAsTouched();
      this.saving = false;
      return;
    }
    const request: WorkflowRuleRequest = {
      name,
      description: value.description?.trim() || null,
      triggerType: value.triggerType,
      conditionField: value.conditionField?.trim() || null,
      conditionValue: value.conditionValue?.trim() || null,
      actionType: value.actionType,
      actionTargetUserId: value.actionTargetUserId ? Number(value.actionTargetUserId) : null,
      actionMessage: value.actionMessage?.trim() || null,
      isActive: value.isActive
    };
    const operation = this.data
      ? this.api.updateRule(this.data.id, request)
      : this.api.createRule(request);
    operation.subscribe({
      next: () => {
        this.snack.open(`Workflow rule ${this.data ? 'updated' : 'created'}.`, 'Dismiss', { duration: 2500 });
        this.ref.close(true);
      },
      error: () => {
        this.saving = false;
        this.snack.open('Unable to save workflow rule.', 'Dismiss', { duration: 4000 });
      }
    });
  }
}
