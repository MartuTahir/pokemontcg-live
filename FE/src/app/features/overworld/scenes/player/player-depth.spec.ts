import { CHARACTER_DEPTH_BASE, characterDepth } from './player-depth';

/**
 * #234 depth fix: characters (player + future NPCs) live in a depth band above
 * every building so no building ever draws over the player. Buildings y-sort by
 * their bottom-edge Y (≤ map height in px), so the band base must clear that.
 */
describe('characterDepth (#234 depth fix)', () => {
  // A building placed on the bottom row of a tall (35-tile) Pewter map gets the
  // largest possible building depth: map.heightInPixels = 35 * 16 = 560.
  const MAX_BUILDING_DEPTH = 560;

  it('keeps the topmost character above the lowest-placed building', () => {
    // Feet at the very top row (worldY = 16) must still outrank any building.
    expect(characterDepth(16)).toBeGreaterThan(MAX_BUILDING_DEPTH);
  });

  it('preserves y-sort between characters (monotonic in feet Y)', () => {
    expect(characterDepth(100)).toBeLessThan(characterDepth(200));
  });

  it('offsets the feet Y by the character band base', () => {
    expect(characterDepth(144)).toBe(CHARACTER_DEPTH_BASE + 144);
  });
});
