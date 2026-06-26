import { TestBed } from '@angular/core/testing';

import { GameBridge } from './game-bridge';

/** TOKEN_KEY used by TokenStorageService — kept in sync for the per-user test. */
const TOKEN_KEY = 'pkm_auth_token';

describe('GameBridge', () => {
  /** Builds the singleton lazily so tests can seed localStorage first. */
  function bridge(): GameBridge {
    return TestBed.inject(GameBridge);
  }

  beforeEach(() => {
    localStorage.clear();
    TestBed.configureTestingModule({});
  });

  afterEach(() => {
    localStorage.clear();
    sessionStorage.clear();
  });

  it('starts with input enabled and nothing open', () => {
    const b = bridge();
    expect(b.inputEnabled()).toBeTrue();
    expect(b.dialog()).toBeNull();
    expect(b.pokedexOpen()).toBeFalse();
  });

  it('openDialog updates the dialog signal', () => {
    const b = bridge();
    const payload = { speaker: 'Profesor', lines: ['Hola', 'Bienvenido'] };

    b.openDialog(payload);

    expect(b.dialog()).toEqual(payload);
  });

  it('disables input while a dialog is open and re-enables on close', () => {
    const b = bridge();

    b.openDialog({ speaker: 'NPC', lines: ['...'] });
    expect(b.inputEnabled()).toBeFalse();

    b.closeDialog();
    expect(b.dialog()).toBeNull();
    expect(b.inputEnabled()).toBeTrue();
  });

  it('toggles the Pokédex overlay and pauses input', () => {
    const b = bridge();

    b.openPokedex('decks');
    expect(b.pokedexOpen()).toBeTrue();
    expect(b.pokedexTab()).toBe('decks');
    expect(b.inputEnabled()).toBeFalse();

    b.selectPokedexTab('profile');
    expect(b.pokedexTab()).toBe('profile');

    b.closePokedex();
    expect(b.pokedexOpen()).toBeFalse();
    expect(b.inputEnabled()).toBeTrue();
  });

  it('opens and closes matchmaking with the requested mode', () => {
    const b = bridge();

    b.openMatchmaking('create');
    expect(b.matchmaking()).toBe('create');
    expect(b.inputEnabled()).toBeFalse();

    b.closeMatchmaking();
    expect(b.matchmaking()).toBeNull();
  });

  it('toggles the deck builder overlay', () => {
    const b = bridge();

    b.openDeckBuilder(7);
    expect(b.deckBuilderOpen()).toBeTrue();
    expect(b.deckBuilderId()).toBe(7);
    expect(b.deckBuilderReturnTo()).toBeNull();
    expect(b.inputEnabled()).toBeFalse();

    b.closeDeckBuilder();
    expect(b.deckBuilderOpen()).toBeFalse();
    expect(b.deckBuilderId()).toBeNull();
    expect(b.deckBuilderReturnTo()).toBeNull();
  });

  describe('closeDeckBuilder — returnTo matrix', () => {
    it('vuelve al overworld cuando returnTo es null (flujo enfermera)', () => {
      const b = bridge();
      b.openDeckBuilder(null, null);
      b.closeDeckBuilder();

      expect(b.deckBuilderOpen()).toBeFalse();
      expect(b.matchmaking()).toBeNull();
      expect(b.pokedexOpen()).toBeFalse();
    });

    it('reabre matchmaking en create cuando returnTo es "matchmaking"', () => {
      const b = bridge();
      b.openDeckBuilder(null, 'matchmaking');
      b.closeDeckBuilder();

      expect(b.deckBuilderOpen()).toBeFalse();
      expect(b.matchmaking()).toBe('create');
      expect(b.deckBuilderReturnTo()).toBeNull();
    });

    it('reabre pokédex en decks cuando returnTo es "pokedex"', () => {
      const b = bridge();
      b.openDeckBuilder(5, 'pokedex');
      b.closeDeckBuilder();

      expect(b.deckBuilderOpen()).toBeFalse();
      expect(b.pokedexOpen()).toBeTrue();
      expect(b.pokedexTab()).toBe('decks');
      expect(b.deckBuilderReturnTo()).toBeNull();
    });

    it('limpia returnTo después de cerrar', () => {
      const b = bridge();
      b.openDeckBuilder(null, 'matchmaking');
      b.closeDeckBuilder();
      expect(b.deckBuilderReturnTo()).toBeNull();
    });
  });

  it('queues a teleport request and clears it once consumed', () => {
    const b = bridge();

    b.requestTeleport('gym');
    expect(b.teleportRequest()).toBe('gym');

    b.consumeTeleport();
    expect(b.teleportRequest()).toBeNull();
  });

  it('unlockPokedex persists to localStorage and flips the signal', () => {
    const b = bridge();
    expect(b.pokedexUnlocked()).toBeFalse();

    b.unlockPokedex();

    expect(b.pokedexUnlocked()).toBeTrue();
    expect(localStorage.getItem('pkm_pokedex_unlocked:anon')).toBe('true');
  });

  it('hydrates pokedexUnlocked from a previous session', () => {
    localStorage.setItem('pkm_pokedex_unlocked:anon', 'true');

    expect(bridge().pokedexUnlocked()).toBeTrue();
  });

  it('namespaces the persisted flag per user (JWT sub)', () => {
    const jwt = `h.${btoa(JSON.stringify({ sub: '42' }))}.s`;
    localStorage.setItem(TOKEN_KEY, jwt);

    bridge().unlockPokedex();

    expect(localStorage.getItem('pkm_pokedex_unlocked:42')).toBe('true');
    expect(localStorage.getItem('pkm_pokedex_unlocked:anon')).toBeNull();
  });

  describe('syncOnboardingForCurrentUser (per-user reset/resume)', () => {
    /** Builds a JWT whose `sub` claim is `id` (only the payload matters here). */
    const tokenFor = (id: string) => `h.${btoa(JSON.stringify({ sub: id }))}.s`;

    it('resets onboarding for a brand-new user and resumes for a returning one', () => {
      // User 1 finished step 1 (Pokédex unlocked) in a past session.
      localStorage.setItem(TOKEN_KEY, tokenFor('1'));
      localStorage.setItem('pkm_pokedex_unlocked:1', 'true');
      const b = bridge();
      expect(b.pokedexUnlocked()).toBeTrue(); // user 1 resumes their progress

      // Switch to a brand-new user 2 with no persisted progress. Without a
      // refresh the singleton would keep user 1's unlocked flag (the bug).
      localStorage.setItem(TOKEN_KEY, tokenFor('2'));
      b.syncOnboardingForCurrentUser();
      expect(b.pokedexUnlocked()).toBeFalse(); // onboarding reset for the new user

      // Back to user 1: their saved progress is restored.
      localStorage.setItem(TOKEN_KEY, tokenFor('1'));
      b.syncOnboardingForCurrentUser();
      expect(b.pokedexUnlocked()).toBeTrue();
    });

    it('refreshes the gym-visited flag for the current user too', () => {
      localStorage.setItem(TOKEN_KEY, tokenFor('1'));
      localStorage.setItem('pkm_gym_visited:1', 'true');
      const b = bridge();
      expect(b.gymVisited()).toBeTrue();

      localStorage.setItem(TOKEN_KEY, tokenFor('2'));
      b.syncOnboardingForCurrentUser();
      expect(b.gymVisited()).toBeFalse();
    });
  });

  describe('match origin (#364)', () => {
    it('returns null when no origin has been recorded', () => {
      expect(bridge().consumeMatchOrigin()).toBeNull();
    });

    it('persists the recorded origin in sessionStorage', () => {
      bridge().setMatchOrigin('gym');
      expect(sessionStorage.getItem('pkm_match_origin')).toBe('gym');
    });

    it('consumeMatchOrigin returns the value once and clears it', () => {
      const b = bridge();
      b.setMatchOrigin('gym');
      expect(b.consumeMatchOrigin()).toBe('gym');
      expect(b.consumeMatchOrigin()).toBeNull();
    });
  });

  describe('requestClose (FD-04 / #228)', () => {
    it('returns false when nothing is open', () => {
      expect(bridge().requestClose()).toBeFalse();
    });

    it('closes the dialog first when one is open', () => {
      const b = bridge();
      b.openDialog({ speaker: 'NPC', lines: ['hola'] });
      b.openPokedex();

      expect(b.requestClose()).toBeTrue();
      expect(b.dialog()).toBeNull();
      expect(b.pokedexOpen()).toBeTrue(); // pokedex sigue abierta, dialog tenia prioridad
    });

    it('closes matchmaking before deck-builder and pokedex', () => {
      const b = bridge();
      b.openMatchmaking('browse');
      b.openDeckBuilder();
      b.openPokedex();

      expect(b.requestClose()).toBeTrue();
      expect(b.matchmaking()).toBeNull();
      expect(b.deckBuilderOpen()).toBeTrue();
      expect(b.pokedexOpen()).toBeTrue();
    });

    it('closes deck-builder before pokedex', () => {
      const b = bridge();
      b.openDeckBuilder();
      b.openPokedex();

      expect(b.requestClose()).toBeTrue();
      expect(b.deckBuilderOpen()).toBeFalse();
      expect(b.pokedexOpen()).toBeTrue();
    });

    it('closes pokedex when it is the only overlay open', () => {
      const b = bridge();
      b.openPokedex();

      expect(b.requestClose()).toBeTrue();
      expect(b.pokedexOpen()).toBeFalse();
    });

    it('is idempotent — calling repeatedly closes one overlay per call', () => {
      const b = bridge();
      b.openDeckBuilder();
      b.openPokedex();

      expect(b.requestClose()).toBeTrue();
      expect(b.requestClose()).toBeTrue();
      expect(b.requestClose()).toBeFalse();
      expect(b.deckBuilderOpen()).toBeFalse();
      expect(b.pokedexOpen()).toBeFalse();
    });
  });
});
