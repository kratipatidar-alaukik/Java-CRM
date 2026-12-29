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
import { Company, CompanyRequest, CompanySize } from '../../core/models/company.model';
import { CompanyService } from '../../core/services/company.service';
import { UserContextService } from '../../core/services/user-context.service';

@Component({
  changeDetection: ChangeDetectionStrategy.Eager,
  selector: 'app-companies',
  standalone: true,
  imports: [CommonModule, MatTableModule, MatPaginatorModule, MatDialogModule, MatSnackBarModule],
  template: `
    <section class="space-y-6">
      <header class="flex flex-wrap items-end justify-between gap-4">
        <div>
          <p class="text-sm font-medium text-blue-700">Directory</p>
          <h1 class="mt-1 text-2xl font-semibold tracking-tight text-slate-950">Companies</h1>
          <p class="mt-1 text-sm text-slate-500">Manage the organizations in your customer portfolio.</p>
        </div>
        <button type="button" (click)="openForm()" class="rounded-xl bg-blue-700 px-4 py-2.5 text-sm font-semibold text-white shadow-sm hover:bg-blue-800">+ New Company</button>
      </header>

      <div class="rounded-xl border border-slate-200/80 bg-white p-4 shadow-xs">
        <div class="flex flex-wrap items-center gap-3">
          <label class="relative min-w-56 flex-1">
            <span class="material-symbols-outlined absolute left-3 top-1/2 -translate-y-1/2 text-lg text-slate-400">search</span>
            <input class="w-full rounded-lg border border-slate-200 bg-white py-2 pl-10 pr-3 text-sm text-slate-800 outline-none focus:border-blue-500" placeholder="Search companies..." [value]="search" (input)="onSearchInput($any($event.target).value)" />
          </label>
          <select class="rounded-lg border border-slate-200 bg-white px-3 py-2 text-sm text-slate-700" [value]="sizeFilter" (change)="sizeFilter = $any($event.target).value; load()">
            <option value="">All company sizes</option><option value="STARTUP">Startup</option><option value="SMALL">Small</option><option value="MEDIUM">Medium</option><option value="ENTERPRISE">Enterprise</option>
          </select>
          <button type="button" (click)="resetFilters()" class="rounded-lg border border-slate-200 px-3 py-2 text-sm text-slate-600 hover:bg-slate-50">Reset</button>
        </div>
      </div>

      <div class="overflow-hidden rounded-xl border border-slate-200/80 bg-white shadow-xs">
        <div *ngIf="loading" class="flex items-center justify-center gap-3 p-8 text-sm text-slate-500"><span class="material-symbols-outlined animate-spin text-blue-700">progress_activity</span>Loading companies…</div>
        <table *ngIf="!loading && rows.length" mat-table [dataSource]="rows" class="w-full">
          <ng-container matColumnDef="company">
            <th mat-header-cell *matHeaderCellDef>Company</th>
            <td mat-cell *matCellDef="let row"><div class="font-medium text-slate-900">{{ row.name }}</div><div class="text-xs text-slate-500">{{ row.website || row.email || 'No contact details' }}</div></td>
          </ng-container>
          <ng-container matColumnDef="industry"><th mat-header-cell *matHeaderCellDef>Industry</th><td mat-cell *matCellDef="let row">{{ row.industry || '—' }}</td></ng-container>
          <ng-container matColumnDef="size"><th mat-header-cell *matHeaderCellDef>Size</th><td mat-cell *matCellDef="let row"><span class="rounded-full border border-slate-200 bg-slate-100 px-2.5 py-0.5 text-xs font-medium text-slate-700">{{ row.companySize || 'Not set' }}</span></td></ng-container>
          <ng-container matColumnDef="location"><th mat-header-cell *matHeaderCellDef>Location</th><td mat-cell *matCellDef="let row">{{ location(row) }}</td></ng-container>
          <ng-container matColumnDef="owner"><th mat-header-cell *matHeaderCellDef>Owner</th><td mat-cell *matCellDef="let row">{{ row.ownerName || 'Unassigned' }}</td></ng-container>
          <ng-container matColumnDef="actions"><th mat-header-cell *matHeaderCellDef><span class="sr-only">Actions</span></th><td mat-cell *matCellDef="let row" class="text-right"><button type="button" (click)="edit(row)" class="mr-3 text-sm font-medium text-blue-700 hover:text-blue-900">Edit</button><button *ngIf="!userContext.isEmployee()" type="button" (click)="toggleArchive(row)" class="text-sm font-medium text-rose-700 hover:text-rose-900">{{ row.isActive ? 'Archive' : 'Restore' }}</button></td></ng-container>
          <tr mat-header-row *matHeaderRowDef="columns"></tr><tr mat-row *matRowDef="let row; columns: columns" class="hover:bg-slate-50"></tr>
        </table>
        <div *ngIf="!loading && !rows.length" class="px-6 py-14 text-center"><div class="mx-auto flex h-12 w-12 items-center justify-center rounded-full bg-slate-100 text-slate-500"><span class="material-symbols-outlined">domain</span></div><h2 class="mt-3 text-sm font-semibold text-slate-900">No companies found</h2><p class="mt-1 text-sm text-slate-500">Try changing your search or add your first company.</p><button type="button" (click)="openForm()" class="mt-4 text-sm font-semibold text-blue-700">Add a company</button></div>
        <mat-paginator *ngIf="total > pageSize" [length]="total" [pageIndex]="page" [pageSize]="pageSize" [pageSizeOptions]="[10, 20, 50]" (page)="pageChanged($event)" aria-label="Companies pages"></mat-paginator>
      </div>
    </section>
  `
})
export class CompaniesComponent implements OnInit {
  private readonly service = inject(CompanyService);
  private readonly dialog = inject(MatDialog);
  private readonly snack = inject(MatSnackBar);
  private readonly route = inject(ActivatedRoute);
  readonly userContext = inject(UserContextService);
  rows: Company[] = [];
  columns = ['company', 'industry', 'size', 'location', 'owner', 'actions'];
  search = '';
  sizeFilter = '';
  loading = false;
  page = 0;
  pageSize = 10;
  total = 0;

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

  location(company: Company): string {
    return [company.city, company.country].filter(value => !!value).join(', ') || '—';
  }

  load(): void {
    this.loadSub?.unsubscribe();
    this.loading = true;
    this.loadSub = this.service.list({ search: this.search, companySize: this.sizeFilter as CompanySize || undefined, page: this.page, size: this.pageSize })
      .subscribe({
        next: result => { this.rows = result.data.content; this.total = result.data.totalElements; this.loading = false; },
        error: () => { this.loading = false; this.snack.open('Unable to load companies.', 'Dismiss', { duration: 4000 }); }
      });
  }

  pageChanged(event: PageEvent): void { this.page = event.pageIndex; this.pageSize = event.pageSize; this.load(); }
  resetFilters(): void { this.search = ''; this.sizeFilter = ''; this.page = 0; this.load(); }
  openForm(company?: Company): void {
    const ref = this.dialog.open(CompanyFormDialogComponent, {
      width: '620px',
      maxWidth: '95vw',
      maxHeight: '90vh',
      data: company
    });
    ref.afterClosed().subscribe(saved => { if (saved) this.load(); });
  }
  edit(company: Company): void { this.openForm(company); }
  toggleArchive(company: Company): void {
    this.service.archive(company.id, company.isActive).subscribe({
      next: () => { this.snack.open(company.isActive ? 'Company archived.' : 'Company restored.', 'Dismiss', { duration: 2500 }); this.load(); },
      error: (err) => this.snack.open(err?.error?.message || 'Unable to update company status.', 'Dismiss', { duration: 4000 })
    });
  }
}

@Component({
  changeDetection: ChangeDetectionStrategy.Eager,
  selector: 'app-company-form-dialog',
  standalone: true,
  imports: [CommonModule, ReactiveFormsModule, MatDialogModule, MatSnackBarModule],
  template: `
    <div class="max-h-[85vh] overflow-y-auto p-6">
      <h2 class="text-xl font-semibold text-slate-950">{{ data ? 'Edit company' : 'New company' }}</h2>
      <p class="mt-1 text-sm text-slate-500">Add the organization details for your CRM directory.</p>
      <form class="mt-5 space-y-4" [formGroup]="form" (ngSubmit)="save()">
        <div>
          <label class="mb-1 block text-sm font-medium text-slate-700">Company name *</label>
          <input formControlName="name" class="w-full rounded-lg border border-slate-300 px-3 py-2 text-sm outline-none focus:border-blue-500" />
          <small *ngIf="form.controls.name.touched && form.controls.name.invalid" class="text-rose-600">Company name is required.</small>
        </div>
        <div class="grid gap-4 sm:grid-cols-2">
          <div><label class="mb-1 block text-sm font-medium text-slate-700">Industry</label><input formControlName="industry" class="w-full rounded-lg border border-slate-300 px-3 py-2 text-sm outline-none focus:border-blue-500" /></div>
          <div>
            <label class="mb-1 block text-sm font-medium text-slate-700">Company size</label>
            <select formControlName="companySize" class="w-full rounded-lg border border-slate-300 px-3 py-2 text-sm">
              <option value="">Select size</option>
              <option *ngFor="let size of sizes" [value]="size">{{ size }}</option>
            </select>
          </div>
          <div>
            <label class="mb-1 block text-sm font-medium text-slate-700">Work email</label>
            <input formControlName="email" type="email" class="w-full rounded-lg border border-slate-300 px-3 py-2 text-sm outline-none focus:border-blue-500" />
            <small *ngIf="form.controls.email.touched && form.controls.email.invalid" class="text-rose-600">Enter a valid email address.</small>
          </div>
          <div><label class="mb-1 block text-sm font-medium text-slate-700">Phone</label><input formControlName="phone" class="w-full rounded-lg border border-slate-300 px-3 py-2 text-sm outline-none focus:border-blue-500" /></div>
          <div><label class="mb-1 block text-sm font-medium text-slate-700">Website</label><input formControlName="website" class="w-full rounded-lg border border-slate-300 px-3 py-2 text-sm outline-none focus:border-blue-500" /></div>
          <div><label class="mb-1 block text-sm font-medium text-slate-700">City</label><input formControlName="city" class="w-full rounded-lg border border-slate-300 px-3 py-2 text-sm outline-none focus:border-blue-500" /></div>
          <div><label class="mb-1 block text-sm font-medium text-slate-700">Country</label><input formControlName="country" class="w-full rounded-lg border border-slate-300 px-3 py-2 text-sm outline-none focus:border-blue-500" /></div>
        </div>
        <div><label class="mb-1 block text-sm font-medium text-slate-700">Address</label><input formControlName="address" class="w-full rounded-lg border border-slate-300 px-3 py-2 text-sm outline-none focus:border-blue-500" /></div>
        <div><label class="mb-1 block text-sm font-medium text-slate-700">Business details</label><textarea formControlName="businessDetails" rows="3" class="w-full rounded-lg border border-slate-300 px-3 py-2 text-sm outline-none focus:border-blue-500"></textarea></div>
        <div class="flex justify-end gap-3 border-t border-slate-100 pt-4">
          <button type="button" mat-dialog-close class="rounded-lg border border-slate-200 px-4 py-2 text-sm text-slate-700">Cancel</button>
          <button [disabled]="form.invalid || saving" class="rounded-lg bg-blue-700 px-4 py-2 text-sm font-semibold text-white disabled:opacity-50">{{ saving ? 'Saving…' : 'Save company' }}</button>
        </div>
      </form>
    </div>
  `
})
export class CompanyFormDialogComponent {
  private readonly fb = inject(FormBuilder);
  private readonly api = inject(CompanyService);
  private readonly snack = inject(MatSnackBar);
  private readonly ref = inject(MatDialogRef<CompanyFormDialogComponent>);
  readonly sizes: CompanySize[] = ['STARTUP', 'SMALL', 'MEDIUM', 'ENTERPRISE'];
  saving = false;
  form = this.fb.group({
    name: ['', Validators.required],
    industry: [''],
    website: [''],
    email: ['', Validators.email],
    phone: [''],
    address: [''],
    city: [''],
    country: [''],
    companySize: [''],
    businessDetails: ['']
  });

  constructor(@Inject(MAT_DIALOG_DATA) readonly data: Company | undefined) {
    if (data) {
      this.form.patchValue({
        ...data,
        companySize: data.companySize ?? ''
      });
    }
  }

  save(): void {
    if (this.form.invalid || this.saving) {
      this.form.markAllAsTouched();
      return;
    }
    this.saving = true;
    const raw = this.form.getRawValue();
    const request: CompanyRequest = {
      name: (raw.name || '').trim(),
      industry: raw.industry?.trim() || null,
      website: raw.website?.trim() || null,
      email: raw.email?.trim() || null,
      phone: raw.phone?.trim() || null,
      address: raw.address?.trim() || null,
      city: raw.city?.trim() || null,
      country: raw.country?.trim() || null,
      companySize: raw.companySize ? (raw.companySize as CompanySize) : null,
      businessDetails: raw.businessDetails?.trim() || null
    };
    const operation = this.data ? this.api.update(this.data.id, request) : this.api.create(request);
    operation.subscribe({
      next: () => {
        this.snack.open('Company saved successfully.', 'Dismiss', { duration: 2500 });
        this.ref.close(true);
      },
      error: (err) => {
        this.saving = false;
        this.snack.open(err?.error?.message || 'Unable to save company.', 'Dismiss', { duration: 4500 });
      }
    });
  }
}
