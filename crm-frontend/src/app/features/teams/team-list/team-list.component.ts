import { Component, inject } from '@angular/core';
import { CommonModule } from '@angular/common';
import { UserContextService } from '../../../core/services/user-context.service';

@Component({
  selector: 'app-team-list',
  standalone: true,
  imports: [CommonModule],
  template: `
    <div class="space-y-6">

      <!-- Header -->
      <div class="flex items-center justify-between">
        <div>
          <h2 class="text-2xl font-bold text-white tracking-tight">Team Management</h2>
          <p class="text-sm text-slate-400">Configure sales pods, assign Team Leads, and balance pipeline load</p>
        </div>
        <button class="bg-blue-600 hover:bg-blue-500 text-white font-semibold text-sm px-4 py-2.5 rounded-xl shadow-lg shadow-blue-500/20 flex items-center gap-2 transition">
          <span class="material-symbols-outlined text-lg">add</span>
          Create New Team
        </button>
      </div>

      <!-- Teams Grid Cards -->
      <div class="grid grid-cols-1 md:grid-cols-2 lg:grid-cols-3 gap-6">

        <div class="bg-[#111c38] border border-[#1d2d57] rounded-2xl p-6 shadow-lg space-y-4">
          <div class="flex items-center justify-between">
            <span class="bg-emerald-500/10 text-emerald-400 border border-emerald-500/30 text-xs px-2.5 py-0.5 rounded-full font-semibold">Active</span>
            <span class="text-xs text-slate-400">6 Members</span>
          </div>
          <div>
            <h3 class="text-lg font-bold text-white">Enterprise East</h3>
            <p class="text-xs text-slate-400 mt-1">Lead: Sarah Chen</p>
          </div>
          <div class="pt-2 border-t border-[#1d2d57] flex items-center justify-between text-xs text-slate-300">
            <span>Pipeline: <strong class="text-emerald-400 font-semibold">$750k</strong></span>
            <span>28 Open Deals</span>
          </div>
        </div>

        <div class="bg-[#111c38] border border-[#1d2d57] rounded-2xl p-6 shadow-lg space-y-4">
          <div class="flex items-center justify-between">
            <span class="bg-amber-500/10 text-amber-400 border border-amber-500/30 text-xs px-2.5 py-0.5 rounded-full font-semibold">High Load</span>
            <span class="text-xs text-slate-400">5 Members</span>
          </div>
          <div>
            <h3 class="text-lg font-bold text-white">Mid-Market West</h3>
            <p class="text-xs text-slate-400 mt-1">Lead: Mike Ross</p>
          </div>
          <div class="pt-2 border-t border-[#1d2d57] flex items-center justify-between text-xs text-slate-300">
            <span>Pipeline: <strong class="text-emerald-400 font-semibold">$520k</strong></span>
            <span>35 Open Deals</span>
          </div>
        </div>

        <div class="bg-[#111c38] border border-[#1d2d57] rounded-2xl p-6 shadow-lg space-y-4">
          <div class="flex items-center justify-between">
            <span class="bg-emerald-500/10 text-emerald-400 border border-emerald-500/30 text-xs px-2.5 py-0.5 rounded-full font-semibold">Active</span>
            <span class="text-xs text-slate-400">4 Members</span>
          </div>
          <div>
            <h3 class="text-lg font-bold text-white">Strategic Accounts</h3>
            <p class="text-xs text-slate-400 mt-1">Lead: Anita Desai</p>
          </div>
          <div class="pt-2 border-t border-[#1d2d57] flex items-center justify-between text-xs text-slate-300">
            <span>Pipeline: <strong class="text-emerald-400 font-semibold">$980k</strong></span>
            <span>15 Open Deals</span>
          </div>
        </div>

      </div>

    </div>
  `
})
export class TeamListComponent {
  userContext = inject(UserContextService);
}
