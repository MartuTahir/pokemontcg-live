import { IdleState } from './idle.state';
import { PlayerContext } from './player-context';
import { PlayerState } from './player-state';

/**
 * The player is locked in conversation (FD-12, #234).
 *
 * Entered when a dialog opens (FD-13 NPC interaction drives this via the
 * GameBridge). All movement input is ignored until the dialog closes — at which
 * point control returns to {@link IdleState}, still facing the NPC.
 */
export class TalkingState implements PlayerState {
  constructor(private readonly ctx: PlayerContext) {
    ctx.playIdle(ctx.facing);
  }

  update(): PlayerState {
    if (this.ctx.isDialogActive()) return this;
    return new IdleState(this.ctx);
  }
}
