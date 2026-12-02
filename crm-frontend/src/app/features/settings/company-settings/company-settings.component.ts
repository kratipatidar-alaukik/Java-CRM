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
    <div class="mx-auto max-w-3xl space-y-6 text-slate-900">
      <div><h1 class="text-2xl font-bold text-slate-950">My Profile and Security</h1><p class="mt-1 text-sm text-slate-500">Manage your account information and password.</p></div>
      <section class="rounded-xl border border-slate-200 bg-white p-6">
        <h2 class="font-bold">Profile</h2>
        <form (ngSubmit)="updateProfile()" #profileForm="ngForm" class="mt-5 grid gap-4 sm:grid-cols-2">
          <div><label class="text-sm font-semibold text-slate-700">First name</label><input name="firstName" [(ngModel)]="profile.firstName" required class="mt-2 w-full rounded-lg border border-slate-300 px-3 py-2 text-slate-900"></div>
          <div><label class="text-sm font-semibold text-slate-700">Last name</label><input name="lastName" [(ngModel)]="profile.lastName" required class="mt-2 w-full rounded-lg border border-slate-300 px-3 py-2 text-slate-900"></div>
          <div class="sm:col-span-2"><label class="text-sm font-semibold text-slate-700">Phone</label><input name="phone" [(ngModel)]="profile.phone" class="mt-2 w-full rounded-lg border border-slate-300 px-3 py-2 text-slate-900"></div>
          <button [disabled]="profileForm.invalid || profileSaving" class="sm:col-span-2 rounded-lg bg-blue-700 px-4 py-2.5 font-semibold text-white disabled:opacity-60">{{ profileSaving ? 'Saving...' : 'Save profile' }}</button>
        </form>
      </section>
      <section class="rounded-xl border border-slate-200 bg-white p-6">
        <h2 class="font-bold">Change password</h2>
        <form (ngSubmit)="changePassword()" #passwordForm="ngForm" class="mt-5 space-y-4">
          <div><label class="text-sm font-semibold text-slate-700">Current password</label><input type="password" name="currentPassword" [(ngModel)]="passwords.currentPassword" required class="mt-2 w-full rounded-lg border border-slate-300 px-3 py-2 text-slate-900"></div>
          <div><label class="text-sm font-semibold text-slate-700">New password</label><input type="password" name="newPassword" [(ngModel)]="passwords.newPassword" required minlength="8" class="mt-2 w-full rounded-lg border border-slate-300 px-3 py-2 text-slate-900"></div>
          <button [disabled]="passwordForm.invalid || passwordSaving" class="rounded-lg bg-slate-900 px-4 py-2.5 font-semibold text-white disabled:opacity-60">{{ passwordSaving ? 'Changing...' : 'Change password' }}</button>
        </form>
      </section>
      <div *ngIf="successMessage" role="status" class="rounded-lg border border-emerald-200 bg-emerald-50 p-4 text-sm text-emerald-700">{{ successMessage }}</div>
      <div *ngIf="errorMessage" role="alert" class="rounded-lg border border-red-200 bg-red-50 p-4 text-sm text-red-700">{{ errorMessage }}</div>
    </div>
  `
})
export class CompanySettingsComponent implements OnInit {
  private auth = inject(AuthService);
  private users = inject(UserService);
  private context = inject(UserContextService);

  profile = { firstName: '', lastName: '', phone: '' };
  passwords = { currentPassword: '', newPassword: '' };
  profileSaving = false;
  passwordSaving = false;
  successMessage = '';
  errorMessage = '';

  ngOnInit() {
    this.auth.getCurrentUser().subscribe({
      next: response => {
        const user = response.data;
        this.profile = { firstName: user.firstName || '', lastName: user.lastName || '', phone: '' };
      },
      error: error => this.setError(error)
    });
  }

  updateProfile() {
    this.clearMessages();
    this.profileSaving = true;
    this.users.updateMyProfile(this.profile).subscribe({
      next: () => { this.profileSaving = false; this.successMessage = 'Profile updated successfully.'; },
      error: error => { this.profileSaving = false; this.setError(error); }
    });
  }

  changePassword() {
    this.clearMessages();
    this.passwordSaving = true;
    this.users.changePassword({ oldPassword: this.passwords.currentPassword, newPassword: this.passwords.newPassword }).subscribe({
      next: () => { this.passwordSaving = false; this.passwords = { currentPassword: '', newPassword: '' }; this.successMessage = 'Password changed successfully.'; },
      error: error => { this.passwordSaving = false; this.setError(error); }
    });
  }

  private clearMessages() { this.successMessage = ''; this.errorMessage = ''; }
  private setError(error: HttpErrorResponse) { this.errorMessage = error?.error?.message || 'The request could not be completed.'; }
}
