import { Injectable, inject, signal } from '@angular/core';

import { TokenStorageService } from './token-storage.service';

/** localStorage namespace for the per-user "Pokédex unlocked" flag. */
const UNLOCK_KEY_PREFIX = 'pkm_pokedex_unlocked';

/**
 * Singleton bridge between the Phaser scene and the Angular DOM UI (FD-03).
 *
 * Phaser and the UI never touch each other directly: the scene emits intent
 * through the signals below and the UI reacts, and vice-versa (Observer). This
 * service only coordinates state — it never talks HTTP.
 */
@Injectable({ providedIn: 'root' })
export class GameBridge {
  private readonly tokens = inject(TokenStorageService);

  /**
   * Whether the player has unlocked the Pokédex (the professor grants it once).
   * Persisted in localStorage, namespaced per user, so it survives reloads.
   */
  private readonly _pokedexUnlocked = signal(this.readUnlocked());
  readonly pokedexUnlocked = this._pokedexUnlocked.asReadonly();

  /** The professor calls this when his intro dialog ends. Persists per user. */
  unlockPokedex(): void {
    this._pokedexUnlocked.set(true);
    localStorage.setItem(this.storageKey(), 'true');
  }

  /** Reads the persisted flag for the current user on construction. */
  private readUnlocked(): boolean {
    return localStorage.getItem(this.storageKey()) === 'true';
  }

  /** Per-user localStorage key, derived from the JWT `sub` claim. */
  private storageKey(): string {
    return `${UNLOCK_KEY_PREFIX}:${this.userId()}`;
  }

  /** Extracts a stable user id from the JWT, or `'anon'` when unavailable. */
  private userId(): string {
    const token = this.tokens.token;
    if (!token) return 'anon';
    try {
      const payload = JSON.parse(atob(token.split('.')[1] ?? ''));
      return String(payload.sub ?? 'anon');
    } catch {
      return 'anon';
    }
  }
}
