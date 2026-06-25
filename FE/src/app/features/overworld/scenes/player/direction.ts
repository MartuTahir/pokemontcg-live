/**
 * Cardinal directions of grid movement (FD-12, #234).
 *
 * It is a strict subset of {@link InputAction} on purpose: the four movement
 * actions share the same string literals, so a `Direction` can be passed
 * straight to `InputStrategy.isDown(dir)` without a lookup table.
 */
export type Direction = 'up' | 'down' | 'left' | 'right';

/**
 * Polling priority when several movement keys are held at once. Vertical wins
 * over horizontal — an arbitrary but stable tie-break so diagonal input never
 * leaves the player oscillating between two axes.
 */
export const DIRECTIONS: readonly Direction[] = ['up', 'down', 'left', 'right'];

/** Tile-coordinate delta for one step in each direction (y grows downward). */
export const DIRECTION_DELTA: Record<Direction, { dx: number; dy: number }> = {
  up: { dx: 0, dy: -1 },
  down: { dx: 0, dy: 1 },
  left: { dx: -1, dy: 0 },
  right: { dx: 1, dy: 0 },
};
