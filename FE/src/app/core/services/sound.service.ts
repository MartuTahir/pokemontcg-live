import { Injectable, signal } from '@angular/core';

/** localStorage key for the player's sound preference. */
const SOUND_KEY = 'pkm_sound_enabled';

/**
 * Path of the looping overworld theme. Drop the file here (see README of the
 * feature): `FE/public/assets/audio/overworld-theme.mp3`. Until it exists,
 * {@link SoundService.play} just no-ops (the 404 is swallowed), so the toggle
 * works and is persisted regardless.
 */
const THEME_SRC = 'assets/audio/overworld-theme.mp3';

/**
 * Background-music switch for the overworld (settings menu).
 *
 * Holds the on/off preference (persisted per browser) and drives a single
 * looping `HTMLAudioElement`. Playback only starts from a user gesture (the
 * settings toggle), so it never trips the browser autoplay policy; a missing
 * audio file or a blocked play() is swallowed silently.
 */
@Injectable({ providedIn: 'root' })
export class SoundService {
  private audio: HTMLAudioElement | null = null;

  private readonly _enabled = signal(this.read());
  /** Whether the player wants music on. */
  readonly enabled = this._enabled.asReadonly();

  /** Flip the preference and start/stop playback accordingly. */
  toggle(): void {
    this.setEnabled(!this._enabled());
  }

  setEnabled(on: boolean): void {
    this._enabled.set(on);
    try {
      localStorage.setItem(SOUND_KEY, String(on));
    } catch {
      // Storage unavailable (private mode) — keep the in-memory preference.
    }
    if (on) {
      this.play();
    } else {
      this.stop();
    }
  }

  private play(): void {
    const audio = this.ensureAudio();
    // play() returns a promise that rejects on autoplay block or a missing
    // file — swallow it so the UI never throws (same posture as the dialog blip).
    audio?.play().catch(() => undefined);
  }

  private stop(): void {
    this.audio?.pause();
  }

  private ensureAudio(): HTMLAudioElement | null {
    if (this.audio) return this.audio;
    if (typeof Audio === 'undefined') return null;
    const audio = new Audio(THEME_SRC);
    audio.loop = true;
    audio.volume = 0.4;
    this.audio = audio;
    return audio;
  }

  private read(): boolean {
    try {
      return localStorage.getItem(SOUND_KEY) !== 'false';
    } catch {
      return true;
    }
  }
}
