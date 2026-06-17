import * as Phaser from 'phaser';

import { InputStrategy } from '../../../core/input/input-strategy';
import { GameBridge } from '../../../core/services/game-bridge';

import { Player } from './player/player';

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

/** Texture key of the player sprite sheet preloaded in FD-10. */
const PLAYER_TEXTURE = 'player_m';

/**
 * PewterScene (key `'pewter'`) — renders the Pewter City tilemap (#233 / FD-11)
 * and spawns the grid-based player (#234 / FD-12).
 *
 * Builds the tilemap from the JSON BootScene preloaded, binds the tilesets,
 * paints the 4 layers, enables collision on `collision` and lifts `overhead`
 * above the y-sort band. Then it spawns the {@link Player}, wiring it to the
 * input (FD-04) and dialog (FD-03) seams pulled from the game registry, and has
 * the camera follow it. NPCs are still NOT created here (FD-13).
 */
export class PewterScene extends Phaser.Scene {
  private player?: Player;
  private activeInput?: InputStrategy;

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
    let collision: Phaser.Tilemaps.TilemapLayer | null = null;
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
        collision = layer;
      }
      // Lift overhead above the entire y-sort band (actors and buildings get
      // depth = bottom Y, max = map height) so roofs/eaves always draw on top.
      if (name === 'overhead') layer.setDepth(map.heightInPixels + 1);
    }

    this.placeBuildings(map);

    this.cameras.main.setBounds(0, 0, map.widthInPixels, map.heightInPixels);

    this.spawnPlayer(map, collision);
  }

  /** Phaser game loop: advance the player, then flush the input edge-buffer. */
  override update(_time: number, delta: number): void {
    this.player?.step(delta);
    this.activeInput?.update();
  }

  /**
   * Spawns the player at the map's `spawn` object and wires its seams (#234).
   *
   * Input and dialog state come from Angular singletons that the GameHost put
   * on the game registry (they can't be injected here — the scene runs outside
   * Angular). If they're absent (e.g. a map-only unit test) we skip the player:
   * the tilemap still renders.
   */
  private spawnPlayer(
    map: Phaser.Tilemaps.Tilemap,
    collision: Phaser.Tilemaps.TilemapLayer | null,
  ): void {
    const input = this.registry.get('input') as InputStrategy | undefined;
    const bridge = this.registry.get('bridge') as GameBridge | undefined;
    if (!input || !bridge) return;

    const spawn = map.findObject('objects', (o) => o.name === 'spawn');
    const tileX = Math.floor((spawn?.x ?? 0) / map.tileWidth);
    const tileY = Math.floor((spawn?.y ?? 0) / map.tileHeight);

    this.player = new Player(this, tileX, tileY, PLAYER_TEXTURE, {
      input,
      isBlocked: (x, y) => this.isBlocked(map, collision, x, y),
      isInputEnabled: () => bridge.inputEnabled(),
      isDialogActive: () => bridge.dialog() !== null,
    });
    this.activeInput = input;

    // Follow with light lerp + round pixels so the camera never sits on a
    // sub-pixel and blurs the pixel-art (FD-12 task).
    this.cameras.main.startFollow(this.player, true, 0.1, 0.1);
    this.cameras.main.setRoundPixels(true);
  }

  /** A tile blocks movement if it's off-map or painted on the collision layer. */
  private isBlocked(
    map: Phaser.Tilemaps.Tilemap,
    collision: Phaser.Tilemaps.TilemapLayer | null,
    tileX: number,
    tileY: number,
  ): boolean {
    if (tileX < 0 || tileY < 0 || tileX >= map.width || tileY >= map.height) {
      return true;
    }
    const tile = collision?.getTileAt(tileX, tileY);
    return !!tile && tile.collides;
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
