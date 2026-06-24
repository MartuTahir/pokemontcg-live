import { Direction, DIRECTION_DELTA, DIRECTIONS } from '../player/direction';

import { NpcContext } from './npc-context';

/**
 * An NPC behaviour over time (Strategy — FD-13).
 *
 * The scene calls `update(time, delta)` once per frame, exactly like Phaser's
 * own loop, while the player is free to move. The concrete strategy owns the
 * {@link NpcContext} it drives (constructor-injected, the same shape the player's
 * State pattern uses), so swapping a routine never touches the {@link Npc}.
 */
export interface NpcRoutineStrategy {
  update(time: number, delta: number): void;
}

/** Milliseconds to traverse one tile while patrolling (a touch slower than the player). */
export const PATROL_STEP_MS = 220;

/** Default seconds an NPC holds a facing before {@link TurnStrategy} rotates it. */
export const TURN_INTERVAL_MS = 2000;

/**
 * Stands still, fixed facing (FD-13). The professor, the nurse and the table
 * attendant all use this — they greet the player, they don't wander.
 */
export class IdleStrategy implements NpcRoutineStrategy {
  update(): void {
    // Intentionally inert: an idle NPC neither moves nor turns.
  }
}

/**
 * Walks a closed loop of grid waypoints (Strategy — FD-13).
 *
 * Movement is grid-locked like the player's {@link WalkState}: one tile is
 * committed at a time and the sprite interpolates toward it over
 * {@link PATROL_STEP_MS}, snapping exactly onto the cell on arrival. A blocked
 * next tile makes the NPC wait (face it, hold) rather than clip through scenery.
 */
export class PatrolStrategy implements NpcRoutineStrategy {
  private targetIndex: number;
  private originX: number;
  private originY: number;
  private destX: number;
  private destY: number;
  private destTileX: number;
  private destTileY: number;
  private elapsed = 0;
  private moving = false;

  /**
   * @param waypoints Tile coordinates of the loop, in visiting order (≥ 2).
   */
  constructor(
    private readonly ctx: NpcContext,
    private readonly waypoints: readonly { x: number; y: number }[],
    private readonly stepMs = PATROL_STEP_MS,
  ) {
    this.targetIndex = this.nextWaypointIndex(0);
    this.originX = ctx.worldX;
    this.originY = ctx.worldY;
    this.destX = ctx.worldX;
    this.destY = ctx.worldY;
    this.destTileX = ctx.gridX;
    this.destTileY = ctx.gridY;
  }

  update(_time: number, delta: number): void {
    if (this.waypoints.length < 2) return;
    if (!this.moving) {
      this.beginStep();
      if (!this.moving) return;
    }

    this.elapsed += delta;
    const t = Math.min(this.elapsed / this.stepMs, 1);
    this.ctx.moveTo(
      this.originX + (this.destX - this.originX) * t,
      this.originY + (this.destY - this.originY) * t,
    );
    if (t < 1) return;

    // Arrived — land exactly on the cell, settle to idle, decide next frame.
    this.ctx.snapToGrid(this.destTileX, this.destTileY);
    this.ctx.face(this.ctx.facing);
    this.moving = false;
    this.elapsed = 0;
    if (this.atTile(this.waypoints[this.targetIndex])) {
      this.targetIndex = this.nextWaypointIndex(this.targetIndex);
    }
  }

  /** Commits the next one-tile hop toward the current waypoint, if any/free. */
  private beginStep(): void {
    const target = this.waypoints[this.targetIndex];
    const dir = this.stepDirection(target);
    if (!dir) return;

    const { dx, dy } = DIRECTION_DELTA[dir];
    const nextTileX = this.ctx.gridX + dx;
    const nextTileY = this.ctx.gridY + dy;
    if (this.ctx.isBlocked(nextTileX, nextTileY)) {
      this.ctx.face(dir); // wait, facing the wall
      return;
    }

    this.ctx.facing = dir;
    this.ctx.playWalk(dir);
    this.originX = this.ctx.worldX;
    this.originY = this.ctx.worldY;
    this.destX = this.originX + dx * this.ctx.tileSize;
    this.destY = this.originY + dy * this.ctx.tileSize;
    this.destTileX = nextTileX;
    this.destTileY = nextTileY;
    this.elapsed = 0;
    this.moving = true;
  }

  /** The cardinal step that moves one tile toward `target` (vertical wins ties). */
  private stepDirection(target: { x: number; y: number }): Direction | null {
    if (target.y < this.ctx.gridY) return 'up';
    if (target.y > this.ctx.gridY) return 'down';
    if (target.x < this.ctx.gridX) return 'left';
    if (target.x > this.ctx.gridX) return 'right';
    return null;
  }

  private atTile(tile: { x: number; y: number }): boolean {
    return this.ctx.gridX === tile.x && this.ctx.gridY === tile.y;
  }

  /** First waypoint that isn't the tile we already stand on, wrapping the loop. */
  private nextWaypointIndex(from: number): number {
    for (let i = 1; i <= this.waypoints.length; i++) {
      const idx = (from + i) % this.waypoints.length;
      if (!this.atTile(this.waypoints[idx])) return idx;
    }
    return from;
  }
}

/**
 * Rotates the NPC's facing one quarter-turn every {@link TURN_INTERVAL_MS}
 * (Strategy — FD-13). Useful for a lookout that scans the room without walking.
 */
export class TurnStrategy implements NpcRoutineStrategy {
  private elapsed = 0;
  private index: number;

  constructor(
    private readonly ctx: NpcContext,
    private readonly intervalMs = TURN_INTERVAL_MS,
  ) {
    this.index = Math.max(0, DIRECTIONS.indexOf(ctx.facing));
  }

  update(_time: number, delta: number): void {
    this.elapsed += delta;
    if (this.elapsed < this.intervalMs) return;
    this.elapsed -= this.intervalMs;
    this.index = (this.index + 1) % DIRECTIONS.length;
    this.ctx.face(DIRECTIONS[this.index]);
  }
}
