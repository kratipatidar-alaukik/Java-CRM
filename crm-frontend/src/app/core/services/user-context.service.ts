import { Injectable, signal, computed } from '@angular/core';
import { User, Role } from '../models/user.model';

@Injectable({
  providedIn: 'root'
})
export class UserContextService {
  // Real logged-in user
  private _realAuthenticatedUser = signal<User | null>(null);

  // Active user (may be simulated)
  private _currentUser = signal<User | null>(null);
  private _token = signal<string | null>(null);

  // Computed signals for reactive UI
  readonly currentUser = computed(() => this._currentUser());
  readonly realUser = computed(() => this._realAuthenticatedUser());
  readonly isLoggedIn = computed(() => !!this._currentUser());

  // Tracks if the logged-in person is fundamentally a Super Admin
  readonly isAuthenticatedSuperAdmin = computed(() => 
    this._realAuthenticatedUser()?.role === Role.SUPER_ADMIN
  );

  // Is currently simulating another role
  readonly isSimulating = computed(() => 
    this.isAuthenticatedSuperAdmin() && this._currentUser()?.role !== Role.SUPER_ADMIN
  );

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
  }

  // Super Admin Role Simulation
  simulateRole(role: Role): void {
    if (!this.isAuthenticatedSuperAdmin()) {
      console.warn('Unauthorized simulation attempt blocked.');
      return;
    }

    const roleStr = String(role).toLowerCase();
    const simulatedUser: User = {
      id: role === Role.SUPER_ADMIN ? 1 : role === Role.ADMIN ? 2 : role === Role.TEAM_LEAD ? 3 : 4,
      email: `${roleStr}@crm.com`,
      firstName: role === Role.SUPER_ADMIN ? 'Alex' : role === Role.ADMIN ? 'Director' : role === Role.TEAM_LEAD ? 'Marcus' : 'John',
      lastName: role === Role.SUPER_ADMIN ? 'Morgan' : role === Role.ADMIN ? 'Commercial' : role === Role.TEAM_LEAD ? 'Vance' : 'Doe',
      role: role,
      status: 'ACTIVE'
    };

    this._currentUser.set(simulatedUser);
  }

  // Reset to Super Admin default
  resetSimulation(): void {
    if (this._realAuthenticatedUser()) {
      this._currentUser.set({ ...this._realAuthenticatedUser()! });
    }
  }

  clearUser(): void {
    this._realAuthenticatedUser.set(null);
    this._currentUser.set(null);
    this._token.set(null);
    localStorage.removeItem('crm_access_token');
    localStorage.removeItem('crm_user');
  }
}