import { Direction, DIRECTIONS } from './direction';
import { PlayerContext } from './player-context';

/**
 * One node of the player's State pattern (FD-12, #234).
 *
 * `update` is called once per frame with the elapsed milliseconds and returns
 * the state for the next frame — `this` to stay, or a new instance to
 * transition. States are immutable-ish: a transition constructs the next state,
 * whose constructor runs its `enter` side effects (play an animation, etc.).
 */
export interface PlayerState {
  update(delta: number): PlayerState;
}

/**
 * The highest-priority movement direction currently held, or `null` if none.
 * Shared by Idle and Walk so the "which way is the player asking to go?" rule
 * lives in exactly one place.
 */
export function heldDirection(ctx: PlayerContext): Direction | null {
  for (const dir of DIRECTIONS) {
    if (ctx.inputStrategy.isDown(dir)) return dir;
  }
  return null;
}
