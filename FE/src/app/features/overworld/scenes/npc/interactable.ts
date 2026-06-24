/**
 * Something the player can trigger by facing it and pressing `interact` (FD-13).
 *
 * Two flavours implement it: an {@link Npc} (a single-tile sprite with a routine)
 * and a plain map object such as the Gym's empty table (`mesa_vacia`) — an
 * interactable rectangle with no sprite at all. The {@link NpcInteractor} only
 * knows this seam, so it treats people and furniture identically.
 */
export interface Interactable {
  /** True when this occupies `(tileX, tileY)` — the tile the player is facing. */
  occupies(tileX: number, tileY: number): boolean;

  /** Fire the interaction (opens a dialog or an overlay through the GameBridge). */
  interact(): void;
}

/**
 * A non-NPC interactable covering a tile rectangle (FD-13).
 *
 * Tiled marks the Gym's two tables as rectangle objects; the empty one is pure
 * scenery painted in the tilemap, so it needs an interaction trigger but no
 * sprite or routine. Any tile inside the rectangle counts as "facing it".
 */
export class MapInteractable implements Interactable {
  constructor(
    private readonly minTileX: number,
    private readonly minTileY: number,
    private readonly maxTileX: number,
    private readonly maxTileY: number,
    private readonly action: () => void,
  ) {}

  occupies(tileX: number, tileY: number): boolean {
    return (
      tileX >= this.minTileX &&
      tileX <= this.maxTileX &&
      tileY >= this.minTileY &&
      tileY <= this.maxTileY
    );
  }

  interact(): void {
    this.action();
  }
}
