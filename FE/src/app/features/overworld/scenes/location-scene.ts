import * as Phaser from 'phaser';

import { InputStrategy } from '../../../core/input/input-strategy';
import { GameBridge, TeleportTarget } from '../../../core/services/game-bridge';

import { AssetLoader } from './pewter-assets';
import { Player } from './player/player';
import { OVERHEAD_DEPTH } from './player/player-depth';

/** A tileset the map references by NAME, bound to a preloaded image KEY. */
export interface SceneTileset {
  /** Tileset name as it appears in the map JSON. */
  name: string;
  /** Preloaded image key to bind it to. */
  image: string;
}

/** A door that teleports the player from this scene into another (FD-14). */
export interface SceneExit {
  /** Name of the point object (in the `objects` layer) marking the door tile. */
  door: string;
  /** Scene to teleport into when the player steps on the door tile. */
  target: TeleportTarget;
  /** When true, the scene must clear a gate (e.g. the Gym deck check) first. */
  gated?: boolean;
}

/**
 * Per-location configuration. Everything that differs between Pewter, Centro and
 * Gym lives here; the behaviour ({@link LocationScene}) is shared.
 */
export interface LocationConfig {
  /** Scene key. Doubles as the `spawn` source passed to teleport targets. */
  key: TeleportTarget;
  /** Tilemap cache key (the JSON BootScene/preload registered). */
  tilemapKey: string;
  /** Tilesets to bind, in any order. */
  tilesets: readonly SceneTileset[];
  /** Tile layers to paint, bottom-to-top. Must include {@link collisionLayer}. */
  layers: readonly string[];
  /** Name of the marker layer that blocks movement (never drawn in-game). */
  collisionLayer: string;
  /** Optional layer drawn ABOVE the player (roofs, treetops, arches). */
  overheadLayer?: string;
  /** Player sprite-sheet key. */
  playerTexture: string;
  /** Door triggers out of this scene. */
  exits: readonly SceneExit[];
  /** Queue this location's assets for lazy load (§2.4). */
  queueAssets(load: AssetLoader): void;
}

/** Minimal slice of a tilemap that {@link resolveSpawnTile} reads. */
interface SpawnLookup {
  findObject(
    layer: string,
    callback: (object: { name?: string }) => boolean,
  ): { x?: number; y?: number } | null | undefined;
}

/**
 * Picks the spawn tile for an arriving player (FD-14).
 *
 * Prefers `spawn_from_<source>` (the "back" spawn placed in front of the door
 * that leads to `source`) and falls back to the map's default `spawn` — so a
 * cold boot, or a map that only defines one entrance, still works. Pure on
 * purpose: it's the heart of the spawn logic and the easiest thing to get wrong.
 */
export function resolveSpawnTile(
  map: SpawnLookup,
  source: string | undefined,
  tileWidth: number,
  tileHeight: number,
): { tileX: number; tileY: number } {
  const named = source
    ? map.findObject('objects', (o) => o.name === `spawn_from_${source}`)
    : null;
  const spawn = named ?? map.findObject('objects', (o) => o.name === 'spawn');
  return {
    tileX: Math.floor((spawn?.x ?? 0) / tileWidth),
    tileY: Math.floor((spawn?.y ?? 0) / tileHeight),
  };
}

/**
 * Shared base for every overworld location scene (FD-14).
 *
 * Builds the tilemap from a {@link LocationConfig}, binds its tilesets, paints
 * the layers (enabling collision on the marker layer and lifting the overhead
 * layer above the player), follows the player with the camera, and spawns it at
 * the correct entrance via {@link resolveSpawnTile}. Pewter, Centro and Gym are
 * thin subclasses that only supply config (and, for Pewter, the collection-of-
 * images buildings via {@link placeExtras}).
 */
export abstract class LocationScene extends Phaser.Scene {
  /** Per-location config, supplied by the concrete subclass. */
  protected abstract readonly config: LocationConfig;

  protected player?: Player;
  protected map?: Phaser.Tilemaps.Tilemap;
  protected collision: Phaser.Tilemaps.TilemapLayer | null = null;

  private activeInput?: InputStrategy;
  /** Source scene key the teleport passed in; selects the spawn point. */
  private spawnFrom?: string;

  /** Phaser hands `{ spawn }` from `scene.start(key, data)` here before create. */
  init(data?: { spawn?: string }): void {
    this.spawnFrom = data?.spawn;
  }

  create(): void {
    const map = this.make.tilemap({ key: this.config.tilemapKey });
    this.map = map;

    const tilesets = this.bindTilesets(map);
    this.paintLayers(map, tilesets);
    this.placeExtras();

    this.cameras.main.setBounds(0, 0, map.widthInPixels, map.heightInPixels);
    this.spawnPlayer(map);
  }

  /** Phaser game loop: advance the player, then flush the input edge-buffer. */
  override update(_time: number, delta: number): void {
    this.player?.step(delta);
    this.activeInput?.update();
  }

  /**
   * Hook for per-scene extras drawn after the tile layers (e.g. Pewter's
   * collection-of-images buildings, #272). Reads {@link map}, set by `create`.
   * Default: nothing.
   */
  protected placeExtras(): void {
    // no-op by default
  }

  // --- Tilemap assembly ----------------------------------------------------

  private bindTilesets(map: Phaser.Tilemaps.Tilemap): Phaser.Tilemaps.Tileset[] {
    const bound: Phaser.Tilemaps.Tileset[] = [];
    for (const ts of this.config.tilesets) {
      // addTilesetImage matches the tileset NAME in the map JSON to a preloaded
      // image key. Returns null if the map references an external (.tsx) tileset
      // without embedding it — warn instead of crashing so the cause is obvious.
      const tileset = map.addTilesetImage(ts.name, ts.image);
      if (!tileset) {
        console.warn(
          `[${this.config.key}] El tileset "${ts.name}" no resolvió. Probable ` +
            `causa: el mapa usa tilesets externos (.tsx) sin embeber.`,
        );
        continue;
      }
      bound.push(tileset);
    }
    return bound;
  }

  private paintLayers(
    map: Phaser.Tilemaps.Tilemap,
    tilesets: Phaser.Tilemaps.Tileset[],
  ): void {
    for (const name of this.config.layers) {
      const layer = map.createLayer(name, tilesets, 0, 0);
      if (!layer) {
        console.warn(`[${this.config.key}] No se pudo crear la capa "${name}".`);
        continue;
      }
      if (name === this.config.collisionLayer) {
        // Marker layer: blocks the player but is never drawn (visibility ≠
        // collision in Phaser). Any painted tile collides — no hard-coded IDs.
        layer.setVisible(false);
        layer.setCollisionByExclusion([-1]);
        this.collision = layer;
      } else if (name === this.config.overheadLayer) {
        layer.setDepth(OVERHEAD_DEPTH);
      }
    }
  }

  // --- Player --------------------------------------------------------------

  /**
   * Spawns the player at the resolved entrance and wires its seams (#234).
   *
   * Input and dialog state come from Angular singletons GameHost put on the
   * registry (scenes run outside Angular). If they're absent (a map-only unit
   * test) we skip the player: the tilemap still renders.
   */
  private spawnPlayer(map: Phaser.Tilemaps.Tilemap): void {
    const input = this.registry.get('input') as InputStrategy | undefined;
    const bridge = this.registry.get('bridge') as GameBridge | undefined;
    if (!input || !bridge) return;

    const { tileX, tileY } = resolveSpawnTile(
      map,
      this.spawnFrom,
      map.tileWidth,
      map.tileHeight,
    );

    this.player = new Player(this, tileX, tileY, this.config.playerTexture, {
      input,
      isBlocked: (x, y) => this.isBlocked(map, x, y),
      isInputEnabled: () => bridge.inputEnabled(),
      isDialogActive: () => bridge.dialog() !== null,
    });
    this.activeInput = input;

    // Light lerp + round pixels so the camera never sits on a sub-pixel and
    // blurs the pixel-art (FD-12).
    this.cameras.main.startFollow(this.player, true, 0.1, 0.1);
    this.cameras.main.setRoundPixels(true);
  }

  /** A tile blocks movement if it's off-map or painted on the collision layer. */
  protected isBlocked(
    map: Phaser.Tilemaps.Tilemap,
    tileX: number,
    tileY: number,
  ): boolean {
    if (tileX < 0 || tileY < 0 || tileX >= map.width || tileY >= map.height) {
      return true;
    }
    const tile = this.collision?.getTileAt(tileX, tileY);
    return !!tile && tile.collides;
  }
}
