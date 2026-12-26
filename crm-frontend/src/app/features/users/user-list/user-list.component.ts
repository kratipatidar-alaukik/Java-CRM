import { Component, OnInit, inject, ChangeDetectionStrategy } from '@angular/core';
import { CommonModule } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { UserService } from '../../../core/services/user.service';
import { TeamService } from '../../../core/services/team.service';
import { UserContextService } from '../../../core/services/user-context.service';
import { User, Team, Role, RoleType, CreateUserRequest, UpdateUserRequest } from '../../../core/models/user.model';

@Component({
  changeDetection: ChangeDetectionStrategy.Eager,
  selector: 'app-user-list',
  standalone: true,
  imports: [CommonModule, FormsModule],
  template: `
    <div class="space-y-6 max-w-[1400px] mx-auto text-slate-900">

      <!-- Header -->
      <div class="flex flex-wrap items-end justify-between gap-4">
        <div>
          <p class="text-sm font-medium text-blue-700">Administration</p>
          <h2 class="mt-1 text-2xl font-semibold tracking-tight text-slate-950">User Management</h2>
          <p class="mt-1 text-sm text-slate-500">Manage accounts across the 4-tier hierarchy ({{ totalElements }} total users)</p>
        </div>
        <button
          (click)="openCreateModal()"
          class="bg-blue-700 hover:bg-blue-800 text-white font-semibold text-sm px-4 py-2.5 rounded-xl shadow-sm flex items-center gap-2 transition">
          <span class="material-symbols-outlined text-base">person_add</span>
          Add New User
        </button>
      </div>

      <!-- Global Feedback Banners -->
      <div *ngIf="bannerError" class="p-3.5 rounded-xl bg-rose-50 border border-rose-200 text-rose-700 text-xs flex items-center justify-between gap-3">
        <div class="flex items-center gap-2">
          <span class="material-symbols-outlined text-base text-rose-600">error_outline</span>
          <span>{{ bannerError }}</span>
        </div>
        <button (click)="bannerError = ''" class="text-rose-500 hover:text-rose-900 font-semibold">✕</button>
      </div>

      <div *ngIf="bannerSuccess" class="p-3.5 rounded-xl bg-emerald-50 border border-emerald-200 text-emerald-800 text-xs flex items-center justify-between gap-3">
        <div class="flex items-center gap-2">
          <span class="material-symbols-outlined text-base text-emerald-600">check_circle</span>
          <span>{{ bannerSuccess }}</span>
        </div>
        <button (click)="bannerSuccess = ''" class="text-emerald-600 hover:text-emerald-950 font-semibold">✕</button>
      </div>

      <!-- Filters & Search -->
      <div class="bg-white border border-slate-200/80 rounded-2xl p-4 shadow-xs flex flex-wrap items-center justify-between gap-4">
        <div class="flex items-center gap-2 w-full sm:w-96">
          <div class="relative flex-1">
            <span class="material-symbols-outlined absolute left-3 top-1/2 -translate-y-1/2 text-slate-400 text-lg">search</span>
            <input
              type="text"
              [(ngModel)]="searchQuery"
              (keyup.enter)="onFilterChange()"
              placeholder="Search name or email (Enter)..."
              class="w-full bg-white border border-slate-200 rounded-xl pl-10 pr-3 py-2 text-sm text-slate-800 placeholder-slate-400 focus:outline-none focus:border-blue-500 focus:ring-2 focus:ring-blue-100"
            />
          </div>
          <button (click)="onFilterChange()" class="bg-slate-100 hover:bg-slate-200 border border-slate-200 text-slate-700 font-medium text-xs px-3.5 py-2.5 rounded-xl transition">
            Search
          </button>
        </div>

        <div class="flex flex-wrap items-center gap-3">
          <select
            *ngIf="!userContext.isTeamLead()"
            [(ngModel)]="selectedRoleFilter"
            (change)="onFilterChange()"
            class="bg-white border border-slate-200 text-xs text-slate-700 rounded-xl px-3 py-2.5 focus:outline-none cursor-pointer">
            <option value="ALL">All Roles</option>
            <option *ngIf="userContext.isSuperAdmin()" value="SUPER_ADMIN">SUPER_ADMIN</option>
            <option *ngIf="userContext.isSuperAdmin()" value="ADMIN">ADMIN</option>
            <option value="TEAM_LEAD">TEAM_LEAD</option>
            <option value="EMPLOYEE">EMPLOYEE</option>
          </select>

          <select
            [(ngModel)]="selectedStatusFilter"
            (change)="onFilterChange()"
            class="bg-white border border-slate-200 text-xs text-slate-700 rounded-xl px-3 py-2.5 focus:outline-none cursor-pointer">
            <option value="ALL">All Statuses</option>
            <option value="ACTIVE">Active Only</option>
            <option value="INACTIVE">Inactive Only</option>
          </select>

          <button (click)="loadUsers()" class="p-2 bg-white border border-slate-200 rounded-xl text-slate-500 hover:text-blue-700 hover:bg-slate-50 transition" title="Reload from MySQL">
            <span class="material-symbols-outlined text-base" [ngClass]="{'animate-spin': isLoading}">sync</span>
          </button>
        </div>
      </div>

      <!-- Users Table -->
      <div class="bg-white border border-slate-200/80 rounded-2xl overflow-hidden shadow-xs">
        <div *ngIf="isLoading" class="p-10 text-center text-sm text-slate-500">
          <span class="material-symbols-outlined text-2xl text-blue-700 animate-spin mb-2">progress_activity</span>
          <p>Loading users from backend...</p>
        </div>

        <div *ngIf="!isLoading && users.length === 0" class="p-12 text-center text-sm text-slate-500">
          No users found matching your filters.
        </div>

        <div *ngIf="!isLoading && users.length > 0" class="overflow-x-auto">
          <table class="w-full text-left text-xs text-slate-700">
            <thead class="text-[11px] font-semibold text-slate-500 uppercase bg-slate-50 border-b border-slate-200">
              <tr>
                <th class="py-3.5 px-5">User</th>
                <th class="py-3.5 px-5">Role</th>
                <th class="py-3.5 px-5">Manager</th>
                <th class="py-3.5 px-5">Team</th>
                <th class="py-3.5 px-5">Status</th>
                <th class="py-3.5 px-5 text-right">Actions</th>
              </tr>
            </thead>
            <tbody class="divide-y divide-slate-100">
              <tr *ngFor="let user of users" class="hover:bg-slate-50/80 transition">
                <td class="py-3.5 px-5">
                  <div class="flex items-center gap-3">
                    <div class="w-9 h-9 rounded-full bg-blue-50 border border-blue-200 text-blue-700 font-bold text-xs flex items-center justify-center shrink-0">
                      {{ user.firstName?.charAt(0) || 'U' }}
                    </div>
                    <div>
                      <p class="font-semibold text-slate-950">{{ user.fullName || (user.firstName + ' ' + user.lastName) }}</p>
                      <p class="text-[11px] text-slate-500">{{ user.email }} <span *ngIf="user.phone">· {{ user.phone }}</span></p>
                    </div>
                  </div>
                </td>
                <td class="py-3.5 px-5">
                  <span [ngClass]="getRoleBadgeClass(user.role)" class="border text-[10px] px-2.5 py-0.5 rounded-full font-semibold">
                    {{ user.role }}
                  </span>
                </td>
                <td class="py-3.5 px-5 text-slate-600">
                  {{ user.managerName || '—' }}
                </td>
                <td class="py-3.5 px-5 text-slate-700">
                  {{ user.teamName || 'Unassigned' }}
                </td>
                <td class="py-3.5 px-5">
                  <span *ngIf="user.isActive !== false" class="inline-flex items-center gap-1 bg-emerald-50 text-emerald-700 border border-emerald-200 text-[11px] px-2.5 py-0.5 rounded-full font-medium">
                    <span class="material-symbols-outlined text-[13px]">check_circle</span>
                    Active
                  </span>
                  <span *ngIf="user.isActive === false" class="inline-flex items-center gap-1 bg-rose-50 text-rose-700 border border-rose-200 text-[11px] px-2.5 py-0.5 rounded-full font-medium">
                    <span class="material-symbols-outlined text-[13px]">cancel</span>
                    Inactive
                  </span>
                </td>
                <td class="py-3.5 px-5 text-right">
                  <div class="inline-flex items-center gap-2" *ngIf="canManageRow(user)">
                    <button (click)="openEditModal(user)" class="text-blue-700 hover:bg-blue-50 border border-blue-200 px-2.5 py-1 rounded-lg text-[11px] font-semibold transition">
                      Edit
                    </button>
                    <button
                      (click)="toggleStatus(user)"
                      [ngClass]="user.isActive !== false ? 'text-rose-700 hover:bg-rose-50 border-rose-200' : 'text-emerald-700 hover:bg-emerald-50 border-emerald-200'"
                      class="border px-2.5 py-1 rounded-lg text-[11px] font-semibold transition">
                      {{ user.isActive !== false ? 'Deactivate' : 'Activate' }}
                    </button>
                  </div>
                  <span *ngIf="!canManageRow(user)" class="text-[11px] text-slate-400">—</span>
                </td>
              </tr>
            </tbody>
          </table>
        </div>

        <!-- Pagination Bar -->
        <div *ngIf="totalPages > 1" class="px-5 py-3 bg-slate-50 border-t border-slate-200 flex items-center justify-between text-xs text-slate-600">
          <span>Page {{ currentPage + 1 }} of {{ totalPages }} ({{ totalElements }} users)</span>
          <div class="flex items-center gap-2">
            <button (click)="goToPage(currentPage - 1)" [disabled]="currentPage === 0" class="px-3 py-1.5 rounded-lg bg-white border border-slate-200 hover:bg-slate-100 disabled:opacity-40 text-slate-700">
              Previous
            </button>
            <button (click)="goToPage(currentPage + 1)" [disabled]="currentPage + 1 >= totalPages" class="px-3 py-1.5 rounded-lg bg-white border border-slate-200 hover:bg-slate-100 disabled:opacity-40 text-slate-700">
              Next
            </button>
          </div>
        </div>
      </div>

      <!-- Create / Edit User Modal -->
      <div *ngIf="showModal" class="fixed inset-0 z-50 flex items-center justify-center bg-slate-950/45 backdrop-blur-xs p-4">
        <div class="bg-white border border-slate-200 rounded-2xl w-full max-w-md p-6 shadow-2xl text-slate-900">
          <div class="flex items-center justify-between mb-4 pb-3 border-b border-slate-200">
            <h3 class="text-lg font-semibold text-slate-950">{{ isEditMode ? 'Edit User' : 'Create New User' }}</h3>
            <button (click)="closeModal()" class="text-slate-400 hover:text-slate-700">✕</button>
          </div>

          <div *ngIf="modalError" class="mb-4 p-3 rounded-xl bg-rose-50 border border-rose-200 text-rose-700 text-xs">
            {{ modalError }}
          </div>

          <form (ngSubmit)="saveUser()" class="space-y-3.5">
            <div class="grid grid-cols-2 gap-3">
              <div>
                <label class="block text-xs font-medium text-slate-700 mb-1">First Name *</label>
                <input type="text" [(ngModel)]="formState.firstName" name="firstName" required class="w-full bg-white border border-slate-300 rounded-xl px-3 py-2 text-xs text-slate-900 focus:outline-none focus:border-blue-600 focus:ring-2 focus:ring-blue-100">
              </div>
              <div>
                <label class="block text-xs font-medium text-slate-700 mb-1">Last Name *</label>
                <input type="text" [(ngModel)]="formState.lastName" name="lastName" required class="w-full bg-white border border-slate-300 rounded-xl px-3 py-2 text-xs text-slate-900 focus:outline-none focus:border-blue-600 focus:ring-2 focus:ring-blue-100">
              </div>
            </div>

            <div *ngIf="!isEditMode">
              <label class="block text-xs font-medium text-slate-700 mb-1">Work Email *</label>
              <input type="email" [(ngModel)]="formState.email" name="email" required class="w-full bg-white border border-slate-300 rounded-xl px-3 py-2 text-xs text-slate-900 focus:outline-none focus:border-blue-600 focus:ring-2 focus:ring-blue-100">
            </div>

            <div>
              <label class="block text-xs font-medium text-slate-700 mb-1">Phone</label>
              <input type="text" [(ngModel)]="formState.phone" name="phone" placeholder="+1..." class="w-full bg-white border border-slate-300 rounded-xl px-3 py-2 text-xs text-slate-900 focus:outline-none focus:border-blue-600 focus:ring-2 focus:ring-blue-100">
            </div>

            <div *ngIf="!isEditMode">
              <label class="block text-xs font-medium text-slate-700 mb-1">Initial Password * (min 8 characters)</label>
              <input type="password" [(ngModel)]="formState.password" name="password" minlength="8" required class="w-full bg-white border border-slate-300 rounded-xl px-3 py-2 text-xs text-slate-900 focus:outline-none focus:border-blue-600 focus:ring-2 focus:ring-blue-100">
            </div>

            <div *ngIf="!isEditMode">
              <label class="block text-xs font-medium text-slate-700 mb-1">Assigned Role *</label>
              <select [(ngModel)]="formState.role" (ngModelChange)="onRoleSelectionChange()" name="role" class="w-full bg-white border border-slate-300 rounded-xl px-3 py-2 text-xs text-slate-900 focus:outline-none focus:border-blue-600 cursor-pointer">
                <option *ngIf="userContext.isSuperAdmin()" [value]="Role.ADMIN">ADMIN (Department Lead)</option>
                <option *ngIf="userContext.isSuperAdmin() || userContext.isAdmin()" [value]="Role.TEAM_LEAD">TEAM_LEAD (Pod Coach)</option>
                <option [value]="Role.EMPLOYEE">EMPLOYEE (Sales Rep)</option>
              </select>
            </div>

            <div class="grid gap-3" [ngClass]="showManagerSelector ? 'grid-cols-2' : 'grid-cols-1'">
              <div *ngIf="showManagerSelector">
                <label class="block text-xs font-medium text-slate-700 mb-1">Reports To (Manager)</label>
                <select [(ngModel)]="formState.managerId" name="managerId" class="w-full bg-white border border-slate-300 rounded-xl px-3 py-2 text-xs text-slate-900 focus:outline-none focus:border-blue-600 cursor-pointer">
                  <option [ngValue]="null">None (Auto / Self)</option>
                  <option *ngFor="let m of validManagerOptions" [ngValue]="m.id">{{ m.fullName || (m.firstName + ' ' + m.lastName) }} ({{ m.role }})</option>
                </select>
              </div>
              <div>
                <label class="block text-xs font-medium text-slate-700 mb-1">Team</label>
                <select [(ngModel)]="formState.teamId" name="teamId" class="w-full bg-white border border-slate-300 rounded-xl px-3 py-2 text-xs text-slate-900 focus:outline-none focus:border-blue-600 cursor-pointer">
                  <option [ngValue]="null">Unassigned</option>
                  <option *ngFor="let t of teams" [ngValue]="t.id">{{ t.name }}</option>
                </select>
              </div>
            </div>

            <div class="flex items-center justify-end gap-3 pt-3 border-t border-slate-200">
              <button type="button" (click)="closeModal()" class="px-4 py-2 rounded-xl border border-slate-200 text-xs font-semibold text-slate-600 hover:bg-slate-50">Cancel</button>
              <button type="submit" [disabled]="isSaving" class="bg-blue-700 hover:bg-blue-800 disabled:opacity-60 text-white text-xs font-semibold px-4 py-2 rounded-xl transition">
                {{ isSaving ? 'Saving...' : (isEditMode ? 'Update User' : 'Create User') }}
              </button>
            </div>
          </form>
        </div>
      </div>

    </div>
  `
})
export class UserListComponent implements OnInit {
  userService = inject(UserService);
  teamService = inject(TeamService);
  userContext = inject(UserContextService);

  Role = Role;
  users: User[] = [];
  managerOptions: User[] = [];
  teams: Team[] = [];

  searchQuery = '';
  selectedRoleFilter = 'ALL';
  selectedStatusFilter = 'ALL';
  currentPage = 0;
  totalPages = 0;
  totalElements = 0;

  isLoading = false;
  isSaving = false;
  showModal = false;
  isEditMode = false;
  editingUserId: number | null = null;

  bannerError = '';
  bannerSuccess = '';
  modalError = '';

  formState = {
    firstName: '',
    lastName: '',
    email: '',
    phone: '',
    password: '',
    role: Role.EMPLOYEE,
    managerId: null as number | null,
    teamId: null as number | null
  };

  ngOnInit() {
    this.loadUsers();
    this.loadDropdownData();
  }

  loadUsers() {
    this.isLoading = true;
    this.bannerError = '';

    const roleParam = this.selectedRoleFilter !== 'ALL' ? (this.selectedRoleFilter as RoleType) : undefined;
    const activeOnlyParam =
      this.selectedStatusFilter === 'ACTIVE' ? true :
      this.selectedStatusFilter === 'INACTIVE' ? false : undefined;

    this.userService.getUsers(this.currentPage, 10, roleParam, undefined, this.searchQuery, activeOnlyParam).subscribe({
      next: (res) => {
        this.isLoading = false;
        if (res?.data) {
          this.users = res.data.content || [];
          this.totalPages = res.data.totalPages || 0;
          this.totalElements = res.data.totalElements || 0;
        }
      },
      error: (err) => {
        this.isLoading = false;
        this.bannerError = err?.error?.message || 'Failed to load users from backend.';
      }
    });
  }

  loadDropdownData() {
    this.userService.getUsers(0, 100, undefined, undefined, undefined, true).subscribe({
      next: (res) => {
        const allActive = res?.data?.content || [];
        this.managerOptions = allActive.filter(u => u.role !== Role.EMPLOYEE);
      }
    });

    this.teamService.getTeams(0, 100).subscribe({
      next: (res) => {
        this.teams = res?.data?.content || [];
      }
    });
  }

  onFilterChange() {
    this.currentPage = 0;
    this.loadUsers();
  }

  goToPage(page: number) {
    if (page < 0 || page >= this.totalPages) return;
    this.currentPage = page;
    this.loadUsers();
  }

  canManageRow(target: User): boolean {
    const me = this.userContext.currentUser();
    if (!me || me.id === target.id) return false;
    if (this.userContext.isSuperAdmin()) return target.role !== Role.SUPER_ADMIN;
    if (this.userContext.isAdmin()) return target.role === Role.TEAM_LEAD || target.role === Role.EMPLOYEE;
    if (this.userContext.isTeamLead()) return target.role === Role.EMPLOYEE;
    return false;
  }

  get validManagerOptions(): User[] {
    const targetRole = this.formState.role;
    return this.managerOptions.filter(m => {
      if (m.id === this.editingUserId) return false;
      if (targetRole === Role.ADMIN) return m.role === Role.SUPER_ADMIN;
      if (targetRole === Role.TEAM_LEAD) return m.role === Role.SUPER_ADMIN || m.role === Role.ADMIN;
      return m.role === Role.SUPER_ADMIN || m.role === Role.ADMIN || m.role === Role.TEAM_LEAD;
    });
  }

  get showManagerSelector(): boolean {
    return !this.userContext.isTeamLead() && this.validManagerOptions.length > 0;
  }

  onRoleSelectionChange() {
    const validIds = new Set(this.validManagerOptions.map(m => m.id));
    if (this.formState.managerId !== null && !validIds.has(this.formState.managerId)) {
      this.formState.managerId = null;
    }
  }

  getRoleBadgeClass(role: Role): string {
    switch (role) {
      case Role.SUPER_ADMIN:
        return 'bg-indigo-50 text-indigo-700 border-indigo-200';
      case Role.ADMIN:
        return 'bg-blue-50 text-blue-700 border-blue-200';
      case Role.TEAM_LEAD:
        return 'bg-teal-50 text-teal-700 border-teal-200';
      case Role.EMPLOYEE:
      default:
        return 'bg-slate-100 text-slate-700 border-slate-200';
    }
  }

  openCreateModal() {
    this.isEditMode = false;
    this.editingUserId = null;
    this.modalError = '';
    this.formState = {
      firstName: '',
      lastName: '',
      email: '',
      phone: '',
      password: '',
      role: Role.EMPLOYEE,
      managerId: null,
      teamId: null
    };
    this.showModal = true;
  }

  openEditModal(user: User) {
    this.isEditMode = true;
    this.editingUserId = user.id;
    this.modalError = '';
    this.formState = {
      firstName: user.firstName,
      lastName: user.lastName,
      email: user.email,
      phone: user.phone || '',
      password: '',
      role: user.role,
      managerId: user.managerId ?? null,
      teamId: user.teamId ?? null
    };
    this.showModal = true;
  }

  closeModal() {
    this.showModal = false;
  }

  saveUser() {
    this.modalError = '';
    this.isSaving = true;

    if (this.isEditMode && this.editingUserId !== null) {
      const payload: UpdateUserRequest = {
        firstName: this.formState.firstName.trim(),
        lastName: this.formState.lastName.trim(),
        phone: this.formState.phone?.trim() || undefined,
        managerId: this.formState.managerId,
        teamId: this.formState.teamId
      };

      this.userService.updateUser(this.editingUserId, payload).subscribe({
        next: (res) => {
          this.isSaving = false;
          this.closeModal();
          this.bannerSuccess = res?.message || 'User updated successfully.';
          this.loadUsers();
        },
        error: (err) => {
          this.isSaving = false;
          this.modalError = this.extractErrorMessage(err);
        }
      });
    } else {
      const payload: CreateUserRequest = {
        firstName: this.formState.firstName.trim(),
        lastName: this.formState.lastName.trim(),
        email: this.formState.email.trim(),
        phone: this.formState.phone?.trim() || undefined,
        password: this.formState.password,
        role: this.formState.role,
        managerId: this.formState.managerId,
        teamId: this.formState.teamId
      };

      this.userService.createUser(payload).subscribe({
        next: (res) => {
          this.isSaving = false;
          this.closeModal();
          this.bannerSuccess = res?.message || 'User created successfully.';
          this.loadUsers();
          this.loadDropdownData();
        },
        error: (err) => {
          this.isSaving = false;
          this.modalError = this.extractErrorMessage(err);
        }
      });
    }
  }

  toggleStatus(user: User) {
    const nextState = user.isActive === false;
    this.bannerError = '';
    this.bannerSuccess = '';

    this.userService.updateUserStatus(user.id, nextState).subscribe({
      next: (res) => {
        this.bannerSuccess = res?.message || `User ${nextState ? 'activated' : 'deactivated'}.`;
        this.loadUsers();
      },
      error: (err) => {
        this.bannerError = this.extractErrorMessage(err);
      }
    });
  }

  private extractErrorMessage(err: any): string {
    const fieldErrors = err?.error?.errors;
    if (fieldErrors && typeof fieldErrors === 'object') {
      const firstMsg = Object.values(fieldErrors)[0];
      if (firstMsg) return String(firstMsg);
    }
    return err?.error?.message || 'Operation failed. Please check your inputs.';
  }
}
