import { HttpClient } from '@angular/common/http';
import { Injectable, computed, inject, signal } from '@angular/core';
import { Router } from '@angular/router';
import { Observable, catchError, map, of, tap } from 'rxjs';
import { environment } from '../../../environments/environment';
import {
  ApiResponse,
  AuthRequest,
  AuthResponse,
  User,
  UserRequest
} from '../models/api.models';

const ACCESS_TOKEN_KEY = 'ums_access_token';
const REFRESH_TOKEN_KEY = 'ums_refresh_token';
const USER_KEY = 'ums_user';

@Injectable({ providedIn: 'root' })
export class AuthService {
  private readonly http = inject(HttpClient);
  private readonly router = inject(Router);
  private readonly authUrl = `${environment.apiBaseUrl}/auth`;

  private readonly accessTokenSignal = signal<string | null>(localStorage.getItem(ACCESS_TOKEN_KEY));
  private readonly refreshTokenSignal = signal<string | null>(localStorage.getItem(REFRESH_TOKEN_KEY));
  private readonly currentUserSignal = signal<User | null>(this.readStoredUser());

  readonly accessToken = this.accessTokenSignal.asReadonly();
  readonly refreshToken = this.refreshTokenSignal.asReadonly();
  readonly currentUser = this.currentUserSignal.asReadonly();
  readonly isAuthenticated = computed(() => !!this.accessTokenSignal());

  login(payload: AuthRequest): Observable<AuthResponse> {
    return this.http
      .post<ApiResponse<AuthResponse>>(`${this.authUrl}/login`, payload)
      .pipe(
        map((res) => res.data),
        tap((auth) => this.persistSession(auth))
      );
  }

  register(payload: UserRequest): Observable<AuthResponse> {
    return this.http
      .post<ApiResponse<AuthResponse>>(`${this.authUrl}/register`, payload)
      .pipe(
        map((res) => res.data),
        tap((auth) => this.persistSession(auth))
      );
  }

  refreshAccessToken(): Observable<AuthResponse> {
    const refreshToken = this.refreshTokenSignal();
    return this.http
      .post<ApiResponse<AuthResponse>>(`${this.authUrl}/refresh`, { refreshToken })
      .pipe(
        map((res) => res.data),
        tap((auth) => this.persistSession(auth))
      );
  }

  logout(): Observable<void> {
    const refreshToken = this.refreshTokenSignal();
    const request$ = refreshToken
      ? this.http
          .post<ApiResponse<void>>(`${this.authUrl}/logout`, { refreshToken })
          .pipe(
            map(() => void 0),
            catchError(() => of(void 0))
          )
      : of(void 0);

    return request$.pipe(
      tap(() => {
        this.clearSession();
        void this.router.navigate(['/login']);
      })
    );
  }

  clearSession(): void {
    localStorage.removeItem(ACCESS_TOKEN_KEY);
    localStorage.removeItem(REFRESH_TOKEN_KEY);
    localStorage.removeItem(USER_KEY);
    this.accessTokenSignal.set(null);
    this.refreshTokenSignal.set(null);
    this.currentUserSignal.set(null);
  }

  private persistSession(auth: AuthResponse): void {
    localStorage.setItem(ACCESS_TOKEN_KEY, auth.accessToken);
    localStorage.setItem(REFRESH_TOKEN_KEY, auth.refreshToken);
    localStorage.setItem(USER_KEY, JSON.stringify(auth.user));
    this.accessTokenSignal.set(auth.accessToken);
    this.refreshTokenSignal.set(auth.refreshToken);
    this.currentUserSignal.set(auth.user);
  }

  private readStoredUser(): User | null {
    const raw = localStorage.getItem(USER_KEY);
    if (!raw) {
      return null;
    }
    try {
      return JSON.parse(raw) as User;
    } catch {
      return null;
    }
  }
}
