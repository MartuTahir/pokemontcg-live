import { Direction } from '../player/direction';

import { NpcContext } from './npc-context';
import {
  IdleStrategy,
  NpcRoutineStrategy,
  PATROL_STEP_MS,
  PatrolStrategy,
  TURN_INTERVAL_MS,
  TurnStrategy,
} from './npc-routine';

const TILE = 16;

interface Spied {
  walks: Direction[];
  faces: Direction[];
  snaps: [number, number][];
}

/** A plain {@link NpcContext} double — no Phaser, drives the routines directly. */
function makeCtx(opts?: {
  gridX?: number;
  gridY?: number;
  facing?: Direction;
  blocked?: (x: number, y: number) => boolean;
}): { ctx: NpcContext; spied: Spied } {
  const spied: Spied = { walks: [], faces: [], snaps: [] };
  const ctx: NpcContext = {
    gridX: opts?.gridX ?? 5,
    gridY: opts?.gridY ?? 5,
    facing: opts?.facing ?? 'down',
    tileSize: TILE,
    worldX: (opts?.gridX ?? 5) * TILE + TILE / 2,
    worldY: (opts?.gridY ?? 5) * TILE + TILE,
    isBlocked: opts?.blocked ?? (() => false),
    snapToGrid(tileX, tileY) {
      this.gridX = tileX;
      this.gridY = tileY;
      (this as { worldX: number }).worldX = tileX * TILE + TILE / 2;
      (this as { worldY: number }).worldY = tileY * TILE + TILE;
      spied.snaps.push([tileX, tileY]);
    },
    moveTo(x, y) {
      (this as { worldX: number }).worldX = x;
      (this as { worldY: number }).worldY = y;
    },
    face(dir) {
      this.facing = dir;
      spied.faces.push(dir);
    },
    playWalk(dir) {
      spied.walks.push(dir);
    },
  };
  return { ctx, spied };
}

describe('NPC routines (FD-13 · Strategy)', () => {
  describe('IdleStrategy', () => {
    it('never moves nor turns the NPC', () => {
      const { ctx, spied } = makeCtx({ facing: 'down' });
      const idle: NpcRoutineStrategy = new IdleStrategy();

      idle.update(0, 1000);

      expect(ctx.gridX).toBe(5);
      expect(ctx.gridY).toBe(5);
      expect(ctx.facing).toBe('down');
      expect(spied.walks).toEqual([]);
    });
  });

  describe('PatrolStrategy', () => {
    const route = [
      { x: 5, y: 5 },
      { x: 8, y: 5 },
    ];

    it('advances one tile toward the next waypoint after one step interval', () => {
      const { ctx, spied } = makeCtx({ gridX: 5, gridY: 5 });
      const patrol = new PatrolStrategy(ctx, route);

      patrol.update(0, PATROL_STEP_MS);

      expect(ctx.gridX).toBe(6); // moved right toward (8,5)
      expect(ctx.gridY).toBe(5);
      expect(spied.walks).toContain('right');
      expect(spied.snaps).toContain([6, 5]);
    });

    it('keeps walking the loop across several steps and reverses at the end', () => {
      const { ctx } = makeCtx({ gridX: 5, gridY: 5 });
      const patrol = new PatrolStrategy(ctx, route);

      // Three steps right reach the far waypoint (8,5).
      patrol.update(0, PATROL_STEP_MS);
      patrol.update(0, PATROL_STEP_MS);
      patrol.update(0, PATROL_STEP_MS);
      expect([ctx.gridX, ctx.gridY]).toEqual([8, 5]);

      // Having reached it, the loop heads back toward (5,5).
      patrol.update(0, PATROL_STEP_MS);
      expect(ctx.gridX).toBe(7);
    });

    it('waits in place, facing the wall, when the next tile is blocked', () => {
      const { ctx, spied } = makeCtx({
        gridX: 5,
        gridY: 5,
        blocked: (x, y) => x === 6 && y === 5,
      });
      const patrol = new PatrolStrategy(ctx, route);

      patrol.update(0, PATROL_STEP_MS);

      expect(ctx.gridX).toBe(5); // never moved
      expect(ctx.facing).toBe('right'); // but turned toward the wall
      expect(spied.walks).toEqual([]);
    });

    it('does nothing with fewer than two waypoints', () => {
      const { ctx } = makeCtx({ gridX: 5, gridY: 5 });
      const patrol = new PatrolStrategy(ctx, [{ x: 5, y: 5 }]);

      patrol.update(0, PATROL_STEP_MS);

      expect([ctx.gridX, ctx.gridY]).toEqual([5, 5]);
    });

    it('interpolates partway through a step before snapping', () => {
      const { ctx } = makeCtx({ gridX: 5, gridY: 5 });
      const patrol = new PatrolStrategy(ctx, route);

      patrol.update(0, PATROL_STEP_MS / 2);

      expect(ctx.gridX).toBe(5); // not snapped yet
      expect(ctx.worldX).toBeCloseTo(5 * TILE + TILE / 2 + TILE / 2, 5);
    });
  });

  describe('TurnStrategy', () => {
    it('rotates the facing one quarter-turn each interval', () => {
      const { ctx, spied } = makeCtx({ facing: 'down' });
      const turn = new TurnStrategy(ctx);

      turn.update(0, TURN_INTERVAL_MS);

      expect(ctx.facing).toBe('left'); // up,down,left,right → down(1) → left(2)
      expect(spied.faces).toEqual(['left']);
    });

    it('holds the facing until the interval elapses', () => {
      const { ctx } = makeCtx({ facing: 'down' });
      const turn = new TurnStrategy(ctx);

      turn.update(0, TURN_INTERVAL_MS - 1);

      expect(ctx.facing).toBe('down');
    });

    it('wraps around the four directions', () => {
      const { ctx } = makeCtx({ facing: 'right' }); // index 3 (last)
      const turn = new TurnStrategy(ctx);

      turn.update(0, TURN_INTERVAL_MS);

      expect(ctx.facing).toBe('up'); // 3 → 0
    });
  });
});
