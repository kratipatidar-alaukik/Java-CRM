import { Component, OnInit, inject } from '@angular/core';
import { CommonModule } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { UserService } from '../../../core/services/user.service';
import { UserContextService } from '../../../core/services/user-context.service';
import { User, Role, CreateUserRequest } from '../../../core/models/user.model';

@Component({
  selector: 'app-user-list',
  standalone: true,
  imports: [CommonModule, FormsModule],
  template: `
    <div class="space-y-6">

      <!-- Header -->
      <div class="flex items-center justify-between">
        <div>
          <h2 class="text-2xl font-bold text-slate-950 tracking-tight">User Management</h2>
          <p class="text-sm text-slate-600">Create, manage, and monitor team accounts across the 4-tier hierarchy</p>
        </div>
        <button
          (click)="openModal()"
          class="bg-blue-600 hover:bg-blue-500 text-white font-semibold text-sm px-4 py-2.5 rounded-xl shadow-lg shadow-blue-500/20 flex items-center gap-2 transition">
          <span class="material-symbols-outlined text-lg">person_add</span>
          Add New User
        </button>
      </div>

      <!-- Filters & Search -->
      <div class="bg-white border border-slate-200 rounded-2xl p-4 flex flex-wrap items-center justify-between gap-4 shadow-sm">
        <div class="relative w-80">
          <span class="material-symbols-outlined absolute left-3 top-1/2 -translate-y-1/2 text-slate-600 text-base">search</span>
          <input
            type="text"
            [(ngModel)]="searchQuery"
            (input)="filterUsers()"
            placeholder="Search by name or email..."
            class="w-full bg-white border border-slate-300 rounded-xl pl-9 pr-3 py-1.5 text-sm text-slate-900 placeholder-slate-500 focus:outline-none focus:border-blue-600"
          />
        </div>

        <div class="flex items-center gap-3">
          <span class="text-xs text-slate-600">Filter Role:</span>
          <select
            [(ngModel)]="selectedRoleFilter"
            (change)="filterUsers()"
            class="bg-white border border-slate-300 text-xs text-slate-900 rounded-xl px-3 py-1.5 focus:outline-none">
            <option value="ALL">All Roles</option>
            <option value="ADMIN">ADMIN</option>
            <option value="TEAM_LEAD">TEAM_LEAD</option>
            <option value="EMPLOYEE">EMPLOYEE</option>
          </select>
        </div>
      </div>

      <!-- Users Table -->
      <div class="bg-white border border-slate-200 rounded-2xl overflow-hidden shadow-sm">
        <table class="w-full text-left text-sm text-slate-700">
          <thead class="text-xs text-slate-600 uppercase bg-slate-50 border-b border-slate-200">
            <tr>
              <th class="py-3 px-5">User</th>
              <th class="py-3 px-5">Role</th>
              <th class="py-3 px-5">Status</th>
              <th class="py-3 px-5">Department / Team</th>
              <th class="py-3 px-5 text-right">Actions</th>
            </tr>
          </thead>
          <tbody class="divide-y divide-slate-100">
            <tr *ngFor="let user of filteredUsers" class="hover:bg-blue-50/60 transition">
              <td class="py-3.5 px-5">
                <div class="flex items-center gap-3">
                  <div class="w-8 h-8 rounded-full bg-blue-600 text-white font-bold text-xs flex items-center justify-center">
                    {{ user.firstName.charAt(0) }}
                  </div>
                  <div>
                    <p class="font-medium text-slate-900">{{ user.firstName }} {{ user.lastName }}</p>
                    <p class="text-xs text-slate-600">{{ user.email }}</p>
                  </div>
                </div>
              </td>
              <td class="py-3.5 px-5">
                <span [ngClass]="getRoleBadgeClass(user.role)" class="border text-xs px-2.5 py-0.5 rounded-full font-semibold">
                  {{ user.role }}
                </span>
              </td>
              <td class="py-3.5 px-5">
                <span class="inline-flex items-center gap-1.5 text-xs text-emerald-700">
                  <span class="w-1.5 h-1.5 rounded-full bg-emerald-600"></span>
                  {{ user.status || 'ACTIVE' }}
                </span>
              </td>
              <td class="py-3.5 px-5 text-slate-600 text-xs">
                {{ user.department || user.teamName || 'Not assigned' }}
              </td>
              <td class="py-3.5 px-5 text-right">
                <button class="text-slate-500 hover:text-blue-800 p-1 rounded-lg hover:bg-blue-50 transition">
                  <span class="material-symbols-outlined text-base">more_vert</span>
                </button>
              </td>
            </tr>
          </tbody>
        </table>
      </div>

      <!-- Add User Modal -->
      <div *ngIf="showModal" class="fixed inset-0 z-50 flex items-center justify-center bg-black/70 backdrop-blur-sm p-4">
        <div class="bg-white border border-slate-200 rounded-2xl w-full max-w-md p-6 shadow-2xl">
          <div class="flex items-center justify-between mb-5">
            <h3 class="text-lg font-bold text-slate-950">Create New User</h3>
            <button (click)="closeModal()" class="text-slate-500 hover:text-slate-900">✕</button>
          </div>

          <form (ngSubmit)="createUser()" class="space-y-4">
            <div class="grid grid-cols-2 gap-3">
              <div>
                <label class="block text-xs text-slate-600 mb-1">First Name</label>
                <input type="text" [(ngModel)]="newUser.firstName" name="firstName" required class="w-full bg-white border border-slate-300 rounded-xl px-3 py-2 text-sm text-slate-900 focus:outline-none focus:border-blue-600">
              </div>
              <div>
                <label class="block text-xs text-slate-600 mb-1">Last Name</label>
                <input type="text" [(ngModel)]="newUser.lastName" name="lastName" required class="w-full bg-white border border-slate-300 rounded-xl px-3 py-2 text-sm text-slate-900 focus:outline-none focus:border-blue-600">
              </div>
            </div>

            <div>
              <label class="block text-xs text-slate-600 mb-1">Work Email</label>
              <input type="email" [(ngModel)]="newUser.email" name="email" required class="w-full bg-white border border-slate-300 rounded-xl px-3 py-2 text-sm text-slate-900 focus:outline-none focus:border-blue-600">
            </div>

            <div>
              <label class="block text-xs text-slate-600 mb-1">Initial Password</label>
              <input type="password" [(ngModel)]="newUser.password" name="password" required class="w-full bg-white border border-slate-300 rounded-xl px-3 py-2 text-sm text-slate-900 focus:outline-none focus:border-blue-600">
            </div>

            <div>
              <label class="block text-xs text-slate-600 mb-1">System Role</label>
              <select [(ngModel)]="newUser.role" name="role" class="w-full bg-white border border-slate-300 rounded-xl px-3 py-2 text-sm text-slate-900 focus:outline-none focus:border-blue-600">
                <option *ngIf="userContext.isSuperAdmin()" [value]="Role.ADMIN">ADMIN (Department Lead)</option>
                <option [value]="Role.TEAM_LEAD">TEAM_LEAD (Team Coach)</option>
                <option [value]="Role.EMPLOYEE">EMPLOYEE (Sales Rep)</option>
              </select>
            </div>

            <div class="flex items-center justify-end gap-3 pt-3">
              <button type="button" (click)="closeModal()" class="px-4 py-2 text-xs font-semibold text-slate-600 hover:text-slate-900">Cancel</button>
              <button type="submit" class="bg-blue-600 hover:bg-blue-500 text-white text-xs font-semibold px-4 py-2 rounded-xl">Save User</button>
            </div>
          </form>
        </div>
      </div>

    </div>
  `
})
export class UserListComponent implements OnInit {
  userService = inject(UserService);
  userContext = inject(UserContextService);

  Role = Role; // Expose enum to template

  users: User[] = [];

  filteredUsers: User[] = [];
  searchQuery = '';
  selectedRoleFilter = 'ALL';
  showModal = false;

  newUser: CreateUserRequest = {
    email: '',
    password: '',
    firstName: '',
    lastName: '',
    role: Role.EMPLOYEE
  };

  ngOnInit() {
    this.loadUsers();
  }

  loadUsers() {
    this.userService.getUsers(0, 100).subscribe({
      next: response => {
        this.users = response.data.content || [];
        this.filterUsers();
      },
      error: () => {
        this.users = [];
        this.filteredUsers = [];
      }
    });
  }

  filterUsers() {
    this.filteredUsers = this.users.filter(u => {
      const matchSearch = `${u.firstName} ${u.lastName} ${u.email}`.toLowerCase().includes(this.searchQuery.toLowerCase());
      const matchRole = this.selectedRoleFilter === 'ALL' || String(u.role) === this.selectedRoleFilter;
      return matchSearch && matchRole;
    });
  }

  getRoleBadgeClass(role: Role): string {
    switch (role) {
      case Role.SUPER_ADMIN:
        return 'bg-purple-50 text-purple-700 border-purple-200';
      case Role.ADMIN:
        return 'bg-blue-50 text-blue-700 border-blue-200';
      case Role.TEAM_LEAD:
        return 'bg-teal-50 text-teal-700 border-teal-200';
      case Role.EMPLOYEE:
      default:
        return 'bg-slate-100 text-slate-700 border-slate-200';
    }
  }

  openModal() {
    this.showModal = true;
  }

  closeModal() {
    this.showModal = false;
  }

  createUser() {
    this.userService.createUser(this.newUser).subscribe({
      next: () => {
        this.closeModal();
        this.newUser = { email: '', password: '', firstName: '', lastName: '', role: Role.EMPLOYEE };
        this.loadUsers();
      }
    });
  }
}
