import * as Phaser from 'phaser';

/**
 * Placeholder boot scene for FD-01 (issue #230).
 *
 * It only proves the canvas mounts and the render loop runs. FD-10 replaces it
 * with real asset preloading + a loading bar. Per the issue's hard rules, this
 * scene loads NO assets and registers NO input listeners — assets belong to
 * FD-10 (BootScene/preload) and input to FD-04 (InputStrategy).
 */
export class BootScene extends Phaser.Scene {
  constructor() {
    super('boot');
  }

  create(): void {
    const { width, height } = this.scale;
    this.cameras.main.setBackgroundColor('#1a1a2e');
    this.add
      .text(width / 2, height / 2, 'OVERWORLD', {
        fontFamily: 'monospace',
        fontSize: '16px',
        color: '#ffffff',
      })
      .setOrigin(0.5);
  }
}
