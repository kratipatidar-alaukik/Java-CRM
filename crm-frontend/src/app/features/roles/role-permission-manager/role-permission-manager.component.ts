import { Component, OnInit, inject, ChangeDetectionStrategy } from '@angular/core';
import { CommonModule } from '@angular/common';
import { RoleService } from '../../../core/services/role.service';
import { UserContextService } from '../../../core/services/user-context.service';
import { RoleResponse, PermissionResponse } from '../../../core/models/role.model';
import { Role } from '../../../core/models/user.model';

@Component({
  changeDetection: ChangeDetectionStrategy.Eager,
  selector: 'app-role-permission-manager',
  standalone: true,
  imports: [CommonModule],
  template: `
    <div class="space-y-6 max-w-[1400px] mx-auto text-slate-900">
      <div class="flex flex-wrap items-end justify-between gap-4">
        <div>
          <p class="text-sm font-medium text-blue-700">Access Control</p>
          <h2 class="mt-1 text-2xl font-semibold tracking-tight text-slate-950">Roles &amp; Permissions</h2>
          <p class="mt-1 text-sm text-slate-500">Review the 4-level RBAC matrix. Only Super Admin may edit subordinate role permissions.</p>
        </div>
      </div>

      <div *ngIf="bannerError" class="p-3.5 rounded-xl bg-rose-50 border border-rose-200 text-rose-700 text-xs">{{ bannerError }}</div>
      <div *ngIf="bannerSuccess" class="p-3.5 rounded-xl bg-emerald-50 border border-emerald-200 text-emerald-800 text-xs">{{ bannerSuccess }}</div>

      <div *ngIf="isLoading" class="bg-white border border-slate-200/80 rounded-2xl p-10 text-center text-sm text-slate-500 shadow-xs">
        Loading roles &amp; permissions...
      </div>

      <div *ngIf="!isLoading" class="grid grid-cols-1 lg:grid-cols-12 gap-5">
        <!-- Left Role Selector -->
        <div class="lg:col-span-4 space-y-2.5">
          <button
            *ngFor="let role of roles"
            (click)="selectRole(role)"
            [ngClass]="selectedRole?.id === role.id ? 'border-blue-500 bg-blue-50 shadow-xs' : 'border-slate-200/80 bg-white hover:border-slate-300'"
            class="w-full text-left border rounded-2xl p-4 transition">
            <div class="flex items-center justify-between">
              <span class="text-xs font-bold text-slate-950">Level {{ role.hierarchyLevel }} · {{ role.name }}</span>
              <span class="text-[11px] font-semibold text-blue-700 bg-blue-50 border border-blue-200 px-2.5 py-0.5 rounded-full">
                {{ role.permissions.length }} perms
              </span>
            </div>
            <p class="text-[11px] text-slate-500 mt-1">{{ role.description }}</p>
          </button>
        </div>

        <!-- Right Permissions Checkboxes -->
        <div class="lg:col-span-8 bg-white border border-slate-200/80 rounded-2xl p-5 shadow-xs space-y-4" *ngIf="selectedRole">
          <div class="flex flex-wrap items-center justify-between gap-3 pb-3 border-b border-slate-200">
            <div>
              <h3 class="text-sm font-bold text-slate-950">{{ selectedRole.name }} Permissions</h3>
              <p class="text-[11px] text-slate-500" *ngIf="selectedRole.name === Role.SUPER_ADMIN">
                SUPER_ADMIN permissions are permanently locked by system policy.
              </p>
            </div>
            <button
              *ngIf="userContext.isSuperAdmin() && selectedRole.name !== Role.SUPER_ADMIN"
              (click)="savePermissions()"
              [disabled]="isSaving"
              class="bg-blue-700 hover:bg-blue-800 disabled:opacity-50 text-white text-xs font-semibold px-4 py-2 rounded-xl shadow-sm transition">
              {{ isSaving ? 'Saving...' : 'Save Permissions' }}
            </button>
          </div>

          <div class="grid grid-cols-1 sm:grid-cols-2 gap-3">
            <label
              *ngFor="let perm of allPermissions"
              class="flex items-start gap-3 p-3.5 rounded-xl bg-slate-50/70 border border-slate-200 cursor-pointer hover:border-blue-300 hover:bg-blue-50/30 transition">
              <input
                type="checkbox"
                [checked]="selectedPermissionIds.has(perm.id)"
                [disabled]="!userContext.isSuperAdmin() || selectedRole.name === Role.SUPER_ADMIN"
                (change)="togglePermission(perm.id)"
                class="mt-0.5 w-4 h-4 rounded border-slate-300 text-blue-700 accent-blue-700 focus:ring-0"
              />
              <div>
                <p class="text-xs font-semibold text-slate-900">{{ perm.code }}</p>
                <p class="text-[11px] text-slate-500">{{ perm.description }}</p>
              </div>
            </label>
          </div>
        </div>
      </div>
    </div>
  `
})
export class RolePermissionManagerComponent implements OnInit {
  private roleService = inject(RoleService);
  userContext = inject(UserContextService);

  Role = Role;
  roles: RoleResponse[] = [];
  allPermissions: PermissionResponse[] = [];
  selectedRole: RoleResponse | null = null;
  selectedPermissionIds = new Set<number>();

  isLoading = false;
  isSaving = false;
  bannerError = '';
  bannerSuccess = '';

  ngOnInit() {
    this.loadData();
  }

  loadData() {
    this.isLoading = true;
    this.roleService.listRoles().subscribe({
      next: (res) => {
        this.roles = res?.data || [];
        if (this.roles.length > 0) {
          this.selectRole(this.roles[0]);
        }
        this.isLoading = false;
      },
      error: (err) => {
        this.isLoading = false;
        this.bannerError = err?.error?.message || 'Failed to load roles.';
      }
    });

    if (this.userContext.isSuperAdmin() || this.userContext.isAdmin()) {
      this.roleService.listPermissions().subscribe({
        next: (res) => {
          this.allPermissions = res?.data || [];
        }
      });
    }
  }

  selectRole(role: RoleResponse) {
    this.selectedRole = role;
    this.selectedPermissionIds = new Set(role.permissions.map(p => p.id));
    if (this.allPermissions.length === 0) {
      this.allPermissions = role.permissions;
    }
  }

  togglePermission(permId: number) {
    if (this.selectedPermissionIds.has(permId)) {
      this.selectedPermissionIds.delete(permId);
    } else {
      this.selectedPermissionIds.add(permId);
    }
  }

  savePermissions() {
    if (!this.selectedRole) return;
    this.bannerError = '';
    this.bannerSuccess = '';
    this.isSaving = true;

    this.roleService.updateRolePermissions(this.selectedRole.id, Array.from(this.selectedPermissionIds)).subscribe({
      next: (res) => {
        this.isSaving = false;
        this.bannerSuccess = res?.message || 'Role permissions updated.';
        this.loadData();
      },
      error: (err) => {
        this.isSaving = false;
        this.bannerError = err?.error?.message || 'Failed to update permissions.';
      }
    });
  }
}
