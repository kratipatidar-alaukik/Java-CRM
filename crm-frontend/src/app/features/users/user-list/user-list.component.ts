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
          <h2 class="text-2xl font-bold text-white tracking-tight">User Management</h2>
          <p class="text-sm text-slate-400">Create, manage, and monitor team accounts across the 4-tier hierarchy</p>
        </div>
        <button
          (click)="openModal()"
          class="bg-blue-600 hover:bg-blue-500 text-white font-semibold text-sm px-4 py-2.5 rounded-xl shadow-lg shadow-blue-500/20 flex items-center gap-2 transition">
          <span class="material-symbols-outlined text-lg">person_add</span>
          Add New User
        </button>
      </div>

      <!-- Filters & Search -->
      <div class="bg-[#111c38] border border-[#1d2d57] rounded-2xl p-4 flex flex-wrap items-center justify-between gap-4">
        <div class="relative w-80">
          <span class="material-symbols-outlined absolute left-3 top-1/2 -translate-y-1/2 text-slate-400 text-base">search</span>
          <input
            type="text"
            [(ngModel)]="searchQuery"
            (input)="filterUsers()"
            placeholder="Search by name or email..."
            class="w-full bg-[#0b1329] border border-[#1d2d57] rounded-xl pl-9 pr-3 py-1.5 text-sm text-slate-200 placeholder-slate-500 focus:outline-none focus:border-blue-500"
          />
        </div>

        <div class="flex items-center gap-3">
          <span class="text-xs text-slate-400">Filter Role:</span>
          <select
            [(ngModel)]="selectedRoleFilter"
            (change)="filterUsers()"
            class="bg-[#0b1329] border border-[#1d2d57] text-xs text-slate-200 rounded-xl px-3 py-1.5 focus:outline-none">
            <option value="ALL">All Roles</option>
            <option value="ADMIN">ADMIN</option>
            <option value="TEAM_LEAD">TEAM_LEAD</option>
            <option value="EMPLOYEE">EMPLOYEE</option>
          </select>
        </div>
      </div>

      <!-- Users Table -->
      <div class="bg-[#111c38] border border-[#1d2d57] rounded-2xl overflow-hidden shadow-lg">
        <table class="w-full text-left text-sm text-slate-300">
          <thead class="text-xs text-slate-400 uppercase bg-[#0b1329] border-b border-[#1d2d57]">
            <tr>
              <th class="py-3 px-5">User</th>
              <th class="py-3 px-5">Role</th>
              <th class="py-3 px-5">Status</th>
              <th class="py-3 px-5">Department / Team</th>
              <th class="py-3 px-5 text-right">Actions</th>
            </tr>
          </thead>
          <tbody class="divide-y divide-[#1d2d57]/60">
            <tr *ngFor="let user of filteredUsers" class="hover:bg-[#141f3d] transition">
              <td class="py-3.5 px-5">
                <div class="flex items-center gap-3">
                  <div class="w-8 h-8 rounded-full bg-gradient-to-tr from-blue-600 to-indigo-500 text-white font-bold text-xs flex items-center justify-center">
                    {{ user.firstName.charAt(0) }}
                  </div>
                  <div>
                    <p class="font-medium text-white">{{ user.firstName }} {{ user.lastName }}</p>
                    <p class="text-xs text-slate-400">{{ user.email }}</p>
                  </div>
                </div>
              </td>
              <td class="py-3.5 px-5">
                <span [ngClass]="getRoleBadgeClass(user.role)" class="border text-xs px-2.5 py-0.5 rounded-full font-semibold">
                  {{ user.role }}
                </span>
              </td>
              <td class="py-3.5 px-5">
                <span class="inline-flex items-center gap-1.5 text-xs text-emerald-400">
                  <span class="w-1.5 h-1.5 rounded-full bg-emerald-400"></span>
                  {{ user.status || 'ACTIVE' }}
                </span>
              </td>
              <td class="py-3.5 px-5 text-slate-400 text-xs">
                {{ user.department || 'Commercial Sales' }}
              </td>
              <td class="py-3.5 px-5 text-right">
                <button class="text-slate-400 hover:text-white p-1 rounded-lg hover:bg-[#1c2c54] transition">
                  <span class="material-symbols-outlined text-base">more_vert</span>
                </button>
              </td>
            </tr>
          </tbody>
        </table>
      </div>

      <!-- Add User Modal -->
      <div *ngIf="showModal" class="fixed inset-0 z-50 flex items-center justify-center bg-black/70 backdrop-blur-sm p-4">
        <div class="bg-[#111c38] border border-[#1d2d57] rounded-2xl w-full max-w-md p-6 shadow-2xl">
          <div class="flex items-center justify-between mb-5">
            <h3 class="text-lg font-bold text-white">Create New User</h3>
            <button (click)="closeModal()" class="text-slate-400 hover:text-white">✕</button>
          </div>

          <form (ngSubmit)="createUser()" class="space-y-4">
            <div class="grid grid-cols-2 gap-3">
              <div>
                <label class="block text-xs text-slate-400 mb-1">First Name</label>
                <input type="text" [(ngModel)]="newUser.firstName" name="firstName" required class="w-full bg-[#0b1329] border border-[#1d2d57] rounded-xl px-3 py-2 text-sm text-white focus:outline-none focus:border-blue-500">
              </div>
              <div>
                <label class="block text-xs text-slate-400 mb-1">Last Name</label>
                <input type="text" [(ngModel)]="newUser.lastName" name="lastName" required class="w-full bg-[#0b1329] border border-[#1d2d57] rounded-xl px-3 py-2 text-sm text-white focus:outline-none focus:border-blue-500">
              </div>
            </div>

            <div>
              <label class="block text-xs text-slate-400 mb-1">Work Email</label>
              <input type="email" [(ngModel)]="newUser.email" name="email" required class="w-full bg-[#0b1329] border border-[#1d2d57] rounded-xl px-3 py-2 text-sm text-white focus:outline-none focus:border-blue-500">
            </div>

            <div>
              <label class="block text-xs text-slate-400 mb-1">Initial Password</label>
              <input type="password" [(ngModel)]="newUser.password" name="password" required class="w-full bg-[#0b1329] border border-[#1d2d57] rounded-xl px-3 py-2 text-sm text-white focus:outline-none focus:border-blue-500">
            </div>

            <div>
              <label class="block text-xs text-slate-400 mb-1">System Role</label>
              <select [(ngModel)]="newUser.role" name="role" class="w-full bg-[#0b1329] border border-[#1d2d57] rounded-xl px-3 py-2 text-sm text-white focus:outline-none focus:border-blue-500">
                <option *ngIf="userContext.isSuperAdmin()" [value]="Role.ADMIN">ADMIN (Department Lead)</option>
                <option [value]="Role.TEAM_LEAD">TEAM_LEAD (Team Coach)</option>
                <option [value]="Role.EMPLOYEE">EMPLOYEE (Sales Rep)</option>
              </select>
            </div>

            <div class="flex items-center justify-end gap-3 pt-3">
              <button type="button" (click)="closeModal()" class="px-4 py-2 text-xs font-semibold text-slate-400 hover:text-white">Cancel</button>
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

  users: User[] = [
    { id: 1, firstName: 'Alex', lastName: 'Morgan', email: 'alex@apexcrm.com', role: Role.SUPER_ADMIN, status: 'ACTIVE', department: 'Executive' },
    { id: 2, firstName: 'Sarah', lastName: 'Chen', email: 'sarah.c@apexcrm.com', role: Role.ADMIN, status: 'ACTIVE', department: 'Enterprise East' },
    { id: 3, firstName: 'Marcus', lastName: 'Vance', email: 'marcus.v@apexcrm.com', role: Role.TEAM_LEAD, status: 'ACTIVE', department: 'Mid-Market' },
    { id: 4, firstName: 'Elena', lastName: 'Rostova', email: 'elena.r@apexcrm.com', role: Role.EMPLOYEE, status: 'ACTIVE', department: 'Commercial' },
    { id: 5, firstName: 'David', lastName: 'Kim', email: 'david.k@apexcrm.com', role: Role.EMPLOYEE, status: 'ACTIVE', department: 'Outreach' }
  ];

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
    this.filteredUsers = [...this.users];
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
        return 'bg-purple-500/10 text-purple-400 border-purple-500/30';
      case Role.ADMIN:
        return 'bg-blue-500/10 text-blue-400 border-blue-500/30';
      case Role.TEAM_LEAD:
        return 'bg-teal-500/10 text-teal-400 border-teal-500/30';
      case Role.EMPLOYEE:
      default:
        return 'bg-slate-500/10 text-slate-300 border-slate-500/30';
    }
  }

  openModal() {
    this.showModal = true;
  }

  closeModal() {
    this.showModal = false;
  }

  createUser() {
    const created: User = {
      id: this.users.length + 1,
      firstName: this.newUser.firstName,
      lastName: this.newUser.lastName,
      email: this.newUser.email,
      role: this.newUser.role as unknown as Role,
      status: 'ACTIVE',
      department: 'Commercial Sales'
    };
    this.users.unshift(created);
    this.filterUsers();
    this.closeModal();
    this.newUser = { email: '', password: '', firstName: '', lastName: '', role: Role.EMPLOYEE };
  }
}
