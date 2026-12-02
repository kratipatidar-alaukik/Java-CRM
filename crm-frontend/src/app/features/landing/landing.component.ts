import { Component } from '@angular/core';
import { CommonModule } from '@angular/common';
import { RouterLink } from '@angular/router';

@Component({
  selector: 'app-landing',
  standalone: true,
  imports: [CommonModule, RouterLink],
  template: `
    <div class="flex min-h-screen flex-col bg-white text-slate-950">
      <header class="sticky top-0 z-40 border-b border-slate-200 bg-white/95 backdrop-blur">
        <div class="mx-auto flex w-full max-w-screen-2xl items-center justify-between px-6 py-4 lg:px-12">
          <a routerLink="/" class="flex items-center gap-3 font-bold text-slate-950"><span class="grid h-10 w-10 place-items-center rounded-lg bg-blue-700 text-white"><span class="material-symbols-outlined">hub</span></span><span>CRM Enterprise</span></a>
          <nav class="hidden items-center gap-8 text-sm font-semibold text-slate-600 md:flex"><a href="#features">Platform</a><a href="#security">Security</a></nav>
          <a routerLink="/login" class="rounded-lg bg-blue-700 px-5 py-2.5 text-sm font-semibold text-white">Login</a>
        </div>
      </header>
      <main class="flex flex-1 flex-col">
        <section class="flex flex-1 items-center border-b border-slate-200 bg-slate-50 lg:min-h-[44svh]">
          <div class="mx-auto grid w-full max-w-screen-2xl items-center gap-10 px-6 py-14 sm:gap-12 lg:grid-cols-2 lg:px-12 lg:py-16">
            <div>
            <p class="mb-5 text-sm font-bold uppercase tracking-widest text-blue-700">Enterprise CRM platform</p>
            <h1 class="max-w-2xl text-4xl font-bold leading-tight sm:text-5xl lg:text-6xl">Manage users and teams with confidence.</h1>
            <p class="mt-6 max-w-xl text-lg leading-8 text-slate-600">A secure CRM workspace for controlled authentication, organizational hierarchy, team management, and account administration.</p>
            <div class="mt-8 flex flex-wrap gap-3"><a routerLink="/login" class="rounded-lg bg-blue-700 px-6 py-3 font-semibold text-white">Access CRM</a><a href="#features" class="rounded-lg border border-slate-300 px-6 py-3 font-semibold text-slate-700">Explore features</a></div>
            </div>
            <div class="rounded-2xl border border-slate-200 bg-white p-6 shadow-lg shadow-slate-200/60 lg:p-8">
              <div class="mb-6 flex items-center justify-between"><div><p class="text-sm font-semibold text-slate-500">Organization workspace</p><p class="mt-1 text-xl font-bold">Module 1 Overview</p></div><span class="rounded-full bg-emerald-50 px-3 py-1 text-xs font-bold text-emerald-700">Secure access</span></div>
              <div class="grid grid-cols-2 gap-4">
                <div class="rounded-xl border border-slate-200 p-4"><span class="material-symbols-outlined text-blue-700">admin_panel_settings</span><p class="mt-3 font-bold">Role-based access</p></div>
                <div class="rounded-xl border border-slate-200 p-4"><span class="material-symbols-outlined text-blue-700">groups</span><p class="mt-3 font-bold">Team management</p></div>
                <div class="rounded-xl border border-slate-200 p-4"><span class="material-symbols-outlined text-blue-700">account_tree</span><p class="mt-3 font-bold">Organization hierarchy</p></div>
                <div class="rounded-xl border border-slate-200 p-4"><span class="material-symbols-outlined text-blue-700">verified_user</span><p class="mt-3 font-bold">Secure authentication</p></div>
              </div>
            </div>
          </div>
        </section>
        <section id="features" class="w-full border-b border-slate-200 bg-white py-10 sm:py-12">
          <div class="mx-auto w-full max-w-screen-2xl px-6 lg:px-12"><h2 class="text-2xl font-bold sm:text-3xl">Built for accountable CRM administration</h2>
            <div class="mt-7 grid gap-4 sm:grid-cols-2 lg:grid-cols-3 xl:grid-cols-5">
              @for (feature of features; track feature.title) {
                <article class="rounded-xl border border-slate-200 bg-white p-5 shadow-sm"><span class="material-symbols-outlined text-blue-700">{{ feature.icon }}</span><h3 class="mt-3 font-bold">{{ feature.title }}</h3><p class="mt-2 text-sm leading-6 text-slate-600">{{ feature.description }}</p></article>
              }
            </div>
          </div>
        </section>
        <section id="security" class="w-full bg-slate-50 px-6 py-8 sm:py-10">
          <div class="mx-auto w-full max-w-screen-2xl rounded-2xl border border-blue-100 bg-blue-50 px-6 py-8 text-slate-900 sm:px-8 lg:px-10">
            <p class="text-sm font-bold text-blue-700">Security by design</p><h2 class="mt-2 text-2xl font-bold sm:text-3xl">Authorized access at every level</h2><p class="mt-3 max-w-3xl text-slate-600">The platform uses authenticated sessions and permission-aware navigation. The Spring Boot API remains the final authority for every data operation.</p>
          </div>
        </section>
      </main>
    </div>
  `
})
export class LandingComponent {
  readonly features = [
    { icon: 'admin_panel_settings', title: 'Role-Based Access Control', description: 'Navigation and operations follow the authenticated user role and backend permissions.' },
    { icon: 'groups', title: 'User and Team Management', description: 'Manage organization users, reporting relationships, and team membership.' },
    { icon: 'account_tree', title: 'Organizational Hierarchy', description: 'Reflect the CRM organization structure with scoped access to records.' },
    { icon: 'lock', title: 'Secure Authentication', description: 'Authenticate through the Spring Boot API with access and refresh token support.' },
    { icon: 'history', title: 'Activity and Audit Tracking', description: 'Review login and audit information where your permissions allow.' }
  ];
}