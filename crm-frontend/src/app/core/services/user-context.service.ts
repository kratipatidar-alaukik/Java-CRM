import { Injectable, signal, computed } from '@angular/core';
import { User, Role } from '../models/user.model';
import { environment } from '../../../environments/environment';

@Injectable({
  providedIn: 'root'
})
export class UserContextService {
  private _realAuthenticatedUser = signal<User | null>(null);
  private _currentUser = signal<User | null>(null);
  private _token = signal<string | null>(null);
  private _permissions = signal<string[]>([]);

  constructor() {
    this.restoreSession();
  }

  readonly currentUser = computed(() => this._currentUser());
  readonly realUser = computed(() => this._realAuthenticatedUser());
  readonly permissions = computed(() => this._permissions());
  readonly isLoggedIn = computed(() => !!this._currentUser() && !!this._token());

  readonly isAuthenticatedSuperAdmin = computed(() =>
    this._realAuthenticatedUser()?.role === Role.SUPER_ADMIN
  );

  readonly isSimulating = computed(() =>
    this.isAuthenticatedSuperAdmin() && this._currentUser()?.role !== Role.SUPER_ADMIN
  );

  readonly currentRole = computed(() => this._currentUser()?.role || null);

  readonly isSuperAdmin = computed(() => this._currentUser()?.role === Role.SUPER_ADMIN);
  readonly isAdmin = computed(() => this._currentUser()?.role === Role.ADMIN);
  readonly isTeamLead = computed(() => this._currentUser()?.role === Role.TEAM_LEAD);
  readonly isEmployee = computed(() => this._currentUser()?.role === Role.EMPLOYEE);

  hasPermission(code: string): boolean {
    return this._permissions().includes(code);
  }

  setUser(user: User, token: string, refreshToken?: string, permissions: string[] = []): void {
    this._realAuthenticatedUser.set({ ...user });
    this._currentUser.set({ ...user });
    this._token.set(token);
    this._permissions.set(permissions);

    localStorage.setItem(environment.tokenKey, token);
    if (refreshToken) {
      localStorage.setItem(environment.refreshTokenKey, refreshToken);
    }
    localStorage.setItem('crm_user', JSON.stringify(user));
    localStorage.setItem('crm_permissions', JSON.stringify(permissions));
  }

  simulateRole(role: Role): void {
    if (!this.isAuthenticatedSuperAdmin()) {
      return;
    }

    if (role === Role.SUPER_ADMIN) {
      this.resetSimulation();
      return;
    }

    const roleStr = String(role).toLowerCase();
    this._currentUser.set({
      id: this._realAuthenticatedUser()?.id || 1,
      email: `${roleStr}@crm.com`,
      firstName: role === Role.ADMIN ? 'Regional' : role === Role.TEAM_LEAD ? 'Team' : 'Sales',
      lastName: role === Role.ADMIN ? 'Admin (Sim)' : role === Role.TEAM_LEAD ? 'Lead (Sim)' : 'Rep (Sim)',
      role: role,
      status: 'ACTIVE'
    });
  }

  resetSimulation(): void {
    const real = this._realAuthenticatedUser();
    if (real) {
      this._currentUser.set({ ...real });
    }
  }

  clearUser(): void {
    this._realAuthenticatedUser.set(null);
    this._currentUser.set(null);
    this._token.set(null);
    this._permissions.set([]);
    localStorage.removeItem(environment.tokenKey);
    localStorage.removeItem(environment.refreshTokenKey);
    localStorage.removeItem('crm_user');
    localStorage.removeItem('crm_permissions');
  }

  private restoreSession(): void {
    const token = localStorage.getItem(environment.tokenKey);
    const rawUser = localStorage.getItem('crm_user');
    const rawPerms = localStorage.getItem('crm_permissions');

    if (token && rawUser) {
      try {
        const user = JSON.parse(rawUser) as User;
        const perms = rawPerms ? (JSON.parse(rawPerms) as string[]) : [];
        this._realAuthenticatedUser.set(user);
        this._currentUser.set(user);
        this._token.set(token);
        this._permissions.set(perms);
      } catch {
        this.clearUser();
      }
    }
  }
}
