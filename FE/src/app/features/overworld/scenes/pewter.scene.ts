import * as Phaser from 'phaser';

/** Pewter map tile layers, bottom-to-top. `overhead` renders above the player. */
const TILE_LAYERS = ['ground', 'decoration', 'collision', 'overhead'] as const;

/** Depth that lifts the overhead layer above actors (player depth ≈ 0). */
const OVERHEAD_DEPTH = 10;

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
      if (name === 'overhead') layer.setDepth(OVERHEAD_DEPTH);
    }

    // The 5 buildings sit in the `decoration` layer as a "Collection of Images"
    // tileset (varying sizes, gids 1317-1321). Phaser does NOT render
    // collection-of-images tiles inside a tile layer, so they stay blank here —
    // they'll be placed as Image objects (FD-11 plan B / FD-07 follow-up). The
    // rest of the map still renders.

    this.cameras.main.setBounds(0, 0, map.widthInPixels, map.heightInPixels);
  }
}
