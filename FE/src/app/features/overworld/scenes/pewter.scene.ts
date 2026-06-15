import * as Phaser from 'phaser';

/**
 * PewterScene (key `'pewter'`) — stub for FD-10.
 *
 * FD-11 fills this with the real tilemap rendering; the assets are already in
 * cache (BootScene preloaded them). Kept minimal so the BootScene → location
 * transition works without error (issue #232 DoD). The key matches the
 * GameBridge `TeleportTarget`, so FD-14 teleports here by the same name.
 */
export class PewterScene extends Phaser.Scene {
  constructor() {
    super('pewter');
  }

  create(): void {
    this.add
      .text(this.scale.width / 2, this.scale.height / 2, 'PEWTER CITY', {
        fontFamily: 'Silkscreen, monospace',
        fontSize: '12px',
        color: '#20283a',
      })
      .setOrigin(0.5);
  }
}
