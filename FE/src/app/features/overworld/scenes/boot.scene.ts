import * as Phaser from 'phaser';

import type { GameBridge, TeleportTarget } from '../../../core/services/game-bridge';

import { GbaLoadingBar } from './loading-bar';
import { queuePewterAssets } from './pewter-assets';

/**
 * Default location when there is no recorded match origin. Real scene key, not
 * a generic overworld, so it matches a GameBridge `TeleportTarget`.
 */
const DEFAULT_FIRST_SCENE: TeleportTarget = 'pewter';

/**
 * BootScene (#232 / FD-10) — replaces the FD-01 placeholder.
 *
 * Preloads the active location's assets (Pewter only — Centro/Gym load lazily on
 * teleport, §2.4) while showing a GBA loading bar, then hands off to the location
 * scene. Phaser calls `create()` automatically once `preload()` finishes, so the
 * transition fires exactly when the bar reaches 100%.
 *
 * On return from a match, honors the {@link GameBridge.consumeMatchOrigin} hint
 * to spawn the player back at the scene they entered the match from (#364).
 */
export class BootScene extends Phaser.Scene {
  private bar?: GbaLoadingBar;

  constructor() {
    super('boot');
  }

  preload(): void {
    // Draw the bar before queuing so the canvas is never empty (hard rule).
    this.bar = new GbaLoadingBar(this);
    this.load.on('progress', (value: number) => this.bar?.setProgress(value));
    this.load.on('complete', () => this.bar?.destroy());

    queuePewterAssets(this.load);
  }

  create(): void {
    // On return from a match: drop the player back inside the origin scene
    // (today only 'gym'). The hand-off carries spawn: 'pewter' so the target
    // map's `spawn_from_pewter` anchor (its entrance door) is used.
    const bridge = this.registry.get('bridge') as GameBridge | undefined;
    const origin = bridge?.consumeMatchOrigin() ?? null;
    const target = origin ?? DEFAULT_FIRST_SCENE;
    this.scene.start(target, { spawn: 'pewter' });
  }
}
