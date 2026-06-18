/**
 * Depth band for overworld characters (the player and future NPCs, FD-13).
 *
 * Buildings (#272) y-sort by their bottom-edge Y, which never exceeds the map
 * height in pixels — a few hundred at most. Seating characters at this base plus
 * their feet Y keeps them y-sorted against each other while guaranteeing that no
 * building ever draws over the player (#234 depth fix). Buildings stay pure
 * scenery, the same way the decoration tile layer (depth 0) already renders
 * below the player.
 */
export const CHARACTER_DEPTH_BASE = 1000;

/**
 * Render depth for "overhead" tile layers (roofs, treetops, door arches) that
 * must draw ABOVE every character. Interior maps (Centro/Gym, FD-14) paint such
 * a layer; seating it above the character band's ceiling (base + tallest map's
 * feet Y, a few hundred px) guarantees the player walks *under* it.
 */
export const OVERHEAD_DEPTH = 5000;

/** Render depth for a character whose feet sit at `worldY` (y-sort + band base). */
export function characterDepth(worldY: number): number {
  return CHARACTER_DEPTH_BASE + worldY;
}
