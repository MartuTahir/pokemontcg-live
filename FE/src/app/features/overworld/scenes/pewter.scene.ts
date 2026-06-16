import * as Phaser from 'phaser';

/** Pewter map tile layers, bottom-to-top. `overhead` renders above the player. */
const TILE_LAYERS = ['ground', 'decoration', 'collision', 'overhead'] as const;

/**
 * Maps the `buildings` collection-of-images gids (firstgid 1317) to the image
 * keys BootScene preloads (FD-10 / pewter-assets.ts). Tiled places these tiles
 * in the `decoration` tile layer, but Phaser can't draw collection-of-images
 * tiles inside a tile layer — so we read the cells and place real Image objects
 * instead (#272, FD-11 plan A).
 */
const BUILDING_GID_TO_KEY: Record<number, string> = {
  1317: 'casa',
  1318: 'centro',
  1319: 'gym',
  1320: 'mart',
  1321: 'museo',
};

/**
 * PewterScene (key `'pewter'`) — renders the Pewter City tilemap (#233 / FD-11).
 *
 * Builds the tilemap from the JSON BootScene preloaded, binds the tilesets and
 * paints the 4 layers, enables collision on `collision` and lifts `overhead`
 * above the player. Player/NPCs are NOT created here (FD-12 / FD-13). Phaser
 * culls off-camera tiles natively, so no manual culling is needed (§2.4).
 */
export class PewterScene extends Phaser.Scene {
  constructor() {
    super('pewter');
  }

  create(): void {
    const map = this.make.tilemap({ key: 'pewter' });

    // addTilesetImage matches the tileset NAME in the map JSON to a preloaded
    // image key. If the map references external .tsx tilesets (just firstgid +
    // source, no embedded geometry), Phaser can't resolve them and this returns
    // null — the map must EMBED its tilesets (Tiled "Embed Tileset" + re-export).
    // We warn instead of crashing so the cause is obvious during verification.
    const main = map.addTilesetImage('overworld_main', 'overworld_main');
    if (!main) {
      console.warn(
        '[PewterScene] El tileset "overworld_main" no resolvió. Probable causa: ' +
          'pewter_city.json usa tilesets externos (.tsx) sin embeber — hay que ' +
          'embeberlos y re-exportar (follow-up de FD-07).',
      );
    }

    const tilesets = main ? [main] : [];
    for (const name of TILE_LAYERS) {
      const layer = map.createLayer(name, tilesets, 0, 0);
      if (!layer) {
        console.warn(`[PewterScene] No se pudo crear la capa "${name}".`);
        continue;
      }
      if (name === 'collision') {
        // Marker layer: it blocks the player but is never drawn in-game.
        // Hiding it doesn't disable collision (visibility ≠ collision in Phaser).
        layer.setVisible(false);
        // Any painted tile collides — no hard-coded tile IDs.
        layer.setCollisionByExclusion([-1]);
      }
      // Lift overhead above the entire y-sort band (actors get depth = bottom Y,
      // max = map height) so roofs/eaves always draw over player and buildings.
      if (name === 'overhead') layer.setDepth(map.heightInPixels + 1);
    }

    this.placeBuildings(map);

    this.cameras.main.setBounds(0, 0, map.widthInPixels, map.heightInPixels);
  }

  /**
   * Renders the collection-of-images buildings (#272). Phaser leaves these tiles
   * blank inside the `decoration` layer, so we scan that layer for building gids
   * and drop a real Image per cell. Tiled anchors oversized tile-layer tiles at
   * the cell's bottom-left, so we mirror that with `setOrigin(0, 1)` and y-sort
   * by the bottom edge — the convention FD-12's player (#234) reuses.
   */
  private placeBuildings(map: Phaser.Tilemaps.Tilemap): void {
    const decoration = map.getLayer('decoration');
    if (!decoration) return;

    for (const row of decoration.data) {
      for (const tile of row) {
        const key = BUILDING_GID_TO_KEY[tile.index];
        if (!key) continue;
        const bottom = tile.pixelY + map.tileHeight;
        this.add.image(tile.pixelX, bottom, key).setOrigin(0, 1).setDepth(bottom);
      }
    }
  }
}
