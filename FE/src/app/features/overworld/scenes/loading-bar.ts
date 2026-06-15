import * as Phaser from 'phaser';

import { gbaColor, gbaColorCss } from './gba-palette';

/**
 * GBA-styled loading bar drawn inside Phaser (#232 / FD-10).
 *
 * Drawn on the canvas (not as a DOM overlay) so it respects hard rule 5 — no
 * Angular boxes inside the canvas. Colors come from the design-system tokens via
 * {@link gbaColor}; the fallbacks below mirror `_tokens.scss` and are used only
 * if the CSS vars can't be read.
 */

const FALLBACK = {
  bg: 0xe7eefb, // --box-bg-bottom
  track: 0xeef3fb, // --bar-bg
  fill: 0xf6b800, // --accent-gold
  border: 0x2b3550, // --box-border
  ink: '#20283a', // --box-ink
};

const BAR_HEIGHT = 10;
const BAR_WIDTH_RATIO = 0.6;

/** Fill width in px for progress [0..1] over a track of `trackWidth` px. Pure. */
export function fillWidth(progress: number, trackWidth: number): number {
  const clamped = Math.min(1, Math.max(0, progress));
  return Math.round(clamped * trackWidth);
}

export class GbaLoadingBar {
  private readonly fill: Phaser.GameObjects.Graphics;
  private readonly track: Phaser.GameObjects.Graphics;
  private readonly label: Phaser.GameObjects.Text;
  private readonly x: number;
  private readonly y: number;
  private readonly w: number;

  constructor(scene: Phaser.Scene) {
    const cam = scene.cameras.main;
    this.w = Math.floor(cam.width * BAR_WIDTH_RATIO);
    this.x = Math.floor((cam.width - this.w) / 2);
    this.y = Math.floor(cam.height / 2);

    cam.setBackgroundColor(gbaColor('--box-bg-bottom', FALLBACK.bg));

    this.track = scene.add.graphics();
    this.track.fillStyle(gbaColor('--bar-bg', FALLBACK.track));
    this.track.fillRect(this.x, this.y, this.w, BAR_HEIGHT);
    this.track.lineStyle(1, gbaColor('--box-border', FALLBACK.border));
    this.track.strokeRect(this.x, this.y, this.w, BAR_HEIGHT);

    this.fill = scene.add.graphics();

    this.label = scene.add
      .text(cam.width / 2, this.y - 12, '0%', {
        fontFamily: 'Silkscreen, monospace',
        fontSize: '10px',
        color: gbaColorCss('--box-ink', FALLBACK.ink),
      })
      .setOrigin(0.5);
  }

  /** Update the fill and the % label for progress in [0..1]. */
  setProgress(progress: number): void {
    this.fill.clear();
    this.fill.fillStyle(gbaColor('--accent-gold', FALLBACK.fill));
    this.fill.fillRect(this.x, this.y, fillWidth(progress, this.w), BAR_HEIGHT);
    this.label.setText(`${Math.round(Math.min(1, Math.max(0, progress)) * 100)}%`);
  }

  destroy(): void {
    this.track.destroy();
    this.fill.destroy();
    this.label.destroy();
  }
}
