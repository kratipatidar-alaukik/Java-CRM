import { Component, inject } from '@angular/core';
import { CommonModule } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { Router, RouterModule } from '@angular/router';
import { AuthService } from '../../../core/services/auth.service';
import { Role } from '../../../core/models/user.model';

@Component({
  selector: 'app-login',
  standalone: true,
  imports: [CommonModule, FormsModule, RouterModule],
  template: `
    <main class="min-h-screen grid lg:grid-cols-[1fr_480px] bg-white">
      <section class="hidden lg:flex flex-col justify-between p-12 text-white bg-[#12345b]">
        <a routerLink="/" class="flex items-center gap-3 text-xl font-bold"><span class="material-symbols-outlined text-blue-300">hub</span>CRM Enterprise</a>
        <div class="max-w-xl">
          <p class="text-blue-200 text-sm font-semibold mb-4">Secure organization access</p>
          <h1 class="text-5xl font-bold leading-tight">Work securely with the right level of access.</h1>
          <p class="mt-5 text-slate-300">Authentication and permissions are managed by your CRM administrator.</p>
        </div>
        <p class="text-sm text-slate-400">Protected by role-based access and secure session tokens.</p>
      </section>
      <section class="flex items-center justify-center p-6 sm:p-10 bg-white">
        <div class="w-full max-w-md">
          <a routerLink="/" class="lg:hidden flex items-center gap-2 text-slate-900 font-bold mb-10"><span class="material-symbols-outlined text-blue-600">hub</span>CRM Enterprise</a>
          <h2 class="text-3xl font-bold text-slate-950">Sign in</h2>
          <p class="mt-2 text-slate-500">Use your organization email and password.</p>
          <form (ngSubmit)="handleLogin()" #loginForm="ngForm" class="mt-8 space-y-5">
            <div>
              <label for="email" class="block text-sm font-semibold text-slate-700">Email</label>
              <input id="email" type="email" name="email" [(ngModel)]="email" required email autocomplete="email" placeholder="name@company.com"
                class="mt-2 w-full rounded-lg border border-slate-300 px-4 py-3 outline-none focus:border-blue-600 focus:ring-2 focus:ring-blue-100">
            </div>
            <div>
              <div class="flex justify-between"><label for="password" class="text-sm font-semibold text-slate-700">Password</label>
                <button type="button" (click)="forgotPassword()" class="text-sm font-semibold text-blue-700">Forgot password?</button></div>
              <div class="mt-2 relative">
                <input id="password" [type]="showPassword ? 'text' : 'password'" name="password" [(ngModel)]="password" required minlength="1" autocomplete="current-password"
                  class="w-full rounded-lg border border-slate-300 px-4 py-3 pr-12 outline-none focus:border-blue-600 focus:ring-2 focus:ring-blue-100">
                <button type="button" (click)="showPassword = !showPassword" class="absolute right-3 top-3 text-slate-500" [attr.aria-label]="showPassword ? 'Hide password' : 'Show password'">
                  <span class="material-symbols-outlined">{{ showPassword ? 'visibility_off' : 'visibility' }}</span>
                </button>
              </div>
            </div>
            <label class="flex items-center gap-2 text-sm text-slate-600"><input type="checkbox" [(ngModel)]="rememberMe" name="rememberMe" class="rounded">Remember me on this device</label>
            <div *ngIf="errorMessage" role="alert" class="rounded-lg border border-red-200 bg-red-50 px-4 py-3 text-sm text-red-700">{{ errorMessage }}</div>
            <div *ngIf="noticeMessage" role="status" class="rounded-lg border border-blue-200 bg-blue-50 px-4 py-3 text-sm text-blue-700">{{ noticeMessage }}</div>
            <button type="submit" [disabled]="isLoading || loginForm.invalid" class="w-full rounded-lg bg-blue-700 px-4 py-3 font-semibold text-white disabled:opacity-60">
              {{ isLoading ? 'Signing in...' : 'Sign in' }}
            </button>
          </form>
        </div>
      </section>
    </main>
  `
})
export class LoginComponent {
  authService = inject(AuthService);
  router = inject(Router);
  email = '';
  password = '';
  rememberMe = false;
  showPassword = false;
  isLoading = false;
  errorMessage = '';
  noticeMessage = '';

  handleLogin() {
    this.errorMessage = '';
    this.noticeMessage = '';
    this.isLoading = true;
    this.authService.login({ email: this.email.trim(), password: this.password }).subscribe({
      next: response => {
        this.isLoading = false;
        if (!this.rememberMe) localStorage.removeItem('crm_refresh_token');
        const role = response.data.user.role as Role;
        this.router.navigate(['/dashboard']);
      },
      error: error => {
        this.isLoading = false;
        this.errorMessage = error?.error?.message || 'Unable to sign in. Check your credentials and try again.';
      }
    });
  }

  forgotPassword() {
    this.errorMessage = '';
    this.noticeMessage = '';
    if (!this.email.trim()) {
      this.errorMessage = 'Enter your email address before requesting a password reset.';
      return;
    }
    this.authService.forgotPassword(this.email.trim()).subscribe({
      next: response => this.noticeMessage = response.message || 'If the account exists, reset instructions have been sent.',
      error: () => this.errorMessage = 'Unable to request a password reset at this time.'
    });
  }
}