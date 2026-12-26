import { Component, OnDestroy, OnInit, ChangeDetectionStrategy } from '@angular/core';
import { CommonModule } from '@angular/common';
import { RouterLink } from '@angular/router';
import { Subscription, interval } from 'rxjs';

@Component({
  changeDetection: ChangeDetectionStrategy.Eager,
  selector: 'app-landing',
  standalone: true,
  imports: [CommonModule, RouterLink],
  styles: [`
    @keyframes fadeSlideUp {
      from {
        opacity: 0;
        transform: translateY(18px);
      }
      to {
        opacity: 1;
        transform: translateY(0);
      }
    }

    @keyframes floatSlow {
      0%, 100% { transform: translateY(0px); }
      50% { transform: translateY(-9px); }
    }

    @keyframes floatIconA {
      0%, 100% { transform: translate(0px, 0px) rotate(0deg); }
      50% { transform: translate(-4px, -10px) rotate(-4deg); }
    }

    @keyframes floatIconB {
      0%, 100% { transform: translate(0px, 0px) rotate(0deg); }
      50% { transform: translate(5px, 9px) rotate(4deg); }
    }

    @keyframes tiltGlow {
      0%, 100% { transform: rotate(-7deg) scale(1); }
      50% { transform: rotate(-4deg) scale(1.03); }
    }

    @keyframes barWave {
      0%, 100% { transform: scaleY(0.84); }
      50% { transform: scaleY(1); }
    }

    @keyframes blobDrift {
      0%, 100% { transform: translate(0px, 0px) scale(1); }
      50% { transform: translate(18px, -14px) scale(1.07); }
    }

    .anim-enter { animation: fadeSlideUp 0.55s cubic-bezier(0.22, 1, 0.36, 1) both; }
    .anim-enter-1 { animation: fadeSlideUp 0.55s cubic-bezier(0.22, 1, 0.36, 1) 0.08s both; }
    .anim-enter-2 { animation: fadeSlideUp 0.55s cubic-bezier(0.22, 1, 0.36, 1) 0.16s both; }
    .anim-enter-3 { animation: fadeSlideUp 0.55s cubic-bezier(0.22, 1, 0.36, 1) 0.24s both; }

    .anim-card-float { animation: floatSlow 5.5s ease-in-out infinite; }
    .anim-icon-a { animation: floatIconA 4.4s ease-in-out infinite; }
    .anim-icon-b { animation: floatIconB 5.0s ease-in-out infinite; }
    .anim-tilt-glow { animation: tiltGlow 6.5s ease-in-out infinite; }
    .anim-blob { animation: blobDrift 10s ease-in-out infinite; }

    .anim-chart-bar {
      transform-origin: bottom;
      animation: barWave 2.4s ease-in-out infinite;
    }

    @media (prefers-reduced-motion: reduce) {
      .anim-enter, .anim-enter-1, .anim-enter-2, .anim-enter-3,
      .anim-card-float, .anim-icon-a, .anim-icon-b, .anim-tilt-glow,
      .anim-blob, .anim-chart-bar {
        animation: none !important;
      }
    }
  `],
  template: `
    <div class="min-h-screen bg-gradient-to-br from-violet-100 via-rose-50/70 to-sky-100 p-3 sm:p-6 lg:p-8">
      <div class="mx-auto max-w-screen-xl overflow-hidden rounded-[1.75rem] bg-white shadow-2xl shadow-violet-950/10 ring-1 ring-slate-200/70">

        <!-- STICKY TOP NAVBAR -->
        <header class="sticky top-0 z-30 border-b border-slate-100/90 bg-white/90 backdrop-blur-md">
          <div class="mx-auto flex h-[74px] max-w-7xl items-center justify-between gap-5 px-5 sm:px-8 lg:px-10">
            <a routerLink="/" class="group flex shrink-0 items-center gap-2.5 font-bold tracking-tight text-slate-950">
              <span class="grid h-9 w-9 place-items-center rounded-xl bg-gradient-to-br from-blue-700 to-indigo-700 text-white shadow-md shadow-blue-900/20 transition-all duration-300 group-hover:scale-110 group-hover:rotate-6">
                <span class="material-symbols-outlined text-xl">hub</span>
              </span>
              <span>CRM Enterprise</span>
            </a>

            <nav aria-label="Main navigation" class="hidden items-center gap-8 text-sm font-medium text-slate-600 md:flex">
              <a href="#home" class="relative py-1 transition hover:text-blue-700 after:absolute after:bottom-0 after:left-0 after:h-0.5 after:w-0 after:bg-blue-700 after:transition-all after:duration-300 hover:after:w-full">
                Home
              </a>
              <a href="#security" class="relative py-1 transition hover:text-blue-700 after:absolute after:bottom-0 after:left-0 after:h-0.5 after:w-0 after:bg-blue-700 after:transition-all after:duration-300 hover:after:w-full">
                Security
              </a>
            </nav>

            <a
              routerLink="/login"
              class="group inline-flex shrink-0 items-center gap-1.5 rounded-xl bg-gradient-to-r from-blue-700 to-indigo-600 px-5 py-2.5 text-sm font-semibold text-white shadow-md shadow-blue-900/15 transition-all duration-300 hover:-translate-y-0.5 hover:from-blue-600 hover:to-indigo-500 hover:shadow-lg hover:shadow-blue-700/25"
            >
              <span>Login</span>
              <span class="material-symbols-outlined text-base transition-transform duration-300 group-hover:translate-x-0.5">arrow_forward</span>
            </a>
          </div>
        </header>

        <main>
          <!-- HERO SECTION -->
          <section id="home" class="relative overflow-hidden bg-white">
            <div class="anim-blob pointer-events-none absolute -right-32 top-12 h-80 w-80 rounded-full bg-violet-200/55 blur-3xl"></div>
            <div class="anim-blob pointer-events-none absolute bottom-0 left-1/3 h-64 w-64 rounded-full bg-sky-100/80 blur-3xl" style="animation-delay: -4s;"></div>

            <div class="relative mx-auto grid min-h-[630px] max-w-7xl items-center gap-10 px-6 py-14 sm:px-10 lg:grid-cols-2 lg:gap-12 lg:px-14 lg:py-16">
              <!-- Left Copy -->
              <div class="max-w-xl">
                <span class="anim-enter inline-flex items-center gap-2 rounded-full border border-violet-200/80 bg-violet-50/70 px-3.5 py-2 text-xs font-semibold text-violet-800 shadow-xs">
                  <span class="relative flex h-2 w-2">
                    <span class="absolute inline-flex h-full w-full animate-ping rounded-full bg-violet-500 opacity-75"></span>
                    <span class="relative inline-flex h-2 w-2 rounded-full bg-violet-600"></span>
                  </span>
                  Unified CRM + AI Co-Pilot Workspace
                </span>

                <h1 class="anim-enter-1 mt-6 text-4xl font-bold leading-tight tracking-tight text-slate-950 sm:text-5xl">
                  Take control of your
                  <span class="bg-gradient-to-r from-blue-700 via-violet-600 to-indigo-600 bg-clip-text text-transparent">
                    business relationships
                  </span>
                </h1>

                <p class="anim-enter-2 mt-5 max-w-lg text-base leading-7 text-slate-600 sm:text-lg sm:leading-8">
                  Bring leads, pipeline deals, billing, support tickets, and team activity together in one role-secured CRM workspace.
                </p>

                <div class="anim-enter-3 mt-8 flex flex-wrap gap-3.5">
                  <a
                    routerLink="/login"
                    class="group inline-flex items-center gap-2 rounded-full bg-gradient-to-r from-violet-600 to-indigo-600 px-7 py-3.5 text-sm font-semibold text-white shadow-lg shadow-violet-600/25 transition-all duration-300 hover:-translate-y-0.5 hover:from-violet-500 hover:to-indigo-500 hover:shadow-xl hover:shadow-violet-600/35"
                  >
                    <span>Get started · Login</span>
                    <span class="material-symbols-outlined text-lg transition-transform duration-300 group-hover:translate-x-1">arrow_forward</span>
                  </a>

                  <a
                    href="#security"
                    class="inline-flex items-center gap-2 rounded-full border border-slate-200 bg-white px-6 py-3.5 text-sm font-semibold text-slate-700 transition-all duration-300 hover:-translate-y-0.5 hover:border-violet-200 hover:bg-violet-50/80 hover:text-violet-800 hover:shadow-sm"
                  >
                    <span>Role-based security</span>
                  </a>
                </div>

                <!-- Interactive Role Avatar Bar -->
                <div class="anim-enter-3 mt-10 flex flex-wrap items-center gap-3.5">
                  <div class="flex -space-x-2">
                    <span title="Super Admin" class="grid h-9 w-9 cursor-default place-items-center rounded-full border-2 border-white bg-blue-100 text-[10px] font-bold text-blue-800 shadow-xs transition-transform duration-200 hover:-translate-y-1 hover:scale-110">SA</span>
                    <span title="Admin" class="grid h-9 w-9 cursor-default place-items-center rounded-full border-2 border-white bg-indigo-100 text-[10px] font-bold text-indigo-800 shadow-xs transition-transform duration-200 hover:-translate-y-1 hover:scale-110">AD</span>
                    <span title="Team Lead" class="grid h-9 w-9 cursor-default place-items-center rounded-full border-2 border-white bg-amber-100 text-[10px] font-bold text-amber-800 shadow-xs transition-transform duration-200 hover:-translate-y-1 hover:scale-110">TL</span>
                    <span title="Employee" class="grid h-9 w-9 cursor-default place-items-center rounded-full border-2 border-white bg-emerald-100 text-[10px] font-bold text-emerald-800 shadow-xs transition-transform duration-200 hover:-translate-y-1 hover:scale-110">EM</span>
                  </div>
                  <p class="text-xs font-medium text-slate-500">4-level hierarchy tailored for every team member</p>
                </div>
              </div>

              <!-- Right Interactive Workspace Preview Card (3D Mouse Parallax + Live Equalizer) -->
              <div
                (mousemove)="onPreviewMouseMove($event)"
                (mouseleave)="resetPreviewParallax()"
                class="relative mx-auto w-full max-w-lg py-6 sm:py-8"
              >
                <div class="anim-tilt-glow pointer-events-none absolute inset-7 rounded-[2.25rem] bg-gradient-to-br from-violet-200 via-fuchsia-100 to-sky-200"></div>

                <!-- Floating Left Pill -->
                <div
                  class="anim-icon-a absolute -left-2 top-14 z-20 grid h-14 w-14 cursor-default place-items-center rounded-2xl border border-white bg-white/95 text-violet-700 shadow-xl shadow-slate-900/12 backdrop-blur-sm transition-all duration-300 hover:scale-110 hover:text-violet-600 sm:-left-4"
                  [style.transform]="pillOffsetA"
                >
                  <span class="material-symbols-outlined text-3xl">groups</span>
                </div>

                <!-- Floating Right Pill -->
                <div
                  class="anim-icon-b absolute -right-2 bottom-10 z-20 grid h-14 w-14 cursor-default place-items-center rounded-2xl border border-white bg-white/95 text-amber-600 shadow-xl shadow-slate-900/12 backdrop-blur-sm transition-all duration-300 hover:scale-110 hover:text-emerald-600 sm:-right-4"
                  [style.transform]="pillOffsetB"
                >
                  <span class="material-symbols-outlined text-3xl">trending_up</span>
                </div>

                <!-- Interactive Preview Card -->
                <div
                  class="anim-card-float relative z-10 rounded-2xl border border-slate-200/90 bg-white/95 p-5 shadow-2xl shadow-violet-950/12 backdrop-blur-md transition-transform duration-200 ease-out sm:p-6"
                  [style.transform]="previewTransform"
                >
                  <div class="flex items-center justify-between border-b border-slate-100 pb-4">
                    <div class="flex items-center gap-2.5">
                      <span class="grid h-9 w-9 place-items-center rounded-xl bg-violet-100 text-violet-700">
                        <span class="material-symbols-outlined">hub</span>
                      </span>
                      <div>
                        <p class="text-xs font-bold text-slate-900">CRM workspace</p>
                        <p class="mt-0.5 text-[10px] text-slate-400">Live team telemetry</p>
                      </div>
                    </div>
                    <span class="relative grid h-8 w-8 place-items-center rounded-full bg-slate-100 text-slate-600 transition hover:bg-violet-50 hover:text-violet-700">
                      <span class="material-symbols-outlined text-lg">notifications</span>
                      <span class="absolute right-1.5 top-1.5 h-2 w-2 rounded-full bg-rose-500 ring-2 ring-white"></span>
                    </span>
                  </div>

                  <div class="mt-5 flex items-center justify-between">
                    <div>
                      <p class="text-[11px] font-medium text-slate-400">Workspace</p>
                      <h2 class="mt-0.5 text-lg font-bold text-slate-900">{{ liveViews[activeViewIndex].heading }}</h2>
                    </div>
                    <span class="inline-flex items-center gap-1.5 rounded-full bg-emerald-50 px-2.5 py-1 text-[10px] font-semibold text-emerald-700">
                      <span class="h-1.5 w-1.5 rounded-full bg-emerald-500 animate-pulse"></span>
                      All systems active
                    </span>
                  </div>

                  <!-- 3 Interactive Mini-KPI Cards -->
                  <div class="mt-4 grid grid-cols-3 gap-2.5">
                    <div class="group cursor-default rounded-xl border border-violet-100 bg-violet-50/90 p-3 transition-all duration-300 hover:-translate-y-1 hover:border-violet-300 hover:shadow-md">
                      <span class="material-symbols-outlined text-lg text-violet-600 transition-transform duration-300 group-hover:scale-110">person_search</span>
                      <p class="mt-2 text-[10px] text-slate-500">Leads</p>
                      <p class="mt-0.5 text-base font-bold text-slate-900 sm:text-lg">Organized</p>
                    </div>
                    <div class="group cursor-default rounded-xl border border-sky-100 bg-sky-50/90 p-3 transition-all duration-300 hover:-translate-y-1 hover:border-sky-300 hover:shadow-md">
                      <span class="material-symbols-outlined text-lg text-blue-600 transition-transform duration-300 group-hover:scale-110">view_kanban</span>
                      <p class="mt-2 text-[10px] text-slate-500">Pipeline</p>
                      <p class="mt-0.5 text-base font-bold text-slate-900 sm:text-lg">In view</p>
                    </div>
                    <div class="group cursor-default rounded-xl border border-emerald-100 bg-emerald-50/90 p-3 transition-all duration-300 hover:-translate-y-1 hover:border-emerald-300 hover:shadow-md">
                      <span class="material-symbols-outlined text-lg text-emerald-600 transition-transform duration-300 group-hover:scale-110">smart_toy</span>
                      <p class="mt-2 text-[10px] text-slate-500">AI Co-Pilot</p>
                      <p class="mt-0.5 text-base font-bold text-slate-900 sm:text-lg">Active</p>
                    </div>
                  </div>

                  <!-- Animated Weekly Activity Chart -->
                  <div class="mt-4 rounded-xl border border-slate-100 bg-slate-50/40 p-4">
                    <div class="flex items-center justify-between">
                      <div>
                        <p class="text-xs font-semibold text-slate-800">{{ liveViews[activeViewIndex].chartTitle }}</p>
                        <p class="mt-0.5 text-[10px] text-slate-400">Real-time activity across your CRM</p>
                      </div>
                      <span class="rounded-full bg-violet-100 px-2 py-0.5 text-[10px] font-semibold text-violet-700">Live</span>
                    </div>

                    <div class="mt-5 flex h-24 items-end gap-2">
                      <div class="anim-chart-bar h-[38%] flex-1 rounded-t-md bg-violet-300 transition-all duration-300 hover:bg-violet-500" style="animation-delay: 0s;"></div>
                      <div class="anim-chart-bar h-[58%] flex-1 rounded-t-md bg-blue-300 transition-all duration-300 hover:bg-blue-500" style="animation-delay: 0.25s;"></div>
                      <div class="anim-chart-bar h-[46%] flex-1 rounded-t-md bg-fuchsia-300 transition-all duration-300 hover:bg-fuchsia-500" style="animation-delay: 0.5s;"></div>
                      <div class="anim-chart-bar h-[78%] flex-1 rounded-t-md bg-violet-500 transition-all duration-300 hover:bg-violet-600" style="animation-delay: 0.75s;"></div>
                      <div class="anim-chart-bar h-[64%] flex-1 rounded-t-md bg-sky-400 transition-all duration-300 hover:bg-sky-600" style="animation-delay: 1s;"></div>
                      <div class="anim-chart-bar h-[92%] flex-1 rounded-t-md bg-violet-700 transition-all duration-300 hover:bg-violet-800" style="animation-delay: 1.25s;"></div>
                      <div class="anim-chart-bar h-[74%] flex-1 rounded-t-md bg-indigo-400 transition-all duration-300 hover:bg-indigo-600" style="animation-delay: 1.5s;"></div>
                    </div>

                    <div class="mt-2 flex justify-between text-[9px] font-medium text-slate-400">
                      <span>Mon</span><span>Tue</span><span>Wed</span><span>Thu</span><span>Fri</span><span>Sat</span><span>Sun</span>
                    </div>
                  </div>
                </div>
              </div>
            </div>
          </section>

          <!-- SECURITY & ACCESS CTA SECTION -->
          <section id="security" class="scroll-mt-24 px-6 py-14 sm:px-10 lg:px-14">
            <div class="mx-auto flex max-w-7xl flex-col gap-6 rounded-3xl bg-gradient-to-r from-[#12345b] via-[#1b467a] to-[#3c2d8f] p-7 text-white shadow-xl shadow-blue-950/15 sm:flex-row sm:items-center sm:justify-between sm:p-10">
              <div class="space-y-3">
                <div class="inline-flex items-center gap-2 rounded-full border border-white/20 bg-white/10 px-3 py-1 text-[11px] font-semibold text-sky-100">
                  <span class="material-symbols-outlined text-sm text-emerald-300">verified_user</span>
                  4-Level Hierarchy Protection
                </div>
                <h2 class="text-xl font-bold sm:text-2xl">The right access for every role</h2>
                <p class="max-w-2xl text-sm leading-6 text-blue-100/85">
                  Authenticated JWT sessions, audit trails, and role-aware permissions keep sensitive leads, deals, billing, and AI analytics restricted to the right people.
                </p>
                <div class="flex flex-wrap gap-2 pt-1">
                  <span class="rounded-lg border border-white/15 bg-white/10 px-2.5 py-1 text-[11px] font-semibold transition hover:bg-white/20">Super Admin</span>
                  <span class="rounded-lg border border-white/15 bg-white/10 px-2.5 py-1 text-[11px] font-semibold transition hover:bg-white/20">Admin</span>
                  <span class="rounded-lg border border-white/15 bg-white/10 px-2.5 py-1 text-[11px] font-semibold transition hover:bg-white/20">Team Lead</span>
                  <span class="rounded-lg border border-white/15 bg-white/10 px-2.5 py-1 text-[11px] font-semibold transition hover:bg-white/20">Employee</span>
                </div>
              </div>

              <a
                routerLink="/login"
                class="group inline-flex w-fit shrink-0 items-center gap-2 rounded-xl bg-white px-6 py-3.5 text-sm font-bold text-slate-900 shadow-lg transition-all duration-300 hover:-translate-y-0.5 hover:bg-blue-50 hover:shadow-xl"
              >
                <span>Sign in now</span>
                <span class="material-symbols-outlined text-lg text-blue-700 transition-transform duration-300 group-hover:translate-x-1">arrow_forward</span>
              </a>
            </div>
          </section>
        </main>

        <!-- FOOTER -->
        <footer class="border-t border-slate-100 bg-slate-50/50 px-6 py-6 sm:px-10 lg:px-14">
          <div class="mx-auto flex max-w-7xl flex-col gap-3 text-xs text-slate-500 sm:flex-row sm:items-center sm:justify-between">
            <span class="font-bold text-slate-800">CRM Enterprise</span>
            <span>One secure workspace for your customer relationships.</span>
            <a routerLink="/login" class="font-semibold text-violet-700 transition hover:text-violet-900 hover:underline">Login to Workspace →</a>
          </div>
        </footer>
      </div>
    </div>
  `
})
export class LandingComponent implements OnInit, OnDestroy {
  private tickerSub?: Subscription;

  liveViews = [
    { heading: 'Overview', chartTitle: 'Customer activity' },
    { heading: 'Pipeline Pulse', chartTitle: 'Deal momentum' },
    { heading: 'AI Telemetry', chartTitle: 'Weekly engagement' }
  ];
  activeViewIndex = 0;

  previewTransform = 'perspective(950px) rotateX(0deg) rotateY(0deg)';
  pillOffsetA = 'translate3d(0px, 0px, 0px)';
  pillOffsetB = 'translate3d(0px, 0px, 0px)';

  ngOnInit(): void {
    this.tickerSub = interval(3000).subscribe(() => {
      this.activeViewIndex = (this.activeViewIndex + 1) % this.liveViews.length;
    });
  }

  ngOnDestroy(): void {
    this.tickerSub?.unsubscribe();
  }

  onPreviewMouseMove(event: MouseEvent): void {
    const target = event.currentTarget as HTMLElement | null;
    if (!target) return;
    const rect = target.getBoundingClientRect();
    const relX = (event.clientX - rect.left) / rect.width - 0.5;
    const relY = (event.clientY - rect.top) / rect.height - 0.5;

    this.previewTransform = `perspective(950px) rotateX(${(-relY * 8).toFixed(2)}deg) rotateY(${(relX * 8).toFixed(2)}deg)`;
    this.pillOffsetA = `translate3d(${(-relX * 14).toFixed(1)}px, ${(-relY * 12).toFixed(1)}px, 0)`;
    this.pillOffsetB = `translate3d(${(relX * 14).toFixed(1)}px, ${(relY * 12).toFixed(1)}px, 0)`;
  }

  resetPreviewParallax(): void {
    this.previewTransform = 'perspective(950px) rotateX(0deg) rotateY(0deg)';
    this.pillOffsetA = 'translate3d(0px, 0px, 0px)';
    this.pillOffsetB = 'translate3d(0px, 0px, 0px)';
  }
}
