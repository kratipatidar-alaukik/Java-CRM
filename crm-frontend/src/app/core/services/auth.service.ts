import { Injectable, inject } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Observable, tap, catchError, throwError, of } from 'rxjs';
import { environment } from '../../../environments/environment';
import { ApiResponse } from '../models/api-response.model';
import { LoginRequest, AuthResponse, RefreshTokenRequest, UserSummaryResponse } from '../models/auth.model';
import { UserContextService } from './user-context.service';
import { User } from '../models/user.model';

@Injectable({
  providedIn: 'root'
})
export class AuthService {
  private http = inject(HttpClient);
  private userContext = inject(UserContextService);

  private readonly API_URL = `${environment.apiBaseUrl}/auth`;

  constructor() {
    this.userContext.restoreSession();
  }

  login(credentials: LoginRequest): Observable<ApiResponse<AuthResponse>> {
    return this.http.post<ApiResponse<AuthResponse>>(`${this.API_URL}/login`, credentials).pipe(
      tap(response => {
        if (response && response.data) {
          const authData = response.data;
          const userSummary = authData.user;

          const userObj: User = {
            id: userSummary.id,
            email: userSummary.email,
            firstName: userSummary.firstName || userSummary.fullName?.split(' ')[0] || 'User',
            lastName: userSummary.lastName || userSummary.fullName?.split(' ')[1] || '',
            role: userSummary.role,
            status: 'ACTIVE',
            phone: undefined,
            teamId: userSummary.teamId,
            teamName: userSummary.teamName
          };

          this.userContext.setUser(userObj, authData.accessToken, authData.refreshToken);
        }
      }),
      catchError(error => {
        return throwError(() => error);
      })
    );
  }

  refresh(refreshToken: string): Observable<ApiResponse<AuthResponse>> {
    const request: RefreshTokenRequest = { refreshToken };
    return this.http.post<ApiResponse<AuthResponse>>(`${this.API_URL}/refresh`, request).pipe(
      tap(response => {
        const authData = response.data;
        const userSummary = authData.user;
        const user: User = {
          id: userSummary.id,
          email: userSummary.email,
          firstName: userSummary.firstName || userSummary.fullName?.split(' ')[0] || 'User',
          lastName: userSummary.lastName || userSummary.fullName?.split(' ')[1] || '',
          role: userSummary.role,
          status: 'ACTIVE',
          teamId: userSummary.teamId,
          teamName: userSummary.teamName
        };
        this.userContext.setUser(user, authData.accessToken, authData.refreshToken);
      })
    );
  }

  getCurrentUser(): Observable<ApiResponse<UserSummaryResponse>> {
    return this.http.get<ApiResponse<UserSummaryResponse>>(`${this.API_URL}/me`);
  }

  forgotPassword(email: string): Observable<ApiResponse<void>> {
    return this.http.post<ApiResponse<void>>(`${this.API_URL}/forgot-password`, { email });
  }

  logout(): void {
    // Attempt backend session invalidation
    this.http.post(`${this.API_URL}/logout`, {}).pipe(
      catchError(() => of(null))
    ).subscribe();

    this.userContext.clearUser();
  }
}