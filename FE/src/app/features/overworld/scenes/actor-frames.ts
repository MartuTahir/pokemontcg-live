import * as Phaser from 'phaser';

import { Direction } from './player/direction';

/**
 * Shared sprite-sheet layout for every overworld actor (FD-05).
 *
 * The player (FD-12) and the NPCs (FD-13) ride the SAME 16×24, 12-frame sheet
 * (`[down·A, down·B, down·C, up…, left…, right…]`), so the frame tables and the
 * directional walk-animation registration live here once instead of being
 * copy-pasted per actor. Keeping a single source means a sheet relayout is a
 * one-line change, not a hunt across Player and Npc.
 */

/** Pixels per tile (GBA 16×16 grid). */
export const TILE_SIZE = 16;

/** Looping walk frames per direction — center frame is the standing pose. */
export const WALK_FRAMES: Record<Direction, number[]> = {
  down: [1, 0, 1, 2],
  up: [4, 3, 4, 5],
  left: [7, 6, 7, 8],
  right: [10, 9, 10, 11],
};

/** Idle frame per direction — the center (standing) frame of each row. */
export const IDLE_FRAME: Record<Direction, number> = {
  down: 1,
  up: 4,
  left: 7,
  right: 10,
};

/** Walk-cycle playback rate (frames per second). */
export const WALK_FRAME_RATE = 6;

/** Animation key for a texture's directional walk cycle. */
export function actorAnimKey(textureKey: string, dir: Direction): string {
  return `${textureKey}_walk_${dir}`;
}

/**
 * Registers the four directional walk animations for a texture, once per game.
 *
 * Phaser's AnimationManager is game-global, so the `exists` guard makes this safe
 * to call from every actor and every scene: the first caller for a given texture
 * creates the anims, the rest are no-ops.
 */
export function ensureActorAnimations(scene: Phaser.Scene, textureKey: string): void {
  for (const dir of Object.keys(WALK_FRAMES) as Direction[]) {
    const key = actorAnimKey(textureKey, dir);
    if (scene.anims.exists(key)) continue;
    scene.anims.create({
      key,
      frames: scene.anims.generateFrameNumbers(textureKey, {
        frames: WALK_FRAMES[dir],
      }),
      frameRate: WALK_FRAME_RATE,
      repeat: -1,
    });
  }
}
