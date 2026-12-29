import { Component, inject, ChangeDetectionStrategy } from '@angular/core';
import { CommonModule } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { RouterModule } from '@angular/router';
import { AuthService } from '../../../core/services/auth.service';

@Component({
  changeDetection: ChangeDetectionStrategy.Eager,
  selector: 'app-forgot-password',
  standalone: true,
  imports: [CommonModule, FormsModule, RouterModule],
  template: `
    <main class="flex min-h-screen items-center justify-center bg-slate-100 px-5 py-10">
      <section class="w-full max-w-lg rounded-3xl border border-slate-200 bg-white p-7 shadow-xl shadow-slate-900/10 sm:p-10">
        <a routerLink="/" class="mb-9 inline-flex items-center gap-2 text-sm font-bold text-slate-800">
          <span class="grid h-9 w-9 place-items-center rounded-xl bg-blue-700 text-white">
            <span class="material-symbols-outlined text-xl">hub</span>
          </span>
          CRM Enterprise
        </a>

        <div class="mx-auto mb-5 grid h-16 w-16 place-items-center rounded-2xl bg-amber-50 text-amber-500">
          <span class="material-symbols-outlined text-4xl">mark_email_unread</span>
        </div>
        <h1 class="text-center text-2xl font-bold tracking-tight text-slate-950 sm:text-3xl">Forgot your password?</h1>
        <p class="mx-auto mt-3 max-w-sm text-center leading-6 text-slate-500">
          No worries. Enter the email address linked to your account and we’ll send password reset instructions.
        </p>

        <form (ngSubmit)="requestReset()" #resetForm="ngForm" class="mt-8 space-y-5">
          <div>
            <label for="reset-email" class="block text-sm font-semibold text-slate-700">Email address</label>
            <div class="relative mt-2">
              <span class="material-symbols-outlined pointer-events-none absolute left-3.5 top-1/2 -translate-y-1/2 text-xl text-slate-400">mail</span>
              <input id="reset-email" type="email" name="email" [(ngModel)]="email" required email autocomplete="email"
                placeholder="Enter your email address"
                class="w-full rounded-xl border border-slate-200 bg-white py-3.5 pl-11 pr-4 text-slate-900 outline-none transition placeholder:text-slate-400 focus:border-blue-500 focus:ring-4 focus:ring-blue-100">
            </div>
          </div>

          <div *ngIf="errorMessage" role="alert" class="rounded-xl border border-red-200 bg-red-50 px-4 py-3 text-sm text-red-700">{{ errorMessage }}</div>
          <div *ngIf="noticeMessage" role="status" class="rounded-xl border border-emerald-200 bg-emerald-50 px-4 py-3 text-sm leading-6 text-emerald-800">
            <p class="font-medium">{{ noticeMessage }}</p>
            <p class="mt-1 text-xs text-emerald-700">Check your Inbox (and Spam/Junk) for your reset verification code, then enter it on the reset page.</p>
            <a routerLink="/reset-password" class="mt-2.5 inline-flex items-center gap-1 rounded-lg bg-emerald-700 px-3 py-1.5 text-xs font-semibold text-white transition hover:bg-emerald-800">
              Enter Reset Code
              <span class="material-symbols-outlined text-sm">arrow_forward</span>
            </a>
          </div>

          <button type="submit" [disabled]="resetForm.invalid || isLoading"
            class="flex w-full items-center justify-center gap-2 rounded-xl bg-blue-600 px-4 py-3.5 font-semibold text-white shadow-lg shadow-blue-600/15 transition hover:bg-blue-700 focus:outline-none focus:ring-4 focus:ring-blue-200 disabled:cursor-not-allowed disabled:opacity-60">
            <span *ngIf="isLoading" class="h-4 w-4 animate-spin rounded-full border-2 border-white/40 border-t-white"></span>
            {{ isLoading ? 'Sending...' : 'Send reset instructions' }}
          </button>
        </form>

        <a routerLink="/login" class="mt-7 flex items-center justify-center gap-2 text-sm font-semibold text-slate-600 transition hover:text-blue-700">
          <span class="material-symbols-outlined text-lg">arrow_back</span>
          Back to sign in
        </a>
      </section>
    </main>
  `
})
export class ForgotPasswordComponent {
  private readonly authService = inject(AuthService);

  email = '';
  isLoading = false;
  errorMessage = '';
  noticeMessage = '';

  requestReset(): void {
    this.errorMessage = '';
    this.noticeMessage = '';
    const email = this.email.trim();
    if (!email) {
      this.errorMessage = 'Enter your email address to request a password reset.';
      return;
    }

    this.isLoading = true;
    this.authService.forgotPassword(email).subscribe({
      next: response => {
        this.isLoading = false;
        this.noticeMessage = response.message || 'If the account exists, password reset instructions have been sent.';
      },
      error: error => {
        this.isLoading = false;
        this.errorMessage = error?.error?.message || 'Unable to request a password reset right now. Please try again.';
      }
    });
  }
}
