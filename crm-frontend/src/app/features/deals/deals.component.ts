import { CommonModule } from '@angular/common';
import { ChangeDetectionStrategy, Component, DestroyRef, Inject, OnInit, inject } from '@angular/core';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { Subject, Subscription, debounceTime, distinctUntilChanged } from 'rxjs';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { ActivatedRoute } from '@angular/router';
import { MatDialog, MatDialogModule, MatDialogRef, MAT_DIALOG_DATA } from '@angular/material/dialog';
import { MatPaginatorModule, PageEvent } from '@angular/material/paginator';
import { MatSnackBar, MatSnackBarModule } from '@angular/material/snack-bar';
import { MatTableModule } from '@angular/material/table';
import { CompanySummary } from '../../core/models/company.model';
import { ContactSummaryResponse } from '../../core/models/contact.model';
import { Deal, DealRequest, DealStage, DealStageHistory, PipelineSummary } from '../../core/models/deal.model';
import { Lead } from '../../core/models/lead.model';
import { User } from '../../core/models/user.model';
import { CompanyService } from '../../core/services/company.service';
import { ContactService } from '../../core/services/contact.service';
import { DealService } from '../../core/services/deal.service';
import { LeadService } from '../../core/services/lead.service';
import { SettingsService } from '../../core/services/settings.service';
import { UserContextService } from '../../core/services/user-context.service';
import { UserService } from '../../core/services/user.service';

const STAGES: DealStage[] = ['NEW', 'CONTACTED', 'QUALIFIED', 'PROPOSAL', 'NEGOTIATION', 'WON', 'LOST'];

@Component({
  changeDetection: ChangeDetectionStrategy.Eager,
  selector: 'app-deals',
  standalone: true,
  imports: [CommonModule, MatTableModule, MatPaginatorModule, MatDialogModule, MatSnackBarModule],
  template: `
    <section class="space-y-6">
      <header class="flex flex-wrap items-end justify-between gap-4">
        <div>
          <p class="text-sm font-medium text-blue-700">Revenue management</p>
          <h1 class="mt-1 text-2xl font-semibold tracking-tight text-slate-950">Deals</h1>
          <p class="mt-1 text-sm text-slate-500">Track opportunities and forecast your sales pipeline.</p>
        </div>
        <div class="flex gap-2">
          <button type="button" (click)="toggleView()" class="rounded-xl border border-slate-200 bg-white px-4 py-2.5 text-sm font-semibold text-slate-700 hover:bg-slate-50">
            {{ view === 'board' ? 'Table view' : 'Pipeline board' }}
          </button>
          <button type="button" (click)="openForm()" class="rounded-xl bg-blue-700 px-4 py-2.5 text-sm font-semibold text-white hover:bg-blue-800">
            + New Deal
          </button>
        </div>
      </header>

      <div class="grid gap-3 sm:grid-cols-2 lg:grid-cols-4 xl:grid-cols-7">
        <article *ngFor="let stage of stages" class="rounded-xl border border-slate-200/80 bg-white p-3 shadow-xs">
          <p class="text-xs font-medium uppercase tracking-wide text-slate-500">{{ stage }}</p>
          <p class="mt-2 text-lg font-semibold text-slate-950">{{ summaryValue(stage, 'count') }} <span class="text-xs font-normal text-slate-500">deals</span></p>
          <p class="text-xs font-medium text-emerald-700">{{ summaryValue(stage, 'value') | currency:settingsService.activeCurrency():'symbol':'1.0-0' }}</p>
        </article>
      </div>

      <div class="rounded-xl border border-slate-200/80 bg-white p-4 shadow-xs">
        <div class="flex flex-wrap items-center gap-3">
          <label class="relative min-w-56 flex-1">
            <span class="material-symbols-outlined absolute left-3 top-1/2 -translate-y-1/2 text-lg text-slate-400">search</span>
            <input class="w-full rounded-lg border border-slate-200 py-2 pl-10 pr-3 text-sm outline-none focus:border-blue-500"
                   placeholder="Search deals..." [value]="search" (input)="onSearchInput($any($event.target).value)" />
          </label>
          <select class="rounded-lg border border-slate-200 bg-white px-3 py-2 text-sm" [value]="stageFilter" (change)="stageFilter = $any($event.target).value; load()">
            <option value="">All stages</option>
            <option *ngFor="let stage of stages" [value]="stage">{{ stage }}</option>
          </select>
          <select class="rounded-lg border border-slate-200 bg-white px-3 py-2 text-sm" [value]="archivedFilter" (change)="archivedFilter = $any($event.target).value; load()">
            <option value="false">Active deals</option>
            <option value="true">Archived deals</option>
          </select>
          <button type="button" (click)="reset()" class="rounded-lg border border-slate-200 px-3 py-2 text-sm text-slate-600">Reset</button>
        </div>
      </div>

      <div *ngIf="view === 'board' && loading" class="flex items-center justify-center gap-3 rounded-xl border border-slate-200 bg-white p-8 text-sm text-slate-500">
        <span class="material-symbols-outlined animate-spin text-blue-700">progress_activity</span>Loading pipeline…
      </div>

      <div *ngIf="view === 'board' && !loading" class="flex gap-4 overflow-x-auto pb-2">
        <section *ngFor="let stage of stages" class="w-72 shrink-0 rounded-xl border border-slate-200/80 bg-slate-50 p-3">
          <div class="mb-3 flex items-center justify-between">
            <h2 class="text-xs font-semibold uppercase tracking-wide text-slate-600">{{ stage }}</h2>
            <span class="rounded-full bg-white px-2 py-0.5 text-xs text-slate-600">{{ dealsForStage(stage).length }}</span>
          </div>
          <article *ngFor="let deal of dealsForStage(stage)" class="mb-3 rounded-xl border border-slate-200 bg-white p-4 shadow-xs">
            <div class="flex items-start justify-between gap-2">
              <div>
                <p class="text-xs text-slate-500">{{ deal.companyName || 'No company' }}</p>
                <h3 class="mt-1 text-sm font-semibold text-slate-900">{{ deal.name }}</h3>
              </div>
              <button type="button" (click)="moveStage(deal)" title="Move stage" class="text-slate-500 hover:text-blue-700">
                <span class="material-symbols-outlined text-lg">swap_horiz</span>
              </button>
            </div>
            <div class="mt-4 flex items-center justify-between border-t border-slate-100 pt-3">
              <span class="text-sm font-semibold text-slate-900">{{ deal.amount | currency:settingsService.activeCurrency():'symbol':'1.0-0' }}</span>
              <span class="text-xs text-slate-500">{{ deal.probability }}%</span>
            </div>
            <div class="mt-2 flex justify-between text-xs text-slate-500">
              <span>{{ deal.assignedToName || 'Unassigned' }}</span>
              <button type="button" (click)="history(deal)" class="text-blue-700 hover:underline">History</button>
            </div>
          </article>
          <p *ngIf="!dealsForStage(stage).length" class="py-5 text-center text-xs text-slate-400">No deals in this stage</p>
        </section>
      </div>

      <div *ngIf="view === 'table'" class="overflow-hidden rounded-xl border border-slate-200/80 bg-white shadow-xs">
        <div *ngIf="loading" class="flex items-center justify-center gap-3 p-8 text-sm text-slate-500">
          <span class="material-symbols-outlined animate-spin text-blue-700">progress_activity</span>Loading deals…
        </div>
        <table *ngIf="!loading && rows.length" mat-table [dataSource]="rows" class="w-full">
          <ng-container matColumnDef="name">
            <th mat-header-cell *matHeaderCellDef>Deal</th>
            <td mat-cell *matCellDef="let row">
              <div class="font-medium">{{ row.name }}</div>
              <div class="text-xs text-slate-500">{{ row.companyName || 'No company linked' }}</div>
            </td>
          </ng-container>
          <ng-container matColumnDef="stage">
            <th mat-header-cell *matHeaderCellDef>Stage</th>
            <td mat-cell *matCellDef="let row"><span [class]="stageBadge(row.stage)">{{ row.stage }}</span></td>
          </ng-container>
          <ng-container matColumnDef="amount">
            <th mat-header-cell *matHeaderCellDef>Amount</th>
            <td mat-cell *matCellDef="let row">{{ row.amount | currency:settingsService.activeCurrency():'symbol':'1.0-0' }}</td>
          </ng-container>
          <ng-container matColumnDef="probability">
            <th mat-header-cell *matHeaderCellDef>Probability</th>
            <td mat-cell *matCellDef="let row">{{ row.probability }}%</td>
          </ng-container>
          <ng-container matColumnDef="close">
            <th mat-header-cell *matHeaderCellDef>Expected close</th>
            <td mat-cell *matCellDef="let row">{{ row.expectedCloseDate | date:'mediumDate' }}</td>
          </ng-container>
          <ng-container matColumnDef="actions">
            <th mat-header-cell *matHeaderCellDef>Actions</th>
            <td mat-cell *matCellDef="let row">
              <div class="flex gap-3">
                <button type="button" (click)="openForm(row)" class="text-xs font-medium text-blue-700">Edit</button>
                <button type="button" (click)="moveStage(row)" class="text-xs font-medium text-slate-600">Move stage</button>
                <button type="button" (click)="history(row)" class="text-xs font-medium text-slate-600">History</button>
                <button *ngIf="!userContext.isEmployee()" type="button" (click)="assign(row)" class="text-xs font-medium text-slate-600">Assign</button>
                <button *ngIf="!userContext.isEmployee()" type="button" (click)="archive(row)" class="text-xs font-medium text-rose-700">
                  {{ row.isArchived ? 'Restore' : 'Archive' }}
                </button>
              </div>
            </td>
          </ng-container>
          <tr mat-header-row *matHeaderRowDef="columns"></tr>
          <tr mat-row *matRowDef="let row; columns: columns" class="hover:bg-slate-50"></tr>
        </table>
        <div *ngIf="!loading && !rows.length" class="px-6 py-14 text-center">
          <h2 class="text-sm font-semibold text-slate-900">No deals found</h2>
          <p class="mt-1 text-sm text-slate-500">Create a deal or adjust the current filters.</p>
        </div>
        <mat-paginator *ngIf="total > pageSize" [length]="total" [pageIndex]="page" [pageSize]="pageSize"
                       [pageSizeOptions]="[10,20,50]" (page)="pageChanged($event)" aria-label="Deals pages"></mat-paginator>
      </div>
    </section>
  `
})
export class DealsComponent implements OnInit {
  private readonly api = inject(DealService);
  private readonly companiesApi = inject(CompanyService);
  private readonly contactsApi = inject(ContactService);
  private readonly leadsApi = inject(LeadService);
  private readonly dialog = inject(MatDialog);
  private readonly snack = inject(MatSnackBar);
  private readonly route = inject(ActivatedRoute);
  readonly settingsService = inject(SettingsService);
  readonly userContext = inject(UserContextService);
  readonly stages = STAGES;

  rows: Deal[] = [];
  summary: PipelineSummary[] = [];
  columns = ['name', 'stage', 'amount', 'probability', 'close', 'actions'];
  view: 'board' | 'table' = 'board';
  search = '';
  stageFilter = '';
  archivedFilter = 'false';
  loading = false;
  page = 0;
  pageSize = 10;
  total = 0;
  companies: CompanySummary[] = [];
  contacts: ContactSummaryResponse[] = [];
  leads: Lead[] = [];

  private readonly destroyRef = inject(DestroyRef);
  private readonly search$ = new Subject<string>();
  private loadSub?: Subscription;

  ngOnInit(): void {
    this.search$.pipe(
      debounceTime(300),
      distinctUntilChanged(),
      takeUntilDestroyed(this.destroyRef)
    ).subscribe(() => {
      this.page = 0;
      this.load();
    });
    this.api.pipelineSummary().subscribe({
      next: result => (this.summary = result.data),
      error: () => this.snack.open('Unable to load pipeline summary.', 'Dismiss', { duration: 4000 })
    });
    this.companiesApi.dropdown().subscribe({
      next: result => (this.companies = result.data),
      error: () => this.snack.open('Unable to load companies.', 'Dismiss', { duration: 4000 })
    });
    this.contactsApi.getContactSummaries().subscribe({
      next: result => (this.contacts = result.data || []),
      error: () => {}
    });
    this.leadsApi.list({ archived: false, size: 100 }).subscribe({
      next: result => (this.leads = result.data?.content || []),
      error: () => {}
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
    const board = this.view === 'board';
    this.loadSub = this.api.list({
      search: this.search,
      stage: (this.stageFilter as DealStage) || undefined,
      archived: this.archivedFilter === 'true',
      page: board ? 0 : this.page,
      size: board ? 100 : this.pageSize
    }).subscribe({
      next: result => {
        this.rows = result.data.content;
        this.total = result.data.totalElements;
        this.loading = false;
      },
      error: () => {
        this.loading = false;
        this.snack.open('Unable to load deals.', 'Dismiss', { duration: 4000 });
      }
    });
  }

  refresh(): void {
    this.load();
    this.api.pipelineSummary().subscribe({
      next: result => (this.summary = result.data),
      error: () => this.snack.open('Unable to refresh pipeline summary.', 'Dismiss', { duration: 4000 })
    });
  }

  summaryValue(stage: DealStage, key: 'count' | 'value'): number {
    const item = this.summary.find(entry => entry.stage === stage);
    return key === 'count' ? item?.dealCount || 0 : item?.totalValue || 0;
  }

  dealsForStage(stage: DealStage): Deal[] {
    return this.rows.filter(deal => deal.stage === stage);
  }

  toggleView(): void {
    this.view = this.view === 'board' ? 'table' : 'board';
    this.page = 0;
    this.load();
  }

  stageBadge(stage: DealStage): string {
    const styles: Record<DealStage, string> = {
      NEW: 'border-slate-200 bg-slate-100 text-slate-700',
      CONTACTED: 'border-indigo-200 bg-indigo-50 text-indigo-700',
      QUALIFIED: 'border-amber-200 bg-amber-50 text-amber-700',
      PROPOSAL: 'border-indigo-200 bg-indigo-50 text-indigo-700',
      NEGOTIATION: 'border-amber-200 bg-amber-50 text-amber-700',
      WON: 'border-emerald-200 bg-emerald-50 text-emerald-700',
      LOST: 'border-rose-200 bg-rose-50 text-rose-700'
    };
    return `rounded-full border px-2.5 py-0.5 text-xs font-medium ${styles[stage]}`;
  }

  pageChanged(event: PageEvent): void {
    this.page = event.pageIndex;
    this.pageSize = event.pageSize;
    this.load();
  }

  reset(): void {
    this.search = '';
    this.stageFilter = '';
    this.archivedFilter = 'false';
    this.page = 0;
    this.load();
  }

  openForm(deal?: Deal): void {
    this.dialog.open(DealFormDialogComponent, {
      width: '620px',
      maxWidth: '95vw',
      maxHeight: '90vh',
      data: { deal, companies: this.companies, contacts: this.contacts, leads: this.leads }
    }).afterClosed().subscribe(saved => { if (saved) this.refresh(); });
  }

  moveStage(deal: Deal): void {
    this.dialog.open(DealStageDialogComponent, { width: '480px', maxWidth: '95vw', data: deal })
      .afterClosed().subscribe(saved => { if (saved) this.refresh(); });
  }

  history(deal: Deal): void {
    this.api.stageHistory(deal.id).subscribe({
      next: result => this.dialog.open(DealHistoryDialogComponent, { width: '560px', maxWidth: '95vw', data: { deal, history: result.data } }),
      error: () => this.snack.open('Unable to load deal history.', 'Dismiss', { duration: 4000 })
    });
  }

  assign(deal: Deal): void {
    this.dialog.open(DealAssignDialogComponent, { width: '420px', maxWidth: '95vw', data: deal })
      .afterClosed().subscribe(saved => { if (saved) this.refresh(); });
  }

  archive(deal: Deal): void {
    this.api.archive(deal.id, !deal.isArchived).subscribe({
      next: () => {
        this.snack.open(deal.isArchived ? 'Deal restored.' : 'Deal archived.', 'Dismiss', { duration: 2500 });
        this.refresh();
      },
      error: () => this.snack.open('Unable to update deal.', 'Dismiss', { duration: 4000 })
    });
  }
}

@Component({
  changeDetection: ChangeDetectionStrategy.Eager,
  selector: 'app-deal-form-dialog',
  standalone: true,
  imports: [CommonModule, ReactiveFormsModule, MatDialogModule, MatSnackBarModule],
  template: `
    <div class="max-h-[85vh] overflow-y-auto p-6">
      <h2 class="text-xl font-semibold">{{ data.deal ? 'Edit deal' : 'New deal' }}</h2>
      <form class="mt-5 space-y-4" [formGroup]="form" (ngSubmit)="save()">
        <div>
          <label class="mb-1 block text-sm font-medium">Deal name *</label>
          <input formControlName="name" class="field" />
        </div>
        <div class="grid gap-4 sm:grid-cols-2">
          <div>
            <label class="mb-1 block text-sm font-medium">Company (optional)</label>
            <select formControlName="companyId" class="field">
              <option value="">No company selected</option>
              <option *ngFor="let company of data.companies" [value]="company.id">{{ company.name }}</option>
            </select>
          </div>
          <div>
            <label class="mb-1 block text-sm font-medium">Stage</label>
            <select formControlName="stage" class="field">
              <option *ngFor="let stage of stages" [value]="stage">{{ stage }}</option>
            </select>
          </div>
          <div>
            <label class="mb-1 block text-sm font-medium">Amount *</label>
            <input type="number" min="0" formControlName="amount" class="field" />
          </div>
          <div>
            <label class="mb-1 block text-sm font-medium">Probability (%)</label>
            <input type="number" min="0" max="100" formControlName="probability" class="field" />
          </div>
          <div>
            <label class="mb-1 block text-sm font-medium">Expected close date</label>
            <input type="date" formControlName="expectedCloseDate" class="field" />
          </div>
          <div>
            <label class="mb-1 block text-sm font-medium">Contact (optional)</label>
            <select formControlName="contactId" class="field">
              <option value="">No contact linked</option>
              <option *ngFor="let contact of data.contacts" [value]="contact.id">
                {{ contact.fullName }}<ng-container *ngIf="contact.companyName"> · {{ contact.companyName }}</ng-container>
              </option>
            </select>
          </div>
          <div>
            <label class="mb-1 block text-sm font-medium">Lead (optional)</label>
            <select formControlName="leadId" class="field">
              <option value="">No lead linked</option>
              <option *ngFor="let lead of data.leads" [value]="lead.id">
                {{ lead.firstName }} {{ lead.lastName }}<ng-container *ngIf="lead.companyName"> · {{ lead.companyName }}</ng-container>
              </option>
            </select>
          </div>
        </div>
        <div>
          <label class="mb-1 block text-sm font-medium">Notes</label>
          <textarea rows="3" formControlName="notes" class="field"></textarea>
        </div>
        <div class="flex justify-end gap-3 border-t border-slate-100 pt-4">
          <button type="button" mat-dialog-close class="rounded-lg border px-4 py-2 text-sm">Cancel</button>
          <button [disabled]="form.invalid || saving" class="rounded-lg bg-blue-700 px-4 py-2 text-sm font-semibold text-white disabled:opacity-50">
            {{ saving ? 'Saving…' : 'Save deal' }}
          </button>
        </div>
      </form>
    </div>
  `,
  styles: [`.field{width:100%;border:1px solid #cbd5e1;border-radius:.5rem;padding:.5rem .75rem;font-size:.875rem;outline:none}.field:focus{border-color:#3b82f6}`]
})
export class DealFormDialogComponent {
  private readonly fb = inject(FormBuilder);
  private readonly api = inject(DealService);
  private readonly snack = inject(MatSnackBar);
  private readonly ref = inject(MatDialogRef<DealFormDialogComponent>);
  readonly stages = STAGES;
  saving = false;

  form = this.fb.group({
    name: ['', Validators.required],
    companyId: [''],
    contactId: [''],
    leadId: [''],
    assignedToId: [null as number | null],
    stage: ['NEW' as DealStage, Validators.required],
    amount: [0, [Validators.required, Validators.min(0)]],
    probability: [0, [Validators.min(0), Validators.max(100)]],
    expectedCloseDate: [''],
    notes: ['']
  });

  constructor(@Inject(MAT_DIALOG_DATA) readonly data: {
    deal?: Deal;
    companies: CompanySummary[];
    contacts: ContactSummaryResponse[];
    leads: Lead[];
  }) {
    if (data.deal) {
      this.form.patchValue({
        ...data.deal,
        companyId: data.deal.companyId ? String(data.deal.companyId) : '',
        contactId: data.deal.contactId ? String(data.deal.contactId) : '',
        leadId: data.deal.leadId ? String(data.deal.leadId) : '',
        expectedCloseDate: data.deal.expectedCloseDate || ''
      });
    }
  }

  save(): void {
    if (this.form.invalid) {
      this.form.markAllAsTouched();
      return;
    }
    this.saving = true;
    const raw = this.form.getRawValue();
    const request: DealRequest = {
      name: (raw.name || '').trim(),
      companyId: raw.companyId ? Number(raw.companyId) : null,
      contactId: raw.contactId ? Number(raw.contactId) : null,
      leadId: raw.leadId ? Number(raw.leadId) : null,
      assignedToId: raw.assignedToId,
      stage: raw.stage || 'NEW',
      amount: Number(raw.amount) || 0,
      probability: Number(raw.probability) || 0,
      expectedCloseDate: raw.expectedCloseDate ? raw.expectedCloseDate : null,
      notes: raw.notes || null
    };
    const op = this.data.deal ? this.api.update(this.data.deal.id, request) : this.api.create(request);
    op.subscribe({
      next: () => {
        this.snack.open('Deal saved successfully.', 'Dismiss', { duration: 2500 });
        this.ref.close(true);
      },
      error: (err) => {
        this.saving = false;
        this.snack.open(err?.error?.message || 'Unable to save deal.', 'Dismiss', { duration: 4500 });
      }
    });
  }
}

@Component({
  changeDetection: ChangeDetectionStrategy.Eager,
  selector: 'app-deal-stage-dialog',
  standalone: true,
  imports: [CommonModule, ReactiveFormsModule, MatDialogModule, MatSnackBarModule],
  template: `
    <div class="p-6">
      <h2 class="text-lg font-semibold">Move deal stage</h2>
      <p class="mt-1 text-sm text-slate-500">{{ data.name }}</p>
      <form class="mt-5 space-y-4" [formGroup]="form" (ngSubmit)="save()">
        <div>
          <label class="mb-1 block text-sm font-medium">New stage</label>
          <select formControlName="stage" class="field">
            <option *ngFor="let stage of stages" [value]="stage">{{ stage }}</option>
          </select>
        </div>
        <div *ngIf="form.value.stage === 'LOST'">
          <label class="mb-1 block text-sm font-medium">Lost reason *</label>
          <textarea rows="3" formControlName="lostReason" class="field"></textarea>
          <small *ngIf="form.controls.lostReason.touched && form.controls.lostReason.invalid" class="text-rose-600">
            A lost reason is required.
          </small>
        </div>
        <div>
          <label class="mb-1 block text-sm font-medium">Notes</label>
          <textarea rows="2" formControlName="notes" class="field"></textarea>
        </div>
        <div class="flex justify-end gap-3">
          <button type="button" mat-dialog-close class="rounded-lg border px-4 py-2 text-sm">Cancel</button>
          <button [disabled]="form.invalid || saving" class="rounded-lg bg-blue-700 px-4 py-2 text-sm font-semibold text-white">Update stage</button>
        </div>
      </form>
    </div>
  `,
  styles: [`.field{width:100%;border:1px solid #cbd5e1;border-radius:.5rem;padding:.5rem .75rem;font-size:.875rem}`]
})
export class DealStageDialogComponent {
  private readonly fb = inject(FormBuilder);
  private readonly api = inject(DealService);
  private readonly snack = inject(MatSnackBar);
  private readonly ref = inject(MatDialogRef<DealStageDialogComponent>);
  readonly stages = STAGES;
  saving = false;
  form = this.fb.group({ stage: ['NEW' as DealStage, Validators.required], lostReason: [''], notes: [''] });

  constructor(@Inject(MAT_DIALOG_DATA) readonly data: Deal) {
    this.form.patchValue({ stage: data.stage });
    this.form.controls.stage.valueChanges.subscribe(stage => {
      if (stage === 'LOST') this.form.controls.lostReason.addValidators(Validators.required);
      else this.form.controls.lostReason.clearValidators();
      this.form.controls.lostReason.updateValueAndValidity();
    });
  }

  save(): void {
    if (this.form.invalid) {
      this.form.markAllAsTouched();
      return;
    }
    this.saving = true;
    const value = this.form.getRawValue();
    this.api.updateStage(this.data.id, value.stage as DealStage, value.lostReason || undefined, value.notes || undefined).subscribe({
      next: () => {
        this.snack.open('Deal stage updated.', 'Dismiss', { duration: 2500 });
        this.ref.close(true);
      },
      error: (err) => {
        this.saving = false;
        this.snack.open(err?.error?.message || 'Unable to update deal stage.', 'Dismiss', { duration: 4000 });
      }
    });
  }
}

@Component({
  changeDetection: ChangeDetectionStrategy.Eager,
  selector: 'app-deal-history-dialog',
  standalone: true,
  imports: [CommonModule, MatDialogModule],
  template: `
    <div class="p-6">
      <h2 class="text-lg font-semibold">Stage history</h2>
      <p class="text-sm text-slate-500">{{ data.deal.name }}</p>
      <div *ngIf="!data.history.length" class="py-8 text-center text-sm text-slate-500">No stage changes recorded.</div>
      <div class="mt-4 space-y-3">
        <article *ngFor="let item of data.history" class="rounded-lg border border-slate-200 p-3">
          <p class="text-sm font-medium">{{ item.fromStage || 'Created' }} → {{ item.toStage }}</p>
          <p class="mt-1 text-xs text-slate-500">{{ item.notes || 'No notes' }} · {{ item.changedAt | date:'medium' }}</p>
        </article>
      </div>
      <div class="mt-5 flex justify-end"><button mat-dialog-close class="rounded-lg border px-4 py-2 text-sm">Close</button></div>
    </div>
  `
})
export class DealHistoryDialogComponent {
  constructor(@Inject(MAT_DIALOG_DATA) readonly data: { deal: Deal; history: DealStageHistory[] }) {}
}

@Component({
  changeDetection: ChangeDetectionStrategy.Eager,
  selector: 'app-deal-assign-dialog',
  standalone: true,
  imports: [CommonModule, ReactiveFormsModule, MatDialogModule, MatSnackBarModule],
  template: `
    <div class="p-6">
      <h2 class="text-lg font-semibold">Assign deal</h2>
      <p class="mt-1 text-sm text-slate-500">{{ data.name }}</p>
      <form class="mt-5 space-y-4" [formGroup]="form" (ngSubmit)="save()">
        <div>
          <label class="mb-1 block text-sm font-medium">Assignee</label>
          <select formControlName="assignedToId" class="w-full rounded-lg border border-slate-300 px-3 py-2 text-sm">
            <option [ngValue]="null">Select a user</option>
            <option *ngFor="let user of users" [ngValue]="user.id">{{ user.firstName }} {{ user.lastName }} · {{ user.email }}</option>
          </select>
        </div>
        <div class="flex justify-end gap-3">
          <button type="button" mat-dialog-close class="rounded-lg border px-4 py-2 text-sm">Cancel</button>
          <button [disabled]="form.invalid || saving" class="rounded-lg bg-blue-700 px-4 py-2 text-sm font-semibold text-white">Assign</button>
        </div>
      </form>
    </div>
  `
})
export class DealAssignDialogComponent {
  private readonly fb = inject(FormBuilder);
  private readonly api = inject(DealService);
  private readonly userApi = inject(UserService);
  private readonly snack = inject(MatSnackBar);
  private readonly ref = inject(MatDialogRef<DealAssignDialogComponent>);
  users: User[] = [];
  saving = false;
  form = this.fb.group({ assignedToId: [null as number | null, Validators.required] });

  constructor(@Inject(MAT_DIALOG_DATA) readonly data: Deal) {
    this.form.patchValue({ assignedToId: data.assignedToId });
    this.userApi.getUsers(0, 100).subscribe({
      next: response => (this.users = response.data.content),
      error: () => this.snack.open('Unable to load users for assignment.', 'Dismiss', { duration: 3500 })
    });
  }

  save(): void {
    if (this.form.invalid) return;
    this.saving = true;
    this.api.assign(this.data.id, Number(this.form.value.assignedToId)).subscribe({
      next: () => this.ref.close(true),
      error: (err) => {
        this.saving = false;
        this.snack.open(err?.error?.message || 'Unable to assign deal.', 'Dismiss', { duration: 3500 });
      }
    });
  }
}
