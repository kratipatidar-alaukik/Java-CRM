import { MatDialog } from '@angular/material/dialog';
import { MatSnackBar } from '@angular/material/snack-bar';
import { Observable } from 'rxjs';
import { ApiResponse } from '../../core/models/api-response.model';
import {
  DocumentEmailDialogComponent,
  DocumentEmailDialogResult
} from '../components/document-email-dialog/document-email-dialog.component';

export function triggerPdfDownload(blob: Blob, filename: string): void {
  const objectUrl = URL.createObjectURL(blob);
  const link = document.createElement('a');
  link.href = objectUrl;
  link.download = filename;
  link.click();
  URL.revokeObjectURL(objectUrl);
}

export function runDocumentEmailDialog(options: {
  dialog: MatDialog;
  snack: MatSnackBar;
  title: string;
  subtitle: string;
  defaultSubject: string;
  contactId?: number | null;
  docLabel: string;
  sendFn: (
    payload: DocumentEmailDialogResult
  ) => Observable<ApiResponse<{ status?: string; errorMessage?: string }>>;
  onSuccess?: () => void;
}): void {
  options.dialog
    .open(DocumentEmailDialogComponent, {
      width: '500px',
      maxWidth: '95vw',
      data: {
        title: options.title,
        subtitle: options.subtitle,
        defaultSubject: options.defaultSubject,
        contactId: options.contactId
      }
    })
    .afterClosed()
    .subscribe((result: DocumentEmailDialogResult | undefined) => {
      if (!result) return;
      options.sendFn(result).subscribe({
        next: res => {
          if (res.data?.status === 'FAILED') {
            options.snack.open(
              `Email failed: ${res.data.errorMessage || 'SMTP delivery rejected'}`,
              'Dismiss',
              { duration: 4500 }
            );
          } else {
            options.snack.open(
              `${options.docLabel} PDF emailed to ${result.recipientEmail}`,
              'Dismiss',
              { duration: 3000 }
            );
            options.onSuccess?.();
          }
        },
        error: err =>
          options.snack.open(
            err?.error?.message || `Unable to email ${options.docLabel.toLowerCase()} PDF.`,
            'Dismiss',
            { duration: 4000 }
          )
      });
    });
}
