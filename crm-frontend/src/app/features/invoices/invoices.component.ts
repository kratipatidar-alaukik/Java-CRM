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
import { Invoice, InvoiceRequest, InvoiceStatus } from '../../core/models/quotation-invoice.model';
import { InvoiceService } from '../../core/services/invoice.service';
import { SettingsService } from '../../core/services/settings.service';
import { UserContextService } from '../../core/services/user-context.service';
import { CompanyService } from '../../core/services/company.service';
import { CompanySummary } from '../../core/models/company.model';
import { ContactService } from '../../core/services/contact.service';
import { ContactSummaryResponse } from '../../core/models/contact.model';
import { DealService } from '../../core/services/deal.service';
import { Deal } from '../../core/models/deal.model';
import { runDocumentEmailDialog, triggerPdfDownload } from '../../shared/utils/billing-document-actions';

const INVOICE_STATUSES: InvoiceStatus[] = ['DRAFT', 'ISSUED', 'PARTIALLY_PAID', 'PAID', 'OVERDUE', 'CANCELLED'];

@Component({
  changeDetection: ChangeDetectionStrategy.Eager,
  selector: 'app-invoices', standalone: true,
  imports: [CommonModule, MatTableModule, MatPaginatorModule, MatDialogModule, MatSnackBarModule],
  template: `
    <section class="space-y-6">
      <header class="flex flex-wrap items-end justify-between gap-4"><div><p class="text-sm font-medium text-blue-700">Billing</p><h1 class="mt-1 text-2xl font-semibold tracking-tight text-slate-950">Invoices</h1><p class="mt-1 text-sm text-slate-500">Monitor invoice status, due dates, and customer payments.</p></div><button type="button" (click)="openCreate()" class="rounded-xl bg-blue-700 px-4 py-2.5 text-sm font-semibold text-white hover:bg-blue-800">+ New Invoice</button></header>
      <div class="rounded-xl border border-slate-200/80 bg-white p-4 shadow-xs"><div class="flex flex-wrap items-center gap-3"><label class="relative min-w-56 flex-1"><span class="material-symbols-outlined absolute left-3 top-1/2 -translate-y-1/2 text-lg text-slate-400">search</span><input class="w-full rounded-lg border border-slate-200 py-2 pl-10 pr-3 text-sm outline-none focus:border-blue-500" placeholder="Search invoices..." [value]="search" (input)="onSearchInput($any($event.target).value)" /></label><select class="rounded-lg border border-slate-200 bg-white px-3 py-2 text-sm" [value]="statusFilter" (change)="statusFilter = $any($event.target).value; load()"><option value="">All statuses</option><option *ngFor="let value of statuses" [value]="value">{{ value.replace('_', ' ') }}</option></select><button type="button" (click)="reset()" class="rounded-lg border border-slate-200 px-3 py-2 text-sm text-slate-600">Reset</button></div></div>
      <div class="overflow-hidden rounded-xl border border-slate-200/80 bg-white shadow-xs">
        <div *ngIf="loading" class="flex items-center justify-center gap-3 p-8 text-sm text-slate-500"><span class="material-symbols-outlined animate-spin text-blue-700">progress_activity</span>Loading invoices…</div>
        <table *ngIf="!loading && rows.length" mat-table [dataSource]="rows" class="w-full">
          <ng-container matColumnDef="number"><th mat-header-cell *matHeaderCellDef>Invoice</th><td mat-cell *matCellDef="let row"><div class="font-medium text-slate-900">{{ row.invoiceNumber }}</div><div class="text-xs text-slate-500">{{ row.companyName || 'No company linked' }}</div></td></ng-container>
          <ng-container matColumnDef="issued"><th mat-header-cell *matHeaderCellDef>Issue date</th><td mat-cell *matCellDef="let row">{{ row.issueDate | date:'mediumDate' }}</td></ng-container>
          <ng-container matColumnDef="due"><th mat-header-cell *matHeaderCellDef>Due date</th><td mat-cell *matCellDef="let row">{{ row.dueDate | date:'mediumDate' }}</td></ng-container>
          <ng-container matColumnDef="total"><th mat-header-cell *matHeaderCellDef>Total</th><td mat-cell *matCellDef="let row">{{ row.totalAmount | currency:settingsService.activeCurrency():'symbol':'1.2-2' }}</td></ng-container>
          <ng-container matColumnDef="dueAmount"><th mat-header-cell *matHeaderCellDef>Amount due</th><td mat-cell *matCellDef="let row" class="font-semibold">{{ row.amountDue | currency:settingsService.activeCurrency():'symbol':'1.2-2' }}</td></ng-container>
          <ng-container matColumnDef="status"><th mat-header-cell *matHeaderCellDef>Status</th><td mat-cell *matCellDef="let row"><span [class]="badgeClass(row.status)">{{ row.status.replace('_', ' ') }}</span></td></ng-container>
          <ng-container matColumnDef="actions"><th mat-header-cell *matHeaderCellDef>Actions</th><td mat-cell *matCellDef="let row"><div class="flex flex-wrap gap-x-3 gap-y-1"><button type="button" (click)="details(row)" class="text-xs font-medium text-slate-600">Details</button><button type="button" (click)="downloadPdf(row)" class="inline-flex items-center gap-1 rounded-md bg-emerald-50 px-2 py-0.5 text-xs font-semibold text-emerald-700 hover:bg-emerald-100">PDF</button><button type="button" (click)="emailInvoice(row)" class="inline-flex items-center gap-1 rounded-md bg-blue-50 px-2 py-0.5 text-xs font-semibold text-blue-700 hover:bg-blue-100">Email PDF</button><button *ngIf="row.status === 'DRAFT'" type="button" (click)="issue(row)" class="text-xs font-medium text-indigo-700">Issue</button><button *ngIf="row.status === 'ISSUED' || row.status === 'PARTIALLY_PAID' || row.status === 'OVERDUE'" type="button" (click)="payment(row)" class="text-xs font-medium text-emerald-700">Record payment</button><button *ngIf="(userContext.isSuperAdmin() || userContext.isAdmin()) && row.status !== 'CANCELLED' && row.status !== 'PAID'" type="button" (click)="cancel(row)" class="text-xs font-medium text-rose-700">Cancel</button></div></td></ng-container>
          <tr mat-header-row *matHeaderRowDef="columns"></tr><tr mat-row *matRowDef="let row; columns: columns" class="hover:bg-slate-50"></tr>
        </table>
        <div *ngIf="!loading && !rows.length" class="px-6 py-14 text-center"><h2 class="text-sm font-semibold text-slate-900">No invoices found</h2><p class="mt-1 text-sm text-slate-500">Invoices created from accepted quotations will appear here.</p><button type="button" (click)="openCreate()" class="mt-4 text-sm font-semibold text-blue-700">Create an invoice</button></div>
        <mat-paginator *ngIf="total > pageSize" [length]="total" [pageIndex]="page" [pageSize]="pageSize" [pageSizeOptions]="[10,20,50]" (page)="pageChanged($event)" aria-label="Invoice pages"></mat-paginator>
      </div>
    </section>
  `
})
export class InvoicesComponent implements OnInit {
  private readonly api = inject(InvoiceService);
  private readonly dialog = inject(MatDialog);
  private readonly snack = inject(MatSnackBar);
  private readonly route = inject(ActivatedRoute);
  readonly settingsService = inject(SettingsService);
  readonly userContext = inject(UserContextService);
  readonly statuses = INVOICE_STATUSES;
  rows: Invoice[] = [];
  columns = ['number', 'issued', 'due', 'total', 'dueAmount', 'status', 'actions'];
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
    this.loadSub = this.api.list({ search: this.search, status: this.statusFilter || undefined, page: this.page, size: this.pageSize }).subscribe({
      next: result => { this.rows = result.data.content; this.total = result.data.totalElements; this.loading = false; },
      error: () => { this.loading = false; this.snack.open('Unable to load invoices.', 'Dismiss', { duration: 4000 }); }
    });
  }
  badgeClass(status: InvoiceStatus): string {
    const styles: Record<InvoiceStatus, string> = {
      DRAFT: 'border-slate-200 bg-slate-100 text-slate-700',
      ISSUED: 'border-indigo-200 bg-indigo-50 text-indigo-700',
      PARTIALLY_PAID: 'border-amber-200 bg-amber-50 text-amber-700',
      PAID: 'border-emerald-200 bg-emerald-50 text-emerald-700',
      OVERDUE: 'border-rose-200 bg-rose-50 text-rose-700',
      CANCELLED: 'border-slate-200 bg-slate-100 text-slate-700'
    };
    return `inline-flex rounded-full border px-2.5 py-0.5 text-xs font-medium ${styles[status]}`;
  }
  pageChanged(event: PageEvent): void { this.page = event.pageIndex; this.pageSize = event.pageSize; this.load(); }
  reset(): void { this.search = ''; this.statusFilter = ''; this.page = 0; this.load(); }
  details(invoice: Invoice): void {
    this.api.get(invoice.id).subscribe({
      next: result => this.dialog.open(InvoiceDetailsDialogComponent, { width: '650px', maxWidth: '95vw', data: result.data }),
      error: () => this.snack.open('Unable to load invoice details.', 'Dismiss', { duration: 4000 })
    });
  }
  openCreate(): void { this.dialog.open(InvoiceCreateDialogComponent, { width: '660px', maxWidth: '95vw' }).afterClosed().subscribe(saved => { if (saved) this.load(); }); }
  issue(invoice: Invoice): void { this.api.issue(invoice.id).subscribe({ next: () => { this.snack.open('Invoice issued.', 'Dismiss', { duration: 2500 }); this.load(); }, error: () => this.snack.open('Unable to issue invoice.', 'Dismiss', { duration: 4000 }) }); }
  payment(invoice: Invoice): void { this.dialog.open(InvoicePaymentDialogComponent, { width: '460px', maxWidth: '95vw', data: invoice }).afterClosed().subscribe(saved => { if (saved) this.load(); }); }
  cancel(invoice: Invoice): void { this.api.cancel(invoice.id).subscribe({ next: () => { this.snack.open('Invoice cancelled.', 'Dismiss', { duration: 2500 }); this.load(); }, error: () => this.snack.open('Unable to cancel invoice.', 'Dismiss', { duration: 4000 }) }); }
  downloadPdf(invoice: Invoice): void {
    this.api.downloadPdf(invoice.id).subscribe({
      next: blob => triggerPdfDownload(blob, `${invoice.invoiceNumber || 'invoice-' + invoice.id}.pdf`),
      error: () => this.snack.open('Unable to generate invoice PDF.', 'Dismiss', { duration: 4000 })
    });
  }
  emailInvoice(invoice: Invoice): void {
    runDocumentEmailDialog({
      dialog: this.dialog,
      snack: this.snack,
      title: `Email Invoice ${invoice.invoiceNumber}`,
      subtitle: invoice.companyName || 'Send invoice PDF attachment via SMTP',
      defaultSubject: `Invoice ${invoice.invoiceNumber}`,
      contactId: invoice.contactId,
      docLabel: 'Invoice',
      sendFn: payload => this.api.sendEmail(invoice.id, payload),
      onSuccess: () => this.load()
    });
  }
}

@Component({
  changeDetection: ChangeDetectionStrategy.Eager,
  selector: 'app-invoice-create-dialog', standalone: true, imports: [CommonModule, ReactiveFormsModule, MatDialogModule, MatSnackBarModule],
  template: `<div class="max-h-[90vh] overflow-y-auto p-6"><h2 class="text-xl font-semibold">Create invoice</h2><p class="mt-1 text-sm text-slate-500">Create a draft invoice. You can issue it when it's ready.</p><form class="mt-5 space-y-4" [formGroup]="form" (ngSubmit)="save()"><div class="grid gap-4 sm:grid-cols-2"><div><label class="mb-1 block text-sm font-medium">Company</label><select formControlName="companyId" class="field"><option value="">Select a company (optional)</option><option *ngFor="let company of companies" [value]="company.id">{{ company.name }}</option></select></div><div><label class="mb-1 block text-sm font-medium">Contact</label><select formControlName="contactId" class="field"><option value="">Select a contact (optional)</option><option *ngFor="let contact of contacts" [value]="contact.id">{{ contact.fullName }}<ng-container *ngIf="contact.email"> · {{ contact.email }}</ng-container></option></select></div><div><label class="mb-1 block text-sm font-medium">Deal</label><select formControlName="dealId" class="field"><option value="">Select a deal (optional)</option><option *ngFor="let deal of deals" [value]="deal.id">{{ deal.name }}<ng-container *ngIf="deal.companyName"> · {{ deal.companyName }}</ng-container></option></select></div><div><label class="mb-1 block text-sm font-medium">Issue date</label><input type="date" formControlName="issueDate" class="field" /></div><div><label class="mb-1 block text-sm font-medium">Due date</label><input type="date" formControlName="dueDate" class="field" /></div></div><div class="rounded-xl border border-slate-200 p-4"><h3 class="mb-3 text-sm font-semibold">First line item</h3><div class="grid gap-3 sm:grid-cols-2"><div class="sm:col-span-2"><label class="mb-1 block text-sm font-medium">Item name *</label><input formControlName="itemName" placeholder="e.g. CRM Implementation" class="field" /><small *ngIf="form.controls.itemName.touched && form.controls.itemName.invalid" class="mt-1 block text-xs text-rose-600">Item name is required.</small></div><div><label class="mb-1 block text-sm font-medium">Quantity</label><input type="number" min="1" formControlName="quantity" class="field" /></div><div><label class="mb-1 block text-sm font-medium">Unit price</label><input type="number" min="0" step="0.01" formControlName="unitPrice" class="field" /></div><div><label class="mb-1 block text-sm font-medium">Tax rate (%)</label><input type="number" min="0" step="0.01" formControlName="taxRate" class="field" /></div><div><label class="mb-1 block text-sm font-medium">Discount amount</label><input type="number" min="0" step="0.01" formControlName="discountAmount" class="field" /></div></div></div><div><label class="mb-1 block text-sm font-medium">Notes</label><textarea rows="3" formControlName="notes" class="field"></textarea></div><div class="flex flex-wrap justify-end gap-2"><button type="button" mat-dialog-close class="rounded-lg border px-4 py-2 text-sm">Cancel</button><button type="submit" [disabled]="saving" class="rounded-lg bg-slate-800 px-4 py-2 text-sm font-semibold text-white hover:bg-slate-900 disabled:opacity-50">{{ saving ? 'Creating…' : 'Create Draft' }}</button><button type="button" [disabled]="saving" (click)="save('pdf')" class="rounded-lg bg-emerald-600 px-4 py-2 text-sm font-semibold text-white hover:bg-emerald-700 disabled:opacity-50">Create &amp; Download PDF</button><button type="button" [disabled]="saving" (click)="save('email')" class="rounded-lg bg-blue-700 px-4 py-2 text-sm font-semibold text-white hover:bg-blue-800 disabled:opacity-50">Create &amp; Email PDF</button></div></form></div>`,
  styles: [`.field{width:100%;border:1px solid #cbd5e1;border-radius:.5rem;padding:.5rem .75rem;font-size:.875rem}`]
})
export class InvoiceCreateDialogComponent {
  private readonly fb = inject(FormBuilder);
  private readonly api = inject(InvoiceService);
  private readonly companiesApi = inject(CompanyService);
  private readonly contactsApi = inject(ContactService);
  private readonly dealsApi = inject(DealService);
  private readonly dialog = inject(MatDialog);
  private readonly snack = inject(MatSnackBar);
  private readonly ref = inject(MatDialogRef<InvoiceCreateDialogComponent>);
  companies: CompanySummary[] = [];
  contacts: ContactSummaryResponse[] = [];
  deals: Deal[] = [];
  saving = false;
  form = this.fb.group({
    companyId: [''], contactId: [''], dealId: [''], issueDate: [''], dueDate: [''], notes: [''],
    itemName: ['', Validators.required], quantity: [1, [Validators.required, Validators.min(1)]],
    unitPrice: [0, [Validators.required, Validators.min(0)]], taxRate: [0, Validators.min(0)],
    discountAmount: [0, Validators.min(0)]
  });
  constructor() {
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
  }
  save(afterAction: 'none' | 'pdf' | 'email' = 'none'): void {
    if (this.form.invalid) {
      this.form.markAllAsTouched();
      this.snack.open('Please enter required item details (Item name, quantity >= 1, and non-negative amounts).', 'Dismiss', { duration: 3500 });
      return;
    }
    this.saving = true; const raw = this.form.getRawValue();
    const request: InvoiceRequest = {
      companyId: raw.companyId ? Number(raw.companyId) : null,
      contactId: raw.contactId ? Number(raw.contactId) : null,
      dealId: raw.dealId ? Number(raw.dealId) : null,
      issueDate: raw.issueDate || undefined,
      dueDate: raw.dueDate || undefined,
      notes: raw.notes,
      items: [{
        itemName: (raw.itemName || '').trim(),
        quantity: Number(raw.quantity),
        unitPrice: Number(raw.unitPrice),
        taxRate: Number(raw.taxRate),
        discountAmount: Number(raw.discountAmount)
      }]
    };
    this.api.create(request).subscribe({
      next: res => {
        const saved = res.data;
        if (afterAction === 'pdf') {
          this.api.downloadPdf(saved.id).subscribe({
            next: blob => {
              triggerPdfDownload(blob, `${saved.invoiceNumber || 'invoice-' + saved.id}.pdf`);
              this.snack.open('Invoice created and PDF downloaded.', 'Dismiss', { duration: 3000 });
              this.ref.close(true);
            },
            error: () => {
              this.snack.open('Invoice created, but PDF download failed.', 'Dismiss', { duration: 3500 });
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
            title: `Email Invoice ${saved.invoiceNumber}`,
            subtitle: saved.companyName || 'Send invoice PDF attachment via SMTP',
            defaultSubject: `Invoice ${saved.invoiceNumber}`,
            contactId: saved.contactId,
            docLabel: 'Invoice',
            sendFn: payload => this.api.sendEmail(saved.id, payload)
          });
          return;
        }
        this.snack.open('Draft invoice created.', 'Dismiss', { duration: 2500 });
        this.ref.close(true);
      },
      error: err => { this.saving = false; this.snack.open(err?.error?.message || 'Unable to create invoice.', 'Dismiss', { duration: 4000 }); }
    });
  }
}

@Component({
  changeDetection: ChangeDetectionStrategy.Eager,
  selector: 'app-invoice-details-dialog', standalone: true, imports: [CommonModule, MatDialogModule, MatSnackBarModule],
  template: `<div class="p-6"><h2 class="text-lg font-semibold">{{ data.invoiceNumber }}</h2><p class="mt-1 text-sm text-slate-500">{{ data.companyName || 'Invoice' }} · {{ data.status }}</p><div class="mt-4 grid grid-cols-2 gap-3 rounded-xl bg-slate-50 p-4 text-sm"><div><p class="text-xs text-slate-500">Issue date</p><p>{{ data.issueDate | date:'mediumDate' }}</p></div><div><p class="text-xs text-slate-500">Due date</p><p>{{ data.dueDate | date:'mediumDate' }}</p></div><div><p class="text-xs text-slate-500">Total</p><p class="font-medium">{{ data.totalAmount | currency:settingsService.activeCurrency():'symbol':'1.2-2' }}</p></div><div><p class="text-xs text-slate-500">Paid / Due</p><p>{{ data.amountPaid | currency:settingsService.activeCurrency():'symbol':'1.2-2' }} / {{ data.amountDue | currency:settingsService.activeCurrency():'symbol':'1.2-2' }}</p></div></div><h3 class="mt-5 text-sm font-semibold">Items</h3><div class="mt-2 divide-y divide-slate-100"><div *ngFor="let item of data.items" class="flex justify-between gap-4 py-3"><div><p class="text-sm font-medium">{{ item.itemName }}</p><p class="text-xs text-slate-500">{{ item.quantity }} × {{ item.unitPrice | currency:settingsService.activeCurrency():'symbol':'1.2-2' }}</p></div><span class="text-sm">{{ (item.lineTotal ?? item.total ?? item.quantity * item.unitPrice) | currency:settingsService.activeCurrency():'symbol':'1.2-2' }}</span></div><p *ngIf="!data.items.length" class="py-4 text-sm text-slate-500">No line items.</p></div><div class="mt-5 flex flex-wrap justify-end gap-2"><button type="button" (click)="downloadPdf()" class="rounded-lg bg-emerald-600 px-3.5 py-2 text-sm font-semibold text-white hover:bg-emerald-700">Create PDF</button><button type="button" (click)="emailPdf()" class="rounded-lg bg-blue-700 px-3.5 py-2 text-sm font-semibold text-white hover:bg-blue-800">Send PDF to Email</button><button mat-dialog-close class="rounded-lg border px-4 py-2 text-sm">Close</button></div></div>`
})
export class InvoiceDetailsDialogComponent {
  private readonly api = inject(InvoiceService);
  private readonly dialog = inject(MatDialog);
  private readonly snack = inject(MatSnackBar);
  readonly settingsService = inject(SettingsService);
  constructor(@Inject(MAT_DIALOG_DATA) readonly data: Invoice) {}
  downloadPdf(): void {
    this.api.downloadPdf(this.data.id).subscribe({
      next: blob => triggerPdfDownload(blob, `${this.data.invoiceNumber || 'invoice-' + this.data.id}.pdf`),
      error: () => this.snack.open('Unable to generate invoice PDF.', 'Dismiss', { duration: 4000 })
    });
  }
  emailPdf(): void {
    runDocumentEmailDialog({
      dialog: this.dialog,
      snack: this.snack,
      title: `Email Invoice ${this.data.invoiceNumber}`,
      subtitle: this.data.companyName || 'Send invoice PDF attachment via SMTP',
      defaultSubject: `Invoice ${this.data.invoiceNumber}`,
      contactId: this.data.contactId,
      docLabel: 'Invoice',
      sendFn: payload => this.api.sendEmail(this.data.id, payload)
    });
  }
}

@Component({
  changeDetection: ChangeDetectionStrategy.Eager,
  selector: 'app-invoice-payment-dialog', standalone: true, imports: [CommonModule, ReactiveFormsModule, MatDialogModule, MatSnackBarModule],
  template: `<div class="p-6"><h2 class="text-lg font-semibold">Record payment</h2><p class="mt-1 text-sm text-slate-500">{{ data.invoiceNumber }}</p><div class="mt-4 rounded-lg bg-slate-50 p-3 text-sm"><span class="text-slate-500">Amount due</span><strong class="float-right">{{ data.amountDue | currency:settingsService.activeCurrency():'symbol':'1.2-2' }}</strong></div><form class="mt-4 space-y-4" [formGroup]="form" (ngSubmit)="save()"><div><label class="mb-1 block text-sm font-medium">Payment amount *</label><input type="number" min="0.01" [max]="data.amountDue" step="0.01" formControlName="paymentAmount" class="w-full rounded-lg border border-slate-300 px-3 py-2 text-sm" /><small *ngIf="form.controls.paymentAmount.touched && form.controls.paymentAmount.hasError('max')" class="text-rose-600">Payment cannot exceed the amount due.</small><small *ngIf="form.controls.paymentAmount.touched && form.controls.paymentAmount.hasError('min')" class="text-rose-600">Enter an amount greater than zero.</small></div><div><label class="mb-1 block text-sm font-medium">Notes</label><textarea rows="2" formControlName="notes" class="w-full rounded-lg border border-slate-300 px-3 py-2 text-sm"></textarea></div><div class="flex justify-end gap-3"><button type="button" mat-dialog-close class="rounded-lg border px-4 py-2 text-sm">Cancel</button><button [disabled]="form.invalid || saving" class="rounded-lg bg-blue-700 px-4 py-2 text-sm font-semibold text-white disabled:opacity-50">Save payment</button></div></form></div>`
})
export class InvoicePaymentDialogComponent {
  private readonly fb = inject(FormBuilder); private readonly api = inject(InvoiceService); private readonly snack = inject(MatSnackBar); private readonly ref = inject(MatDialogRef<InvoicePaymentDialogComponent>);
  readonly settingsService = inject(SettingsService);
  saving = false;
  form = this.fb.group({ paymentAmount: [0, [Validators.required, Validators.min(0.01)]], notes: [''] });
  constructor(@Inject(MAT_DIALOG_DATA) readonly data: Invoice) { this.form.controls.paymentAmount.addValidators(Validators.max(data.amountDue)); }
  save(): void { if (this.form.invalid) { this.form.markAllAsTouched(); return; } this.saving = true; this.api.recordPayment(this.data.id, Number(this.form.value.paymentAmount), this.form.value.notes || '').subscribe({ next: () => { this.snack.open('Payment recorded.', 'Dismiss', { duration: 2500 }); this.ref.close(true); }, error: () => { this.saving = false; this.snack.open('Unable to record payment.', 'Dismiss', { duration: 4000 }); } }); }
}
