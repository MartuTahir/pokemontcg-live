import * as Phaser from 'phaser';

import { InputStrategy } from '../../../core/input/input-strategy';
import { GameBridge, TeleportTarget } from '../../../core/services/game-bridge';

import { AssetLoader } from './pewter-assets';
import { Player } from './player/player';
import { OVERHEAD_DEPTH } from './player/player-depth';

/** Camera fade duration when crossing a door (FD-14: "fade out corto ~150ms"). */
const FADE_MS = 150;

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
  /**
   * Cache keys this scene OWNS — removed on shutdown to free memory (§2.4).
   * Omit for the resident hub (Pewter) and for anything shared (player/NPC
   * sprites live globally from boot and must never be listed here).
   */
  ownedKeys?: { tilemap: readonly string[]; images: readonly string[] };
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

/** The tile rectangle a door object covers, paired with its exit. */
export interface ExitArea {
  exit: SceneExit;
  minTileX: number;
  maxTileX: number;
  minTileY: number;
  maxTileY: number;
}

/** Minimal TiledObject shape {@link doorArea} reads. */
interface DoorObject {
  x?: number;
  y?: number;
  width?: number;
  height?: number;
}

/**
 * Computes the tile rectangle a door object covers (FD-14).
 *
 * Tiled door markers come in two flavours: a *point* (width/height 0 — a single
 * tile) or a *rectangle* (e.g. the Centro's 2-tile-wide `exit_door`). Returning
 * a min/max tile box handles both, so a player crossing *any* tile of a wide
 * door still triggers the teleport.
 */
export function doorArea(
  object: DoorObject,
  exit: SceneExit,
  tileWidth: number,
  tileHeight: number,
): ExitArea {
  const x = object.x ?? 0;
  const y = object.y ?? 0;
  const w = object.width ?? 0;
  const h = object.height ?? 0;
  const minTileX = Math.floor(x / tileWidth);
  const minTileY = Math.floor(y / tileHeight);
  return {
    exit,
    minTileX,
    minTileY,
    maxTileX: w > 0 ? Math.floor((x + w - 1) / tileWidth) : minTileX,
    maxTileY: h > 0 ? Math.floor((y + h - 1) / tileHeight) : minTileY,
  };
}

/** Returns the exit whose door covers `(tileX, tileY)`, or `null`. */
export function exitAt(
  areas: readonly ExitArea[],
  tileX: number,
  tileY: number,
): SceneExit | null {
  for (const a of areas) {
    if (
      tileX >= a.minTileX &&
      tileX <= a.maxTileX &&
      tileY >= a.minTileY &&
      tileY <= a.maxTileY
    ) {
      return a.exit;
    }
  }
  return null;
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
  /** Bridge to the Angular UI; set when the player spawns. */
  protected bridge?: GameBridge;

  private activeInput?: InputStrategy;
  /** Source scene key the teleport passed in; selects the spawn point. */
  private spawnFrom?: string;
  /** Door tile rectangles, resolved once in {@link create}. */
  private exitAreas: ExitArea[] = [];
  /** Latches a teleport so it fires once and can't double-trigger mid-fade. */
  private transitioning = false;
  /** Whether the player stood on a door tile last frame (rising-edge guard). */
  private wasOnExit = false;

  /** Phaser hands `{ spawn }` from `scene.start(key, data)` here before create. */
  init(data?: { spawn?: string }): void {
    this.spawnFrom = data?.spawn;
    // A re-entered scene keeps its instance; reset transient teleport state so a
    // fresh arrival doesn't inherit a stale "mid-fade" or "on-door" flag.
    this.transitioning = false;
    this.wasOnExit = false;
  }

  /**
   * Lazily queues this location's assets (§2.4). Phaser runs `preload` before
   * `create` every time the scene starts; the cache guard makes re-entry (and
   * Pewter, already preloaded at boot) a no-op, so assets load exactly once.
   */
  preload(): void {
    if (this.cache.tilemap.exists(this.config.tilemapKey)) return;
    this.config.queueAssets(this.load as unknown as AssetLoader);
  }

  create(): void {
    const map = this.make.tilemap({ key: this.config.tilemapKey });
    this.map = map;

    const tilesets = this.bindTilesets(map);
    this.paintLayers(map, tilesets);
    this.placeExtras();
    this.exitAreas = this.resolveExitAreas(map);

    this.cameras.main.setBounds(0, 0, map.widthInPixels, map.heightInPixels);
    this.spawnPlayer(map);

    // Free this scene's own assets when it stops (§2.4 — only the active scene
    // stays in memory). No-op for the resident hub (no ownedKeys). `events` is
    // absent on a bare scene in unit tests, hence the optional chain.
    this.events?.once(Phaser.Scenes.Events.SHUTDOWN, () => this.unloadOwnedAssets());
  }

  /** Phaser game loop: advance the player, flush input, then check for teleports. */
  override update(_time: number, delta: number): void {
    this.player?.step(delta);
    this.activeInput?.update();
    this.checkTeleportRequest();
    this.checkExits();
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
    this.bridge = bridge;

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

  // --- Teleport (FD-14) ----------------------------------------------------

  private resolveExitAreas(map: Phaser.Tilemaps.Tilemap): ExitArea[] {
    const areas: ExitArea[] = [];
    for (const exit of this.config.exits) {
      const door = map.findObject('objects', (o) => o.name === exit.door);
      if (!door) {
        console.warn(
          `[${this.config.key}] Puerta "${exit.door}" no encontrada en el mapa.`,
        );
        continue;
      }
      areas.push(doorArea(door, exit, map.tileWidth, map.tileHeight));
    }
    return areas;
  }

  /**
   * Fires a teleport the moment the player STEPS ONTO a door tile (rising edge).
   * The edge guard (`wasOnExit`) is what lets a blocked gate stay silent until
   * the player walks off and back — and stops the player re-triggering the door
   * they just spawned next to (spawns sit one tile in front of the door, FD-14).
   */
  private checkExits(): void {
    if (!this.player) return;
    const exit = exitAt(this.exitAreas, this.player.gridX, this.player.gridY);
    if (exit && !this.wasOnExit && !this.transitioning) {
      this.beginTeleport(exit);
    }
    this.wasOnExit = exit !== null;
  }

  /**
   * Honours a teleport asked for through the UI (FD-14): the Pokédex's "Ir al
   * Centro Pokémon" calls `bridge.requestTeleport`. We poll the signal here —
   * scenes live outside Angular, so there's no reactive effect — consume it so
   * it fires once, and ignore a request to the scene we're already in.
   */
  private checkTeleportRequest(): void {
    const target = this.bridge?.teleportRequest();
    if (!target) return;
    this.bridge?.consumeTeleport();
    if (this.transitioning || target === this.config.key) return;
    this.beginTeleport({ door: '__bridge__', target });
  }

  private unloadOwnedAssets(): void {
    const owned = this.config.ownedKeys;
    if (!owned) return;
    for (const key of owned.tilemap) this.cache.tilemap.remove(key);
    for (const key of owned.images) {
      if (this.textures.exists(key)) this.textures.remove(key);
    }
  }

  private beginTeleport(exit: SceneExit): void {
    this.transitioning = true;
    const allowed = this.canTeleport(exit);
    // Non-gated doors resolve synchronously; gated ones (the Gym) await a check.
    if (typeof allowed === 'boolean') {
      this.resolveTeleport(exit, allowed);
    } else {
      void allowed.then((ok) => this.resolveTeleport(exit, ok));
    }
  }

  private resolveTeleport(exit: SceneExit, allowed: boolean): void {
    if (!allowed) {
      this.transitioning = false;
      return;
    }
    this.cameras.main.fadeOut(FADE_MS);
    this.cameras.main.once(
      Phaser.Cameras.Scene2D.Events.FADE_OUT_COMPLETE,
      // The target reads `spawn` to place the player in front of the door back
      // to HERE (e.g. arriving in the Gym from Pewter → spawn_from_pewter).
      () => this.scene.start(exit.target, { spawn: this.config.key }),
    );
  }

  /**
   * Gate hook. Non-gated exits are always allowed; an exit marked `gated` is
   * refused unless a subclass overrides this to resolve it (e.g. PewterScene's
   * Gym deck check, FD-14). Fail-closed: a forgotten override blocks, never
   * silently lets the player through a gate.
   */
  protected canTeleport(exit: SceneExit): boolean | Promise<boolean> {
    return !exit.gated;
  }
}
