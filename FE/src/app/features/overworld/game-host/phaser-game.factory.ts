import { Injectable } from '@angular/core';
import * as Phaser from 'phaser';

/**
 * Thin seam over `new Phaser.Game(...)` (issue #230 / FD-01).
 *
 * Booting a real Phaser game spins up a WebGL/Canvas context, which is flaky
 * and slow inside headless Chrome. Routing construction through this injectable
 * lets {@link GameHost} be unit-tested with a fake game (assert `destroy(true)`,
 * resize refresh, single-boot) without ever touching the GPU.
 */
@Injectable({ providedIn: 'root' })
export class PhaserGameFactory {
  create(config: Phaser.Types.Core.GameConfig): Phaser.Game {
    return new Phaser.Game(config);
  }
}
