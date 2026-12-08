import { Component, inject } from '@angular/core';
import { CommonModule } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { Router, RouterModule } from '@angular/router';
import { AuthService } from '../../../core/services/auth.service';

@Component({
  selector: 'app-login',
  standalone: true,
  imports: [CommonModule, FormsModule, RouterModule],
  template: `
    <main class="flex min-h-screen items-center justify-center bg-slate-100 p-4 sm:p-8">
      <div class="grid w-full max-w-6xl overflow-hidden rounded-3xl bg-white shadow-2xl shadow-slate-900/10 lg:grid-cols-2">
      <section class="flex min-h-[calc(100svh-2rem)] items-center justify-center px-6 py-10 sm:px-12 lg:min-h-[680px] lg:px-16 xl:px-24">
        <div class="w-full max-w-md">
          <a routerLink="/" class="mb-12 inline-flex items-center gap-3 text-xl font-bold tracking-tight text-slate-950">
            <span class="grid h-10 w-10 place-items-center rounded-xl bg-blue-700 text-white shadow-lg shadow-blue-900/20">
              <span class="material-symbols-outlined">hub</span>
            </span>
            CRM Enterprise
          </a>

          <div class="mb-8">
            <p class="text-sm font-semibold text-blue-700">Welcome back</p>
            <h1 class="mt-2 text-3xl font-bold tracking-tight text-slate-950 sm:text-4xl">Sign in to your account</h1>
            <p class="mt-3 text-slate-500">Enter your organization credentials to continue.</p>
          </div>

          <form (ngSubmit)="handleLogin()" #loginForm="ngForm" class="space-y-5">
            <div>
              <label for="email" class="block text-sm font-semibold text-slate-700">Email address</label>
              <div class="relative mt-2">
                <span class="material-symbols-outlined pointer-events-none absolute left-3.5 top-1/2 -translate-y-1/2 text-xl text-slate-400">mail</span>
                <input id="email" type="email" name="email" [(ngModel)]="email" required email autocomplete="email"
                  placeholder="name@company.com"
                  class="w-full rounded-xl border border-slate-200 bg-slate-50 py-3.5 pl-11 pr-4 text-slate-900 outline-none transition placeholder:text-slate-400 focus:border-blue-500 focus:bg-white focus:ring-4 focus:ring-blue-100">
              </div>
            </div>

            <div>
              <div class="flex items-center justify-between">
                <label for="password" class="text-sm font-semibold text-slate-700">Password</label>
                <a routerLink="/forgot-password" class="text-sm font-semibold text-blue-700 hover:text-blue-800">Forgot password?</a>
              </div>
              <div class="relative mt-2">
                <span class="material-symbols-outlined pointer-events-none absolute left-3.5 top-1/2 -translate-y-1/2 text-xl text-slate-400">lock</span>
                <input id="password" [type]="showPassword ? 'text' : 'password'" name="password" [(ngModel)]="password" required
                  autocomplete="current-password" placeholder="Enter your password"
                  class="w-full rounded-xl border border-slate-200 bg-slate-50 py-3.5 pl-11 pr-12 text-slate-900 outline-none transition placeholder:text-slate-400 focus:border-blue-500 focus:bg-white focus:ring-4 focus:ring-blue-100">
                <button type="button" (click)="showPassword = !showPassword"
                  class="absolute right-3.5 top-1/2 -translate-y-1/2 text-slate-400 transition hover:text-slate-700"
                  [attr.aria-label]="showPassword ? 'Hide password' : 'Show password'">
                  <span class="material-symbols-outlined text-xl">{{ showPassword ? 'visibility_off' : 'visibility' }}</span>
                </button>
              </div>
            </div>

            <label class="flex cursor-pointer items-center gap-2.5 text-sm text-slate-600">
              <input type="checkbox" [(ngModel)]="rememberMe" name="rememberMe" class="h-4 w-4 rounded border-slate-300 accent-blue-700">
              Remember me on this device
            </label>

            <div *ngIf="errorMessage" role="alert" class="rounded-xl border border-red-200 bg-red-50 px-4 py-3 text-sm text-red-700">{{ errorMessage }}</div>
            <div *ngIf="noticeMessage" role="status" class="rounded-xl border border-blue-200 bg-blue-50 px-4 py-3 text-sm text-blue-700">{{ noticeMessage }}</div>

            <button type="submit" [disabled]="isLoading || loginForm.invalid"
              class="flex w-full items-center justify-center gap-2 rounded-xl bg-blue-700 px-4 py-3.5 font-semibold text-white shadow-lg shadow-blue-900/15 transition hover:bg-blue-800 focus:outline-none focus:ring-4 focus:ring-blue-200 disabled:cursor-not-allowed disabled:opacity-60">
              <span *ngIf="isLoading" class="h-4 w-4 animate-spin rounded-full border-2 border-white/40 border-t-white"></span>
              {{ isLoading ? 'Signing in...' : 'Sign in' }}
            </button>
          </form>

          <p class="mt-8 text-center text-xs text-slate-400">Protected by role-based access and secure session tokens.</p>
          <a routerLink="/" class="mx-auto mt-5 inline-flex items-center gap-2 rounded-lg border border-slate-200 px-4 py-2 text-sm font-semibold text-slate-600 transition hover:border-blue-200 hover:bg-blue-50 hover:text-blue-700">
            <span class="material-symbols-outlined text-lg">arrow_back</span>
            Back to home
          </a>
        </div>
      </section>

      <aside class="relative hidden overflow-hidden bg-[#12345b] px-12 py-10 text-white lg:flex lg:min-h-[680px] lg:flex-col lg:justify-between xl:px-16">
        <div class="absolute -right-36 -top-32 h-96 w-96 rounded-full bg-blue-500/20 blur-3xl"></div>
        <div class="absolute -bottom-40 -left-20 h-[30rem] w-[30rem] rounded-full bg-indigo-500/25 blur-3xl"></div>

        <div class="relative z-10 flex items-center gap-3 text-sm font-semibold text-blue-100">
          <span class="material-symbols-outlined text-blue-300">verified_user</span>
          Secure organization access
        </div>

        <div class="relative z-10 mx-auto w-full max-w-xl">
          <div class="relative mx-auto mb-12 flex aspect-square max-h-[360px] items-center justify-center">
            <div class="absolute h-64 w-64 rounded-full bg-blue-500/70 sm:h-80 sm:w-80"></div>
            <div class="absolute h-48 w-72 rotate-[-18deg] rounded-[45%] bg-blue-400/50 sm:h-56 sm:w-[26rem]"></div>
            <div class="absolute right-10 top-4 h-3 w-3 rounded-full bg-emerald-300"></div>
            <div class="absolute bottom-8 left-10 h-4 w-4 rounded-full bg-emerald-300"></div>
            <div class="absolute left-7 top-10 h-28 w-28 rounded-full border border-dashed border-amber-300/80"></div>
            <div class="relative z-10 flex h-48 w-48 flex-col items-center justify-center rounded-[2rem] border border-white/20 bg-white/10 shadow-2xl backdrop-blur-md sm:h-56 sm:w-56">
              <span class="material-symbols-outlined text-7xl text-white">shield_person</span>
              <span class="mt-3 text-sm font-semibold text-blue-100">Your workspace, protected</span>
            </div>
            <div class="absolute right-4 top-1/3 rounded-2xl bg-white px-4 py-3 text-slate-700 shadow-xl">
              <span class="material-symbols-outlined text-2xl text-blue-700">insights</span>
              <span class="ml-2 text-xs font-semibold">CRM insights</span>
            </div>
          </div>

          <p class="text-center text-sm font-semibold uppercase tracking-[0.2em] text-blue-200">One workspace. Clear focus.</p>
          <h2 class="mt-4 text-center text-3xl font-bold leading-tight xl:text-4xl">Move your customer relationships forward.</h2>
          <p class="mx-auto mt-4 max-w-md text-center leading-7 text-blue-100/80">A secure place for your team to manage customers, deals, and the work that brings them together.</p>
        </div>

        <p class="relative z-10 text-xs text-blue-200/70">CRM Enterprise <span class="mx-2">·</span> Secure access for every role</p>
      </aside>
      </div>
    </main>
  `
})
export class LoginComponent {
  private readonly authService = inject(AuthService);
  private readonly router = inject(Router);

  email = '';
  password = '';
  rememberMe = false;
  showPassword = false;
  isLoading = false;
  errorMessage = '';
  noticeMessage = '';

  handleLogin(): void {
    this.errorMessage = '';
    this.noticeMessage = '';
    this.isLoading = true;
    this.authService.login({ email: this.email.trim(), password: this.password }).subscribe({
      next: () => {
        this.isLoading = false;
        if (!this.rememberMe) localStorage.removeItem('crm_refresh_token');
        this.router.navigate(['/dashboard']);
      },
      error: error => {
        this.isLoading = false;
        this.errorMessage = error?.error?.message || 'Unable to sign in. Check your credentials and try again.';
      }
    });
  }
}
