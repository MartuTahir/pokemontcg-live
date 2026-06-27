import * as Phaser from 'phaser';

import { InputStrategy } from '../../../core/input/input-strategy';
import { GameBridge, TeleportTarget } from '../../../core/services/game-bridge';

import { Interactable, MapInteractable } from './npc/interactable';
import { Npc } from './npc/npc';
import { LocationNpcs } from './npc/npc-config';
import { NpcInteractor } from './npc/npc-interactor';
import { NpcPool } from './npc/npc-pool';
import { AssetLoader } from './pewter-assets';
import { Player } from './player/player';
import { OVERHEAD_DEPTH } from './player/player-depth';

/** Registry key for the game-scoped NPC pool (FD-13 Object Pool). */
const NPC_POOL_KEY = 'npcPool';

/** Bouncing ▼ indicator constants (#478). */
const INDICATOR_OFFSET_Y = 28;
const INDICATOR_BOUNCE_PX = 4;
const INDICATOR_DURATION_MS = 650;

/** A Tiled object with real extent (a rectangle) rather than a point marker. */
function isRect(obj: { width?: number; height?: number }): boolean {
  return (obj.width ?? 0) > 0 && (obj.height ?? 0) > 0;
}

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
  /** NPCs and interactable objects placed from the map (FD-13). Default: none. */
  npcs?: LocationNpcs;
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

export interface CameraBounds {
  x: number;
  y: number;
  width: number;
  height: number;
}

/**
 * Expands camera bounds when a map is smaller than the logical viewport.
 *
 * Phaser clamps the camera inside its bounds; if an interior map (Centro/Gym)
 * uses the map size as bounds, it gets pinned to the top-left. A negative origin
 * plus viewport-sized bounds keeps the map centered while preserving normal
 * scrolling for larger maps like Pewter.
 */
export function cameraBoundsForMap(
  mapWidth: number,
  mapHeight: number,
  viewportWidth: number,
  viewportHeight: number,
): CameraBounds {
  const extraX = Math.max(0, viewportWidth - mapWidth);
  const extraY = Math.max(0, viewportHeight - mapHeight);
  return {
    x: extraX > 0 ? -Math.floor(extraX / 2) : 0,
    y: extraY > 0 ? -Math.floor(extraY / 2) : 0,
    width: Math.max(mapWidth, viewportWidth),
    height: Math.max(mapHeight, viewportHeight),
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
  /** Bridge to the Angular UI; set when the player spawns. */
  protected bridge?: GameBridge;

  private activeInput?: InputStrategy;
  /** NPCs live in this scene, borrowed from the game-scoped pool (FD-13). */
  private npcs: Npc[] = [];
  /** Drives `interact` against the NPCs/objects this scene placed (FD-13). */
  private interactor?: NpcInteractor;
  /** Source scene key the teleport passed in; selects the spawn point. */
  private spawnFrom?: string;
  /** Door tile rectangles, resolved once in {@link create}. */
  private exitAreas: ExitArea[] = [];
  /** Latches a teleport so it fires once and can't double-trigger mid-fade. */
  private transitioning = false;
  /** Whether the player stood on a door tile last frame (rising-edge guard). */
  private wasOnExit = false;

  /** Objects that trigger automatically when the player steps on them. */
  private stepInteractables: MapInteractable[] = [];
  /** Whether the player stood on a step-triggerable object last frame. */
  private wasOnStepInteractable = false;

  /** Phaser hands `{ spawn }` from `scene.start(key, data)` here before create. */
  init(data?: { spawn?: string }): void {
    this.spawnFrom = data?.spawn;
    // A re-entered scene keeps its instance; reset transient teleport state so a
    // fresh arrival doesn't inherit a stale "mid-fade" or "on-door" flag.
    this.transitioning = false;
    this.wasOnExit = false;
    this.wasOnStepInteractable = false;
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

    const camera = this.cameras.main;
    const bounds = cameraBoundsForMap(
      map.widthInPixels,
      map.heightInPixels,
      camera.width || map.widthInPixels,
      camera.height || map.heightInPixels,
    );
    camera.setBounds(bounds.x, bounds.y, bounds.width, bounds.height);
    this.spawnPlayer(map);

    // Free this scene's own assets when it stops (§2.4 — only the active scene
    // stays in memory). No-op for the resident hub (no ownedKeys). `events` is
    // absent on a bare scene in unit tests, hence the optional chain.
    this.events?.once(Phaser.Scenes.Events.SHUTDOWN, () => {
      this.releaseNpcs();
      this.unloadOwnedAssets();
    });
  }

  /** Phaser game loop: advance the player and NPCs, handle interaction, then teleports. */
  override update(time: number, delta: number): void {
    this.player?.step(delta);
    for (const npc of this.npcs) npc.tick(time, delta);
    // Interact is read BEFORE the input flush so `justPressed` is still live.
    this.interactor?.update();
    this.activeInput?.update();
    this.checkTeleportRequest();
    this.checkExits();
    this.checkStepInteractables();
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

    this.player = new Player(this, tileX, tileY, bridge.avatarKey(), {
      input,
      // NPCs add no collision tile, so the player would walk through them — also
      // treat any tile an NPC stands on as blocked (FD-13). NPCs are spawned just
      // below, so this closure sees them by the time the player first moves.
      isBlocked: (x, y) => this.isBlocked(map, x, y) || this.isNpcAt(x, y),
      isInputEnabled: () => bridge.inputEnabled(),
      isDialogActive: () => bridge.dialog() !== null,
    });
    this.activeInput = input;

    // Light lerp + round pixels so the camera never sits on a sub-pixel and
    // blurs the pixel-art (FD-12).
    this.cameras.main.startFollow(this.player, true, 0.1, 0.1);
    this.cameras.main.setRoundPixels(true);

    this.spawnNpcs(map, input, bridge);
  }

  // --- NPCs (FD-13) --------------------------------------------------------

  /**
   * Places this location's NPCs and interactable objects (FD-13).
   *
   * NPC sprites are borrowed from the game-scoped {@link NpcPool} so crossing a
   * door recycles them instead of reallocating. Each NPC is anchored on its named
   * Tiled object; rectangle objects (e.g. the Gym's empty table) become sprite-less
   * {@link MapInteractable}s. The {@link NpcInteractor} then drives `interact`
   * against the whole set, with the player as the facing source.
   */
  private spawnNpcs(
    map: Phaser.Tilemaps.Tilemap,
    input: InputStrategy,
    bridge: GameBridge,
  ): void {
    const config = this.config.npcs;
    if (!config || !this.player) return;

    const pool = this.npcPool();
    const interactables: Interactable[] = [];
    this.stepInteractables = [];

    for (const spec of config.npcs) {
      const obj = map.findObject('objects', (o) => o.name === spec.object);
      if (!obj) {
        console.warn(`[${this.config.key}] NPC "${spec.object}" no encontrado en el mapa.`);
        continue;
      }

      // Declare before acquire so the closure captures the ref by reference (#478).
      let indicatorRef: Phaser.GameObjects.Text | null = null;

      const npc = pool.acquire(this, {
        textureKey: spec.textureKey,
        tileX: Math.floor((obj.x ?? 0) / map.tileWidth),
        tileY: Math.floor((obj.y ?? 0) / map.tileHeight),
        facing: spec.facing,
        routine: spec.routine,
        onInteract: () => {
          if (spec.indicator === 'once' && indicatorRef) {
            if (spec.indicatorPersistKey) {
              localStorage.setItem(spec.indicatorPersistKey, '1');
            }
            indicatorRef.destroy();
            indicatorRef = null;
          }
          spec.interact(bridge);
        },
        deps: {
          isBlocked: (x, y) => this.isBlocked(map, x, y),
          isPaused: () => !bridge.inputEnabled(),
        },
      });
      this.npcs.push(npc);
      // A point NPC (professor, nurse) interacts on its own tile. An NPC anchored
      // on a rectangle object (the Gym's staffed table spans several tiles) reacts
      // from anywhere on the rectangle, so facing any edge of the table works.
      interactables.push(
        isRect(obj)
          ? this.toMapInteractable(obj, map, () => npc.interact())
          : npc,
      );

      const shouldShow =
        spec.indicator &&
        (!spec.indicatorPersistKey || !localStorage.getItem(spec.indicatorPersistKey));
      if (shouldShow) {
        indicatorRef = this.createBounceIndicator(npc.x, npc.y - INDICATOR_OFFSET_Y);
      }
    }

    for (const spec of config.objects) {
      const obj = map.findObject('objects', (o) => o.name === spec.object);
      if (!obj) {
        console.warn(`[${this.config.key}] Objeto "${spec.object}" no encontrado en el mapa.`);
        continue;
      }
      const adjustedObj = spec.triggerOnStep
        ? { ...obj, y: (obj.y ?? 0) + map.tileHeight }
        : obj;
      const interactable = this.toMapInteractable(adjustedObj, map, () => spec.interact(bridge));
      if (spec.triggerOnStep) {
        this.stepInteractables.push(interactable);
      } else {
        interactables.push(interactable);
      }

      if (spec.indicator) {
        const cx = (obj.x ?? 0) + (obj.width ?? 0) / 2;
        const ty = obj.y ?? 0;
        this.createBounceIndicator(cx, ty - 8);
      }
    }

    this.interactor = new NpcInteractor(
      input,
      this.player,
      () => bridge.inputEnabled(),
      interactables,
    );
  }

  /** Builds a rectangle interactable covering every tile a Tiled object spans. */
  private toMapInteractable(
    obj: { x?: number; y?: number; width?: number; height?: number },
    map: Phaser.Tilemaps.Tilemap,
    action: () => void,
  ): MapInteractable {
    const x = obj.x ?? 0;
    const y = obj.y ?? 0;
    const w = obj.width ?? 0;
    const h = obj.height ?? 0;
    const minTileX = Math.floor(x / map.tileWidth);
    const minTileY = Math.floor(y / map.tileHeight);
    return new MapInteractable(
      minTileX,
      minTileY,
      w > 0 ? Math.floor((x + w - 1) / map.tileWidth) : minTileX,
      h > 0 ? Math.floor((y + h - 1) / map.tileHeight) : minTileY,
      action,
    );
  }

  /** True when any NPC in this scene stands on the given tile (player collision). */
  private isNpcAt(tileX: number, tileY: number): boolean {
    return this.npcs.some((npc) => npc.occupies(tileX, tileY));
  }

  /** Returns the game-scoped NPC pool, creating it on first use (FD-13). */
  private npcPool(): NpcPool {
    let pool = this.registry.get(NPC_POOL_KEY) as NpcPool | undefined;
    if (!pool) {
      pool = new NpcPool();
      this.registry.set(NPC_POOL_KEY, pool);
    }
    return pool;
  }

  /** Parks this scene's NPCs back in the pool on shutdown for the next visit. */
  private releaseNpcs(): void {
    const pool = this.registry.get(NPC_POOL_KEY) as NpcPool | undefined;
    if (pool) {
      for (const npc of this.npcs) pool.release(npc.texture.key, npc);
    }
    this.npcs = [];
    this.interactor = undefined;
    this.stepInteractables = [];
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
   * Triggers dialogs/interactions when the player steps onto an object
   * configured with `triggerOnStep` (rising edge, like teleports).
   */
  private checkStepInteractables(): void {
    if (!this.player || !this.bridge) return;

    const active = this.stepInteractables.find((it) =>
      it.occupies(this.player!.gridX, this.player!.gridY),
    );

    if (active && !this.wasOnStepInteractable && this.bridge.inputEnabled()) {
      active.interact();
    }

    this.wasOnStepInteractable = active !== undefined;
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

  // --- Interaction indicator (#478) ----------------------------------------

  /**
   * Creates a bouncing ▼ arrow above a point of interest in the Phaser scene.
   *
   * Rendered as a Phaser Graphics triangle (not Text) so the shape is drawn at
   * exact pixel coordinates — font rendering at small sizes introduces sub-pixel
   * blur on the pixel-art canvas even with `resolution: 2`. The triangle is white
   * with a 1px black outline, matching the modal border style in the design system.
   * The caller owns the returned object and must destroy it to remove the indicator.
   */
  private createBounceIndicator(x: number, y: number): Phaser.GameObjects.Text {
    const rx = Math.round(x);
    const ry = Math.round(y);

    const arrow = this.add.text(rx, ry, '▼', {
      fontFamily: 'Silkscreen, monospace',
      fontSize: '8px',
      color: '#ffffff',
    });
    arrow.setOrigin(0.5, 0);
    arrow.setDepth(ry + 999);

    this.tweens.add({
      targets: arrow,
      y: ry - INDICATOR_BOUNCE_PX,
      duration: INDICATOR_DURATION_MS,
      ease: 'Sine.easeInOut',
      yoyo: true,
      repeat: -1,
    });

    return arrow;
  }
}
