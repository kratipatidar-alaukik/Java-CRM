import { Component } from '@angular/core';
import { CommonModule } from '@angular/common';
import { RouterLink } from '@angular/router';

@Component({
  selector: 'app-landing',
  standalone: true,
  imports: [CommonModule, RouterLink],
  template: `
    <div class="min-h-screen bg-gradient-to-br from-violet-100 via-rose-50 to-sky-100 p-3 sm:p-6 lg:p-8">
      <div class="mx-auto max-w-screen-xl overflow-hidden rounded-[1.75rem] bg-white shadow-xl shadow-violet-950/10">
        <header class="border-b border-slate-100 bg-white">
          <div class="mx-auto flex h-[72px] max-w-7xl items-center justify-between gap-5 px-5 sm:px-8 lg:px-10">
            <a routerLink="/" class="flex shrink-0 items-center gap-2.5 font-bold tracking-tight text-slate-950">
              <span class="grid h-9 w-9 place-items-center rounded-xl bg-blue-700 text-white">
                <span class="material-symbols-outlined text-xl">hub</span>
              </span>
              <span>CRM Enterprise</span>
            </a>
            <nav aria-label="Main navigation" class="hidden items-center gap-7 text-sm font-medium text-slate-500 md:flex">
              <a href="#home" class="transition hover:text-blue-700">Home</a>
              <a href="#features" class="transition hover:text-blue-700">Features</a>
              <a href="#security" class="transition hover:text-blue-700">Security</a>
            </nav>
            <a routerLink="/login" class="shrink-0 rounded-lg bg-blue-700 px-5 py-2.5 text-sm font-semibold text-white transition hover:bg-blue-800">
              Login
            </a>
          </div>
        </header>

        <main>
          <section id="home" class="relative overflow-hidden bg-white">
            <div class="pointer-events-none absolute -right-32 top-12 h-80 w-80 rounded-full bg-violet-100/70 blur-3xl"></div>
            <div class="pointer-events-none absolute bottom-0 left-1/3 h-56 w-56 rounded-full bg-blue-50 blur-3xl"></div>
            <div class="relative mx-auto grid min-h-[620px] max-w-7xl items-center gap-8 px-6 py-14 sm:px-10 lg:grid-cols-2 lg:gap-10 lg:px-14 lg:py-16">
              <div class="max-w-xl">
                <span class="inline-flex items-center gap-2 rounded-full border border-slate-200 bg-white px-3.5 py-2 text-xs font-medium text-slate-600 shadow-sm">
                  <span class="h-2 w-2 rounded-full bg-violet-500"></span>
                  A clearer way to manage customer work
                </span>
                <h1 class="mt-6 text-4xl font-bold leading-tight tracking-tight text-slate-950 sm:text-5xl">
                  Take control of your business relationships
                </h1>
                <p class="mt-5 max-w-lg text-base leading-7 text-slate-600 sm:text-lg sm:leading-8">
                  Bring leads, deals, and team activity together in one secure CRM workspace.
                </p>
                <div class="mt-8 flex flex-wrap gap-3">
                  <a routerLink="/login" class="inline-flex items-center gap-2 rounded-full bg-violet-600 px-6 py-3 text-sm font-semibold text-white shadow-md shadow-violet-600/20 transition hover:-translate-y-0.5 hover:bg-violet-700">
                    Login
                    <span class="material-symbols-outlined text-lg">arrow_forward</span>
                  </a>
                  <a href="#features" class="rounded-full border border-slate-200 bg-white px-6 py-3 text-sm font-semibold text-slate-700 transition hover:border-violet-200 hover:bg-violet-50">
                    Learn more
                  </a>
                </div>
                <div class="mt-9 flex items-center gap-3">
                  <div class="flex -space-x-2">
                    <span class="grid h-8 w-8 place-items-center rounded-full border-2 border-white bg-blue-100 text-[10px] font-bold text-blue-800">SA</span>
                    <span class="grid h-8 w-8 place-items-center rounded-full border-2 border-white bg-amber-100 text-[10px] font-bold text-amber-800">TL</span>
                    <span class="grid h-8 w-8 place-items-center rounded-full border-2 border-white bg-emerald-100 text-[10px] font-bold text-emerald-800">TE</span>
                    <span class="grid h-8 w-8 place-items-center rounded-full border-2 border-white bg-violet-600 text-white"><span class="material-symbols-outlined text-base">add</span></span>
                  </div>
                  <p class="text-xs font-medium text-slate-500">A shared workspace for every role</p>
                </div>
              </div>

              <div class="relative mx-auto w-full max-w-lg py-5 sm:py-8">
                <div class="absolute inset-8 rotate-[-7deg] rounded-[2rem] bg-gradient-to-br from-violet-200 via-fuchsia-100 to-sky-200"></div>
                <div class="absolute -left-1 top-16 z-20 grid h-14 w-14 place-items-center rounded-2xl border border-white bg-white text-violet-700 shadow-lg shadow-slate-900/10 sm:-left-3">
                  <span class="material-symbols-outlined text-3xl">groups</span>
                </div>
                <div class="absolute -right-1 bottom-12 z-20 grid h-14 w-14 place-items-center rounded-2xl border border-white bg-white text-amber-600 shadow-lg shadow-slate-900/10 sm:-right-3">
                  <span class="material-symbols-outlined text-3xl">trending_up</span>
                </div>

                <div class="relative z-10 rounded-2xl border border-slate-200/80 bg-white p-4 shadow-2xl shadow-violet-950/10 sm:p-6">
                  <div class="flex items-center justify-between border-b border-slate-100 pb-4">
                    <div class="flex items-center gap-2.5">
                      <span class="grid h-9 w-9 place-items-center rounded-xl bg-violet-100 text-violet-700"><span class="material-symbols-outlined">hub</span></span>
                      <div><p class="text-xs font-bold text-slate-900">CRM workspace</p><p class="mt-0.5 text-[10px] text-slate-400">Team overview</p></div>
                    </div>
                    <span class="grid h-8 w-8 place-items-center rounded-full bg-slate-100 text-slate-500"><span class="material-symbols-outlined text-lg">notifications</span></span>
                  </div>

                  <div class="mt-5 flex items-center justify-between">
                    <div><p class="text-[11px] text-slate-400">Workspace</p><h2 class="mt-1 text-lg font-bold text-slate-900">Overview</h2></div>
                    <span class="rounded-full bg-emerald-50 px-2.5 py-1 text-[10px] font-semibold text-emerald-700">All systems active</span>
                  </div>

                  <div class="mt-4 grid grid-cols-3 gap-2.5">
                    <div class="rounded-xl border border-violet-100 bg-violet-50 p-3">
                      <span class="material-symbols-outlined text-lg text-violet-600">person_search</span>
                      <p class="mt-2 text-[10px] text-slate-500">Leads</p><p class="mt-0.5 text-lg font-bold text-slate-900">Organized</p>
                    </div>
                    <div class="rounded-xl border border-sky-100 bg-sky-50 p-3">
                      <span class="material-symbols-outlined text-lg text-blue-600">view_kanban</span>
                      <p class="mt-2 text-[10px] text-slate-500">Pipeline</p><p class="mt-0.5 text-lg font-bold text-slate-900">In view</p>
                    </div>
                    <div class="rounded-xl border border-emerald-100 bg-emerald-50 p-3">
                      <span class="material-symbols-outlined text-lg text-emerald-600">groups</span>
                      <p class="mt-2 text-[10px] text-slate-500">Team</p><p class="mt-0.5 text-lg font-bold text-slate-900">Aligned</p>
                    </div>
                  </div>

                  <div class="mt-4 rounded-xl border border-slate-100 p-4">
                    <div class="flex items-center justify-between">
                      <div><p class="text-xs font-semibold text-slate-800">Customer activity</p><p class="mt-1 text-[10px] text-slate-400">A quick view of your workflow</p></div>
                      <span class="material-symbols-outlined text-lg text-slate-400">more_horiz</span>
                    </div>
                    <div class="mt-5 flex h-24 items-end gap-2">
                    <div class="h-[35%] flex-1 rounded-t bg-violet-200"></div>
                    <div class="h-[56%] flex-1 rounded-t bg-blue-300"></div>
                    <div class="h-[44%] flex-1 rounded-t bg-fuchsia-200"></div>
                    <div class="h-[74%] flex-1 rounded-t bg-violet-400"></div>
                    <div class="h-[62%] flex-1 rounded-t bg-sky-300"></div>
                    <div class="h-[90%] flex-1 rounded-t bg-violet-600"></div>
                    <div class="h-[71%] flex-1 rounded-t bg-rose-300"></div>
                    </div>
                    <div class="mt-2 flex justify-between text-[9px] text-slate-400"><span>Mon</span><span>Tue</span><span>Wed</span><span>Thu</span><span>Fri</span><span>Sat</span><span>Sun</span></div>
                  </div>
                  <p class="mt-3 text-center text-[9px] text-slate-400">Illustrative CRM workspace</p>
                </div>
              </div>
            </div>
          </section>

          <section id="features" class="scroll-mt-24 border-t border-slate-100 bg-slate-50/70 px-6 py-14 sm:px-10 lg:px-14">
            <div class="mx-auto max-w-7xl">
              <div class="mx-auto max-w-2xl text-center">
                <p class="text-xs font-bold uppercase tracking-[0.18em] text-violet-700">Designed for your workflow</p>
                <h2 class="mt-3 text-2xl font-bold tracking-tight text-slate-950 sm:text-3xl">Customer work, made simpler</h2>
                <p class="mt-3 text-sm leading-6 text-slate-600">Keep your team focused with the essentials in one place.</p>
              </div>
              <div class="mt-8 grid gap-4 sm:grid-cols-2 lg:grid-cols-4">
                @for (feature of features; track feature.title) {
                  <article class="rounded-2xl border border-slate-200 bg-white p-5">
                    <span class="grid h-10 w-10 place-items-center rounded-xl bg-violet-50 text-violet-700"><span class="material-symbols-outlined">{{ feature.icon }}</span></span>
                    <h3 class="mt-4 text-sm font-semibold text-slate-950">{{ feature.title }}</h3>
                    <p class="mt-2 text-xs leading-5 text-slate-600">{{ feature.description }}</p>
                  </article>
                }
              </div>
            </div>
          </section>

          <section id="security" class="scroll-mt-24 px-6 py-12 sm:px-10 lg:px-14">
            <div class="mx-auto flex max-w-7xl flex-col gap-4 rounded-2xl border border-violet-100 bg-violet-50/70 p-6 sm:flex-row sm:items-center sm:justify-between sm:p-8">
              <div>
                <h2 class="font-bold text-slate-950">The right access for every role</h2>
                <p class="mt-2 max-w-2xl text-sm leading-6 text-slate-600">Authenticated sessions and role-aware permissions help keep your organization’s information in the right hands.</p>
              </div>
              <a routerLink="/login" class="inline-flex w-fit shrink-0 items-center gap-2 rounded-lg bg-violet-600 px-4 py-2.5 text-sm font-semibold text-white transition hover:bg-violet-700">
                Login <span class="material-symbols-outlined text-lg">arrow_forward</span>
              </a>
            </div>
          </section>
        </main>

        <footer class="border-t border-slate-100 px-6 py-5 sm:px-10 lg:px-14">
          <div class="mx-auto flex max-w-7xl flex-col gap-3 text-xs text-slate-500 sm:flex-row sm:items-center sm:justify-between">
            <span class="font-semibold text-slate-700">CRM Enterprise</span>
            <span>One secure workspace for your customer relationships.</span>
            <a routerLink="/login" class="font-semibold text-violet-700 hover:text-violet-900">Login</a>
          </div>
        </footer>
      </div>
    </div>
  `
})
export class LandingComponent {
  readonly features = [
    { icon: 'person_search', title: 'Lead management', description: 'Capture prospect details and keep follow-ups organized.' },
    { icon: 'view_kanban', title: 'Deal pipeline', description: 'Track opportunities and next steps across your sales process.' },
    { icon: 'groups', title: 'Team collaboration', description: 'Keep ownership and customer activity visible to your team.' },
    { icon: 'admin_panel_settings', title: 'Role-based access', description: 'Give each person access appropriate to their role.' }
  ];
}
