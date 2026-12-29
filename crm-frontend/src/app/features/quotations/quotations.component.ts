import { CommonModule } from '@angular/common';
import { Component, DestroyRef, Inject, OnInit, inject, ChangeDetectionStrategy } from '@angular/core';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { Subject, Subscription, debounceTime, distinctUntilChanged } from 'rxjs';
import { FormArray, FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { ActivatedRoute } from '@angular/router';
import { MatDialog, MatDialogModule, MatDialogRef, MAT_DIALOG_DATA } from '@angular/material/dialog';
import { MatPaginatorModule, PageEvent } from '@angular/material/paginator';
import { MatSnackBar, MatSnackBarModule } from '@angular/material/snack-bar';
import { MatTableModule } from '@angular/material/table';
import { Quotation, QuotationRequest, QuotationStatus } from '../../core/models/quotation-invoice.model';
import { QuotationService } from '../../core/services/quotation.service';
import { SettingsService } from '../../core/services/settings.service';
import { CompanyService } from '../../core/services/company.service';
import { CompanySummary } from '../../core/models/company.model';
import { ContactService } from '../../core/services/contact.service';
import { ContactSummaryResponse } from '../../core/models/contact.model';
import { DealService } from '../../core/services/deal.service';
import { Deal } from '../../core/models/deal.model';
import { runDocumentEmailDialog, triggerPdfDownload } from '../../shared/utils/billing-document-actions';

const QUOTATION_STATUSES: QuotationStatus[] = ['DRAFT', 'SENT', 'ACCEPTED', 'REJECTED', 'EXPIRED'];

@Component({
  changeDetection: ChangeDetectionStrategy.Eager,
  selector: 'app-quotations', standalone: true,
  imports: [CommonModule, MatTableModule, MatPaginatorModule, MatDialogModule, MatSnackBarModule],
  template: `
    <section class="space-y-6">
      <header class="flex flex-wrap items-end justify-between gap-4"><div><p class="text-sm font-medium text-blue-700">Billing</p><h1 class="mt-1 text-2xl font-semibold tracking-tight text-slate-950">Quotations</h1><p class="mt-1 text-sm text-slate-500">Prepare and track customer proposals through approval.</p></div><button type="button" (click)="openForm()" class="rounded-xl bg-blue-700 px-4 py-2.5 text-sm font-semibold text-white hover:bg-blue-800">+ New Quotation</button></header>
      <div class="rounded-xl border border-slate-200/80 bg-white p-4 shadow-xs"><div class="flex flex-wrap items-center gap-3"><label class="relative min-w-56 flex-1"><span class="material-symbols-outlined absolute left-3 top-1/2 -translate-y-1/2 text-lg text-slate-400">search</span><input class="w-full rounded-lg border border-slate-200 py-2 pl-10 pr-3 text-sm outline-none focus:border-blue-500" placeholder="Search quotations..." [value]="search" (input)="onSearchInput($any($event.target).value)" /></label><select class="rounded-lg border border-slate-200 bg-white px-3 py-2 text-sm" [value]="statusFilter" (change)="statusFilter = $any($event.target).value; load()"><option value="">All statuses</option><option *ngFor="let value of statuses" [value]="value">{{ value }}</option></select><button type="button" (click)="reset()" class="rounded-lg border border-slate-200 px-3 py-2 text-sm text-slate-600">Reset</button></div></div>
      <div class="overflow-hidden rounded-xl border border-slate-200/80 bg-white shadow-xs">
        <div *ngIf="loading" class="flex items-center justify-center gap-3 p-8 text-sm text-slate-500"><span class="material-symbols-outlined animate-spin text-blue-700">progress_activity</span>Loading quotations…</div>
        <table *ngIf="!loading && rows.length" mat-table [dataSource]="rows" class="w-full">
          <ng-container matColumnDef="number"><th mat-header-cell *matHeaderCellDef>Quotation</th><td mat-cell *matCellDef="let row"><div class="font-medium text-slate-900">{{ row.quotationNumber }}</div><div class="text-xs text-slate-500">{{ row.companyName || 'No company linked' }}</div></td></ng-container>
          <ng-container matColumnDef="valid"><th mat-header-cell *matHeaderCellDef>Valid until</th><td mat-cell *matCellDef="let row">{{ row.validUntil | date:'mediumDate' }}</td></ng-container>
          <ng-container matColumnDef="total"><th mat-header-cell *matHeaderCellDef>Total</th><td mat-cell *matCellDef="let row" class="font-semibold">{{ row.totalAmount | currency:settingsService.activeCurrency():'symbol':'1.2-2' }}</td></ng-container>
          <ng-container matColumnDef="status"><th mat-header-cell *matHeaderCellDef>Status</th><td mat-cell *matCellDef="let row"><span [class]="badgeClass(row.status)">{{ row.status }}</span></td></ng-container>
          <ng-container matColumnDef="created"><th mat-header-cell *matHeaderCellDef>Created</th><td mat-cell *matCellDef="let row">{{ row.createdAt | date:'mediumDate' }}</td></ng-container>
          <ng-container matColumnDef="actions"><th mat-header-cell *matHeaderCellDef>Actions</th><td mat-cell *matCellDef="let row"><div class="flex flex-wrap gap-x-3 gap-y-1"><button *ngIf="row.status === 'DRAFT'" type="button" (click)="edit(row)" class="text-xs font-medium text-blue-700">Edit</button><button *ngIf="row.status === 'DRAFT'" type="button" (click)="changeStatus(row, 'SENT')" class="text-xs font-medium text-indigo-700">Send</button><button *ngIf="row.status === 'SENT'" type="button" (click)="changeStatus(row, 'ACCEPTED')" class="text-xs font-medium text-emerald-700">Accept</button><button *ngIf="row.status === 'SENT'" type="button" (click)="changeStatus(row, 'REJECTED')" class="text-xs font-medium text-rose-700">Reject</button><button *ngIf="row.status === 'ACCEPTED'" type="button" (click)="convert(row)" class="text-xs font-medium text-blue-700">Convert to invoice</button><button type="button" (click)="downloadPdf(row)" class="inline-flex items-center gap-1 rounded-md bg-emerald-50 px-2 py-0.5 text-xs font-semibold text-emerald-700 hover:bg-emerald-100">PDF</button><button type="button" (click)="emailQuotation(row)" class="inline-flex items-center gap-1 rounded-md bg-blue-50 px-2 py-0.5 text-xs font-semibold text-blue-700 hover:bg-blue-100">Email PDF</button><button type="button" (click)="viewDetails(row)" class="text-xs font-medium text-slate-600">Items</button></div></td></ng-container>
          <tr mat-header-row *matHeaderRowDef="columns"></tr><tr mat-row *matRowDef="let row; columns: columns" class="hover:bg-slate-50"></tr>
        </table>
        <div *ngIf="!loading && !rows.length" class="px-6 py-14 text-center"><h2 class="text-sm font-semibold text-slate-900">No quotations found</h2><p class="mt-1 text-sm text-slate-500">Create a quotation to share a proposal with a customer.</p><button type="button" (click)="openForm()" class="mt-4 text-sm font-semibold text-blue-700">Create quotation</button></div>
        <mat-paginator *ngIf="total > pageSize" [length]="total" [pageIndex]="page" [pageSize]="pageSize" [pageSizeOptions]="[10,20,50]" (page)="pageChanged($event)" aria-label="Quotation pages"></mat-paginator>
      </div>
    </section>
  `
})
export class QuotationsComponent implements OnInit {
  private readonly api = inject(QuotationService);
  private readonly dialog = inject(MatDialog);
  private readonly snack = inject(MatSnackBar);
  private readonly route = inject(ActivatedRoute);
  readonly settingsService = inject(SettingsService);
  readonly statuses = QUOTATION_STATUSES;
  rows: Quotation[] = [];
  columns = ['number', 'valid', 'total', 'status', 'created', 'actions'];
  search = '';
  statusFilter = '';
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
  load(): void {
    this.loadSub?.unsubscribe();
    this.loading = true;
    this.loadSub = this.api.list({ search: this.search, status: this.statusFilter as QuotationStatus || undefined, page: this.page, size: this.pageSize }).subscribe({
      next: result => { this.rows = result.data.content; this.total = result.data.totalElements; this.loading = false; },
      error: () => { this.loading = false; this.snack.open('Unable to load quotations.', 'Dismiss', { duration: 4000 }); }
    });
  }
  badgeClass(status: QuotationStatus): string {
    const styles: Record<QuotationStatus, string> = {
      DRAFT: 'border-slate-200 bg-slate-100 text-slate-700',
      SENT: 'border-indigo-200 bg-indigo-50 text-indigo-700',
      ACCEPTED: 'border-emerald-200 bg-emerald-50 text-emerald-700',
      REJECTED: 'border-rose-200 bg-rose-50 text-rose-700',
      EXPIRED: 'border-amber-200 bg-amber-50 text-amber-700'
    };
    return `inline-flex rounded-full border px-2.5 py-0.5 text-xs font-medium ${styles[status]}`;
  }
  pageChanged(event: PageEvent): void { this.page = event.pageIndex; this.pageSize = event.pageSize; this.load(); }
  reset(): void { this.search = ''; this.statusFilter = ''; this.page = 0; this.load(); }
  openForm(quotation?: Quotation): void {
    if (!quotation) { this.showForm(); return; }
    this.api.get(quotation.id).subscribe({ next: result => this.showForm(result.data), error: () => this.snack.open('Unable to load quotation details.', 'Dismiss', { duration: 4000 }) });
  }
  private showForm(quotation?: Quotation): void {
    this.dialog.open(QuotationFormDialogComponent, { width: '760px', maxWidth: '95vw', data: quotation }).afterClosed().subscribe(saved => { if (saved) this.load(); });
  }
  edit(quotation: Quotation): void { this.openForm(quotation); }
  viewDetails(quotation: Quotation): void {
    this.api.get(quotation.id).subscribe({
      next: result => this.dialog.open(QuotationItemsDialogComponent, { width: '640px', maxWidth: '95vw', data: result.data })
        .afterClosed().subscribe(changed => { if (changed) this.load(); }),
      error: () => this.snack.open('Unable to load quotation details.', 'Dismiss', { duration: 4000 })
    });
  }
  downloadPdf(quotation: Quotation): void {
    this.api.downloadPdf(quotation.id).subscribe({
      next: blob => triggerPdfDownload(blob, `${quotation.quotationNumber || 'quotation-' + quotation.id}.pdf`),
      error: () => this.snack.open('Unable to generate quotation PDF.', 'Dismiss', { duration: 4000 })
    });
  }
  emailQuotation(quotation: Quotation): void {
    runDocumentEmailDialog({
      dialog: this.dialog,
      snack: this.snack,
      title: `Email Quotation ${quotation.quotationNumber}`,
      subtitle: quotation.companyName || 'Send quotation PDF attachment via SMTP',
      defaultSubject: `Quotation ${quotation.quotationNumber}`,
      contactId: quotation.contactId,
      docLabel: 'Quotation',
      sendFn: payload => this.api.sendEmail(quotation.id, payload),
      onSuccess: () => this.load()
    });
  }
  changeStatus(quotation: Quotation, status: QuotationStatus): void {
    this.api.updateStatus(quotation.id, status).subscribe({ next: () => { this.snack.open(`Quotation marked ${status.toLowerCase()}.`, 'Dismiss', { duration: 2500 }); this.load(); }, error: () => this.snack.open('Unable to update quotation status.', 'Dismiss', { duration: 4000 }) });
  }
  convert(quotation: Quotation): void {
    this.dialog.open(QuotationConvertDialogComponent, { width: '440px', maxWidth: '95vw' }).afterClosed().subscribe(dueDate => {
      if (!dueDate) return;
      this.api.convertToInvoice(quotation.id, dueDate).subscribe({ next: () => { this.snack.open('Invoice created from quotation.', 'Dismiss', { duration: 2500 }); this.load(); }, error: () => this.snack.open('Unable to convert quotation.', 'Dismiss', { duration: 4000 }) });
    });
  }
}

@Component({
  changeDetection: ChangeDetectionStrategy.Eager,
  selector: 'app-quotation-form-dialog', standalone: true,
  imports: [CommonModule, ReactiveFormsModule, MatDialogModule, MatSnackBarModule],
  template: `
    <div class="max-h-[90vh] overflow-y-auto p-6"><h2 class="text-xl font-semibold text-slate-950">{{ data ? 'Edit quotation' : 'New quotation' }}</h2><p class="mt-1 text-sm text-slate-500">Add customer and item details. Totals update as you edit line items.</p>
      <form class="mt-5 space-y-4" [formGroup]="form" (ngSubmit)="save()">
        <div class="grid gap-4 sm:grid-cols-2">
          <div><label class="mb-1 block text-sm font-medium">Company</label><select formControlName="companyId" class="field"><option value="">Select a company (optional)</option><option *ngFor="let company of companies" [value]="company.id">{{ company.name }}</option></select></div>
          <div><label class="mb-1 block text-sm font-medium">Contact</label><select formControlName="contactId" class="field"><option value="">Select a contact (optional)</option><option *ngFor="let contact of contacts" [value]="contact.id">{{ contact.fullName }}<ng-container *ngIf="contact.email"> · {{ contact.email }}</ng-container></option></select></div>
          <div><label class="mb-1 block text-sm font-medium">Deal</label><select formControlName="dealId" class="field"><option value="">Select a deal (optional)</option><option *ngFor="let deal of deals" [value]="deal.id">{{ deal.name }}<ng-container *ngIf="deal.companyName"> · {{ deal.companyName }}</ng-container></option></select></div>
          <div><label class="mb-1 block text-sm font-medium">Valid until</label><input type="date" formControlName="validUntil" class="field" /></div>
        </div>
        <div class="flex items-center justify-between"><h3 class="text-sm font-semibold text-slate-900">Line items</h3><button type="button" (click)="addItem()" class="text-sm font-semibold text-blue-700">+ Add item</button></div>
        <div formArrayName="items" class="space-y-3"><div *ngFor="let item of items.controls; let i = index" [formGroupName]="i" class="rounded-xl border border-slate-200 p-4"><div class="mb-3 flex items-center justify-between"><span class="text-xs font-semibold uppercase tracking-wide text-slate-500">Item {{ i + 1 }}</span><button *ngIf="items.length > 1" type="button" (click)="removeItem(i)" class="text-xs text-rose-700">Remove</button></div><div class="grid gap-3 sm:grid-cols-2"><div class="sm:col-span-2"><input placeholder="Item name *" formControlName="itemName" class="field" /><small *ngIf="item.get('itemName')?.touched && item.get('itemName')?.invalid" class="mt-1 block text-xs text-rose-600">Item name is required.</small></div><input placeholder="Description" formControlName="description" class="field" /><input type="number" min="1" placeholder="Quantity" formControlName="quantity" class="field" /><input type="number" min="0" step="0.01" placeholder="Unit price" formControlName="unitPrice" class="field" /><input type="number" min="0" step="0.01" placeholder="Discount amount" formControlName="discountAmount" class="field" /><input type="number" min="0" step="0.01" placeholder="Tax rate (%)" formControlName="taxRate" class="field" /></div></div></div>
        <div class="rounded-xl bg-slate-50 p-4 text-sm"><div class="flex justify-between"><span class="text-slate-600">Subtotal</span><span>{{ subtotal | currency:settingsService.activeCurrency():'symbol':'1.2-2' }}</span></div><div class="mt-1 flex justify-between"><span class="text-slate-600">Discount</span><span>−{{ discount | currency:settingsService.activeCurrency():'symbol':'1.2-2' }}</span></div><div class="mt-1 flex justify-between"><span class="text-slate-600">Tax</span><span>{{ tax | currency:settingsService.activeCurrency():'symbol':'1.2-2' }}</span></div><div class="mt-2 flex justify-between border-t border-slate-200 pt-2 font-semibold"><span>Total</span><span>{{ totalAmount | currency:settingsService.activeCurrency():'symbol':'1.2-2' }}</span></div></div>
        <div><label class="mb-1 block text-sm font-medium">Notes</label><textarea rows="2" formControlName="notes" class="field"></textarea></div>
        <div class="flex flex-wrap justify-end gap-2 border-t border-slate-100 pt-4">
          <button type="button" mat-dialog-close class="rounded-lg border border-slate-200 px-4 py-2 text-sm">Cancel</button>
          <button type="submit" [disabled]="saving" class="rounded-lg bg-slate-800 px-4 py-2 text-sm font-semibold text-white hover:bg-slate-900 disabled:opacity-50">{{ saving ? 'Saving…' : 'Save Quotation' }}</button>
          <button type="button" [disabled]="saving" (click)="save('pdf')" class="rounded-lg bg-emerald-600 px-4 py-2 text-sm font-semibold text-white hover:bg-emerald-700 disabled:opacity-50">Save &amp; Create PDF</button>
          <button type="button" [disabled]="saving" (click)="save('email')" class="rounded-lg bg-blue-700 px-4 py-2 text-sm font-semibold text-white hover:bg-blue-800 disabled:opacity-50">Save &amp; Email PDF</button>
        </div>
      </form>
    </div>
  `,
  styles: [`.field{width:100%;border:1px solid #cbd5e1;border-radius:.5rem;padding:.5rem .75rem;font-size:.875rem;outline:none}.field:focus{border-color:#3b82f6}`]
})
export class QuotationFormDialogComponent {
  private readonly fb = inject(FormBuilder);
  private readonly api = inject(QuotationService);
  private readonly companiesApi = inject(CompanyService);
  private readonly contactsApi = inject(ContactService);
  private readonly dealsApi = inject(DealService);
  private readonly dialog = inject(MatDialog);
  private readonly snack = inject(MatSnackBar);
  private readonly ref = inject(MatDialogRef<QuotationFormDialogComponent>);
  readonly settingsService = inject(SettingsService);
  companies: CompanySummary[] = [];
  contacts: ContactSummaryResponse[] = [];
  deals: Deal[] = [];
  saving = false;
  form = this.fb.group({
    companyId: [''], contactId: [''], dealId: [''], validUntil: [''], notes: [''],
    items: this.fb.array([this.createItem()])
  });
  get items(): FormArray { return this.form.controls.items; }
  get subtotal(): number { return this.items.controls.reduce((sum, item) => sum + Math.max(0, Number(item.value['quantity']) || 0) * Math.max(0, Number(item.value['unitPrice']) || 0), 0); }
  get discount(): number { return this.items.controls.reduce((sum, item) => sum + Math.max(0, Number(item.value['discountAmount']) || 0), 0); }
  get tax(): number { return this.items.controls.reduce((sum, item) => { const raw = item.value; const base = Math.max(0, (Number(raw['quantity']) || 0) * (Number(raw['unitPrice']) || 0) - (Number(raw['discountAmount']) || 0)); return sum + base * (Number(raw['taxRate']) || 0) / 100; }, 0); }
  get totalAmount(): number { return Math.max(0, this.subtotal - this.discount) + this.tax; }
  constructor(@Inject(MAT_DIALOG_DATA) readonly data: Quotation | undefined) {
    this.companiesApi.dropdown().subscribe({
      next: response => this.companies = response.data,
      error: () => this.snack.open('Unable to load companies.', 'Dismiss', { duration: 3500 })
    });
    this.contactsApi.getContactSummaries().subscribe({
      next: response => this.contacts = response.data || [],
      error: () => {}
    });
    this.dealsApi.list({ archived: false, size: 100 }).subscribe({
      next: response => this.deals = response.data?.content || [],
      error: () => {}
    });
    if (data) {
      this.form.patchValue({ companyId: data.companyId ? String(data.companyId) : '', contactId: data.contactId ? String(data.contactId) : '', dealId: data.dealId ? String(data.dealId) : '', validUntil: data.validUntil || '', notes: data.notes || '' });
      this.items.clear();
      data.items.forEach(item => this.items.push(this.createItem(item)));
      if (!this.items.length) this.addItem();
    }
  }
  private createItem(item?: Quotation['items'][number]) {
    return this.fb.group({
      productId: [item?.productId ?? null as number | null], itemName: [item?.itemName || '', Validators.required],
      description: [item?.description || ''], quantity: [item?.quantity || 1, [Validators.required, Validators.min(1)]],
      unitPrice: [item?.unitPrice || 0, [Validators.required, Validators.min(0)]], taxRate: [item?.taxRate || 0, Validators.min(0)],
      discountAmount: [item?.discountAmount || 0, Validators.min(0)]
    });
  }
  addItem(): void { this.items.push(this.createItem()); }
  removeItem(index: number): void { this.items.removeAt(index); }
  save(afterAction: 'none' | 'pdf' | 'email' = 'none'): void {
    if (this.form.invalid) {
      this.form.markAllAsTouched();
      this.snack.open('Please enter required item details (Item name, quantity >= 1, and non-negative amounts).', 'Dismiss', { duration: 3500 });
      return;
    }
    this.saving = true;
    const raw = this.form.getRawValue();
    const request: QuotationRequest = {
      companyId: raw.companyId ? Number(raw.companyId) : null, contactId: raw.contactId ? Number(raw.contactId) : null,
      dealId: raw.dealId ? Number(raw.dealId) : null, validUntil: raw.validUntil || null, notes: raw.notes,
      items: raw.items.map(item => ({
        productId: item.productId ? Number(item.productId) : null,
        itemName: (item.itemName || '').trim(),
        description: item.description,
        quantity: Number(item.quantity),
        unitPrice: Number(item.unitPrice),
        taxRate: Number(item.taxRate),
        discountAmount: Number(item.discountAmount)
      }))
    };
    const op = this.data ? this.api.update(this.data.id, request) : this.api.create(request);
    op.subscribe({
      next: res => {
        const saved = res.data;
        if (afterAction === 'pdf') {
          this.api.downloadPdf(saved.id).subscribe({
            next: blob => {
              triggerPdfDownload(blob, `${saved.quotationNumber || 'quotation-' + saved.id}.pdf`);
              this.snack.open('Quotation saved and PDF downloaded.', 'Dismiss', { duration: 3000 });
              this.ref.close(true);
            },
            error: () => {
              this.snack.open('Quotation saved, but PDF download failed.', 'Dismiss', { duration: 3500 });
              this.ref.close(true);
            }
          });
          return;
        }
        if (afterAction === 'email') {
          this.ref.close(true);
          runDocumentEmailDialog({
            dialog: this.dialog,
            snack: this.snack,
            title: `Email Quotation ${saved.quotationNumber}`,
            subtitle: saved.companyName || 'Send quotation PDF attachment via SMTP',
            defaultSubject: `Quotation ${saved.quotationNumber}`,
            contactId: saved.contactId,
            docLabel: 'Quotation',
            sendFn: payload => this.api.sendEmail(saved.id, payload)
          });
          return;
        }
        this.snack.open('Quotation saved successfully.', 'Dismiss', { duration: 2500 });
        this.ref.close(true);
      },
      error: err => { this.saving = false; this.snack.open(err?.error?.message || 'Unable to save quotation.', 'Dismiss', { duration: 4000 }); }
    });
  }
}

@Component({
  changeDetection: ChangeDetectionStrategy.Eager,
  selector: 'app-quotation-items-dialog', standalone: true, imports: [CommonModule, MatDialogModule, MatSnackBarModule],
  template: `<div class="p-6"><h2 class="text-lg font-semibold">{{ data.quotationNumber }}</h2><p class="mt-1 text-sm text-slate-500">{{ data.companyName || 'Customer quotation' }}</p><div class="mt-4 divide-y divide-slate-100"><div *ngFor="let item of data.items" class="flex justify-between gap-4 py-3"><div><p class="text-sm font-medium">{{ item.itemName }}</p><p class="text-xs text-slate-500">{{ item.quantity }} × {{ item.unitPrice | currency:settingsService.activeCurrency():'symbol':'1.2-2' }} · tax {{ item.taxRate || 0 }}%</p></div><span class="text-sm font-medium">{{ (item.lineTotal ?? item.total ?? (item.quantity * item.unitPrice)) | currency:settingsService.activeCurrency():'symbol':'1.2-2' }}</span></div></div><div class="mt-4 border-t pt-3 text-right font-semibold">Total {{ data.totalAmount | currency:settingsService.activeCurrency():'symbol':'1.2-2' }}</div><div class="mt-5 flex flex-wrap justify-end gap-2"><button type="button" (click)="downloadPdf()" class="rounded-lg bg-emerald-600 px-3.5 py-2 text-sm font-semibold text-white hover:bg-emerald-700">Create PDF</button><button type="button" (click)="emailPdf()" class="rounded-lg bg-blue-700 px-3.5 py-2 text-sm font-semibold text-white hover:bg-blue-800">Send PDF to Email</button><button mat-dialog-close class="rounded-lg border px-4 py-2 text-sm">Close</button></div></div>`
})
export class QuotationItemsDialogComponent {
  private readonly api = inject(QuotationService);
  private readonly dialog = inject(MatDialog);
  private readonly snack = inject(MatSnackBar);
  private readonly ref = inject(MatDialogRef<QuotationItemsDialogComponent>);
  readonly settingsService = inject(SettingsService);
  constructor(@Inject(MAT_DIALOG_DATA) readonly data: Quotation) {}
  downloadPdf(): void {
    this.api.downloadPdf(this.data.id).subscribe({
      next: blob => triggerPdfDownload(blob, `${this.data.quotationNumber || 'quotation-' + this.data.id}.pdf`),
      error: () => this.snack.open('Unable to generate quotation PDF.', 'Dismiss', { duration: 4000 })
    });
  }
  emailPdf(): void {
    runDocumentEmailDialog({
      dialog: this.dialog,
      snack: this.snack,
      title: `Email Quotation ${this.data.quotationNumber}`,
      subtitle: this.data.companyName || 'Send quotation PDF attachment via SMTP',
      defaultSubject: `Quotation ${this.data.quotationNumber}`,
      contactId: this.data.contactId,
      docLabel: 'Quotation',
      sendFn: payload => this.api.sendEmail(this.data.id, payload),
      onSuccess: () => this.ref.close(true)
    });
  }
}

@Component({
  changeDetection: ChangeDetectionStrategy.Eager,
  selector: 'app-quotation-convert-dialog', standalone: true, imports: [ReactiveFormsModule, MatDialogModule],
  template: `<div class="p-6"><h2 class="text-lg font-semibold">Convert to invoice</h2><p class="mt-1 text-sm text-slate-500">Choose a due date for the new invoice.</p><form class="mt-5 space-y-4" [formGroup]="form" (ngSubmit)="close()"><div><label class="mb-1 block text-sm font-medium">Invoice due date *</label><input type="date" formControlName="dueDate" class="w-full rounded-lg border border-slate-300 px-3 py-2 text-sm" /></div><div class="flex justify-end gap-3"><button type="button" mat-dialog-close class="rounded-lg border px-4 py-2 text-sm">Cancel</button><button [disabled]="form.invalid" class="rounded-lg bg-blue-700 px-4 py-2 text-sm font-semibold text-white">Create invoice</button></div></form></div>`
})
export class QuotationConvertDialogComponent {
  private readonly fb = inject(FormBuilder); private readonly ref = inject(MatDialogRef<QuotationConvertDialogComponent>);
  form = this.fb.group({ dueDate: ['', Validators.required] });
  close(): void { if (this.form.valid) this.ref.close(this.form.value.dueDate); }
}
