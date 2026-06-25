import * as Phaser from 'phaser';

import { GbaLoadingBar } from './loading-bar';
import { queuePewterAssets } from './pewter-assets';

/**
 * Location to boot into. Per the per-location scene architecture, this is a real
 * scene key (it matches a GameBridge `TeleportTarget`), not a generic overworld.
 */
const FIRST_SCENE = 'pewter';

/**
 * BootScene (#232 / FD-10) — replaces the FD-01 placeholder.
 *
 * Preloads the active location's assets (Pewter only — Centro/Gym load lazily on
 * teleport, §2.4) while showing a GBA loading bar, then hands off to the location
 * scene. Phaser calls `create()` automatically once `preload()` finishes, so the
 * transition fires exactly when the bar reaches 100%.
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
    this.scene.start(FIRST_SCENE, { spawn: 'pewter' });
  }
}
