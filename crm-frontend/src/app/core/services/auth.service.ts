import { Injectable, inject } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Observable, tap, catchError, of, map, throwError } from 'rxjs';
import { environment } from '../../../environments/environment';
import { ApiResponse } from '../models/api-response.model';
import { LoginRequest, AuthResponse } from '../models/auth.model';
import { UserContextService } from './user-context.service';
import { NotificationService } from './notification.service';
import { User } from '../models/user.model';

@Injectable({
  providedIn: 'root'
})
export class AuthService {
  private readonly http = inject(HttpClient);
  private readonly userContext = inject(UserContextService);
  private readonly notificationService = inject(NotificationService);

  private readonly API_URL = `${environment.apiBaseUrl}/auth`;

  login(credentials: LoginRequest): Observable<ApiResponse<AuthResponse>> {
    return this.http.post<ApiResponse<AuthResponse>>(`${this.API_URL}/login`, credentials).pipe(
      tap(response => {
        if (response?.success && response.data) {
          this.applyAuthSession(response.data);
        }
      })
    );
  }

  refreshToken(): Observable<string> {
    const refreshToken = localStorage.getItem(environment.refreshTokenKey);
    if (!refreshToken) {
      return throwError(() => new Error('No refresh token available'));
    }

    return this.http.post<ApiResponse<AuthResponse>>(`${this.API_URL}/refresh`, { refreshToken }).pipe(
      map(response => {
        if (!response?.success || !response.data?.accessToken) {
          throw new Error('Invalid refresh token response');
        }
        this.applyAuthSession(response.data);
        return response.data.accessToken;
      })
    );
  }

  forgotPassword(email: string): Observable<ApiResponse<void>> {
    return this.http.post<ApiResponse<void>>(`${this.API_URL}/forgot-password`, { email });
  }

  resetPassword(
    token: string,
    newPassword: string,
    confirmPassword: string
  ): Observable<ApiResponse<void>> {
    return this.http.post<ApiResponse<void>>(`${this.API_URL}/reset-password`, {
      token,
      newPassword,
      confirmPassword
    });
  }

  logout(): void {
    this.http.post(`${this.API_URL}/logout`, {}).pipe(
      catchError(() => of(null))
    ).subscribe();

    this.notificationService.resetUnreadCount();
    this.userContext.clearUser();
  }

  private applyAuthSession(authData: AuthResponse): void {
    const info = authData.user;
    const userObj: User = {
      id: info.id,
      email: info.email,
      firstName: info.firstName,
      lastName: info.lastName,
      role: info.role,
      teamId: info.teamId,
      teamName: info.teamName,
      status: 'ACTIVE'
    };

    this.userContext.setUser(
      userObj,
      authData.accessToken,
      authData.refreshToken,
      info.permissions || []
    );
  }
}
