import { Component, OnInit, inject, ChangeDetectionStrategy } from '@angular/core';
import { CommonModule } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { Router } from '@angular/router';
import { UserService } from '../../../core/services/user.service';
import { RoleService } from '../../../core/services/role.service';
import { UserContextService } from '../../../core/services/user-context.service';
import { LoginHistoryResponse } from '../../../core/models/role.model';
import { environment } from '../../../../environments/environment';

@Component({
  changeDetection: ChangeDetectionStrategy.Eager,
  selector: 'app-my-profile',
  standalone: true,
  imports: [CommonModule, FormsModule],
  template: `
    <div class="space-y-6 max-w-4xl mx-auto text-slate-900">
      <div>
        <p class="text-sm font-medium text-blue-700">Account</p>
        <h2 class="mt-1 text-2xl font-semibold tracking-tight text-slate-950">My Profile &amp; Security</h2>
        <p class="mt-1 text-sm text-slate-500">Update personal information, change password, and review your recent sign-ins</p>
      </div>

      <div *ngIf="successMsg" class="p-3.5 rounded-xl bg-emerald-50 border border-emerald-200 text-emerald-800 text-xs">{{ successMsg }}</div>
      <div *ngIf="errorMsg" class="p-3.5 rounded-xl bg-rose-50 border border-rose-200 text-rose-700 text-xs">{{ errorMsg }}</div>

      <div class="grid grid-cols-1 md:grid-cols-2 gap-5">
        <!-- Profile Form -->
        <form (ngSubmit)="saveProfile()" class="bg-white border border-slate-200/80 rounded-2xl p-5 shadow-xs space-y-4">
          <h3 class="text-sm font-semibold text-slate-950 pb-2 border-b border-slate-100">Profile Details</h3>
          <div>
            <label class="block text-xs font-medium text-slate-700 mb-1">First Name *</label>
            <input type="text" [(ngModel)]="profile.firstName" name="firstName" required class="w-full bg-white border border-slate-300 rounded-xl px-3 py-2 text-xs text-slate-900 focus:outline-none focus:border-blue-600 focus:ring-2 focus:ring-blue-100">
          </div>
          <div>
            <label class="block text-xs font-medium text-slate-700 mb-1">Last Name *</label>
            <input type="text" [(ngModel)]="profile.lastName" name="lastName" required class="w-full bg-white border border-slate-300 rounded-xl px-3 py-2 text-xs text-slate-900 focus:outline-none focus:border-blue-600 focus:ring-2 focus:ring-blue-100">
          </div>
          <div>
            <label class="block text-xs font-medium text-slate-700 mb-1">Phone</label>
            <input type="text" [(ngModel)]="profile.phone" name="phone" class="w-full bg-white border border-slate-300 rounded-xl px-3 py-2 text-xs text-slate-900 focus:outline-none focus:border-blue-600 focus:ring-2 focus:ring-blue-100">
          </div>
          <button type="submit" [disabled]="isSavingProfile" class="bg-blue-700 hover:bg-blue-800 text-white text-xs font-semibold px-4 py-2 rounded-xl shadow-sm transition">
            {{ isSavingProfile ? 'Saving...' : 'Update Profile' }}
          </button>
        </form>

        <!-- Change Password Form -->
        <form (ngSubmit)="savePassword()" class="bg-white border border-slate-200/80 rounded-2xl p-5 shadow-xs space-y-4">
          <h3 class="text-sm font-semibold text-slate-950 pb-2 border-b border-slate-100">Change Password</h3>
          <div>
            <label class="block text-xs font-medium text-slate-700 mb-1">Current Password *</label>
            <input type="password" [(ngModel)]="pwd.currentPassword" name="currentPassword" required class="w-full bg-white border border-slate-300 rounded-xl px-3 py-2 text-xs text-slate-900 focus:outline-none focus:border-blue-600 focus:ring-2 focus:ring-blue-100">
          </div>
          <div>
            <label class="block text-xs font-medium text-slate-700 mb-1">New Password * (min 8 chars)</label>
            <input type="password" [(ngModel)]="pwd.newPassword" name="newPassword" minlength="8" required class="w-full bg-white border border-slate-300 rounded-xl px-3 py-2 text-xs text-slate-900 focus:outline-none focus:border-blue-600 focus:ring-2 focus:ring-blue-100">
          </div>
          <div>
            <label class="block text-xs font-medium text-slate-700 mb-1">Confirm New Password *</label>
            <input type="password" [(ngModel)]="pwd.confirmPassword" name="confirmPassword" required class="w-full bg-white border border-slate-300 rounded-xl px-3 py-2 text-xs text-slate-900 focus:outline-none focus:border-blue-600 focus:ring-2 focus:ring-blue-100">
          </div>
          <button type="submit" [disabled]="isSavingPwd" class="bg-blue-700 hover:bg-blue-800 text-white text-xs font-semibold px-4 py-2 rounded-xl shadow-sm transition">
            {{ isSavingPwd ? 'Updating...' : 'Change Password' }}
          </button>
        </form>
      </div>

      <!-- Recent Personal Logins -->
      <div class="bg-white border border-slate-200/80 rounded-2xl overflow-hidden shadow-xs">
        <div class="p-4 border-b border-slate-200">
          <h3 class="text-xs font-semibold text-slate-900 uppercase tracking-wider">My Recent Sign-In Activity</h3>
        </div>
        <div class="overflow-x-auto">
          <table class="w-full text-left text-xs text-slate-700">
            <thead class="text-[11px] font-semibold text-slate-500 uppercase bg-slate-50 border-b border-slate-200">
              <tr>
                <th class="py-3 px-4">Time</th>
                <th class="py-3 px-4">Status</th>
                <th class="py-3 px-4">IP Address</th>
                <th class="py-3 px-4">Browser</th>
              </tr>
            </thead>
            <tbody class="divide-y divide-slate-100">
              <tr *ngFor="let item of myLogins" class="hover:bg-slate-50/80">
                <td class="py-3 px-4 font-mono text-slate-500">{{ item.loggedInAt | date:'short' }}</td>
                <td class="py-3 px-4">
                  <span [ngClass]="item.status === 'SUCCESS' ? 'text-emerald-700' : 'text-rose-700'" class="font-semibold">{{ item.status }}</span>
                </td>
                <td class="py-3 px-4 font-mono text-slate-500">{{ item.ipAddress || '—' }}</td>
                <td class="py-3 px-4 text-slate-500 truncate max-w-xs">{{ item.userAgent || '—' }}</td>
              </tr>
            </tbody>
          </table>
        </div>
      </div>
    </div>
  `
})
export class MyProfileComponent implements OnInit {
  private userService = inject(UserService);
  private roleService = inject(RoleService);
  private userContext = inject(UserContextService);
  private router = inject(Router);

  profile = { firstName: '', lastName: '', phone: '' };
  pwd = { currentPassword: '', newPassword: '', confirmPassword: '' };
  myLogins: LoginHistoryResponse[] = [];

  isSavingProfile = false;
  isSavingPwd = false;
  successMsg = '';
  errorMsg = '';

  ngOnInit() {
    const me = this.userContext.currentUser();
    if (me) {
      this.profile = { firstName: me.firstName, lastName: me.lastName, phone: me.phone || '' };
    }
    this.roleService.getMyLoginHistory(0, 10).subscribe({
      next: (res) => (this.myLogins = res?.data?.content || [])
    });
  }

  saveProfile() {
    this.successMsg = '';
    this.errorMsg = '';
    this.isSavingProfile = true;

    this.userService.updateMyProfile(this.profile).subscribe({
      next: (res) => {
        this.isSavingProfile = false;
        this.successMsg = res?.message || 'Profile updated.';
        if (res?.data) {
          this.userContext.setUser(
            res.data,
            localStorage.getItem(environment.tokenKey) || '',
            localStorage.getItem(environment.refreshTokenKey) || undefined,
            this.userContext.permissions()
          );
        }
      },
      error: (err) => {
        this.isSavingProfile = false;
        this.errorMsg = err?.error?.message || 'Failed to update profile.';
      }
    });
  }

  savePassword() {
    this.successMsg = '';
    this.errorMsg = '';
    if (this.pwd.newPassword !== this.pwd.confirmPassword) {
      this.errorMsg = 'New password and confirm password do not match.';
      return;
    }

    this.isSavingPwd = true;
    this.userService.changePassword(this.pwd).subscribe({
      next: (res) => {
        this.isSavingPwd = false;
        this.successMsg = res?.message || 'Password updated. Redirecting to login...';
        setTimeout(() => {
          this.userContext.clearUser();
          this.router.navigate(['/login']);
        }, 1500);
      },
      error: (err) => {
        this.isSavingPwd = false;
        this.errorMsg = err?.error?.message || 'Failed to change password.';
      }
    });
  }
}
