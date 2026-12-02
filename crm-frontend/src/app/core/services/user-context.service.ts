import { Injectable, signal, computed } from '@angular/core';
import { User, Role } from '../models/user.model';

@Injectable({
  providedIn: 'root'
})
export class UserContextService {
  private _realAuthenticatedUser = signal<User | null>(null);
  private _currentUser = signal<User | null>(null);
  private _token = signal<string | null>(null);

  // Computed signals for reactive UI
  readonly currentUser = computed(() => this._currentUser());
  readonly realUser = computed(() => this._realAuthenticatedUser());
  readonly isLoggedIn = computed(() => !!this._currentUser());

  // Tracks if the logged-in person is fundamentally a Super Admin
  readonly isAuthenticatedSuperAdmin = computed(() => this._realAuthenticatedUser()?.role === Role.SUPER_ADMIN);

  readonly currentRole = computed(() => this._currentUser()?.role || null);

  readonly isSuperAdmin = computed(() => this._currentUser()?.role === Role.SUPER_ADMIN);
  readonly isAdmin = computed(() => this._currentUser()?.role === Role.ADMIN);
  readonly isTeamLead = computed(() => this._currentUser()?.role === Role.TEAM_LEAD);
  readonly isEmployee = computed(() => this._currentUser()?.role === Role.EMPLOYEE);

  setUser(user: User, token: string, refreshToken?: string): void {
    this._realAuthenticatedUser.set({ ...user });
    this._currentUser.set({ ...user });
    this._token.set(token);

    localStorage.setItem('crm_access_token', token);
    localStorage.setItem('crm_user', JSON.stringify(user));
    if (refreshToken) {
      localStorage.setItem('crm_refresh_token', refreshToken);
    }
  }

  clearUser(): void {
    this._realAuthenticatedUser.set(null);
    this._currentUser.set(null);
    this._token.set(null);
    localStorage.removeItem('crm_access_token');
    localStorage.removeItem('crm_user');
    localStorage.removeItem('crm_refresh_token');
  }

  restoreSession(): void {
    const token = localStorage.getItem('crm_access_token');
    const rawUser = localStorage.getItem('crm_user');
    if (!token || !rawUser) return;
    try {
      const user = JSON.parse(rawUser) as User;
      this._realAuthenticatedUser.set(user);
      this._currentUser.set(user);
      this._token.set(token);
    } catch {
      this.clearUser();
    }
  }
}