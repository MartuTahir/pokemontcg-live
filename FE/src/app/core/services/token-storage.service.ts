import { Injectable } from '@angular/core';

const TOKEN_KEY = 'pkm_auth_token';
// The JWT sub claim carries the user id, not the username, so we persist the
// username alongside the token. Lets trainer-card screens render without an
// extra /me round-trip and survive a reload (#364).
const USERNAME_KEY = 'pkm_auth_username';

/**
 * Owns the persistence of the auth session in the browser.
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

  /** Current username, or `null` if there is no session persisted. */
  get username(): string | null {
    return localStorage.getItem(USERNAME_KEY);
  }

  /** Persists the session (token + username) so it survives a page reload. */
  save(token: string, username: string | null): void {
    localStorage.setItem(TOKEN_KEY, token);
    if (username) {
      localStorage.setItem(USERNAME_KEY, username);
    } else {
      localStorage.removeItem(USERNAME_KEY);
    }
  }

  /** Drops the persisted session. */
  clear(): void {
    localStorage.removeItem(TOKEN_KEY);
    localStorage.removeItem(USERNAME_KEY);
  }
}
