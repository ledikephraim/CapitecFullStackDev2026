import { HttpClient } from '@angular/common/http';
import { Injectable, computed, inject, signal } from '@angular/core';
import { Observable, finalize, map, tap } from 'rxjs';
import { environment } from '../../environments/environment';

export const AUTH_LOGIN_URL = `${environment.apiUrls.auth}/login`;
export const AUTH_REGISTER_URL = `${environment.apiUrls.auth}/register`;
export const AUTH_LOGOUT_URL = `${environment.apiUrls.auth}/logout`;

export interface LoginCredentials {
  username: string;
  password: string;
}

export interface RegisterRequest {
  username: string;
  email: string;
  password: string;
  fullName: string;
  role: 'CUSTOMER' | 'AGENT';
}

export interface AuthenticatedUser {
  id: string;
  username: string;
  email: string;
  fullName: string;
  roles: string[];
}

export interface AuthLoginResponse {
  accessToken: string;
  tokenType: string;
  expiresIn: number;
  user: AuthenticatedUser;
}

export interface AuthSession extends AuthLoginResponse {
  claims: AuthenticatedUserClaims;
}

export interface AuthenticatedUserClaims {
  sub: string;
  username: string;
  email: string;
  roles: string[];
}

function isRecord(value: unknown): value is Record<string, unknown> {
  return typeof value === 'object' && value !== null;
}

function decodeUserClaims(token: string, user: AuthenticatedUser): AuthenticatedUserClaims {
  const encodedPayload = token.split('.')[1];
  if (!encodedPayload) {
    throw new Error('The auth service returned an invalid access token.');
  }

  const base64 = encodedPayload.replace(/-/g, '+').replace(/_/g, '/');
  const decoded = JSON.parse(atob(base64.padEnd(Math.ceil(base64.length / 4) * 4, '='))) as unknown;
  if (!isRecord(decoded)) {
    throw new Error('The auth service returned an invalid access token payload.');
  }

  const roles = Array.isArray(decoded['roles'])
    ? decoded['roles'].filter((role): role is string => typeof role === 'string')
    : user.roles;

  return {
    sub: typeof decoded['sub'] === 'string' ? decoded['sub'] : user.id,
    username: typeof decoded['username'] === 'string' ? decoded['username'] : user.username,
    email: typeof decoded['email'] === 'string' ? decoded['email'] : user.email,
    roles,
  };
}

@Injectable({ providedIn: 'root' })
export class AuthService {
  private readonly http = inject(HttpClient);
  private readonly currentSession = signal<AuthSession | null>(null);
  readonly session = this.currentSession.asReadonly();
  readonly accessToken = computed(() => this.currentSession()?.accessToken ?? null);
  readonly currentUser = computed(() => this.currentSession()?.claims ?? null);
  readonly isAuthenticated = computed(() => this.accessToken() !== null);
  readonly isCustomer = computed(() => this.currentUser()?.roles.some(
    (role) => role === 'ROLE_CUSTOMER' || role === 'CUSTOMER',
  ) ?? false);
  readonly isAgent = computed(() => this.currentUser()?.roles.some(
    (role) => role === 'ROLE_AGENT' || role === 'AGENT',
  ) ?? false);
  readonly isAdmin = computed(() => this.currentUser()?.roles.some(
    (role) => role === 'ROLE_ADMIN' || role === 'ADMIN',
  ) ?? false);

  login(credentials: LoginCredentials): Observable<AuthSession> {
    this.currentSession.set(null);
    return this.http.post<AuthLoginResponse>(AUTH_LOGIN_URL, credentials).pipe(
      map((response) => ({
        ...response,
        claims: decodeUserClaims(response.accessToken, response.user),
      })),
      tap((session) => this.currentSession.set(session)),
    );
  }

  register(request: RegisterRequest): Observable<AuthenticatedUser> {
    return this.http.post<AuthenticatedUser>(AUTH_REGISTER_URL, request);
  }

  logout(): Observable<void> {
    return this.http.post<void>(AUTH_LOGOUT_URL, {}).pipe(
      finalize(() => this.clearSession()),
    );
  }

  clearSession(): void {
    this.currentSession.set(null);
  }
}
