import { Component, OnDestroy, OnInit, inject, ChangeDetectionStrategy } from '@angular/core';
import { CommonModule } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { Router, RouterModule } from '@angular/router';
import { Subscription, interval } from 'rxjs';
import { AuthService } from '../../../core/services/auth.service';

const REMEMBERED_EMAIL_KEY = 'crm_remembered_email';

@Component({
  changeDetection: ChangeDetectionStrategy.Eager,
  selector: 'app-login',
  standalone: true,
  imports: [CommonModule, FormsModule, RouterModule],
  styles: [`
    @keyframes fadeSlideUp {
      from {
        opacity: 0;
        transform: translateY(16px);
      }
      to {
        opacity: 1;
        transform: translateY(0);
      }
    }

    @keyframes floatCard {
      0%, 100% {
        transform: translateY(0px) rotate(0deg);
      }
      50% {
        transform: translateY(-11px) rotate(0.6deg);
      }
    }

    @keyframes orbitClockwise {
      from { transform: rotate(0deg); }
      to { transform: rotate(360deg); }
    }

    @keyframes orbitCounter {
      from { transform: rotate(360deg); }
      to { transform: rotate(0deg); }
    }

    @keyframes radarSweep {
      from { transform: rotate(0deg); }
      to { transform: rotate(360deg); }
    }

    @keyframes sonarPulse {
      0% {
        transform: scale(0.65);
        opacity: 0.75;
      }
      100% {
        transform: scale(1.42);
        opacity: 0;
      }
    }

    @keyframes scanLine {
      0% { top: -12%; opacity: 0; }
      15% { opacity: 0.9; }
      85% { opacity: 0.9; }
      100% { top: 108%; opacity: 0; }
    }

    @keyframes barDance {
      0%, 100% { transform: scaleY(0.35); }
      50% { transform: scaleY(1); }
    }

    @keyframes waveMorph {
      0%, 100% {
        transform: rotate(-18deg) scale(1);
        border-radius: 46% 54% 49% 51% / 52% 45% 55% 48%;
      }
      50% {
        transform: rotate(-10deg) scale(1.06);
        border-radius: 54% 46% 52% 48% / 44% 56% 44% 56%;
      }
    }

    @keyframes particleDrift {
      0% {
        transform: translateY(18px) scale(0.8);
        opacity: 0;
      }
      25% { opacity: 0.85; }
      75% { opacity: 0.85; }
      100% {
        transform: translateY(-38px) scale(1.15);
        opacity: 0;
      }
    }

    @keyframes floatPillA {
      0%, 100% { transform: translate(0px, 0px); }
      50% { transform: translate(5px, -10px); }
    }

    @keyframes floatPillB {
      0%, 100% { transform: translate(0px, 0px); }
      50% { transform: translate(-6px, 9px); }
    }

    .anim-enter { animation: fadeSlideUp 0.55s cubic-bezier(0.22, 1, 0.36, 1) both; }
    .anim-enter-delay-1 { animation: fadeSlideUp 0.55s cubic-bezier(0.22, 1, 0.36, 1) 0.08s both; }
    .anim-enter-delay-2 { animation: fadeSlideUp 0.55s cubic-bezier(0.22, 1, 0.36, 1) 0.16s both; }
    .anim-float-card { animation: floatCard 4.8s ease-in-out infinite; }
    .anim-orbit-cw { animation: orbitClockwise 12s linear infinite; }
    .anim-orbit-ccw { animation: orbitCounter 17s linear infinite; }

    .anim-radar {
      animation: radarSweep 6s linear infinite;
      background: conic-gradient(from 0deg, rgba(125, 211, 252, 0.38) 0deg, rgba(59, 130, 246, 0.08) 55deg, transparent 110deg);
    }

    .anim-sonar-1 { animation: sonarPulse 3.2s cubic-bezier(0.16, 1, 0.3, 1) infinite; }
    .anim-sonar-2 { animation: sonarPulse 3.2s cubic-bezier(0.16, 1, 0.3, 1) 1.6s infinite; }
    .anim-scan-line { animation: scanLine 3.2s ease-in-out infinite; }

    .anim-bar-1 { animation: barDance 1.1s ease-in-out infinite; transform-origin: bottom; }
    .anim-bar-2 { animation: barDance 1.1s ease-in-out 0.2s infinite; transform-origin: bottom; }
    .anim-bar-3 { animation: barDance 1.1s ease-in-out 0.4s infinite; transform-origin: bottom; }
    .anim-bar-4 { animation: barDance 1.1s ease-in-out 0.15s infinite; transform-origin: bottom; }

    .anim-wave-morph { animation: waveMorph 6.5s ease-in-out infinite; }
    .anim-particle-1 { animation: particleDrift 4.5s ease-in-out infinite; }
    .anim-particle-2 { animation: particleDrift 5.4s ease-in-out 1.2s infinite; }
    .anim-particle-3 { animation: particleDrift 4.9s ease-in-out 2.4s infinite; }
    .anim-pill-a { animation: floatPillA 4.2s ease-in-out infinite; }
    .anim-pill-b { animation: floatPillB 4.8s ease-in-out infinite; }

    @media (prefers-reduced-motion: reduce) {
      .anim-enter, .anim-enter-delay-1, .anim-enter-delay-2,
      .anim-float-card, .anim-orbit-cw, .anim-orbit-ccw, .anim-radar,
      .anim-sonar-1, .anim-sonar-2, .anim-scan-line,
      .anim-bar-1, .anim-bar-2, .anim-bar-3, .anim-bar-4,
      .anim-wave-morph, .anim-particle-1, .anim-particle-2, .anim-particle-3,
      .anim-pill-a, .anim-pill-b {
        animation: none !important;
      }
    }
  `],
  template: `
    <main class="relative flex min-h-screen items-center justify-center overflow-hidden bg-gradient-to-br from-slate-100 via-blue-50/60 to-slate-200 p-4 sm:p-8">
      <!-- Subtle decorative background ambiance -->
      <div class="pointer-events-none absolute -left-24 top-10 h-72 w-72 rounded-full bg-blue-300/20 blur-3xl"></div>
      <div class="pointer-events-none absolute -right-24 bottom-10 h-80 w-80 rounded-full bg-indigo-300/20 blur-3xl"></div>

      <div class="relative z-10 grid w-full max-w-6xl overflow-hidden rounded-3xl bg-white shadow-2xl shadow-slate-900/15 ring-1 ring-slate-200/80 lg:grid-cols-2">

        <!-- LEFT: SIGN-IN WORKSPACE -->
        <section class="flex min-h-[calc(100svh-2rem)] flex-col justify-between px-6 py-8 sm:px-12 lg:min-h-[710px] lg:px-14 xl:px-16">
          <!-- Top Bar: Brand + Back to Home -->
          <div class="anim-enter flex items-center justify-between gap-4">
            <a routerLink="/" class="group inline-flex items-center gap-3 text-lg font-bold tracking-tight text-slate-950 transition-transform duration-300 hover:translate-x-0.5">
              <span class="grid h-10 w-10 place-items-center rounded-xl bg-gradient-to-br from-blue-700 to-indigo-700 text-white shadow-lg shadow-blue-900/20 transition-all duration-300 group-hover:scale-105 group-hover:rotate-6">
                <span class="material-symbols-outlined">hub</span>
              </span>
              <span>
                <span class="block leading-none">CRM Enterprise</span>
                <span class="mt-0.5 block text-[10px] font-semibold uppercase tracking-wider text-blue-700">Single-Company Suite</span>
              </span>
            </a>

            <a routerLink="/" class="group inline-flex items-center gap-1.5 rounded-xl border border-slate-200 bg-slate-50/80 px-3 py-1.5 text-xs font-semibold text-slate-600 transition-all duration-200 hover:-translate-y-0.5 hover:border-blue-200 hover:bg-blue-50 hover:text-blue-700">
              <span class="material-symbols-outlined text-base transition-transform duration-200 group-hover:-translate-x-0.5">arrow_back</span>
              Home
            </a>
          </div>

          <!-- Form Body -->
          <div class="mx-auto my-8 w-full max-w-md">
            <div class="anim-enter-delay-1 mb-7">
              <div class="inline-flex items-center gap-2 rounded-full border border-blue-200 bg-blue-50 px-3 py-1 text-xs font-semibold text-blue-700">
                <span class="h-1.5 w-1.5 rounded-full bg-blue-600"></span>
                Authorized Organization Portal
              </div>
              <h1 class="mt-3 text-3xl font-bold tracking-tight text-slate-950 sm:text-4xl">Sign in to your workspace</h1>
              <p class="mt-2.5 text-sm leading-6 text-slate-500">
                Access your leads, deals, billing, and AI Co-Pilot with role-scoped security.
              </p>
            </div>

            <form (ngSubmit)="handleLogin()" #loginForm="ngForm" class="anim-enter-delay-2 space-y-5">
              <!-- Email -->
              <div class="group">
                <div class="flex items-center justify-between">
                  <label for="email" class="block text-sm font-semibold text-slate-700">Work email</label>
                  <button
                    *ngIf="email"
                    type="button"
                    (click)="email = ''; clearMessages()"
                    class="text-xs font-medium text-slate-400 transition hover:text-slate-700"
                  >
                    Clear
                  </button>
                </div>
                <div class="relative mt-2">
                  <span class="material-symbols-outlined pointer-events-none absolute left-3.5 top-1/2 -translate-y-1/2 text-xl text-slate-400 transition-colors duration-200 group-focus-within:text-blue-600">mail</span>
                  <input
                    id="email"
                    type="email"
                    name="email"
                    [(ngModel)]="email"
                    #emailCtrl="ngModel"
                    (ngModelChange)="clearMessages()"
                    required
                    email
                    autocomplete="email"
                    placeholder="name@company.com"
                    class="w-full rounded-xl border border-slate-200 bg-slate-50 py-3.5 pl-11 pr-4 text-sm text-slate-900 outline-none transition-all duration-200 placeholder:text-slate-400 hover:border-slate-300 hover:bg-white focus:border-blue-500 focus:bg-white focus:ring-4 focus:ring-blue-100"
                  >
                </div>
                <p *ngIf="emailCtrl.touched && emailCtrl.invalid" class="mt-1.5 flex items-center gap-1 text-xs font-medium text-rose-600">
                  <span class="material-symbols-outlined text-sm">error</span>
                  {{ emailCtrl.hasError('required') ? 'Work email is required.' : 'Please enter a valid email address.' }}
                </p>
              </div>

              <!-- Password -->
              <div class="group">
                <div class="flex items-center justify-between">
                  <label for="password" class="text-sm font-semibold text-slate-700">Password</label>
                  <a routerLink="/forgot-password" class="text-xs font-semibold text-blue-700 transition hover:text-blue-800 hover:underline">
                    Forgot password?
                  </a>
                </div>
                <div class="relative mt-2">
                  <span class="material-symbols-outlined pointer-events-none absolute left-3.5 top-1/2 -translate-y-1/2 text-xl text-slate-400 transition-colors duration-200 group-focus-within:text-blue-600">lock</span>
                  <input
                    id="password"
                    [type]="showPassword ? 'text' : 'password'"
                    name="password"
                    [(ngModel)]="password"
                    #passwordCtrl="ngModel"
                    (ngModelChange)="clearMessages()"
                    (keydown)="checkCapsLock($event)"
                    (keyup)="checkCapsLock($event)"
                    required
                    autocomplete="current-password"
                    placeholder="Enter your password"
                    class="w-full rounded-xl border border-slate-200 bg-slate-50 py-3.5 pl-11 pr-12 text-sm text-slate-900 outline-none transition-all duration-200 placeholder:text-slate-400 hover:border-slate-300 hover:bg-white focus:border-blue-500 focus:bg-white focus:ring-4 focus:ring-blue-100"
                  >
                  <button
                    type="button"
                    (click)="showPassword = !showPassword"
                    class="absolute right-3 top-1/2 -translate-y-1/2 rounded-lg p-1.5 text-slate-400 transition-all duration-200 hover:scale-110 hover:bg-slate-100 hover:text-slate-700 active:scale-95"
                    [attr.aria-label]="showPassword ? 'Hide password' : 'Show password'"
                    [title]="showPassword ? 'Hide password' : 'Show password'"
                  >
                    <span class="material-symbols-outlined text-xl">{{ showPassword ? 'visibility_off' : 'visibility' }}</span>
                  </button>
                </div>

                <div class="mt-1.5 flex items-center justify-between gap-2">
                  <p *ngIf="passwordCtrl.touched && passwordCtrl.hasError('required')" class="flex items-center gap-1 text-xs font-medium text-rose-600">
                    <span class="material-symbols-outlined text-sm">error</span>
                    Password is required.
                  </p>
                  <p *ngIf="capsLockOn" class="ml-auto inline-flex items-center gap-1 rounded-md bg-amber-50 px-2 py-0.5 text-[11px] font-semibold text-amber-700 ring-1 ring-amber-200">
                    <span class="material-symbols-outlined text-xs">keyboard_capslock</span>
                    Caps Lock is on
                  </p>
                </div>
              </div>

              <!-- Remember Me + Session Tip -->
              <div class="flex flex-wrap items-center justify-between gap-2">
                <label class="flex cursor-pointer items-center gap-2.5 text-sm text-slate-600 transition hover:text-slate-900">
                  <input type="checkbox" [(ngModel)]="rememberMe" name="rememberMe" class="h-4 w-4 rounded border-slate-300 accent-blue-700 transition hover:scale-110">
                  Remember me on this device
                </label>
                <span class="inline-flex items-center gap-1 text-[11px] font-medium text-slate-400">
                  <span class="material-symbols-outlined text-sm text-emerald-600">verified</span>
                  24h encrypted session
                </span>
              </div>

              <div *ngIf="errorMessage" role="alert" class="flex items-start gap-2.5 rounded-xl border border-red-200 bg-red-50 px-4 py-3 text-sm text-red-700">
                <span class="material-symbols-outlined mt-0.5 text-lg shrink-0 text-red-600">gpp_maybe</span>
                <span>{{ errorMessage }}</span>
              </div>

              <div *ngIf="noticeMessage" role="status" class="flex items-start gap-2.5 rounded-xl border border-blue-200 bg-blue-50 px-4 py-3 text-sm text-blue-700">
                <span class="material-symbols-outlined mt-0.5 text-lg shrink-0 text-blue-600">info</span>
                <span>{{ noticeMessage }}</span>
              </div>

              <button
                type="submit"
                [disabled]="isLoading || loginForm.invalid"
                class="group flex w-full items-center justify-center gap-2 rounded-xl bg-gradient-to-r from-blue-700 to-indigo-600 px-4 py-3.5 text-sm font-semibold text-white shadow-lg shadow-blue-900/20 transition-all duration-300 hover:-translate-y-0.5 hover:from-blue-600 hover:to-indigo-500 hover:shadow-xl hover:shadow-blue-700/30 focus:outline-none focus:ring-4 focus:ring-blue-200 active:translate-y-0 disabled:translate-y-0 disabled:cursor-not-allowed disabled:opacity-60"
              >
                <span *ngIf="isLoading" class="h-4 w-4 animate-spin rounded-full border-2 border-white/40 border-t-white"></span>
                <span>{{ isLoading ? 'Signing you in...' : 'Sign in to CRM' }}</span>
                <span *ngIf="!isLoading" class="material-symbols-outlined text-lg transition-transform duration-300 group-hover:translate-x-1">arrow_forward</span>
              </button>
            </form>

            <!-- Collapsible Role Access & Support Helper -->
            <div class="mt-6 rounded-2xl border border-slate-200/80 bg-slate-50/70 p-3.5">
              <button
                type="button"
                (click)="showAccessInfo = !showAccessInfo"
                class="flex w-full items-center justify-between text-left text-xs font-semibold text-slate-700 hover:text-blue-700 transition"
              >
                <span class="inline-flex items-center gap-2">
                  <span class="material-symbols-outlined text-base text-blue-600">help_outline</span>
                  Need an account or having trouble signing in?
                </span>
                <span class="material-symbols-outlined text-base transition-transform duration-200" [class.rotate-180]="showAccessInfo">expand_more</span>
              </button>

              <div *ngIf="showAccessInfo" class="mt-2.5 space-y-2 border-t border-slate-200/80 pt-2.5 text-xs text-slate-500 leading-relaxed">
                <p>Accounts are provisioned by your workspace administrator under 4 role levels:</p>
                <div class="flex flex-wrap gap-1.5">
                  <span class="rounded-md bg-white px-2 py-0.5 font-semibold text-slate-700 ring-1 ring-slate-200">Super Admin</span>
                  <span class="rounded-md bg-white px-2 py-0.5 font-semibold text-slate-700 ring-1 ring-slate-200">Admin</span>
                  <span class="rounded-md bg-white px-2 py-0.5 font-semibold text-slate-700 ring-1 ring-slate-200">Team Lead</span>
                  <span class="rounded-md bg-white px-2 py-0.5 font-semibold text-slate-700 ring-1 ring-slate-200">Employee</span>
                </div>
                <p>Use <a routerLink="/forgot-password" class="font-semibold text-blue-700 hover:underline">Forgot password</a> to request a reset link, or ask your Admin/Team Lead to activate your user account.</p>
              </div>
            </div>
          </div>

          <!-- Left Footer -->
          <div class="flex flex-wrap items-center justify-between gap-2 border-t border-slate-100 pt-4 text-[11px] text-slate-400">
            <span>Protected by JWT &amp; audit logging</span>
            <span class="inline-flex items-center gap-1 font-medium text-slate-500">
              <span class="material-symbols-outlined text-sm text-blue-600">shield</span>
              Enterprise RBAC Enforced
            </span>
          </div>
        </section>

        <!-- RIGHT: LIVE TELEMETRY & INTERACTIVE 3D MOTION STAGE -->
        <aside
          (mousemove)="onPanelMouseMove($event)"
          (mouseleave)="resetParallax()"
          class="relative hidden overflow-hidden bg-gradient-to-br from-[#0b2342] via-[#12345b] to-[#1a4983] px-10 py-9 text-white lg:flex lg:min-h-[710px] lg:flex-col lg:justify-between xl:px-14"
        >
          <!-- Ambient background grid & light glows -->
          <div class="pointer-events-none absolute -right-28 -top-28 h-96 w-96 rounded-full bg-sky-400/20 blur-3xl"></div>
          <div class="pointer-events-none absolute -bottom-36 -left-20 h-[30rem] w-[30rem] rounded-full bg-indigo-500/25 blur-3xl"></div>
          <div class="pointer-events-none absolute inset-0 bg-[radial-gradient(circle_at_center,rgba(255,255,255,0.08)_1px,transparent_1px)] [background-size:24px_24px] opacity-30"></div>

          <!-- Top Live Status Header -->
          <div class="anim-enter relative z-20 flex items-center justify-between">
            <div class="group inline-flex items-center gap-2 rounded-full border border-white/15 bg-white/10 px-3.5 py-1.5 text-xs font-semibold text-blue-50 backdrop-blur-md transition-all duration-300 hover:border-sky-300/50 hover:bg-white/15">
              <span class="material-symbols-outlined text-base text-emerald-300 transition-transform duration-300 group-hover:scale-110">verified_user</span>
              <span>Secure organization access</span>
            </div>

            <div class="inline-flex items-center gap-2 rounded-full border border-emerald-400/30 bg-emerald-500/10 px-3 py-1 text-[11px] font-medium text-emerald-200">
              <span class="relative flex h-2 w-2">
                <span class="absolute inline-flex h-full w-full animate-ping rounded-full bg-emerald-400 opacity-75"></span>
                <span class="relative inline-flex h-2 w-2 rounded-full bg-emerald-400"></span>
              </span>
              <span>{{ liveStatuses[activeStatusIndex] }}</span>
            </div>
          </div>

          <!-- Center Live Animated Stage -->
          <div class="relative z-10 mx-auto w-full max-w-xl">
            <div
              class="group/stage relative mx-auto mb-7 flex aspect-square max-h-[340px] items-center justify-center transition-transform duration-200 ease-out"
              [style.transform]="stageTransform"
            >
              <!-- Live Radar Sweep Disc -->
              <div class="pointer-events-none absolute h-64 w-64 overflow-hidden rounded-full bg-blue-600/45 shadow-2xl shadow-blue-950/60 ring-1 ring-white/15 sm:h-72 sm:w-72">
                <div class="anim-radar h-full w-full rounded-full"></div>
              </div>

              <!-- Expanding Sonar Pulse Rings -->
              <div class="anim-sonar-1 pointer-events-none absolute h-60 w-60 rounded-full border border-sky-300/45 sm:h-68 sm:w-68"></div>
              <div class="anim-sonar-2 pointer-events-none absolute h-60 w-60 rounded-full border border-blue-200/40 sm:h-68 sm:w-68"></div>

              <!-- Morphing Wave Halo -->
              <div class="anim-wave-morph pointer-events-none absolute h-44 w-68 bg-sky-400/25 backdrop-blur-[1px] sm:h-52 sm:w-[23rem]"></div>

              <!-- Clockwise Outer Orbiting Track with Satellites -->
              <div class="anim-orbit-cw pointer-events-none absolute h-[290px] w-[290px] rounded-full border border-dashed border-sky-200/35">
                <span class="absolute -top-1.5 left-1/2 h-3 w-3 -translate-x-1/2 rounded-full bg-emerald-300 shadow-lg shadow-emerald-300/80"></span>
                <span class="absolute -bottom-1.5 left-1/2 h-2.5 w-2.5 -translate-x-1/2 rounded-full bg-sky-300 shadow-lg shadow-sky-300/80"></span>
              </div>

              <!-- Counter-Clockwise Inner Orbiting Dashed Ring -->
              <div class="anim-orbit-ccw pointer-events-none absolute left-6 top-6 h-28 w-28 rounded-full border border-dashed border-amber-300/80">
                <span class="absolute -top-1 left-1/2 h-2.5 w-2.5 -translate-x-1/2 rounded-full bg-amber-300 shadow-md shadow-amber-200"></span>
              </div>

              <!-- Rising Live Particles -->
              <span class="anim-particle-1 pointer-events-none absolute left-14 bottom-16 h-2 w-2 rounded-full bg-emerald-300"></span>
              <span class="anim-particle-2 pointer-events-none absolute right-16 bottom-14 h-2.5 w-2.5 rounded-full bg-sky-300"></span>
              <span class="anim-particle-3 pointer-events-none absolute right-24 top-10 h-2 w-2 rounded-full bg-amber-300"></span>

              <!-- Central Live Glass Shield Card with Active Scanner Laser -->
              <div
                class="anim-float-card group/card relative z-10 flex h-44 w-44 cursor-default flex-col items-center justify-center overflow-hidden rounded-[2rem] border border-white/30 bg-white/15 p-5 shadow-2xl backdrop-blur-xl transition-all duration-300 hover:scale-[1.06] hover:border-sky-200/70 hover:bg-white/22 hover:shadow-sky-400/30 sm:h-52 sm:w-52"
              >
                <div class="anim-scan-line pointer-events-none absolute left-0 right-0 h-8 bg-gradient-to-b from-transparent via-sky-300/35 to-transparent"></div>
                <div class="anim-scan-line pointer-events-none absolute left-3 right-3 h-[2px] bg-sky-200/80 shadow-[0_0_12px_rgba(125,211,252,0.95)]"></div>
                <div class="pointer-events-none absolute inset-0 -translate-x-full bg-gradient-to-r from-transparent via-white/25 to-transparent transition-transform duration-700 ease-out group-hover/card:translate-x-full"></div>

                <div class="relative grid h-14 w-14 place-items-center rounded-2xl bg-white/20 ring-1 ring-white/35 transition-transform duration-300 group-hover/card:scale-110">
                  <span class="material-symbols-outlined text-4xl text-white drop-shadow">shield_person</span>
                </div>
                <span class="mt-3.5 text-center text-sm font-bold tracking-wide text-white">Your workspace, protected</span>
                <span class="mt-1 inline-flex items-center gap-1.5 text-[11px] font-medium text-sky-100">
                  <span class="h-1.5 w-1.5 rounded-full bg-emerald-400 animate-pulse"></span>
                  Live RBAC Shield
                </span>
              </div>

              <!-- Floating Pill 1: Live Equalizer Chart + CRM Insights -->
              <div
                class="anim-pill-a absolute -right-1 top-8 z-20 flex cursor-default items-center gap-3 rounded-2xl border border-white bg-white/95 px-4 py-2.5 text-slate-800 shadow-2xl shadow-slate-950/30 backdrop-blur-md transition-all duration-300 hover:-translate-y-1.5 hover:scale-105 sm:right-2"
                [style.transform]="pillTransform"
              >
                <div class="flex h-8 w-8 items-end justify-center gap-0.5 rounded-xl bg-blue-50 p-1.5">
                  <span class="anim-bar-1 h-4 w-1 rounded-full bg-blue-600"></span>
                  <span class="anim-bar-2 h-5 w-1 rounded-full bg-sky-500"></span>
                  <span class="anim-bar-3 h-3 w-1 rounded-full bg-indigo-600"></span>
                  <span class="anim-bar-4 h-5 w-1 rounded-full bg-emerald-500"></span>
                </div>
                <div>
                  <p class="text-xs font-bold leading-tight text-slate-900">CRM insights</p>
                  <p class="text-[10px] font-semibold text-emerald-600">Live analytics active</p>
                </div>
              </div>

              <!-- Floating Pill 2: Live AI Co-Pilot -->
              <div
                class="anim-pill-b absolute bottom-6 left-0 z-20 flex cursor-default items-center gap-2.5 rounded-2xl border border-white/25 bg-[#091e3a]/92 px-3.5 py-2.5 text-white shadow-2xl shadow-slate-950/40 backdrop-blur-md transition-all duration-300 hover:-translate-y-1.5 hover:scale-105 hover:border-sky-300/50 sm:left-2"
                [style.transform]="pillReverseTransform"
              >
                <span class="grid h-8 w-8 place-items-center rounded-xl bg-sky-500/25 text-sky-200 ring-1 ring-sky-300/30">
                  <span class="material-symbols-outlined text-lg animate-pulse">smart_toy</span>
                </span>
                <div>
                  <p class="text-[11px] font-bold leading-tight text-white">AI Co-Pilot</p>
                  <p class="text-[10px] text-sky-200/85">Real-time CRM assistant</p>
                </div>
              </div>
            </div>

            <!-- Copy + Interactive Feature Cards -->
            <div class="anim-enter-delay-1 text-center">
              <p class="text-xs font-semibold uppercase tracking-[0.22em] text-blue-200">One workspace. Clear focus.</p>
              <h2 class="mt-2.5 text-2xl font-bold leading-tight xl:text-3xl">Move your customer relationships forward.</h2>
              <p class="mx-auto mt-2.5 max-w-md text-sm leading-6 text-blue-100/80">
                Manage leads, pipeline deals, billing, support tickets, and AI insights from one role-protected portal.
              </p>
            </div>

            <!-- 3 Mini Feature Highlights -->
            <div class="anim-enter-delay-2 mt-6 grid grid-cols-3 gap-3">
              <div class="rounded-2xl border border-white/15 bg-white/8 p-3 backdrop-blur-sm transition-all duration-300 hover:-translate-y-1 hover:border-sky-300/40 hover:bg-white/14">
                <span class="material-symbols-outlined text-lg text-sky-300">admin_panel_settings</span>
                <p class="mt-1.5 text-xs font-bold text-white">4-Level RBAC</p>
                <p class="mt-0.5 text-[10px] text-blue-100/75">Scoped visibility</p>
              </div>
              <div class="rounded-2xl border border-white/15 bg-white/8 p-3 backdrop-blur-sm transition-all duration-300 hover:-translate-y-1 hover:border-sky-300/40 hover:bg-white/14">
                <span class="material-symbols-outlined text-lg text-emerald-300">trending_up</span>
                <p class="mt-1.5 text-xs font-bold text-white">Live Pipeline</p>
                <p class="mt-0.5 text-[10px] text-blue-100/75">Leads to invoices</p>
              </div>
              <div class="rounded-2xl border border-white/15 bg-white/8 p-3 backdrop-blur-sm transition-all duration-300 hover:-translate-y-1 hover:border-sky-300/40 hover:bg-white/14">
                <span class="material-symbols-outlined text-lg text-amber-300">auto_awesome</span>
                <p class="mt-1.5 text-xs font-bold text-white">AI Co-Pilot</p>
                <p class="mt-0.5 text-[10px] text-blue-100/75">Smart CRM scoring</p>
              </div>
            </div>
          </div>

          <div class="anim-enter-delay-2 relative z-10 flex items-center justify-between pt-4 text-xs text-blue-200/70">
            <span>CRM Enterprise <span class="mx-2">·</span> Secure access for every role</span>
            <span class="rounded-full border border-white/15 bg-white/5 px-2.5 py-0.5 text-[11px] text-blue-100/85">TLS · JWT · Live</span>
          </div>
        </aside>
      </div>
    </main>
  `
})
export class LoginComponent implements OnInit, OnDestroy {
  private readonly authService = inject(AuthService);
  private readonly router = inject(Router);
  private statusTickerSub?: Subscription;

  email = '';
  password = '';
  rememberMe = false;
  showPassword = false;
  capsLockOn = false;
  showAccessInfo = false;
  isLoading = false;
  errorMessage = '';
  noticeMessage = '';

  liveStatuses = [
    'Live RBAC Guard',
    'Pipeline Synced',
    'AI Co-Pilot Online',
    'Encrypted JWT Session'
  ];
  activeStatusIndex = 0;

  stageTransform = 'perspective(900px) rotateX(0deg) rotateY(0deg)';
  pillTransform = 'translate3d(0px, 0px, 0px)';
  pillReverseTransform = 'translate3d(0px, 0px, 0px)';

  ngOnInit(): void {
    const savedEmail = localStorage.getItem(REMEMBERED_EMAIL_KEY);
    if (savedEmail) {
      this.email = savedEmail;
      this.rememberMe = true;
    }

    this.statusTickerSub = interval(2600).subscribe(() => {
      this.activeStatusIndex = (this.activeStatusIndex + 1) % this.liveStatuses.length;
    });
  }

  ngOnDestroy(): void {
    this.statusTickerSub?.unsubscribe();
  }

  clearMessages(): void {
    if (this.errorMessage || this.noticeMessage) {
      this.errorMessage = '';
      this.noticeMessage = '';
    }
  }

  checkCapsLock(event: KeyboardEvent): void {
    this.capsLockOn = typeof event.getModifierState === 'function' && event.getModifierState('CapsLock');
  }

  onPanelMouseMove(event: MouseEvent): void {
    const target = event.currentTarget as HTMLElement | null;
    if (!target) return;
    const rect = target.getBoundingClientRect();
    const relX = (event.clientX - rect.left) / rect.width - 0.5;
    const relY = (event.clientY - rect.top) / rect.height - 0.5;

    const rotateY = (relX * 10).toFixed(2);
    const rotateX = (-relY * 10).toFixed(2);
    this.stageTransform = `perspective(900px) rotateX(${rotateX}deg) rotateY(${rotateY}deg)`;
    this.pillTransform = `translate3d(${(relX * 18).toFixed(1)}px, ${(relY * 14).toFixed(1)}px, 0)`;
    this.pillReverseTransform = `translate3d(${(-relX * 16).toFixed(1)}px, ${(-relY * 12).toFixed(1)}px, 0)`;
  }

  resetParallax(): void {
    this.stageTransform = 'perspective(900px) rotateX(0deg) rotateY(0deg)';
    this.pillTransform = 'translate3d(0px, 0px, 0px)';
    this.pillReverseTransform = 'translate3d(0px, 0px, 0px)';
  }

  handleLogin(): void {
    this.errorMessage = '';
    this.noticeMessage = '';
    this.isLoading = true;
    const normalizedEmail = this.email.trim();

    this.authService.login({ email: normalizedEmail, password: this.password }).subscribe({
      next: () => {
        this.isLoading = false;
        if (this.rememberMe) {
          localStorage.setItem(REMEMBERED_EMAIL_KEY, normalizedEmail);
        } else {
          localStorage.removeItem(REMEMBERED_EMAIL_KEY);
          localStorage.removeItem('crm_refresh_token');
        }
        this.router.navigate(['/dashboard']);
      },
      error: error => {
        this.isLoading = false;
        this.errorMessage = error?.error?.message || 'Unable to sign in. Check your credentials and try again.';
      }
    });
  }
}
