import { EMPTY, Observable } from 'rxjs';

import { InputAction } from '../../../../core/input/input-action';
import { InputStrategy } from '../../../../core/input/input-strategy';

import { Direction } from './direction';
import { IdleState } from './idle.state';
import { PlayerContext } from './player-context';
import { TalkingState } from './talking.state';
import { STEP_DURATION_MS, WalkState } from './walk.state';

/** InputStrategy double driven by a simple held-keys set. */
class FakeInput implements InputStrategy {
  readonly held = new Set<InputAction>();
  readonly presses$: Observable<InputAction> = EMPTY;

  hold(action: InputAction): void {
    this.held.add(action);
  }

  isDown(action: InputAction): boolean {
    return this.held.has(action);
  }
  justPressed(): boolean {
    return false;
  }
  update(): void {
    /* no-op */
  }
  destroy(): void {
    /* no-op */
  }
}

interface Spied {
  walks: Direction[];
  idles: Direction[];
  moves: [number, number][];
  snaps: [number, number][];
}

const TILE = 16;

function makeCtx(opts?: {
  gridX?: number;
  gridY?: number;
  facing?: Direction;
  blocked?: (x: number, y: number) => boolean;
  inputEnabled?: boolean;
  dialogActive?: boolean;
}): { ctx: PlayerContext; input: FakeInput; spied: Spied } {
  const input = new FakeInput();
  const spied: Spied = { walks: [], idles: [], moves: [], snaps: [] };
  const inputEnabled = opts?.inputEnabled ?? true;
  const dialogActive = opts?.dialogActive ?? false;

  const ctx: PlayerContext = {
    inputStrategy: input,
    gridX: opts?.gridX ?? 5,
    gridY: opts?.gridY ?? 5,
    facing: opts?.facing ?? 'down',
    tileSize: TILE,
    worldX: (opts?.gridX ?? 5) * TILE,
    worldY: (opts?.gridY ?? 5) * TILE,
    isBlocked: opts?.blocked ?? (() => false),
    isInputEnabled: () => inputEnabled,
    isDialogActive: () => dialogActive,
    snapToGrid(tileX, tileY) {
      this.gridX = tileX;
      this.gridY = tileY;
      (this as { worldX: number }).worldX = tileX * TILE;
      (this as { worldY: number }).worldY = tileY * TILE;
      spied.snaps.push([tileX, tileY]);
    },
    moveTo(x, y) {
      (this as { worldX: number }).worldX = x;
      (this as { worldY: number }).worldY = y;
      spied.moves.push([x, y]);
    },
    playWalk(dir) {
      spied.walks.push(dir);
    },
    playIdle(dir) {
      spied.idles.push(dir);
    },
  };

  return { ctx, input, spied };
}

describe('Player State machine (#234 / FD-12)', () => {
  describe('IdleState', () => {
    it('transitions to WalkState when a direction is pressed toward a free tile', () => {
      const { ctx, input } = makeCtx();
      input.hold('right');

      const next = new IdleState(ctx).update();

      expect(next).toBeInstanceOf(WalkState);
      expect(ctx.facing).toBe('right');
    });

    it('stays idle facing the direction when the target tile is blocked', () => {
      const { ctx, input, spied } = makeCtx({
        gridX: 5,
        blocked: (x, y) => x === 6 && y === 5, // the tile to the right
      });
      input.hold('right');

      const idle = new IdleState(ctx);
      const next = idle.update();

      expect(next).toBe(idle); // no transition
      expect(ctx.facing).toBe('right'); // but still turns to face the wall
      expect(ctx.gridX).toBe(5); // never moved
      expect(spied.idles).toContain('right');
    });

    it('does nothing while no direction is held', () => {
      const { ctx, spied } = makeCtx();
      const idle = new IdleState(ctx);

      expect(idle.update()).toBe(idle);
      expect(spied.walks).toEqual([]);
    });

    it('does not move while input is disabled by an open overlay', () => {
      const { ctx, input, spied } = makeCtx({ inputEnabled: false });
      input.hold('right');

      const idle = new IdleState(ctx);
      expect(idle.update()).toBe(idle);
      expect(spied.walks).toEqual([]);
      expect(ctx.gridX).toBe(5);
    });

    it('enters TalkingState when a dialog is active', () => {
      const { ctx } = makeCtx({ dialogActive: true });
      expect(new IdleState(ctx).update()).toBeInstanceOf(TalkingState);
    });
  });

  describe('WalkState', () => {
    it('interpolates and snaps onto the next cell after one full step', () => {
      const { ctx, spied } = makeCtx({ gridX: 5, gridY: 5 });

      const walk = new WalkState(ctx, 'right');
      expect(spied.walks).toEqual(['right']);

      // Half a step — still walking, sprite is mid-tile.
      const mid = walk.update(STEP_DURATION_MS / 2);
      expect(mid).toBe(walk);
      expect(ctx.worldX).toBeCloseTo(5 * TILE + TILE / 2, 5);

      // Remaining time completes the step.
      const after = walk.update(STEP_DURATION_MS / 2);
      expect(after).toBeInstanceOf(IdleState);
      expect(spied.snaps).toEqual([[6, 5]]);
      expect(ctx.gridX).toBe(6);
    });

    it('chains another step while the key stays held', () => {
      const { ctx, input } = makeCtx({ gridX: 5 });
      input.hold('right');

      const walk = new WalkState(ctx, 'right');
      const next = walk.update(STEP_DURATION_MS);

      expect(next).toBeInstanceOf(WalkState);
      expect(next).not.toBe(walk); // a fresh step from the new cell
      expect(ctx.gridX).toBe(6);
    });

    it('returns to idle facing when the next held direction is blocked', () => {
      const { ctx, input } = makeCtx({
        gridX: 5,
        blocked: (x, y) => x === 7 && y === 5, // two tiles right
      });
      input.hold('right');

      const walk = new WalkState(ctx, 'right');
      const next = walk.update(STEP_DURATION_MS); // arrives at (6,5), (7,5) blocked

      expect(next).toBeInstanceOf(IdleState);
      expect(ctx.gridX).toBe(6);
      expect(ctx.facing).toBe('right');
    });
  });

  describe('TalkingState', () => {
    it('ignores movement input while the dialog is active', () => {
      let dialogActive = true;
      const { ctx, input, spied } = makeCtx();
      (ctx as { isDialogActive: () => boolean }).isDialogActive = () => dialogActive;
      input.hold('right');

      const talking = new TalkingState(ctx);
      expect(talking.update()).toBe(talking);
      expect(spied.walks).toEqual([]);
      expect(ctx.gridX).toBe(5);

      // Closing the dialog hands control back to Idle.
      dialogActive = false;
      expect(talking.update()).toBeInstanceOf(IdleState);
    });
  });
});
