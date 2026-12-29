import { CommonModule } from '@angular/common';
import { Component, Inject, inject } from '@angular/core';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { MAT_DIALOG_DATA, MatDialogModule, MatDialogRef } from '@angular/material/dialog';
import { ContactService } from '../../../core/services/contact.service';

export interface DocumentEmailDialogData {
  title: string;
  subtitle: string;
  defaultSubject: string;
  contactId?: number | null;
}

export interface DocumentEmailDialogResult {
  recipientEmail: string;
  subject?: string;
  message?: string;
}

@Component({
  selector: 'app-document-email-dialog',
  standalone: true,
  imports: [CommonModule, ReactiveFormsModule, MatDialogModule],
  template: `
    <div class="p-6 max-w-lg">
      <div class="flex items-start justify-between gap-3">
        <div>
          <h2 class="text-lg font-semibold text-slate-900">{{ data.title }}</h2>
          <p class="mt-0.5 text-sm text-slate-500">{{ data.subtitle }}</p>
        </div>
        <button type="button" mat-dialog-close class="text-slate-400 hover:text-slate-700">
          <span class="material-symbols-outlined">close</span>
        </button>
      </div>

      <form class="mt-5 space-y-4" [formGroup]="form" (ngSubmit)="submit()">
        <div>
          <label class="mb-1 block text-xs font-semibold text-slate-600">Recipient Email *</label>
          <input type="email" formControlName="recipientEmail" placeholder="client@company.com"
                 class="w-full rounded-lg border border-slate-300 px-3 py-2 text-sm text-slate-900 outline-none focus:border-blue-500" />
          <small *ngIf="form.controls.recipientEmail.touched && form.controls.recipientEmail.invalid"
                 class="mt-1 block text-xs text-rose-600">
            Enter a valid email address.
          </small>
        </div>

        <div>
          <label class="mb-1 block text-xs font-semibold text-slate-600">Subject</label>
          <input type="text" formControlName="subject"
                 class="w-full rounded-lg border border-slate-300 px-3 py-2 text-sm text-slate-900 outline-none focus:border-blue-500" />
        </div>

        <div>
          <label class="mb-1 block text-xs font-semibold text-slate-600">Personal Note (Optional)</label>
          <textarea rows="3" formControlName="message"
                    placeholder="Optional note added above the document summary..."
                    class="w-full rounded-lg border border-slate-300 px-3 py-2 text-sm text-slate-900 outline-none focus:border-blue-500"></textarea>
        </div>

        <div class="rounded-lg border border-indigo-200 bg-indigo-50/70 px-3 py-2 text-xs text-indigo-900">
          The generated PDF document will be attached and delivered via SMTP.
        </div>

        <div class="flex justify-end gap-2 pt-2">
          <button type="button" mat-dialog-close
                  class="rounded-lg border border-slate-200 px-4 py-2 text-sm text-slate-700 hover:bg-slate-50">
            Cancel
          </button>
          <button type="submit" [disabled]="form.invalid"
                  class="inline-flex items-center gap-1.5 rounded-lg bg-blue-700 px-4 py-2 text-sm font-semibold text-white hover:bg-blue-800 disabled:opacity-50">
            <span class="material-symbols-outlined text-[16px]">send</span>
            Send Email
          </button>
        </div>
      </form>
    </div>
  `
})
export class DocumentEmailDialogComponent {
  private readonly fb = inject(FormBuilder);
  private readonly contactService = inject(ContactService);
  private readonly ref = inject(MatDialogRef<DocumentEmailDialogComponent>);

  form = this.fb.group({
    recipientEmail: ['', [Validators.required, Validators.email]],
    subject: [''],
    message: ['']
  });

  constructor(@Inject(MAT_DIALOG_DATA) readonly data: DocumentEmailDialogData) {
    this.form.patchValue({ subject: data.defaultSubject });
    if (data.contactId) {
      this.contactService.getContactById(data.contactId).subscribe({
        next: res => {
          const email = res.data?.email;
          if (email && !this.form.controls.recipientEmail.value) {
            this.form.patchValue({ recipientEmail: email });
          }
        },
        error: () => {}
      });
    }
  }

  submit(): void {
    if (this.form.invalid) {
      this.form.markAllAsTouched();
      return;
    }
    const raw = this.form.getRawValue();
    const result: DocumentEmailDialogResult = {
      recipientEmail: (raw.recipientEmail || '').trim(),
      subject: raw.subject?.trim() || undefined,
      message: raw.message?.trim() || undefined
    };
    this.ref.close(result);
  }
}
