import { Component, OnInit, inject } from '@angular/core';
import { CommonModule } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { HttpErrorResponse } from '@angular/common/http';
import { AuthService } from '../../../core/services/auth.service';
import { UserService } from '../../../core/services/user.service';
import { UserContextService } from '../../../core/services/user-context.service';

@Component({
  selector: 'app-company-settings',
  standalone: true,
  imports: [CommonModule, FormsModule],
  template: `
    <div class="mx-auto max-w-6xl space-y-6 text-slate-900">
      <header class="flex flex-col justify-between gap-4 sm:flex-row sm:items-end">
        <div>
          <p class="text-sm font-semibold text-blue-700">Account</p>
          <h1 class="mt-1 text-2xl font-bold tracking-tight text-slate-950 sm:text-3xl">Profile & settings</h1>
          <p class="mt-2 text-sm text-slate-500">Manage your personal information and account security.</p>
        </div>
        <span class="inline-flex w-fit items-center gap-2 rounded-full border border-emerald-200 bg-emerald-50 px-3 py-1.5 text-xs font-semibold text-emerald-700">
          <span class="h-2 w-2 rounded-full bg-emerald-500"></span>
          Personal settings are available to every role
        </span>
      </header>

      <div *ngIf="successMessage" role="status" class="rounded-xl border border-emerald-200 bg-emerald-50 px-4 py-3 text-sm text-emerald-800">{{ successMessage }}</div>
      <div *ngIf="errorMessage" role="alert" class="rounded-xl border border-red-200 bg-red-50 px-4 py-3 text-sm text-red-700">{{ errorMessage }}</div>

      <div class="grid items-start gap-5 lg:grid-cols-[minmax(0,1.65fr)_minmax(300px,1fr)]">
        <section class="overflow-hidden rounded-2xl border border-slate-200 bg-white shadow-sm">
          <div class="border-b border-slate-100 px-5 py-4 sm:px-7">
            <h2 class="font-semibold text-slate-950">General information</h2>
            <p class="mt-1 text-sm text-slate-500">Keep your personal details up to date.</p>
          </div>

          <form (ngSubmit)="updateProfile()" #profileForm="ngForm" class="space-y-6 p-5 sm:p-7">
            <div class="flex items-center gap-4 border-b border-slate-100 pb-5">
              <div class="grid h-14 w-14 shrink-0 place-items-center rounded-full bg-blue-100 text-lg font-bold text-blue-800">
                {{ initials }}
              </div>
              <div class="min-w-0">
                <p class="truncate font-semibold text-slate-900">{{ profile.firstName || 'Your' }} {{ profile.lastName || 'profile' }}</p>
                <p class="mt-1 text-sm text-slate-500">Profile photo uploads are not available yet.</p>
              </div>
            </div>

            <div class="grid gap-4 sm:grid-cols-2">
              <div>
                <label for="first-name" class="text-sm font-semibold text-slate-700">First name</label>
                <input id="first-name" name="firstName" [(ngModel)]="profile.firstName" required autocomplete="given-name"
                  class="mt-2 w-full rounded-lg border border-slate-200 px-3.5 py-3 text-sm outline-none transition focus:border-blue-500 focus:ring-4 focus:ring-blue-100">
              </div>
              <div>
                <label for="last-name" class="text-sm font-semibold text-slate-700">Last name</label>
                <input id="last-name" name="lastName" [(ngModel)]="profile.lastName" required autocomplete="family-name"
                  class="mt-2 w-full rounded-lg border border-slate-200 px-3.5 py-3 text-sm outline-none transition focus:border-blue-500 focus:ring-4 focus:ring-blue-100">
              </div>
              <div class="sm:col-span-2">
                <label for="profile-email" class="text-sm font-semibold text-slate-700">Email address</label>
                <input id="profile-email" name="email" [ngModel]="email" readonly autocomplete="email"
                  class="mt-2 w-full cursor-not-allowed rounded-lg border border-slate-200 bg-slate-50 px-3.5 py-3 text-sm text-slate-500">
                <p class="mt-1.5 text-xs text-slate-400">Contact your administrator to change your email address.</p>
              </div>
              <div class="sm:col-span-2">
                <label for="phone" class="text-sm font-semibold text-slate-700">Phone</label>
                <input id="phone" name="phone" [(ngModel)]="profile.phone" autocomplete="tel" placeholder="Add a phone number"
                  class="mt-2 w-full rounded-lg border border-slate-200 px-3.5 py-3 text-sm outline-none transition placeholder:text-slate-400 focus:border-blue-500 focus:ring-4 focus:ring-blue-100">
              </div>
            </div>

            <div class="flex justify-end border-t border-slate-100 pt-5">
              <button type="submit" [disabled]="profileForm.invalid || profileSaving || profileLoading"
                class="inline-flex items-center justify-center gap-2 rounded-lg bg-[#12345b] px-5 py-2.5 text-sm font-semibold text-white transition hover:bg-[#1e4f80] disabled:cursor-not-allowed disabled:opacity-50">
                <span *ngIf="profileSaving" class="h-4 w-4 animate-spin rounded-full border-2 border-white/40 border-t-white"></span>
                {{ profileSaving ? 'Saving...' : 'Save changes' }}
              </button>
            </div>
          </form>
        </section>

        <div class="space-y-5">
          <section class="rounded-2xl border border-slate-200 bg-white p-5 shadow-sm sm:p-6">
            <div class="border-b border-slate-100 pb-4">
              <h2 class="font-semibold text-slate-950">Change password</h2>
              <p class="mt-1 text-sm text-slate-500">Choose a strong password you don't use elsewhere.</p>
            </div>
            <form (ngSubmit)="changePassword()" #passwordForm="ngForm" class="mt-5 space-y-4">
              <div>
                <label for="current-password" class="text-sm font-medium text-slate-700">Current password</label>
                <input id="current-password" type="password" name="currentPassword" [(ngModel)]="passwords.currentPassword"
                  required autocomplete="current-password"
                  class="mt-2 w-full rounded-lg border border-slate-200 px-3.5 py-2.5 text-sm outline-none transition focus:border-blue-500 focus:ring-4 focus:ring-blue-100">
              </div>
              <div>
                <label for="new-password" class="text-sm font-medium text-slate-700">New password</label>
                <input id="new-password" type="password" name="newPassword" [(ngModel)]="passwords.newPassword"
                  required minlength="8" autocomplete="new-password"
                  class="mt-2 w-full rounded-lg border border-slate-200 px-3.5 py-2.5 text-sm outline-none transition focus:border-blue-500 focus:ring-4 focus:ring-blue-100">
                <p class="mt-1.5 text-xs text-slate-400">Use at least 8 characters.</p>
              </div>
              <div>
                <label for="confirm-password" class="text-sm font-medium text-slate-700">Confirm new password</label>
                <input id="confirm-password" type="password" name="confirmPassword" [(ngModel)]="passwords.confirmPassword"
                  required autocomplete="new-password"
                  class="mt-2 w-full rounded-lg border border-slate-200 px-3.5 py-2.5 text-sm outline-none transition focus:border-blue-500 focus:ring-4 focus:ring-blue-100">
                <p *ngIf="passwords.confirmPassword && passwords.newPassword !== passwords.confirmPassword" class="mt-1.5 text-xs text-red-600">
                  Passwords do not match.
                </p>
              </div>
              <button type="submit"
                [disabled]="passwordForm.invalid || passwordSaving || passwords.newPassword !== passwords.confirmPassword"
                class="inline-flex w-full items-center justify-center gap-2 rounded-lg bg-[#12345b] px-4 py-2.5 text-sm font-semibold text-white transition hover:bg-[#1e4f80] disabled:cursor-not-allowed disabled:opacity-50">
                <span *ngIf="passwordSaving" class="h-4 w-4 animate-spin rounded-full border-2 border-white/40 border-t-white"></span>
                {{ passwordSaving ? 'Updating...' : 'Update password' }}
              </button>
            </form>
          </section>

          <section class="rounded-2xl border border-slate-200 bg-white p-5 shadow-sm sm:p-6">
            <div class="flex items-start gap-3">
              <span class="grid h-10 w-10 shrink-0 place-items-center rounded-xl bg-blue-50 text-blue-700">
                <span class="material-symbols-outlined">verified_user</span>
              </span>
              <div class="min-w-0 flex-1">
                <div class="flex flex-wrap items-center justify-between gap-2">
                  <h2 class="font-semibold text-slate-950">Two-factor authentication</h2>
                  <span class="rounded-full bg-slate-100 px-2.5 py-1 text-[11px] font-semibold text-slate-500">Unavailable</span>
                </div>
                <p class="mt-2 text-sm leading-6 text-slate-500">Two-factor setup isn't available from this page yet. Your account remains protected by your password and role-based access.</p>
              </div>
            </div>
          </section>
        </div>
      </div>

    </div>
  `
})
export class CompanySettingsComponent implements OnInit {
  private readonly auth = inject(AuthService);
  private readonly users = inject(UserService);
  private readonly context = inject(UserContextService);

  profile = { firstName: '', lastName: '', phone: '' };
  email = '';
  passwords = { currentPassword: '', newPassword: '', confirmPassword: '' };
  profileLoading = true;
  profileSaving = false;
  passwordSaving = false;
  successMessage = '';
  errorMessage = '';

  get initials(): string {
    const first = this.profile.firstName.trim().charAt(0);
    const last = this.profile.lastName.trim().charAt(0);
    return `${first}${last}`.toUpperCase() || 'U';
  }

  ngOnInit(): void {
    this.auth.getCurrentUser().subscribe({
      next: response => {
        const user = response.data;
        this.profile = {
          firstName: user.firstName || '',
          lastName: user.lastName || '',
          phone: this.context.currentUser()?.phone || ''
        };
        this.email = user.email || '';
        this.profileLoading = false;
      },
      error: error => {
        this.profileLoading = false;
        this.setError(error);
      }
    });
  }

  updateProfile(): void {
    this.clearMessages();
    this.profileSaving = true;
    this.users.updateMyProfile(this.profile).subscribe({
      next: () => {
        this.profileSaving = false;
        this.successMessage = 'Your profile has been updated.';
      },
      error: error => {
        this.profileSaving = false;
        this.setError(error);
      }
    });
  }

  changePassword(): void {
    this.clearMessages();
    this.passwordSaving = true;
    this.users.changePassword({
      oldPassword: this.passwords.currentPassword,
      newPassword: this.passwords.newPassword
    }).subscribe({
      next: () => {
        this.passwordSaving = false;
        this.passwords = { currentPassword: '', newPassword: '', confirmPassword: '' };
        this.successMessage = 'Your password has been updated.';
      },
      error: error => {
        this.passwordSaving = false;
        this.setError(error);
      }
    });
  }

  private clearMessages(): void {
    this.successMessage = '';
    this.errorMessage = '';
  }

  private setError(error: HttpErrorResponse): void {
    this.errorMessage = error?.error?.message || 'The request could not be completed. Please try again.';
  }
}
