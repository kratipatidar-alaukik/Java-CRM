import { Component, OnInit, inject, ChangeDetectionStrategy } from '@angular/core';
import { CommonModule } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { finalize } from 'rxjs';
import { TeamService, TeamRequest } from '../../../core/services/team.service';
import { UserService } from '../../../core/services/user.service';
import { UserContextService } from '../../../core/services/user-context.service';
import { Role, Team, User } from '../../../core/models/user.model';

@Component({
  changeDetection: ChangeDetectionStrategy.Eager,
  selector: 'app-team-list',
  standalone: true,
  imports: [CommonModule, FormsModule],
  template: `
    <div class="space-y-6 max-w-[1400px] mx-auto text-slate-900">

      <!-- Header -->
      <div class="flex flex-wrap items-end justify-between gap-4">
        <div>
          <p class="text-sm font-medium text-blue-700">Administration</p>
          <h2 class="mt-1 text-2xl font-semibold tracking-tight text-slate-950">Team Management</h2>
          <p class="mt-1 text-sm text-slate-500">Configure sales pods, assign Admin/Team Lead ownership, and manage members ({{ totalElements }} teams)</p>
        </div>
        <button
          *ngIf="userContext.isSuperAdmin() || userContext.isAdmin()"
          (click)="openCreateModal()"
          class="bg-blue-700 hover:bg-blue-800 text-white font-semibold text-sm px-4 py-2.5 rounded-xl shadow-sm flex items-center gap-2 transition">
          <span class="material-symbols-outlined text-base">add</span>
          Create New Team
        </button>
      </div>

      <!-- Feedback Banners -->
      <div *ngIf="bannerError" class="p-3.5 rounded-xl bg-rose-50 border border-rose-200 text-rose-700 text-xs flex items-center justify-between">
        <div class="flex items-center gap-2">
          <span class="material-symbols-outlined text-base text-rose-600">error_outline</span>
          <span>{{ bannerError }}</span>
        </div>
        <button (click)="bannerError = ''" class="text-rose-500 hover:text-rose-900 font-semibold">✕</button>
      </div>

      <div *ngIf="bannerSuccess" class="p-3.5 rounded-xl bg-emerald-50 border border-emerald-200 text-emerald-800 text-xs flex items-center justify-between">
        <div class="flex items-center gap-2">
          <span class="material-symbols-outlined text-base text-emerald-600">check_circle</span>
          <span>{{ bannerSuccess }}</span>
        </div>
        <button (click)="bannerSuccess = ''" class="text-emerald-600 hover:text-emerald-950 font-semibold">✕</button>
      </div>

      <!-- Search & Filter Bar -->
      <div class="bg-white border border-slate-200/80 rounded-2xl p-4 shadow-xs flex flex-wrap items-center justify-between gap-4">
        <div class="flex items-center gap-2 w-full sm:w-96">
          <div class="relative flex-1">
            <span class="material-symbols-outlined absolute left-3 top-1/2 -translate-y-1/2 text-slate-400 text-lg">search</span>
            <input
              type="text"
              [(ngModel)]="searchQuery"
              (keyup.enter)="onFilterChange()"
              placeholder="Search team name (Enter)..."
              class="w-full bg-white border border-slate-200 rounded-xl pl-10 pr-3 py-2 text-sm text-slate-800 placeholder-slate-400 focus:outline-none focus:border-blue-500 focus:ring-2 focus:ring-blue-100"
            />
          </div>
          <button (click)="onFilterChange()" class="bg-slate-100 hover:bg-slate-200 border border-slate-200 text-slate-700 font-medium text-xs px-3.5 py-2.5 rounded-xl transition">
            Search
          </button>
        </div>

        <div class="flex items-center gap-3">
          <select
            [(ngModel)]="statusFilter"
            (change)="onFilterChange()"
            class="bg-white border border-slate-200 text-xs text-slate-700 rounded-xl px-3 py-2.5 focus:outline-none cursor-pointer">
            <option value="ALL">All Teams</option>
            <option value="ACTIVE">Active Only</option>
            <option value="INACTIVE">Inactive Only</option>
          </select>

          <button (click)="loadTeams()" class="p-2 bg-white border border-slate-200 rounded-xl text-slate-500 hover:text-blue-700 hover:bg-slate-50 transition" title="Reload from MySQL">
            <span class="material-symbols-outlined text-base" [ngClass]="{'animate-spin': isLoading}">sync</span>
          </button>
        </div>
      </div>

      <!-- Loading & Empty States -->
      <div *ngIf="isLoading" class="bg-white border border-slate-200/80 rounded-2xl p-10 text-center text-sm text-slate-500 shadow-xs">
        <span class="material-symbols-outlined text-2xl text-blue-700 animate-spin mb-2">progress_activity</span>
        <p>Loading teams from backend...</p>
      </div>

      <div *ngIf="!isLoading && teams.length === 0" class="bg-white border border-slate-200/80 rounded-2xl p-12 text-center text-sm text-slate-500 shadow-xs">
        No teams found. Create your first sales team to organize reps.
      </div>

      <!-- Teams Grid Cards -->
      <div *ngIf="!isLoading && teams.length > 0" class="grid grid-cols-1 md:grid-cols-2 lg:grid-cols-3 gap-4">
        <div *ngFor="let team of teams" class="bg-white border border-slate-200/80 hover:border-blue-200 hover:shadow-md rounded-2xl p-5 shadow-xs flex flex-col justify-between space-y-4 transition">
          <div class="space-y-3">
            <div class="flex items-center justify-between">
              <span *ngIf="team.isActive !== false" class="inline-flex items-center gap-1 bg-emerald-50 text-emerald-700 border border-emerald-200 text-[11px] px-2.5 py-0.5 rounded-full font-medium">
                <span class="material-symbols-outlined text-[13px]">check_circle</span>
                Active
              </span>
              <span *ngIf="team.isActive === false" class="inline-flex items-center gap-1 bg-rose-50 text-rose-700 border border-rose-200 text-[11px] px-2.5 py-0.5 rounded-full font-medium">
                <span class="material-symbols-outlined text-[13px]">cancel</span>
                Inactive
              </span>

              <span class="inline-flex items-center gap-1 text-xs text-blue-700 bg-blue-50 border border-blue-200 px-2.5 py-0.5 rounded-full font-medium">
                <span class="material-symbols-outlined text-[13px]">group</span>
                {{ team.activeMemberCount ?? 0 }} Members
              </span>
            </div>

            <div>
              <h3 class="text-base font-bold text-slate-950">{{ team.name }}</h3>
              <p class="text-xs text-slate-500 mt-1 line-clamp-2">{{ team.description || 'No description provided.' }}</p>
            </div>

            <div class="text-xs space-y-1 pt-1 text-slate-500">
              <p>Admin: <span class="text-slate-900 font-medium">{{ team.adminName || 'Unassigned' }}</span></p>
              <p>Team Lead: <span class="text-slate-900 font-medium">{{ team.teamLeadName || 'Unassigned' }}</span></p>
            </div>
          </div>

          <div class="pt-3 border-t border-slate-100 flex items-center justify-between gap-2">
            <button
              *ngIf="canManageMembers(team)"
              (click)="openMembersModal(team)"
              class="text-xs font-semibold text-blue-700 hover:bg-blue-50 border border-blue-200 px-3 py-1.5 rounded-xl transition">
              Manage Members
            </button>

            <button
              *ngIf="userContext.isSuperAdmin() || userContext.isAdmin()"
              (click)="openEditModal(team)"
              class="text-xs font-semibold text-slate-700 hover:bg-slate-100 bg-slate-50 border border-slate-200 px-3 py-1.5 rounded-xl transition">
              Edit Team
            </button>
          </div>
        </div>
      </div>

      <!-- Pagination -->
      <div *ngIf="totalPages > 1" class="flex items-center justify-between text-xs text-slate-600 pt-2">
        <span>Page {{ currentPage + 1 }} of {{ totalPages }}</span>
        <div class="flex items-center gap-2">
          <button (click)="goToPage(currentPage - 1)" [disabled]="currentPage === 0" class="px-3 py-1.5 rounded-lg bg-white border border-slate-200 hover:bg-slate-50 disabled:opacity-40 text-slate-700">Previous</button>
          <button (click)="goToPage(currentPage + 1)" [disabled]="currentPage + 1 >= totalPages" class="px-3 py-1.5 rounded-lg bg-white border border-slate-200 hover:bg-slate-50 disabled:opacity-40 text-slate-700">Next</button>
        </div>
      </div>

      <!-- CREATE / EDIT TEAM MODAL -->
      <div *ngIf="showTeamModal" class="fixed inset-0 z-50 flex items-center justify-center bg-slate-950/45 backdrop-blur-xs p-4">
        <div class="bg-white border border-slate-200 rounded-2xl w-full max-w-md p-6 shadow-2xl text-slate-900">
          <div class="flex items-center justify-between mb-4 pb-3 border-b border-slate-200">
            <h3 class="text-lg font-semibold text-slate-950">{{ isEditMode ? 'Edit Team' : 'Create New Team' }}</h3>
            <button (click)="showTeamModal = false" class="text-slate-400 hover:text-slate-700">✕</button>
          </div>

          <div *ngIf="modalError" class="mb-4 p-3 rounded-xl bg-rose-50 border border-rose-200 text-rose-700 text-xs">
            {{ modalError }}
          </div>

          <form (ngSubmit)="saveTeam()" class="space-y-3.5">
            <div>
              <label class="block text-xs font-medium text-slate-700 mb-1">Team Name *</label>
              <input type="text" [(ngModel)]="teamForm.name" name="name" required class="w-full bg-white border border-slate-300 rounded-xl px-3 py-2 text-xs text-slate-900 focus:outline-none focus:border-blue-600 focus:ring-2 focus:ring-blue-100">
            </div>

            <div>
              <label class="block text-xs font-medium text-slate-700 mb-1">Description</label>
              <textarea [(ngModel)]="teamForm.description" name="description" rows="2" class="w-full bg-white border border-slate-300 rounded-xl px-3 py-2 text-xs text-slate-900 focus:outline-none focus:border-blue-600 focus:ring-2 focus:ring-blue-100"></textarea>
            </div>

            <div *ngIf="userContext.isSuperAdmin()">
              <label class="block text-xs font-medium text-slate-700 mb-1">Assigned Admin (Level 2)</label>
              <select [(ngModel)]="teamForm.adminId" name="adminId" class="w-full bg-white border border-slate-300 rounded-xl px-3 py-2 text-xs text-slate-900 focus:outline-none focus:border-blue-600 cursor-pointer">
                <option [ngValue]="null">None</option>
                <option *ngFor="let a of adminUsers" [ngValue]="a.id">
                  {{ a.fullName || (a.firstName + ' ' + a.lastName) }} ({{ a.role }})
                </option>
              </select>
            </div>

            <div>
              <label class="block text-xs font-medium text-slate-700 mb-1">Assigned Team Lead (Level 3)</label>
              <select [(ngModel)]="teamForm.teamLeadId" name="teamLeadId" class="w-full bg-white border border-slate-300 rounded-xl px-3 py-2 text-xs text-slate-900 focus:outline-none focus:border-blue-600 cursor-pointer">
                <option [ngValue]="null">None</option>
                <option *ngFor="let tl of teamLeadUsers" [ngValue]="tl.id">
                  {{ tl.fullName || (tl.firstName + ' ' + tl.lastName) }}
                </option>
              </select>
              <p *ngIf="teamLeadUsers.length === 0" class="text-[11px] text-amber-700 mt-1">
                No active TEAM_LEAD users found. Create a user with role TEAM_LEAD in Users first, or leave as None.
              </p>
            </div>

            <label class="flex items-center gap-2 cursor-pointer pt-1">
              <input type="checkbox" [(ngModel)]="teamForm.isActive" name="isActive" class="w-4 h-4 rounded border-slate-300 text-blue-600 accent-blue-700 focus:ring-0">
              <span class="text-xs font-medium text-slate-700">Team is Active</span>
            </label>

            <div class="flex items-center justify-end gap-3 pt-3 border-t border-slate-200">
              <button type="button" (click)="showTeamModal = false" class="px-4 py-2 rounded-xl border border-slate-200 text-xs font-semibold text-slate-600 hover:bg-slate-50">Cancel</button>
              <button type="submit" [disabled]="isSaving" class="bg-blue-700 hover:bg-blue-800 disabled:opacity-60 text-white text-xs font-semibold px-4 py-2 rounded-xl transition">
                {{ isSaving ? 'Saving...' : (isEditMode ? 'Update Team' : 'Create Team') }}
              </button>
            </div>
          </form>
        </div>
      </div>

      <!-- MANAGE MEMBERS MODAL -->
      <div *ngIf="showMembersModal && selectedTeam" class="fixed inset-0 z-50 flex items-center justify-center bg-slate-950/45 backdrop-blur-xs p-4">
        <div class="bg-white border border-slate-200 rounded-2xl w-full max-w-lg p-6 shadow-2xl space-y-4 text-slate-900">
          <div class="flex items-center justify-between border-b border-slate-200 pb-3">
            <div>
              <h3 class="text-base font-bold text-slate-950">Team Members — {{ selectedTeam.name }}</h3>
              <p class="text-[11px] text-slate-500">Add or remove users belonging to this team</p>
            </div>
            <button (click)="showMembersModal = false" class="text-slate-400 hover:text-slate-700">✕</button>
          </div>

          <div *ngIf="membersError" class="p-3 rounded-xl bg-rose-50 border border-rose-200 text-rose-700 text-xs">
            {{ membersError }}
          </div>

          <!-- Add Member Control -->
          <div class="flex items-center gap-2">
            <select [(ngModel)]="userIdToAdd" class="flex-1 bg-white border border-slate-300 rounded-xl px-3 py-2 text-xs text-slate-900 focus:outline-none focus:border-blue-600">
              <option [ngValue]="null">Select user to add to team...</option>
              <option *ngFor="let u of availableUsersToAdd" [ngValue]="u.id">
                {{ u.fullName || (u.firstName + ' ' + u.lastName) }} ({{ u.role }})
              </option>
            </select>
            <button (click)="addSelectedMember()" [disabled]="!userIdToAdd || isUpdatingMembers" class="bg-blue-700 hover:bg-blue-800 disabled:opacity-50 text-white text-xs font-semibold px-4 py-2 rounded-xl transition">
              Add
            </button>
          </div>

          <!-- Current Members List -->
          <div class="max-h-64 overflow-y-auto divide-y divide-slate-200 border border-slate-200 rounded-xl bg-slate-50">
            <div *ngIf="teamMembers.length === 0" class="p-4 text-center text-xs text-slate-500">
              No members assigned to this team yet.
            </div>
            <div *ngFor="let m of teamMembers" class="p-3 bg-white flex items-center justify-between text-xs">
              <div>
                <p class="font-semibold text-slate-950">{{ m.fullName || (m.firstName + ' ' + m.lastName) }}</p>
                <p class="text-[11px] text-slate-500">{{ m.email }} · {{ m.role }}</p>
              </div>
              <button (click)="removeTeamMember(m.id)" [disabled]="isUpdatingMembers" class="text-rose-700 hover:bg-rose-50 border border-rose-200 px-2.5 py-1 rounded-lg text-[11px] font-semibold transition">
                Remove
              </button>
            </div>
          </div>
        </div>
      </div>

    </div>
  `
})
export class TeamListComponent implements OnInit {
  teamService = inject(TeamService);
  userService = inject(UserService);
  userContext = inject(UserContextService);

  teams: Team[] = [];
  adminUsers: User[] = [];
  teamLeadUsers: User[] = [];
  allUsers: User[] = [];
  teamMembers: User[] = [];
  availableUsersToAdd: User[] = [];

  searchQuery = '';
  statusFilter = 'ALL';
  currentPage = 0;
  totalPages = 0;
  totalElements = 0;

  isLoading = false;
  isSaving = false;
  isUpdatingMembers = false;

  showTeamModal = false;
  isEditMode = false;
  editingTeamId: number | null = null;

  showMembersModal = false;
  selectedTeam: Team | null = null;
  userIdToAdd: number | null = null;

  bannerError = '';
  bannerSuccess = '';
  modalError = '';
  membersError = '';

  teamForm: TeamRequest = {
    name: '',
    description: '',
    adminId: null,
    teamLeadId: null,
    isActive: true
  };

  ngOnInit() {
    this.loadTeams();
    this.loadUsersForSelects();
  }

  loadTeams() {
    this.isLoading = true;
    this.bannerError = '';

    const activeOnly =
      this.statusFilter === 'ACTIVE' ? true :
      this.statusFilter === 'INACTIVE' ? false : undefined;

    this.teamService.getTeams(this.currentPage, 9, this.searchQuery, activeOnly).subscribe({
      next: (res) => {
        this.isLoading = false;
        if (res?.data) {
          this.teams = res.data.content || [];
          this.totalPages = res.data.totalPages || 0;
          this.totalElements = res.data.totalElements || 0;
        }
      },
      error: (err) => {
        this.isLoading = false;
        this.bannerError = err?.error?.message || 'Failed to load teams from backend.';
      }
    });
  }

  loadUsersForSelects() {
    this.userService.getUsers(0, 100, undefined, undefined, undefined, true).subscribe({
      next: (res) => {
        this.allUsers = res?.data?.content || [];
        this.adminUsers = this.allUsers.filter(u => u.role === Role.ADMIN);
        this.teamLeadUsers = this.allUsers.filter(u => u.role === Role.TEAM_LEAD);
      },
      error: (err) => {
        const msg = err?.error?.message || 'Unable to load users for Admin / Team Lead selection.';
        this.bannerError = this.bannerError || msg;
        if (this.showTeamModal && !this.modalError) {
          this.modalError = msg;
        }
      }
    });
  }

  onFilterChange() {
    this.currentPage = 0;
    this.loadTeams();
  }

  goToPage(page: number) {
    if (page < 0 || page >= this.totalPages) return;
    this.currentPage = page;
    this.loadTeams();
  }

  openCreateModal() {
    this.isEditMode = false;
    this.editingTeamId = null;
    this.modalError = '';
    this.isSaving = false;
    this.teamForm = { name: '', description: '', adminId: null, teamLeadId: null, isActive: true };
    this.showTeamModal = true;
    this.loadUsersForSelects();
  }

  openEditModal(team: Team) {
    this.isEditMode = true;
    this.editingTeamId = team.id;
    this.modalError = '';
    this.isSaving = false;
    this.teamForm = {
      name: team.name,
      description: team.description || '',
      adminId: team.adminId ?? null,
      teamLeadId: team.teamLeadId ?? null,
      isActive: team.isActive !== false
    };
    this.showTeamModal = true;
    this.loadUsersForSelects();
  }

  saveTeam() {
    if (!this.teamForm.name?.trim()) {
      this.modalError = 'Team name is required.';
      return;
    }

    this.modalError = '';
    this.isSaving = true;

    const payload: TeamRequest = {
      name: this.teamForm.name.trim(),
      description: this.teamForm.description?.trim() || undefined,
      adminId: this.teamForm.adminId,
      teamLeadId: this.teamForm.teamLeadId,
      isActive: this.teamForm.isActive
    };

    const req$ = this.isEditMode && this.editingTeamId
      ? this.teamService.updateTeam(this.editingTeamId, payload)
      : this.teamService.createTeam(payload);

    req$.pipe(finalize(() => (this.isSaving = false))).subscribe({
      next: (res) => {
        this.showTeamModal = false;
        this.bannerSuccess = res?.message || 'Team saved successfully.';
        this.loadTeams();
      },
      error: (err) => {
        this.modalError = err?.error?.message || 'Failed to save team. Make sure the backend is running.';
      }
    });
  }

  canManageMembers(team: Team): boolean {
    if (this.userContext.isSuperAdmin() || this.userContext.isAdmin()) return true;
    const me = this.userContext.currentUser();
    return this.userContext.isTeamLead() && !!me && team.teamLeadId === me.id;
  }

  openMembersModal(team: Team) {
    this.selectedTeam = team;
    this.membersError = '';
    this.userIdToAdd = null;
    this.showMembersModal = true;
    this.refreshSelectedTeamMembers();
  }

  refreshSelectedTeamMembers() {
    if (!this.selectedTeam) return;
    const teamId = this.selectedTeam.id;

    this.userService.getUsers(0, 100, undefined, teamId).subscribe({
      next: (res) => {
        this.teamMembers = res?.data?.content || [];
        const memberIds = new Set(this.teamMembers.map(m => m.id));
        const isTeamLead = this.userContext.isTeamLead();
        this.availableUsersToAdd = this.allUsers.filter(
          u => !memberIds.has(u.id) && (isTeamLead ? u.role === Role.EMPLOYEE : (u.role === Role.EMPLOYEE || u.role === Role.TEAM_LEAD))
        );
      }
    });
  }

  addSelectedMember() {
    if (!this.selectedTeam || !this.userIdToAdd) return;
    this.membersError = '';
    this.isUpdatingMembers = true;

    this.teamService.assignMembers(this.selectedTeam.id, [this.userIdToAdd]).subscribe({
      next: () => {
        this.isUpdatingMembers = false;
        this.userIdToAdd = null;
        this.refreshSelectedTeamMembers();
        this.loadTeams();
      },
      error: (err) => {
        this.isUpdatingMembers = false;
        this.membersError = err?.error?.message || 'Failed to add member.';
      }
    });
  }

  removeTeamMember(userId: number) {
    if (!this.selectedTeam) return;
    this.membersError = '';
    this.isUpdatingMembers = true;

    this.teamService.removeMember(this.selectedTeam.id, userId).subscribe({
      next: () => {
        this.isUpdatingMembers = false;
        this.refreshSelectedTeamMembers();
        this.loadTeams();
      },
      error: (err) => {
        this.isUpdatingMembers = false;
        this.membersError = err?.error?.message || 'Failed to remove member.';
      }
    });
  }
}
