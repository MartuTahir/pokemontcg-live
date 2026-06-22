import { DIRECTION_DELTA } from './direction';
import { PlayerContext } from './player-context';
import { heldDirection, PlayerState } from './player-state';
import { TalkingState } from './talking.state';
import { WalkState } from './walk.state';

/**
 * The player is standing still, waiting for input (FD-12, #234).
 *
 * Each frame it: yields to a dialog, freezes while an overlay is open, and
 * otherwise reads the held direction. Pressing toward a tile always *faces* it
 * (FRLG turn-in-place), but only a free destination starts a {@link WalkState} —
 * a wall leaves the player idle, facing it.
 */
export class IdleState implements PlayerState {
  constructor(private readonly ctx: PlayerContext) {
    ctx.playIdle(ctx.facing);
  }

  update(): PlayerState {
    const ctx = this.ctx;

    if (ctx.isDialogActive()) return new TalkingState(ctx);
    if (!ctx.isInputEnabled()) return this;

    const dir = heldDirection(ctx);
    if (!dir) return this;

    // Turn to face the requested direction even if we can't move there.
    ctx.facing = dir;
    const { dx, dy } = DIRECTION_DELTA[dir];
    if (ctx.isBlocked(ctx.gridX + dx, ctx.gridY + dy)) {
      ctx.playIdle(dir);
      return this;
    }

    return new WalkState(ctx, dir);
  }
}
