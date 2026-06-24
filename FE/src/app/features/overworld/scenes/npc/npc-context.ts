import { Direction } from '../player/direction';

/**
 * Everything an {@link NpcRoutineStrategy} operates on, abstracted away from
 * Phaser (FD-13) — the NPC mirror of the player's {@link PlayerContext}.
 *
 * Routines never touch a real `Phaser.GameObjects.Sprite`: they read the grid
 * position, query collision and command movement/facing through this seam, so
 * Idle/Patrol/Turn are unit-testable with a plain fake — no game required.
 */
export interface NpcContext {
  /** Logical tile the NPC stands on (integer grid coordinates). */
  gridX: number;
  gridY: number;

  /** Direction the NPC faces (drives the idle frame). */
  facing: Direction;

  /** Pixels per tile (16). */
  readonly tileSize: number;

  /** Current rendered pixel position (equals the grid anchor when still). */
  readonly worldX: number;
  readonly worldY: number;

  /** True when the destination tile blocks movement (collision or out of bounds). */
  isBlocked(tileX: number, tileY: number): boolean;

  /** Land exactly on a tile: updates the grid coords and snaps the sprite. */
  snapToGrid(tileX: number, tileY: number): void;

  /** Move the sprite to an absolute pixel position mid-step (no grid change). */
  moveTo(worldX: number, worldY: number): void;

  /** Turn to face a direction and show its (static) idle frame. */
  face(dir: Direction): void;

  /** Play the looping walk animation for a direction (used while patrolling). */
  playWalk(dir: Direction): void;
}
