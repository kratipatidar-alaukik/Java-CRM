import { CommonModule } from '@angular/common';
import { Component, DestroyRef, Inject, OnInit, inject, ChangeDetectionStrategy } from '@angular/core';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { Subject, Subscription, debounceTime, distinctUntilChanged } from 'rxjs';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { ActivatedRoute } from '@angular/router';
import { MatDialog, MatDialogModule, MatDialogRef, MAT_DIALOG_DATA } from '@angular/material/dialog';
import { MatPaginatorModule, PageEvent } from '@angular/material/paginator';
import { MatSnackBar, MatSnackBarModule } from '@angular/material/snack-bar';
import { MatTableModule } from '@angular/material/table';
import { Lead, LeadAssignmentHistory, LeadConvertRequest, LeadImportResult, LeadPriority, LeadRequest, LeadSource, LeadStatus } from '../../core/models/lead.model';
import { LeadService } from '../../core/services/lead.service';
import { CompanyService } from '../../core/services/company.service';
import { CompanySummary } from '../../core/models/company.model';
import { UserContextService } from '../../core/services/user-context.service';
import { UserService } from '../../core/services/user.service';
import { User } from '../../core/models/user.model';

const LEAD_STATUSES: LeadStatus[] = ['NEW', 'CONTACTED', 'QUALIFIED', 'CONVERTED', 'UNQUALIFIED', 'LOST'];
const LEAD_PRIORITIES: LeadPriority[] = ['LOW', 'MEDIUM', 'HIGH', 'URGENT'];

@Component({
  changeDetection: ChangeDetectionStrategy.Eager,
  selector: 'app-leads',
  standalone: true,
  imports: [CommonModule, MatTableModule, MatPaginatorModule, MatDialogModule, MatSnackBarModule],
  template: `
    <section class="space-y-6">
      <header class="flex flex-wrap items-end justify-between gap-4">
        <div><p class="text-sm font-medium text-blue-700">Sales workspace</p><h1 class="mt-1 text-2xl font-semibold tracking-tight text-slate-950">Leads</h1><p class="mt-1 text-sm text-slate-500">Capture, qualify, and convert prospective customers.</p></div>
        <div class="flex flex-wrap gap-2"><button *ngIf="!userContext.isEmployee()" type="button" (click)="openImport()" class="rounded-xl border border-slate-200 bg-white px-4 py-2.5 text-sm font-semibold text-slate-700 hover:bg-slate-50">Import CSV</button><button type="button" (click)="exportCsv()" class="rounded-xl border border-slate-200 bg-white px-4 py-2.5 text-sm font-semibold text-slate-700 hover:bg-slate-50">Export CSV</button><button type="button" (click)="openLeadForm()" class="rounded-xl bg-blue-700 px-4 py-2.5 text-sm font-semibold text-white shadow-sm hover:bg-blue-800">+ New Lead</button></div>
      </header>
      <div class="rounded-xl border border-slate-200/80 bg-white p-4 shadow-xs">
        <div class="flex flex-wrap items-center gap-3">
          <label class="relative min-w-56 flex-1"><span class="material-symbols-outlined absolute left-3 top-1/2 -translate-y-1/2 text-lg text-slate-400">search</span><input class="w-full rounded-lg border border-slate-200 py-2 pl-10 pr-3 text-sm outline-none focus:border-blue-500" placeholder="Search leads..." [value]="search" (input)="onSearchInput($any($event.target).value)" /></label>
          <select class="rounded-lg border border-slate-200 bg-white px-3 py-2 text-sm" [value]="statusFilter" (change)="statusFilter = $any($event.target).value; load()"><option value="">All statuses</option><option *ngFor="let value of statuses" [value]="value">{{ value }}</option></select>
          <select class="rounded-lg border border-slate-200 bg-white px-3 py-2 text-sm" [value]="priorityFilter" (change)="priorityFilter = $any($event.target).value; load()"><option value="">All priorities</option><option *ngFor="let value of priorities" [value]="value">{{ value }}</option></select>
          <select class="rounded-lg border border-slate-200 bg-white px-3 py-2 text-sm" [value]="sourceFilter" (change)="sourceFilter = $any($event.target).value; load()"><option value="">All sources</option><option *ngFor="let source of sources" [value]="source.id">{{ source.name }}</option></select>
          <select class="rounded-lg border border-slate-200 bg-white px-3 py-2 text-sm" [value]="archivedFilter" (change)="archivedFilter = $any($event.target).value; load()"><option value="false">Active leads</option><option value="true">Archived leads</option></select>
          <button type="button" (click)="resetFilters()" class="rounded-lg border border-slate-200 px-3 py-2 text-sm text-slate-600 hover:bg-slate-50">Reset</button>
        </div>
      </div>
      <div class="overflow-hidden rounded-xl border border-slate-200/80 bg-white shadow-xs">
        <div *ngIf="loading" class="flex items-center justify-center gap-3 p-8 text-sm text-slate-500"><span class="material-symbols-outlined animate-spin text-blue-700">progress_activity</span>Loading leads…</div>
        <table *ngIf="!loading && rows.length" mat-table [dataSource]="rows" class="w-full">
          <ng-container matColumnDef="lead"><th mat-header-cell *matHeaderCellDef>Lead</th><td mat-cell *matCellDef="let row"><div class="font-medium text-slate-900">{{ row.firstName }} {{ row.lastName }}</div><div class="text-xs text-slate-500">{{ row.email || row.phone || 'No contact details' }}</div></td></ng-container>
          <ng-container matColumnDef="company"><th mat-header-cell *matHeaderCellDef>Company</th><td mat-cell *matCellDef="let row">{{ row.companyName || '—' }}<div class="text-xs text-slate-500">{{ row.jobTitle || '' }}</div></td></ng-container>
          <ng-container matColumnDef="source"><th mat-header-cell *matHeaderCellDef>Source</th><td mat-cell *matCellDef="let row">{{ row.sourceName || sourceLabel(row.sourceId) }}</td></ng-container>
          <ng-container matColumnDef="status"><th mat-header-cell *matHeaderCellDef>Status</th><td mat-cell *matCellDef="let row"><span [class]="badgeClass(row.status)">{{ row.status }}</span></td></ng-container>
          <ng-container matColumnDef="priority"><th mat-header-cell *matHeaderCellDef>Priority</th><td mat-cell *matCellDef="let row"><span [class]="badgeClass(row.priority)">{{ row.priority }}</span></td></ng-container>
          <ng-container matColumnDef="owner"><th mat-header-cell *matHeaderCellDef>Assigned to</th><td mat-cell *matCellDef="let row">{{ row.assignedToName || 'Unassigned' }}</td></ng-container>
          <ng-container matColumnDef="actions"><th mat-header-cell *matHeaderCellDef>Actions</th><td mat-cell *matCellDef="let row"><div class="flex flex-wrap gap-x-3 gap-y-1"><button type="button" (click)="openLeadForm(row)" class="text-xs font-medium text-blue-700">Edit</button><button type="button" (click)="changeStatus(row)" class="text-xs font-medium text-slate-600">Status</button><button *ngIf="!userContext.isEmployee()" type="button" (click)="assign(row)" class="text-xs font-medium text-slate-600">Assign</button><button type="button" (click)="showHistory(row)" class="text-xs font-medium text-slate-600">History</button><button type="button" (click)="convert(row)" class="text-xs font-medium text-emerald-700">Convert</button><button *ngIf="!userContext.isEmployee()" type="button" (click)="toggleArchive(row)" class="text-xs font-medium text-rose-700">{{ row.isArchived ? 'Restore' : 'Archive' }}</button></div></td></ng-container>
          <tr mat-header-row *matHeaderRowDef="columns"></tr><tr mat-row *matRowDef="let row; columns: columns" class="hover:bg-slate-50"></tr>
        </table>
        <div *ngIf="!loading && !rows.length" class="px-6 py-14 text-center"><div class="mx-auto flex h-12 w-12 items-center justify-center rounded-full bg-slate-100 text-slate-500"><span class="material-symbols-outlined">person_search</span></div><h2 class="mt-3 text-sm font-semibold text-slate-900">No leads found</h2><p class="mt-1 text-sm text-slate-500">Adjust your filters or add a new lead to get started.</p><button type="button" (click)="openLeadForm()" class="mt-4 text-sm font-semibold text-blue-700">Create a lead</button></div>
        <mat-paginator *ngIf="total > pageSize" [length]="total" [pageIndex]="page" [pageSize]="pageSize" [pageSizeOptions]="[10,20,50]" (page)="pageChanged($event)" aria-label="Leads pages"></mat-paginator>
      </div>
    </section>
  `
})
export class LeadsComponent implements OnInit {
  private readonly api = inject(LeadService);
  private readonly companiesApi = inject(CompanyService);
  private readonly dialog = inject(MatDialog);
  private readonly snack = inject(MatSnackBar);
  private readonly route = inject(ActivatedRoute);
  readonly userContext = inject(UserContextService);
  readonly statuses = LEAD_STATUSES;
  readonly priorities = LEAD_PRIORITIES;
  rows: Lead[] = [];
  sources: LeadSource[] = [];
  columns = ['lead', 'company', 'source', 'status', 'priority', 'owner', 'actions'];
  search = '';
  statusFilter = '';
  priorityFilter = '';
  sourceFilter = '';
  archivedFilter = 'false';
  loading = false;
  page = 0;
  pageSize = 10;
  total = 0;

  private readonly destroyRef = inject(DestroyRef);
  private readonly search$ = new Subject<string>();
  private loadSub?: Subscription;

  ngOnInit(): void {
    this.api.sources().subscribe({ next: result => this.sources = result.data, error: () => this.snack.open('Unable to load lead sources.', 'Dismiss', { duration: 3500 }) });
    this.search$.pipe(
      debounceTime(300),
      distinctUntilChanged(),
      takeUntilDestroyed(this.destroyRef)
    ).subscribe(() => {
      this.page = 0;
      this.load();
    });
    this.route.queryParamMap.subscribe(params => {
      const q = params.get('search');
      if (q !== null) {
        this.search = q;
        this.page = 0;
      }
      this.load();
    });
  }
  onSearchInput(value: string): void {
    this.search = value;
    this.search$.next(value);
  }
  load(): void {
    this.loadSub?.unsubscribe();
    this.loading = true;
    this.loadSub = this.api.list({ search: this.search, status: this.statusFilter as LeadStatus || undefined, priority: this.priorityFilter || undefined, sourceId: this.sourceFilter ? Number(this.sourceFilter) : undefined, archived: this.archivedFilter === 'true', page: this.page, size: this.pageSize })
      .subscribe({
        next: result => { this.rows = result.data.content; this.total = result.data.totalElements; this.loading = false; },
        error: () => { this.loading = false; this.snack.open('Unable to load leads.', 'Dismiss', { duration: 4000 }); }
      });
  }
  pageChanged(event: PageEvent): void { this.page = event.pageIndex; this.pageSize = event.pageSize; this.load(); }
  resetFilters(): void { this.search = ''; this.statusFilter = ''; this.priorityFilter = ''; this.sourceFilter = ''; this.archivedFilter = 'false'; this.page = 0; this.load(); }
  sourceLabel(id: number | null): string { return this.sources.find(source => source.id === id)?.name || '—'; }
  badgeClass(value: string): string {
    const styles: Record<string, string> = {
      NEW: 'bg-slate-100 text-slate-700 border-slate-200',
      LOW: 'bg-slate-100 text-slate-700 border-slate-200',
      CONTACTED: 'bg-indigo-50 text-indigo-700 border-indigo-200',
      CONVERTED: 'bg-emerald-50 text-emerald-700 border-emerald-200',
      QUALIFIED: 'bg-amber-50 text-amber-700 border-amber-200',
      HIGH: 'bg-amber-50 text-amber-700 border-amber-200',
      MEDIUM: 'bg-amber-50 text-amber-700 border-amber-200',
      LOST: 'bg-rose-50 text-rose-700 border-rose-200',
      UNQUALIFIED: 'bg-rose-50 text-rose-700 border-rose-200',
      URGENT: 'bg-rose-50 text-rose-700 border-rose-200'
    };
    return `inline-flex rounded-full border px-2.5 py-0.5 text-xs font-medium ${styles[value] || 'bg-slate-100 text-slate-700 border-slate-200'}`;
  }
  openLeadForm(lead?: Lead): void {
    this.dialog.open(LeadFormDialogComponent, { width: '620px', maxWidth: '95vw', data: { lead, sources: this.sources } }).afterClosed().subscribe(saved => { if (saved) this.load(); });
  }
  changeStatus(lead: Lead): void {
    this.dialog.open(LeadStatusDialogComponent, { width: '420px', maxWidth: '95vw', data: lead }).afterClosed().subscribe(saved => { if (saved) this.load(); });
  }
  assign(lead: Lead): void { this.dialog.open(LeadAssignDialogComponent, { width: '460px', maxWidth: '95vw', data: lead }).afterClosed().subscribe(saved => { if (saved) this.load(); }); }
  showHistory(lead: Lead): void {
    this.api.assignmentHistory(lead.id).subscribe({
      next: result => this.dialog.open(LeadHistoryDialogComponent, { width: '560px', maxWidth: '95vw', data: { name: `${lead.firstName} ${lead.lastName}`, history: result.data } }),
      error: () => this.snack.open('Unable to load assignment history.', 'Dismiss', { duration: 4000 })
    });
  }
  convert(lead: Lead): void {
    this.companiesApi.dropdown().subscribe({
      next: response => this.dialog.open(LeadConvertDialogComponent, { width: '520px', maxWidth: '95vw', data: { lead, companies: response.data } }).afterClosed().subscribe(saved => { if (saved) this.load(); }),
      error: () => this.snack.open('Unable to load companies for conversion.', 'Dismiss', { duration: 4000 })
    });
  }
  toggleArchive(lead: Lead): void {
    this.api.archive(lead.id, !lead.isArchived).subscribe({ next: () => { this.snack.open(lead.isArchived ? 'Lead restored.' : 'Lead archived.', 'Dismiss', { duration: 2500 }); this.load(); }, error: () => this.snack.open('Unable to update lead status.', 'Dismiss', { duration: 4000 }) });
  }
  exportCsv(): void {
    this.api.export({ status: this.statusFilter as LeadStatus || undefined, archived: this.archivedFilter === 'true' }).subscribe({
      next: blob => { const url = URL.createObjectURL(blob); const anchor = document.createElement('a'); anchor.href = url; anchor.download = 'leads.csv'; anchor.click(); URL.revokeObjectURL(url); },
      error: () => this.snack.open('Unable to export leads.', 'Dismiss', { duration: 4000 })
    });
  }
  openImport(): void { this.dialog.open(LeadImportDialogComponent, { width: '520px', maxWidth: '95vw' }).afterClosed().subscribe(saved => { if (saved) this.load(); }); }
}

@Component({
  changeDetection: ChangeDetectionStrategy.Eager,
  selector: 'app-lead-form-dialog', standalone: true,
  imports: [CommonModule, ReactiveFormsModule, MatDialogModule, MatSnackBarModule],
  template: `
    <div class="p-6"><h2 class="text-xl font-semibold text-slate-950">{{ data.lead ? 'Edit lead' : 'New lead' }}</h2><form class="mt-5 space-y-4" [formGroup]="form" (ngSubmit)="save()">
      <div class="grid gap-4 sm:grid-cols-2"><div><label class="mb-1 block text-sm font-medium">First name *</label><input formControlName="firstName" class="field" /><small *ngIf="form.controls.firstName.touched && form.controls.firstName.invalid" class="text-rose-600">First name is required.</small></div><div><label class="mb-1 block text-sm font-medium">Last name *</label><input formControlName="lastName" class="field" /><small *ngIf="form.controls.lastName.touched && form.controls.lastName.invalid" class="text-rose-600">Last name is required.</small></div>
      <div><label class="mb-1 block text-sm font-medium">Email</label><input type="email" formControlName="email" class="field" /></div><div><label class="mb-1 block text-sm font-medium">Phone</label><input formControlName="phone" class="field" /></div><div><label class="mb-1 block text-sm font-medium">Company</label><input formControlName="companyName" class="field" /></div><div><label class="mb-1 block text-sm font-medium">Job title</label><input formControlName="jobTitle" class="field" /></div>
      <div><label class="mb-1 block text-sm font-medium">Source</label><select formControlName="sourceId" class="field"><option value="">Select source</option><option *ngFor="let source of data.sources" [value]="source.id">{{ source.name }}</option></select></div><div><label class="mb-1 block text-sm font-medium">Priority</label><select formControlName="priority" class="field"><option *ngFor="let priority of priorities" [value]="priority">{{ priority }}</option></select></div></div>
      <div><label class="mb-1 block text-sm font-medium">Notes</label><textarea rows="3" formControlName="notes" class="field"></textarea></div>
      <div class="flex justify-end gap-3 border-t border-slate-100 pt-4"><button type="button" mat-dialog-close class="rounded-lg border border-slate-200 px-4 py-2 text-sm">Cancel</button><button [disabled]="saving || form.invalid" class="rounded-lg bg-blue-700 px-4 py-2 text-sm font-semibold text-white disabled:opacity-50">{{ saving ? 'Saving…' : 'Save lead' }}</button></div>
    </form></div>
  `,
  styles: [`.field{width:100%;border:1px solid #cbd5e1;border-radius:.5rem;padding:.5rem .75rem;font-size:.875rem;outline:none}.field:focus{border-color:#3b82f6}`]
})
export class LeadFormDialogComponent {
  private readonly fb = inject(FormBuilder);
  private readonly api = inject(LeadService);
  private readonly snack = inject(MatSnackBar);
  private readonly ref = inject(MatDialogRef<LeadFormDialogComponent>);
  readonly priorities = LEAD_PRIORITIES;
  saving = false;
  form = this.fb.group({
    firstName: ['', Validators.required], lastName: ['', Validators.required], email: ['', Validators.email], phone: [''], companyName: [''], jobTitle: [''],
    sourceId: [''], priority: ['MEDIUM' as LeadPriority, Validators.required], assignedToId: [null as number | null], notes: ['']
  });
  constructor(@Inject(MAT_DIALOG_DATA) readonly data: { lead?: Lead; sources: LeadSource[] }) {
    if (data.lead) this.form.patchValue({ ...data.lead, sourceId: data.lead.sourceId ? String(data.lead.sourceId) : '' });
  }
  save(): void {
    if (this.form.invalid || this.saving) { this.form.markAllAsTouched(); return; }
    this.saving = true;
    const raw = this.form.getRawValue();
    const request: LeadRequest = {
      firstName: raw.firstName || '',
      lastName: raw.lastName || '',
      email: raw.email,
      phone: raw.phone,
      companyName: raw.companyName,
      jobTitle: raw.jobTitle,
      sourceId: raw.sourceId ? Number(raw.sourceId) : null,
      priority: raw.priority || 'MEDIUM',
      assignedToId: raw.assignedToId,
      notes: raw.notes
    };
    const operation = this.data.lead ? this.api.update(this.data.lead.id, request) : this.api.create(request);
    operation.subscribe({ next: () => { this.snack.open('Lead saved successfully.', 'Dismiss', { duration: 2500 }); this.ref.close(true); }, error: () => { this.saving = false; this.snack.open('Unable to save lead.', 'Dismiss', { duration: 4000 }); } });
  }
}

@Component({
  changeDetection: ChangeDetectionStrategy.Eager,
  selector: 'app-lead-assign-dialog', standalone: true, imports: [CommonModule, ReactiveFormsModule, MatDialogModule, MatSnackBarModule],
  template: `<div class="p-6"><h2 class="text-lg font-semibold">Assign lead</h2><p class="mt-1 text-sm text-slate-500">{{ data.firstName }} {{ data.lastName }}</p><form class="mt-5 space-y-4" [formGroup]="form" (ngSubmit)="save()"><div><label class="mb-1 block text-sm font-medium">Assignee</label><select formControlName="assignedToId" class="field"><option [ngValue]="null">Select a user</option><option *ngFor="let user of users" [ngValue]="user.id">{{ user.firstName }} {{ user.lastName }} · {{ user.email }}</option></select></div><div><label class="mb-1 block text-sm font-medium">Reason</label><textarea formControlName="reason" class="field" rows="3"></textarea></div><div class="flex justify-end gap-3"><button type="button" mat-dialog-close class="rounded-lg border px-4 py-2 text-sm">Cancel</button><button [disabled]="form.invalid || saving" class="rounded-lg bg-blue-700 px-4 py-2 text-sm font-semibold text-white">Assign</button></div></form></div>`,
  styles: [`.field{width:100%;border:1px solid #cbd5e1;border-radius:.5rem;padding:.5rem .75rem;font-size:.875rem}`]
})
export class LeadAssignDialogComponent {
  private readonly fb = inject(FormBuilder); private readonly api = inject(LeadService); private readonly userApi = inject(UserService); private readonly snack = inject(MatSnackBar); private readonly ref = inject(MatDialogRef<LeadAssignDialogComponent>);
  users: User[] = [];
  saving = false; form = this.fb.group({ assignedToId: [null as number | null, Validators.required], reason: ['', Validators.required] });
  constructor(@Inject(MAT_DIALOG_DATA) readonly data: Lead) {
    this.form.patchValue({ assignedToId: data.assignedToId });
    this.userApi.getUsers(0, 100).subscribe({
      next: response => this.users = response.data.content,
      error: () => this.snack.open('Unable to load users for assignment.', 'Dismiss', { duration: 3500 })
    });
  }
  save(): void { if (this.form.invalid) return; this.saving = true; const value = this.form.getRawValue(); this.api.assign(this.data.id, Number(value.assignedToId), value.reason || '').subscribe({ next: () => this.ref.close(true), error: () => { this.saving = false; this.snack.open('Unable to assign lead.', 'Dismiss', { duration: 3500 }); } }); }
}

@Component({
  changeDetection: ChangeDetectionStrategy.Eager,
  selector: 'app-lead-history-dialog', standalone: true, imports: [CommonModule, MatDialogModule],
  template: `<div class="p-6"><h2 class="text-lg font-semibold text-slate-950">Assignment history</h2><p class="text-sm text-slate-500">{{ data.name }}</p><div *ngIf="!data.history.length" class="py-8 text-center text-sm text-slate-500">No assignment changes recorded.</div><div class="mt-4 space-y-3"><article *ngFor="let item of data.history" class="rounded-lg border border-slate-200 p-3"><p class="text-sm font-medium">{{ item.fromUserName || 'Unassigned' }} <span class="text-slate-400">→</span> {{ item.toUserName || 'Unassigned' }}</p><p class="mt-1 text-xs text-slate-500">{{ item.reason || 'No reason provided' }} · {{ item.assignedAt | date:'medium' }}</p></article></div><div class="mt-5 flex justify-end"><button mat-dialog-close class="rounded-lg border border-slate-200 px-4 py-2 text-sm">Close</button></div></div>`
})
export class LeadHistoryDialogComponent { constructor(@Inject(MAT_DIALOG_DATA) readonly data: { name: string; history: LeadAssignmentHistory[] }) {} }

@Component({
  changeDetection: ChangeDetectionStrategy.Eager,
  selector: 'app-lead-status-dialog', standalone: true, imports: [CommonModule, ReactiveFormsModule, MatDialogModule, MatSnackBarModule],
  template: `<div class="p-6"><h2 class="text-lg font-semibold">Update lead status</h2><p class="mt-1 text-sm text-slate-500">{{ data.firstName }} {{ data.lastName }}</p><form class="mt-5 space-y-4" [formGroup]="form" (ngSubmit)="save()"><div><label class="mb-1 block text-sm font-medium">Status</label><select formControlName="status" class="field"><option *ngFor="let status of statuses" [value]="status">{{ status }}</option></select></div><div class="flex justify-end gap-3"><button type="button" mat-dialog-close class="rounded-lg border px-4 py-2 text-sm">Cancel</button><button [disabled]="saving || form.invalid" class="rounded-lg bg-blue-700 px-4 py-2 text-sm font-semibold text-white">Save status</button></div></form></div>`,
  styles: [`.field{width:100%;border:1px solid #cbd5e1;border-radius:.5rem;padding:.5rem .75rem;font-size:.875rem}`]
})
export class LeadStatusDialogComponent {
  private readonly fb = inject(FormBuilder);
  private readonly api = inject(LeadService);
  private readonly snack = inject(MatSnackBar);
  private readonly ref = inject(MatDialogRef<LeadStatusDialogComponent>);
  readonly statuses = LEAD_STATUSES;
  saving = false;
  form = this.fb.group({ status: ['NEW' as LeadStatus, Validators.required] });
  constructor(@Inject(MAT_DIALOG_DATA) readonly data: Lead) { this.form.patchValue({ status: data.status }); }
  save(): void {
    if (this.form.invalid) return;
    this.saving = true;
    this.api.updateStatus(this.data.id, this.form.value.status || 'NEW').subscribe({
      next: () => { this.snack.open('Lead status updated.', 'Dismiss', { duration: 2500 }); this.ref.close(true); },
      error: () => { this.saving = false; this.snack.open('Unable to update lead status.', 'Dismiss', { duration: 4000 }); }
    });
  }
}

@Component({
  changeDetection: ChangeDetectionStrategy.Eager,
  selector: 'app-lead-convert-dialog', standalone: true, imports: [CommonModule, ReactiveFormsModule, MatDialogModule, MatSnackBarModule],
  template: `<div class="p-6"><h2 class="text-lg font-semibold">Convert lead</h2><p class="mt-1 text-sm text-slate-500">Create a company and optionally a deal from {{ data.lead.firstName }} {{ data.lead.lastName }}.</p><form class="mt-5 space-y-4" [formGroup]="form" (ngSubmit)="save()"><div><label class="mb-1 block text-sm font-medium">Existing company</label><select formControlName="existingCompanyId" class="field"><option value="">Create a new company instead</option><option *ngFor="let company of data.companies" [value]="company.id">{{ company.name }}</option></select></div><div *ngIf="!form.value.existingCompanyId"><label class="mb-1 block text-sm font-medium">Company name</label><input formControlName="companyName" class="field" /></div><div *ngIf="!form.value.existingCompanyId"><label class="mb-1 block text-sm font-medium">Industry</label><input formControlName="industry" class="field" /></div><label class="flex items-center gap-2 text-sm"><input type="checkbox" formControlName="createDeal" /> Create a deal</label><div *ngIf="form.value.createDeal" class="grid gap-3 sm:grid-cols-2"><input placeholder="Deal name" formControlName="dealName" class="field" /><input placeholder="Deal amount" type="number" formControlName="dealAmount" class="field" /></div><div class="flex justify-end gap-3"><button type="button" mat-dialog-close class="rounded-lg border px-4 py-2 text-sm">Cancel</button><button [disabled]="saving" class="rounded-lg bg-blue-700 px-4 py-2 text-sm font-semibold text-white">Convert</button></div></form></div>`,
  styles: [`.field{width:100%;border:1px solid #cbd5e1;border-radius:.5rem;padding:.5rem .75rem;font-size:.875rem}`]
})
export class LeadConvertDialogComponent {
  private readonly fb = inject(FormBuilder); private readonly api = inject(LeadService); private readonly snack = inject(MatSnackBar); private readonly ref = inject(MatDialogRef<LeadConvertDialogComponent>);
  saving = false; form = this.fb.group({ existingCompanyId: [''], companyName: [''], industry: [''], createDeal: [false], dealName: [''], dealAmount: [null as number | null] });
  constructor(@Inject(MAT_DIALOG_DATA) readonly data: { lead: Lead; companies: CompanySummary[] }) {
    this.form.controls.existingCompanyId.valueChanges.subscribe(() => this.updateValidators());
    this.form.controls.createDeal.valueChanges.subscribe(() => this.updateValidators());
    this.updateValidators();
  }
  private updateValidators(): void {
    const companyName = this.form.controls.companyName;
    const dealName = this.form.controls.dealName;
    const dealAmount = this.form.controls.dealAmount;
    if (!this.form.controls.existingCompanyId.value) companyName.addValidators(Validators.required);
    else companyName.clearValidators();
    if (this.form.controls.createDeal.value) {
      dealName.addValidators(Validators.required);
      dealAmount.addValidators([Validators.required, Validators.min(0)]);
    } else {
      dealName.clearValidators();
      dealAmount.clearValidators();
    }
    companyName.updateValueAndValidity();
    dealName.updateValueAndValidity();
    dealAmount.updateValueAndValidity();
  }
  save(): void {
    if (this.form.invalid) { this.form.markAllAsTouched(); return; }
    this.saving = true; const raw = this.form.getRawValue();
    const request: LeadConvertRequest = { existingCompanyId: raw.existingCompanyId ? Number(raw.existingCompanyId) : null, companyName: raw.companyName, industry: raw.industry, createDeal: !!raw.createDeal, dealName: raw.dealName, dealAmount: raw.dealAmount };
    this.api.convert(this.data.lead.id, request).subscribe({ next: () => { this.snack.open('Lead converted successfully.', 'Dismiss', { duration: 2500 }); this.ref.close(true); }, error: () => { this.saving = false; this.snack.open('Unable to convert lead.', 'Dismiss', { duration: 4000 }); } });
  }
}

@Component({
  changeDetection: ChangeDetectionStrategy.Eager,
  selector: 'app-lead-import-dialog', standalone: true, imports: [CommonModule, MatDialogModule, MatSnackBarModule],
  template: `<div class="p-6"><h2 class="text-lg font-semibold">Import leads</h2><p class="mt-1 text-sm text-slate-500">Select a CSV file to import leads. The results will be summarized here.</p><input class="mt-5 block w-full rounded-lg border border-slate-200 p-3 text-sm" type="file" accept=".csv,text/csv" (change)="select($event)" /><div *ngIf="result" class="mt-4 rounded-lg bg-slate-50 p-4 text-sm"><p>{{ result.importedCount }} imported · {{ result.skippedDuplicateCount }} duplicates · {{ result.failedCount }} failed ({{ result.totalRows }} rows)</p><p *ngFor="let error of result.errors" class="mt-1 text-xs text-rose-700">{{ error }}</p></div><div class="mt-5 flex justify-end gap-3"><button type="button" [mat-dialog-close]="!!result" class="rounded-lg border px-4 py-2 text-sm">{{ result ? 'Done' : 'Close' }}</button><button type="button" [disabled]="!file || saving" (click)="upload()" class="rounded-lg bg-blue-700 px-4 py-2 text-sm font-semibold text-white disabled:opacity-50">{{ saving ? 'Importing…' : 'Import CSV' }}</button></div></div>`
})
export class LeadImportDialogComponent {
  private readonly api = inject(LeadService); private readonly snack = inject(MatSnackBar); private readonly ref = inject(MatDialogRef<LeadImportDialogComponent>);
  file?: File; result?: LeadImportResult; saving = false;
  select(event: Event): void { this.file = (event.target as HTMLInputElement).files?.[0]; }
  upload(): void { if (!this.file) return; this.saving = true; this.api.import(this.file).subscribe({ next: response => { this.result = response.data; this.saving = false; this.snack.open('Lead import completed.', 'Dismiss', { duration: 2500 }); }, error: () => { this.saving = false; this.snack.open('Unable to import this CSV file.', 'Dismiss', { duration: 4000 }); } }); }
}
