import { Direction, DIRECTION_DELTA } from './direction';
import { IdleState } from './idle.state';
import { PlayerContext } from './player-context';
import { heldDirection, PlayerState } from './player-state';

/** Milliseconds to traverse one 16px tile (≈ FRLG walking cadence). */
export const STEP_DURATION_MS = 180;

/**
 * The player is sliding one tile in a fixed direction (FD-12, #234).
 *
 * Movement is grid-locked: the target cell is committed on `enter` and the
 * sprite interpolates toward it over {@link STEP_DURATION_MS}. On arrival the
 * sprite snaps exactly onto the cell (never a non-multiple of 16) and decides
 * what is next — chain another step if a direction is still held and free,
 * otherwise fall back to {@link IdleState}.
 */
export class WalkState implements PlayerState {
  private readonly originX: number;
  private readonly originY: number;
  private readonly targetX: number;
  private readonly targetY: number;
  private readonly targetTileX: number;
  private readonly targetTileY: number;
  private elapsed = 0;

  constructor(
    private readonly ctx: PlayerContext,
    private readonly dir: Direction,
  ) {
    const { dx, dy } = DIRECTION_DELTA[dir];
    this.originX = ctx.worldX;
    this.originY = ctx.worldY;
    this.targetX = this.originX + dx * ctx.tileSize;
    this.targetY = this.originY + dy * ctx.tileSize;
    this.targetTileX = ctx.gridX + dx;
    this.targetTileY = ctx.gridY + dy;

    ctx.facing = dir;
    ctx.playWalk(dir);
  }

  update(delta: number): PlayerState {
    this.elapsed += delta;
    const t = Math.min(this.elapsed / STEP_DURATION_MS, 1);
    this.ctx.moveTo(
      this.originX + (this.targetX - this.originX) * t,
      this.originY + (this.targetY - this.originY) * t,
    );

    if (t < 1) return this;

    // Arrived — land exactly on the destination cell.
    this.ctx.snapToGrid(this.targetTileX, this.targetTileY);

    // Only keep moving while input is enabled (an overlay freezes us here).
    if (this.ctx.isInputEnabled()) {
      const next = heldDirection(this.ctx);
      if (next) {
        this.ctx.facing = next;
        const { dx, dy } = DIRECTION_DELTA[next];
        if (!this.ctx.isBlocked(this.ctx.gridX + dx, this.ctx.gridY + dy)) {
          return new WalkState(this.ctx, next);
        }
      }
    }

    return new IdleState(this.ctx);
  }
}
