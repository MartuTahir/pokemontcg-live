import { Injectable, computed, inject, signal } from '@angular/core';

import { TokenStorageService } from './token-storage.service';

/** localStorage namespace for the per-user "Pokédex unlocked" flag. */
const UNLOCK_KEY_PREFIX = 'pkm_pokedex_unlocked';

/** localStorage namespace for the per-user "reached the Gym" flag (onboarding). */
const GYM_VISITED_KEY_PREFIX = 'pkm_gym_visited';

/** Optional action rendered next to a specific dialog block. */
export interface DialogAction {
  /** Zero-based index in `DialogPayload.lines` where this action appears. */
  blockIndex: number;
  /** Button text shown to the player. */
  label: string;
}
// Scene the player was at when they entered the current match. Read by BootScene
// to drop them back where they came from on "VOLVER AL MUNDO" instead of always
// at Pewter (#364). Lives in sessionStorage so a reload mid-match still respects
// the origin, but it doesn't outlive the browser tab.
const MATCH_ORIGIN_KEY = 'pkm_match_origin';

/** Payload the scene sends to the UI to render a dialog box (FD-16). */
export interface DialogPayload {
  /** Who is speaking — an NPC id or display name. */
  speaker: string;
  /** Ordered lines to show, one screen at a time. */
  lines: string[];
  /** Optional per-block actions. If omitted, the dialog uses the default hint. */
  actions?: readonly DialogAction[];
  /**
   * Optional callback the UI runs once the last block is dismissed (e.g. the
   * professor passes `() => bridge.unlockPokedex()`). The NPC owns the action;
   * FD-16 only fires it (see game-rules / FD-13).
   */
  onClose?: () => void;
}

/** How the matchmaking overlay (FD-21) should open. */
export type MatchmakingMode = 'browse' | 'create';

/** Overlay that should reopen when the deck builder closes. */
export type DeckBuilderReturnTo = 'matchmaking' | 'pokedex' | null;

/** Pokédex section selected when the overlay opens. */
export type PokedexTab = 'profile' | 'storage' | 'decks';

/** Destinations the teleport can target. */
export type TeleportTarget = 'centro' | 'gym' | 'pewter';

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

  /** Open dialog box, or `null` when none is showing. Scene → UI. */
  private readonly _dialog = signal<DialogPayload | null>(null);
  readonly dialog = this._dialog.asReadonly();

  /** Whether the Pokédex overlay (FD-19) is open. */
  private readonly _pokedexOpen = signal(false);
  readonly pokedexOpen = this._pokedexOpen.asReadonly();

  private readonly _pokedexTab = signal<PokedexTab>('storage');
  readonly pokedexTab = this._pokedexTab.asReadonly();

  /** Active matchmaking mode (FD-21), or `null` when closed. */
  private readonly _matchmaking = signal<MatchmakingMode | null>(null);
  readonly matchmaking = this._matchmaking.asReadonly();

  /** Whether the deck builder overlay (FD-20) is open. */
  private readonly _deckBuilderOpen = signal(false);
  readonly deckBuilderOpen = this._deckBuilderOpen.asReadonly();

  /**
   * Custom close handler registered by the deck builder. When set,
   * `requestClose()` delegates to this instead of calling `closeDeckBuilder()`
   * directly, so the unsaved-changes confirmation dialog is preserved on ESC.
   */
  private _deckBuilderCloseOverride: (() => void) | null = null;

  /** Deck being edited by the builder; null means create a new deck. */
  private readonly _deckBuilderId = signal<number | null>(null);

  /** Overlay to reopen when the deck builder closes (null = return to overworld). */
  private readonly _deckBuilderReturnTo = signal<DeckBuilderReturnTo>(null);
  readonly deckBuilderReturnTo = this._deckBuilderReturnTo.asReadonly();
  readonly deckBuilderId = this._deckBuilderId.asReadonly();

  /** Whether the in-game settings menu (gear / ESC) is open. */
  private readonly _settingsOpen = signal(false);
  readonly settingsOpen = this._settingsOpen.asReadonly();

  /** Pending teleport the scene must perform, or `null`. UI/scene → scene. */
  private readonly _teleportRequest = signal<TeleportTarget | null>(null);
  readonly teleportRequest = this._teleportRequest.asReadonly();

  /**
   * Phaser texture key for the player sprite — reflects the avatar chosen at
   * registration. Updated whenever the session changes via syncOnboardingForCurrentUser.
   */
  private readonly _avatarKey = signal<string>(
    this.tokens.avatar === 'FEMALE' ? 'player_f' : 'player_m',
  );
  readonly avatarKey = this._avatarKey.asReadonly();

  /** Current username of the logged-in player, or null if anonymous. */
  get username(): string | null {
    return this.tokens.username;
  }

  /**
   * Whether the player has unlocked the Pokédex (the professor grants it once).
   * Persisted in localStorage, namespaced per user, so it survives reloads.
   */
  private readonly _pokedexUnlocked = signal(this.readUnlocked());
  readonly pokedexUnlocked = this._pokedexUnlocked.asReadonly();

  /**
   * Whether the player has reached the Gym at least once. Ends the onboarding
   * hints. Persisted per user, like {@link pokedexUnlocked}.
   */
  private readonly _gymVisited = signal(this.readGymVisited());
  readonly gymVisited = this._gymVisited.asReadonly();

  /**
   * Whether the scene should accept player input. Goes `false` while any
   * overlay is open so the player can't walk behind a dialog/menu.
   */
  readonly inputEnabled = computed(
    () =>
      this._dialog() === null &&
      !this._pokedexOpen() &&
      this._matchmaking() === null &&
      !this._deckBuilderOpen() &&
      !this._settingsOpen(),
  );

  // --- Scene → UI ----------------------------------------------------------

  /** NPC interaction: ask the UI to show a dialog box. */
  openDialog(payload: DialogPayload): void {
    this._dialog.set(payload);
  }

  /** Touch input / `P` key: ask the UI to open the Pokédex. */
  openPokedex(tab: PokedexTab = 'storage'): void {
    this._pokedexTab.set(tab);
    this._pokedexOpen.set(true);
  }

  /** Switches the visible Pokédex section without closing the overlay. */
  selectPokedexTab(tab: PokedexTab): void {
    this._pokedexTab.set(tab);
  }

  /** Matchmaking NPC: ask the UI to open the matchmaking overlay. */
  openMatchmaking(mode: MatchmakingMode): void {
    this._matchmaking.set(mode);
  }

  /** Nurse NPC: ask the UI to open the deck builder. */
  openDeckBuilder(deckId: number | null = null, returnTo: DeckBuilderReturnTo = null): void {
    this._deckBuilderId.set(deckId);
    this._deckBuilderReturnTo.set(returnTo);
    this._deckBuilderOpen.set(true);
  }

  /** Gear button / `ESC` on a clear screen: open the in-game settings menu. */
  openSettings(): void {
    this._settingsOpen.set(true);
  }

  // --- UI → Scene ----------------------------------------------------------

  /** UI closed the dialog; the player's TalkingState ends. */
  closeDialog(): void {
    this._dialog.set(null);
  }

  /** UI closed the Pokédex overlay. */
  closePokedex(): void {
    this._pokedexOpen.set(false);
  }

  /** UI closed the matchmaking overlay. */
  closeMatchmaking(): void {
    this._matchmaking.set(null);
  }

  /** UI closed the deck builder overlay. Reopens the return-to overlay if set. */
  closeDeckBuilder(): void {
    const returnTo = this._deckBuilderReturnTo();
    this._deckBuilderOpen.set(false);
    this._deckBuilderId.set(null);
    this._deckBuilderReturnTo.set(null);
    if (returnTo === 'matchmaking') {
      this.openMatchmaking('create');
    } else if (returnTo === 'pokedex') {
      this.openPokedex('decks');
    }
  }

  /** Registers a handler called by `requestClose()` instead of `closeDeckBuilder()`. */
  setDeckBuilderCloseOverride(fn: (() => void) | null): void {
    this._deckBuilderCloseOverride = fn;
  }

  /** UI closed the settings menu. */
  closeSettings(): void {
    this._settingsOpen.set(false);
  }

  // --- Cierre genérico (ESC handler) ---------------------------------------

  /**
   * Cierra el overlay activo más prioritario y devuelve si hubo algo que cerrar
   * (FD-04, #228). Llamado por el shell del overworld al recibir `esc` desde
   * el `InputStrategy` activo.
   *
   * Orden de prioridad: `dialog` (más modal) → `settings` → `matchmaking` →
   * `deckBuilder` → `pokedex` (más liviano). Idempotente: sin overlays abiertos
   * devuelve `false`, que el shell usa para ABRIR el menú de settings con ESC.
   */
  requestClose(): boolean {
    if (this._dialog() !== null) {
      this.closeDialog();
      return true;
    }
    if (this._settingsOpen()) {
      this.closeSettings();
      return true;
    }
    if (this._matchmaking() !== null) {
      this.closeMatchmaking();
      return true;
    }
    if (this._deckBuilderOpen()) {
      if (this._deckBuilderCloseOverride) {
        this._deckBuilderCloseOverride();
      } else {
        this.closeDeckBuilder();
      }
      return true;
    }
    if (this._pokedexOpen()) {
      this.closePokedex();
      return true;
    }
    return false;
  }

  // --- Teleport ------------------------------------------------------------

  /** Request the scene to move the player to another map. */
  requestTeleport(target: TeleportTarget): void {
    this._teleportRequest.set(target);
  }

  /** Scene calls this once it has performed the pending teleport. */
  consumeTeleport(): void {
    this._teleportRequest.set(null);
  }

  // --- Persistent state ----------------------------------------------------

  /** The professor calls this when his intro dialog ends. Persists per user. */
  unlockPokedex(): void {
    this._pokedexUnlocked.set(true);
    localStorage.setItem(this.storageKey(), 'true');
  }

  // --- Match origin --------------------------------------------------------

  /**
   * Records the overworld scene the player was at when entering a match, so
   * `BootScene` can spawn them back there on return (#364). Survives a reload
   * via sessionStorage but is scoped to the browser tab.
   */
  setMatchOrigin(target: TeleportTarget): void {
    sessionStorage.setItem(MATCH_ORIGIN_KEY, target);
  }

  /**
   * Reads the recorded match origin and clears it in one shot, so the next
   * `/overworld` arrival uses it exactly once and unrelated reloads fall back
   * to the default first scene.
   */
  consumeMatchOrigin(): TeleportTarget | null {
    const value = sessionStorage.getItem(MATCH_ORIGIN_KEY);
    if (value === null) return null;
    sessionStorage.removeItem(MATCH_ORIGIN_KEY);
    return value as TeleportTarget;
  }

  /** The Gym scene calls this on first entry; ends the onboarding hints. */
  markGymVisited(): void {
    this._gymVisited.set(true);
    localStorage.setItem(this.gymKey(), 'true');
  }

  /**
   * Re-reads the persisted onboarding flags for the *current* user.
   *
   * This service is a root singleton, so its in-memory signals are seeded once
   * at construction. When the authenticated user changes through a soft (no
   * page reload) navigation — login, register/auto-login or logout — the signals
   * would otherwise keep the *previous* user's progress. {@link AuthService}
   * calls this on every session change so the onboarding state always matches
   * the active user: a brand-new account has no persisted flags and resets to
   * step 1, while a returning account resumes where it left off.
   */
  syncOnboardingForCurrentUser(): void {
    this._pokedexUnlocked.set(this.readUnlocked());
    this._gymVisited.set(this.readGymVisited());
    this._avatarKey.set(this.tokens.avatar === 'FEMALE' ? 'player_f' : 'player_m');
  }

  /** Reads the persisted flag for the current user on construction. */
  private readUnlocked(): boolean {
    return localStorage.getItem(this.storageKey()) === 'true';
  }

  private readGymVisited(): boolean {
    return localStorage.getItem(this.gymKey()) === 'true';
  }

  /** Per-user localStorage key, derived from the JWT `sub` claim. */
  private storageKey(): string {
    return `${UNLOCK_KEY_PREFIX}:${this.userId()}`;
  }

  private gymKey(): string {
    return `${GYM_VISITED_KEY_PREFIX}:${this.userId()}`;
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
