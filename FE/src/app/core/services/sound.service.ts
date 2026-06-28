import { Injectable, effect, inject, signal } from '@angular/core';

import { MatchStateService } from './match-state.service';

const SOUND_KEY  = 'pkm_sound_enabled';
const TRACK_KEY  = 'pkm_sound_track';
const VOLUME_KEY = 'pkm_sound_volume';

const DEFAULT_VOLUME = 0.3;
const DEFAULT_TRACK  = 'overworld1';

const BATTLE_SRC = 'assets/audio/battle.mp3';
const WINNER_SRC = 'assets/audio/winner.mp3';

export interface MusicTrack {
  id: string;
  label: string;
  src: string;
}

export const MUSIC_TRACKS: MusicTrack[] = [
  { id: 'overworld1', label: 'Overworld Theme 1', src: 'assets/audio/overworld1.mp3' },
  { id: 'overworld2', label: 'Overworld Theme 2', src: 'assets/audio/overworld2.mp3' },
  { id: 'overworld3', label: 'Overworld Theme 3', src: 'assets/audio/overworld3.mp3' },
];

/**
 * Background-music manager for the overworld and match screens.
 *
 * Overworld tracks are user-selectable from settings and persist in
 * localStorage. Contextual tracks (battle, winner) are triggered automatically
 * by match state and override the overworld track while active.
 *
 * Playback only starts from a user gesture to avoid browser autoplay blocks;
 * a missing file or blocked play() is swallowed silently.
 */
@Injectable({ providedIn: 'root' })
export class SoundService {
  private readonly matchState = inject(MatchStateService);

  private overworldAudio: HTMLAudioElement | null = null;
  private contextualAudio: HTMLAudioElement | null = null;

  private readonly _enabled      = signal(this.readBool(SOUND_KEY, true));
  private readonly _currentTrack = signal(this.readTrack());
  private readonly _volume       = signal(this.readVolume());

  readonly enabled      = this._enabled.asReadonly();
  readonly currentTrack = this._currentTrack.asReadonly();
  readonly volume       = this._volume.asReadonly();

  readonly tracks = MUSIC_TRACKS;

  constructor() {
    effect(() => {
      const connected = this.matchState.isConnected();
      const winner    = this.matchState.state()?.winner ?? null;

      if (!this._enabled()) return;

      if (!connected) {
        this.stopContextual();
        this.playOverworld();
        return;
      }

      const youSlot = this.matchState.state()?.youSlot;
      if (winner !== null && winner === youSlot) {
        this.playContextualSrc(WINNER_SRC, false);
        return;
      }

      this.playContextualSrc(BATTLE_SRC, true);
    });

    // Browsers block audio until the first user gesture. We register one-shot
    // listeners so the overworld theme starts on the very first interaction
    // without requiring the player to open settings.
    if (typeof document !== 'undefined') {
      const resume = () => {
        if (this._enabled() && !this.matchState.isConnected()) this.playOverworld();
      };
      document.addEventListener('click',   resume, { once: true, capture: true });
      document.addEventListener('keydown', resume, { once: true, capture: true });
    }
  }

  toggle(): void {
    this.setEnabled(!this._enabled());
  }

  setEnabled(on: boolean): void {
    this._enabled.set(on);
    this.persist(SOUND_KEY, String(on));
    if (on) {
      if (this.matchState.isConnected()) {
        this.playContextualSrc(BATTLE_SRC, true);
      } else {
        this.playOverworld();
      }
    } else {
      this.overworldAudio?.pause();
      this.contextualAudio?.pause();
    }
  }

  setTrack(id: string): void {
    const track = MUSIC_TRACKS.find(t => t.id === id);
    if (!track || track.id === this._currentTrack().id) return;

    this._currentTrack.set(track);
    this.persist(TRACK_KEY, id);

    this.destroyOverworldAudio();
    if (this._enabled() && !this.matchState.isConnected()) this.playOverworld();
  }

  setVolume(value: number): void {
    const clamped = Math.max(0, Math.min(1, value));
    this._volume.set(clamped);
    this.persist(VOLUME_KEY, String(clamped));
    if (this.overworldAudio)  this.overworldAudio.volume  = clamped;
    if (this.contextualAudio) this.contextualAudio.volume = clamped;
  }

  // ── Overworld audio ────────────────────────────────────────────────────────

  private playOverworld(): void {
    this.ensureOverworldAudio()?.play().catch(() => undefined);
  }

  private ensureOverworldAudio(): HTMLAudioElement | null {
    if (this.overworldAudio) return this.overworldAudio;
    if (typeof Audio === 'undefined') return null;
    const audio = new Audio(this._currentTrack().src);
    audio.loop   = true;
    audio.volume = this._volume();
    this.overworldAudio = audio;
    return audio;
  }

  private destroyOverworldAudio(): void {
    this.overworldAudio?.pause();
    this.overworldAudio = null;
  }

  // ── Contextual audio (battle / winner) ────────────────────────────────────

  private playContextualSrc(src: string, loop: boolean): void {
    if (typeof Audio === 'undefined') return;

    const isSameSrc = this.contextualAudio?.src.endsWith(src);
    if (isSameSrc && !this.contextualAudio?.paused) return;

    this.stopContextual();
    this.overworldAudio?.pause();

    const audio = new Audio(src);
    audio.loop   = loop;
    audio.volume = this._volume();
    this.contextualAudio = audio;
    audio.play().catch(() => undefined);
  }

  private stopContextual(): void {
    this.contextualAudio?.pause();
    this.contextualAudio = null;
  }

  // ── Persistence helpers ────────────────────────────────────────────────────

  private readBool(key: string, fallback: boolean): boolean {
    try {
      const val = localStorage.getItem(key);
      return val === null ? fallback : val !== 'false';
    } catch {
      return fallback;
    }
  }

  private readTrack(): MusicTrack {
    try {
      const id = localStorage.getItem(TRACK_KEY) ?? DEFAULT_TRACK;
      return MUSIC_TRACKS.find(t => t.id === id) ?? MUSIC_TRACKS[0];
    } catch {
      return MUSIC_TRACKS[0];
    }
  }

  private readVolume(): number {
    try {
      const raw = localStorage.getItem(VOLUME_KEY);
      if (raw === null) return DEFAULT_VOLUME;
      const parsed = parseFloat(raw);
      return isNaN(parsed) ? DEFAULT_VOLUME : Math.max(0, Math.min(1, parsed));
    } catch {
      return DEFAULT_VOLUME;
    }
  }

  private persist(key: string, value: string): void {
    try {
      localStorage.setItem(key, value);
    } catch {
      // Storage unavailable (private mode) — keep in-memory state.
    }
  }
}
