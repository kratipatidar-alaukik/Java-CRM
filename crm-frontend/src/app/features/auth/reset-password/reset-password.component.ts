import { Component, OnInit, inject, ChangeDetectionStrategy } from '@angular/core';
import { CommonModule } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { ActivatedRoute, Router, RouterModule } from '@angular/router';
import { AuthService } from '../../../core/services/auth.service';

@Component({
  changeDetection: ChangeDetectionStrategy.Eager,
  selector: 'app-reset-password',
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

        <div class="mx-auto mb-5 grid h-16 w-16 place-items-center rounded-2xl bg-blue-50 text-blue-700">
          <span class="material-symbols-outlined text-4xl">lock_reset</span>
        </div>
        <h1 class="text-center text-2xl font-bold tracking-tight text-slate-950 sm:text-3xl">Set a new password</h1>
        <p class="mx-auto mt-3 max-w-sm text-center leading-6 text-slate-500">
          Enter the reset verification code from your email and choose a strong password for your CRM account.
        </p>

        <form (ngSubmit)="submitReset()" #resetForm="ngForm" class="mt-8 space-y-5">
          <div *ngIf="!tokenFromUrl">
            <label for="reset-token" class="block text-sm font-semibold text-slate-700">Reset Verification Code</label>
            <input id="reset-token" type="text" name="token" [(ngModel)]="token" required
              placeholder="Paste the verification code sent to your email"
              class="mt-2 w-full rounded-xl border border-slate-200 bg-white px-4 py-3 font-mono text-sm text-slate-900 outline-none transition placeholder:font-sans placeholder:text-slate-400 focus:border-blue-500 focus:ring-4 focus:ring-blue-100">
          </div>

          <div>
            <label for="new-password" class="block text-sm font-semibold text-slate-700">New password</label>
            <div class="relative mt-2">
              <span class="material-symbols-outlined pointer-events-none absolute left-3.5 top-1/2 -translate-y-1/2 text-xl text-slate-400">lock</span>
              <input id="new-password" [type]="showNew ? 'text' : 'password'" name="newPassword" [(ngModel)]="newPassword" required minlength="8" autocomplete="new-password"
                placeholder="Minimum 8 characters"
                class="w-full rounded-xl border border-slate-200 bg-white py-3.5 pl-11 pr-12 text-slate-900 outline-none transition placeholder:text-slate-400 focus:border-blue-500 focus:ring-4 focus:ring-blue-100">
              <button type="button" (click)="showNew = !showNew" aria-label="Toggle new password visibility"
                class="absolute right-3 top-1/2 -translate-y-1/2 rounded-lg p-1.5 text-slate-400 hover:bg-slate-100 hover:text-slate-700">
                <span class="material-symbols-outlined text-lg">{{ showNew ? 'visibility_off' : 'visibility' }}</span>
              </button>
            </div>
          </div>

          <div>
            <label for="confirm-password" class="block text-sm font-semibold text-slate-700">Confirm new password</label>
            <div class="relative mt-2">
              <span class="material-symbols-outlined pointer-events-none absolute left-3.5 top-1/2 -translate-y-1/2 text-xl text-slate-400">lock_check</span>
              <input id="confirm-password" [type]="showConfirm ? 'text' : 'password'" name="confirmPassword" [(ngModel)]="confirmPassword" required minlength="8" autocomplete="new-password"
                placeholder="Re-enter your new password"
                class="w-full rounded-xl border border-slate-200 bg-white py-3.5 pl-11 pr-12 text-slate-900 outline-none transition placeholder:text-slate-400 focus:border-blue-500 focus:ring-4 focus:ring-blue-100">
              <button type="button" (click)="showConfirm = !showConfirm" aria-label="Toggle confirm password visibility"
                class="absolute right-3 top-1/2 -translate-y-1/2 rounded-lg p-1.5 text-slate-400 hover:bg-slate-100 hover:text-slate-700">
                <span class="material-symbols-outlined text-lg">{{ showConfirm ? 'visibility_off' : 'visibility' }}</span>
              </button>
            </div>
          </div>

          <div *ngIf="errorMessage" role="alert" class="rounded-xl border border-red-200 bg-red-50 px-4 py-3 text-sm text-red-700">{{ errorMessage }}</div>
          <div *ngIf="noticeMessage" role="status" class="rounded-xl border border-emerald-200 bg-emerald-50 px-4 py-3 text-sm leading-6 text-emerald-800">{{ noticeMessage }}</div>

          <button type="submit" [disabled]="resetForm.invalid || isLoading"
            class="flex w-full items-center justify-center gap-2 rounded-xl bg-blue-700 px-4 py-3.5 font-semibold text-white shadow-lg shadow-blue-700/15 transition hover:bg-blue-800 focus:outline-none focus:ring-4 focus:ring-blue-200 disabled:cursor-not-allowed disabled:opacity-60">
            <span *ngIf="isLoading" class="h-4 w-4 animate-spin rounded-full border-2 border-white/40 border-t-white"></span>
            {{ isLoading ? 'Resetting password...' : 'Reset password' }}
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
export class ResetPasswordComponent implements OnInit {
  private readonly route = inject(ActivatedRoute);
  private readonly router = inject(Router);
  private readonly authService = inject(AuthService);

  token = '';
  tokenFromUrl = false;
  newPassword = '';
  confirmPassword = '';
  showNew = false;
  showConfirm = false;
  isLoading = false;
  errorMessage = '';
  noticeMessage = '';

  ngOnInit(): void {
    const queryToken = this.route.snapshot.queryParamMap.get('token') || '';
    if (queryToken) {
      this.token = queryToken;
      this.tokenFromUrl = true;
    }
  }

  submitReset(): void {
    this.errorMessage = '';
    this.noticeMessage = '';

    if (!this.token.trim()) {
      this.errorMessage = 'Reset token is required.';
      return;
    }
    if (this.newPassword !== this.confirmPassword) {
      this.errorMessage = 'New password and confirm password do not match.';
      return;
    }

    this.isLoading = true;
    this.authService.resetPassword(this.token.trim(), this.newPassword, this.confirmPassword).subscribe({
      next: response => {
        this.isLoading = false;
        this.noticeMessage = response?.message || 'Password reset successfully. Redirecting to sign in...';
        setTimeout(() => this.router.navigate(['/login']), 1500);
      },
      error: error => {
        this.isLoading = false;
        this.errorMessage = error?.error?.message || 'Unable to reset password. Your link may have expired.';
      }
    });
  }
}
