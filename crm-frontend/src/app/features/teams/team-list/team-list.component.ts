import { Component, OnInit, inject } from '@angular/core';
import { CommonModule } from '@angular/common';
import { UserContextService } from '../../../core/services/user-context.service';
import { TeamService } from '../../../core/services/team.service';
import { Team } from '../../../core/models/user.model';

@Component({
  selector: 'app-team-list',
  standalone: true,
  imports: [CommonModule],
  template: `
    <div class="space-y-6">

      <!-- Header -->
      <div class="flex items-center justify-between">
        <div>
          <h2 class="text-2xl font-bold text-slate-950 tracking-tight">Team Management</h2>
          <p class="text-sm text-slate-600">Configure sales pods, assign Team Leads, and balance pipeline load</p>
        </div>
      </div>

      <!-- Teams Grid Cards -->
      <div class="grid grid-cols-1 md:grid-cols-2 lg:grid-cols-3 gap-6">

        <div *ngFor="let team of teams" class="bg-white border border-slate-200 rounded-2xl p-6 shadow-sm space-y-4">
          <div class="flex items-center justify-between">
            <span [ngClass]="team.isActive === false ? 'bg-rose-50 text-rose-700 border-rose-200' : 'bg-emerald-50 text-emerald-700 border-emerald-200'" class="border text-xs px-2.5 py-0.5 rounded-full font-semibold">{{ team.isActive === false ? 'Inactive' : 'Active' }}</span>
          </div>
          <div>
            <h3 class="text-lg font-bold text-slate-900">{{ team.name }}</h3>
            <p class="text-xs text-slate-600 mt-1">Lead: {{ team.teamLeadName || 'Unassigned' }}</p>
          </div>
          <div class="pt-2 border-t border-slate-200 flex items-center justify-between text-xs text-slate-700">
            <span>Members: <strong class="text-emerald-700 font-semibold">{{ team.activeMemberCount || 0 }}</strong></span>
            <span>{{ team.isActive === false ? 'Inactive' : 'Active' }}</span>
          </div>
        </div>
      </div>

      <div *ngIf="errorMessage" role="alert" class="rounded-xl border border-red-200 bg-red-50 p-4 text-sm text-red-700">{{ errorMessage }}</div>
      <div *ngIf="!errorMessage && teams.length === 0" class="rounded-xl border border-slate-200 p-8 text-center text-sm text-slate-500">No teams are available in your scope.</div>

    </div>
  `
})
export class TeamListComponent implements OnInit {
  userContext = inject(UserContextService);
  teamService = inject(TeamService);
  teams: Team[] = [];
  errorMessage = '';

  get canManage() {
    return this.userContext.isSuperAdmin() || this.userContext.isAdmin();
  }

  ngOnInit() {
    this.teamService.getTeams(0, 100).subscribe({
      next: response => this.teams = response.data.content || [],
      error: () => this.errorMessage = 'Teams could not be loaded.'
    });
  }
}
