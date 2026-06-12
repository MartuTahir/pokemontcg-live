import { Injectable } from '@angular/core';

/** Single key under which the JWT lives in web storage. */
const TOKEN_KEY = 'pkm_auth_token';

/**
 * Owns the persistence of the auth token in the browser.
 *
 * Isolated from `AuthService` so the storage mechanism (localStorage today,
 * sessionStorage or a cookie tomorrow) can change without touching the auth
 * logic, and so it can be trivially stubbed in tests.
 */
@Injectable({ providedIn: 'root' })
export class TokenStorageService {
  /** Current token, or `null` if there is no session persisted. */
  get token(): string | null {
    return localStorage.getItem(TOKEN_KEY);
  }

  /** Persists the token so the session survives a page reload. */
  save(token: string): void {
    localStorage.setItem(TOKEN_KEY, token);
  }

  /** Drops the persisted session. */
  clear(): void {
    localStorage.removeItem(TOKEN_KEY);
  }
}
