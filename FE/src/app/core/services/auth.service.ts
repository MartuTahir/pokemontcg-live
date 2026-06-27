import { HttpClient } from '@angular/common/http';
import { Injectable, computed, inject, signal } from '@angular/core';
import { Observable, tap } from 'rxjs';

import { AuthResponse, LoginRequest, RegisterRequest } from '../api/generated';
import { environment } from '../../../environments/environment';
import { GameBridge } from './game-bridge';
import { TokenStorageService } from './token-storage.service';

/**
 * Owns the front-end auth session.
 *
 * Talks to the BE auth endpoints (contract from #139) and exposes the session
 * as reactive state via signals: `token` for the raw JWT and `isAuthenticated`
 * for guards/UI. The session is hydrated from {@link TokenStorageService} on
 * construction so a page reload keeps the user logged in.
 */
@Injectable({ providedIn: 'root' })
export class AuthService {
  private readonly http = inject(HttpClient);
  private readonly storage = inject(TokenStorageService);
  private readonly onboarding = inject(GameBridge);
  private readonly baseUrl = `${environment.apiBaseUrl}/api/v1/auth`;

  /** Raw JWT, hydrated from storage so the session survives a reload. */
  private readonly _token = signal<string | null>(this.storage.token);
  readonly token = this._token.asReadonly();
  readonly isAuthenticated = computed(() => this._token() !== null);

  // Username comes from AuthResponse (#364): the JWT sub is the user id, so
  // decoding the token would surface "42" instead of "ash_ketchum". Hydrated
  // from storage on construction so trainer-card screens survive a reload.
  private readonly _username = signal<string | null>(this.storage.username);
  readonly username = this._username.asReadonly();

  private readonly _avatar = signal<'MALE' | 'FEMALE'>(this.storage.avatar ?? 'MALE');
  readonly avatar = this._avatar.asReadonly();

  /** Creates a user and auto-logs in (BE returns a JWT on 201). */
  register(credentials: RegisterRequest): Observable<AuthResponse> {
    return this.http
      .post<AuthResponse>(`${this.baseUrl}/register`, credentials)
      .pipe(tap((res) => this.setSession(res)));
  }

  /** Exchanges username + password for a JWT and opens the session. */
  login(credentials: LoginRequest): Observable<AuthResponse> {
    return this.http
      .post<AuthResponse>(`${this.baseUrl}/login`, credentials)
      .pipe(tap((res) => this.setSession(res)));
  }

  /** Closes the session: clears storage and resets the reactive state. */
  logout(): void {
    this.storage.clear();
    this._token.set(null);
    this._username.set(null);
    this._avatar.set('MALE');
    // The session changed: refresh per-user onboarding so the next account
    // starts from its own progress instead of inheriting this one's (#bug).
    this.onboarding.syncOnboardingForCurrentUser();
  }

  /** Updates the username in the session after a successful profile change. */
  updateUsername(username: string): void {
    this.storage.save(this._token() ?? '', username);
    this._username.set(username);
  }

  /** Updates the avatar in the session after a successful profile change. */
  updateAvatar(avatar: 'MALE' | 'FEMALE'): void {
    this.storage.saveAvatar(avatar);
    this._avatar.set(avatar);
    this.onboarding.syncOnboardingForCurrentUser();
  }

  /** Persists the issued token and flips the session to authenticated. */
  private setSession(res: AuthResponse): void {
    if (!res.token) return;
    const username = res.username ?? null;
    const avatar = res.avatar ?? 'MALE';
    this.storage.save(res.token, username);
    this.storage.saveAvatar(avatar);
    this._token.set(res.token);
    this._username.set(username);
    this._avatar.set(avatar);
    // New session (login or register/auto-login): re-read the onboarding flags
    // for THIS user. A fresh account resets to step 1; a returning one resumes.
    this.onboarding.syncOnboardingForCurrentUser();
  }
}
