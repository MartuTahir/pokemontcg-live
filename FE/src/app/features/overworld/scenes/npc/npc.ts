import * as Phaser from 'phaser';

import {
  actorAnimKey,
  ensureActorAnimations,
  IDLE_FRAME,
  TILE_SIZE,
} from '../actor-frames';
import { Direction } from '../player/direction';
import { characterDepth } from '../player/player-depth';

import { Interactable } from './interactable';
import { NpcContext } from './npc-context';
import { IdleStrategy, NpcRoutineStrategy } from './npc-routine';

/** Collaborators the scene wires into an NPC (FD-11 collision, FD-03 bridge). */
export interface NpcDeps {
  /** Mirrors {@link LocationScene} collision so patrolling NPCs respect walls. */
  isBlocked(tileX: number, tileY: number): boolean;
  /** True while a dialog/overlay has frozen the world — the NPC holds its routine. */
  isPaused(): boolean;
}

/**
 * Everything that defines a concrete NPC, independent of which scene hosts it
 * (FD-13). The {@link NpcPool} reads this to (re)initialise a pooled sprite.
 */
export interface NpcInit {
  textureKey: string;
  tileX: number;
  tileY: number;
  facing: Direction;
  /** Builds the routine bound to the freshly-placed NPC (Strategy). */
  routine: (ctx: NpcContext) => NpcRoutineStrategy;
  /** What pressing `interact` while facing this NPC does (dialog/overlay). */
  onInteract: () => void;
  deps: NpcDeps;
}

/**
 * A grid-based overworld NPC (FD-13).
 *
 * Like the {@link Player}, it is a `Phaser.GameObjects.Sprite` that owns its
 * texture, directional animations and grid↔pixel mapping, and delegates
 * behaviour to a {@link NpcRoutineStrategy}. It also is an {@link Interactable}:
 * it occupies its single tile and runs its configured action when the player
 * faces it and presses `interact`. The sprite is the only Phaser-aware part, so
 * the routines stay testable through the pure {@link NpcContext} seam.
 *
 * Instances are recycled across scenes by the {@link NpcPool}; {@link reset}
 * re-homes a pooled sprite onto a new scene without reallocating it.
 */
export class Npc extends Phaser.GameObjects.Sprite implements NpcContext, Interactable {
  readonly tileSize = TILE_SIZE;

  gridX = 0;
  gridY = 0;
  facing: Direction = 'down';

  private textureKey = '';
  private deps: NpcDeps = { isBlocked: () => false, isPaused: () => false };
  private onInteract: () => void = () => undefined;
  private routine: NpcRoutineStrategy = new IdleStrategy();
  /** False once Phaser has destroyed this sprite (e.g. on scene shutdown). */
  private alive = true;

  constructor(scene: Phaser.Scene, init: NpcInit) {
    super(scene, 0, 0, init.textureKey, IDLE_FRAME[init.facing]);
    // Bottom-center origin so the 16×24 sprite's feet sit on the grid cell.
    this.setOrigin(0.5, 1);
    // A scene shutdown destroys this sprite (nulling `anims` etc.), so track it:
    // a destroyed sprite must never be parked in or handed out by the pool.
    this.once(Phaser.GameObjects.Events.DESTROY, () => {
      this.alive = false;
    });
    this.reset(scene, init);
  }

  /** Whether the pool may still recycle this sprite (false after Phaser destroys it). */
  get reusable(): boolean {
    return this.alive;
  }

  /**
   * (Re)initialises this NPC onto `scene` from `init` (Object Pool).
   *
   * A pooled sprite has been parked since its scene's SHUTDOWN, which clears the
   * display list — even when Phaser re-uses the SAME scene instance on re-entry.
   * So we always (re-)add it to the scene's display/update lists, rebind its
   * collaborators and routine, and snap it to its spawn tile. `add.existing`
   * dedupes (Phaser's Array.Add), so calling this on a fresh instance is safe.
   */
  reset(scene: Phaser.Scene, init: NpcInit): void {
    this.scene = scene;
    scene.add.existing(this);
    this.textureKey = init.textureKey;
    this.deps = init.deps;
    this.onInteract = init.onInteract;
    this.facing = init.facing;
    this.setTexture(init.textureKey, IDLE_FRAME[init.facing]);
    ensureActorAnimations(scene, init.textureKey);
    this.setActive(true).setVisible(true);
    this.snapToGrid(init.tileX, init.tileY);
    this.routine = init.routine(this);
  }

  /**
   * Detaches from the display so the {@link NpcPool} can hold it dormant.
   *
   * Called from a scene's SHUTDOWN handler, by which point Phaser may have
   * already torn the sprite down — `anims` can be undefined and the object may be
   * destroyed — so every access is guarded. A destroyed sprite is simply left
   * alone (the pool drops it via {@link reusable}).
   */
  retire(): void {
    if (!this.alive) return;
    this.anims?.stop();
    this.setActive(false).setVisible(false);
  }

  /**
   * Per-frame routine driver, called by the scene (not Phaser's update list,
   * which only drives `preUpdate` for animations — hence `tick`, not `update`).
   * Held still while the world is paused (a dialog/overlay is open).
   */
  tick(time: number, delta: number): void {
    if (this.deps.isPaused()) return;
    this.routine.update(time, delta);
  }

  // --- Interactable --------------------------------------------------------

  occupies(tileX: number, tileY: number): boolean {
    return this.gridX === tileX && this.gridY === tileY;
  }

  interact(): void {
    this.onInteract();
  }

  // --- NpcContext: position ------------------------------------------------

  get worldX(): number {
    return this.x;
  }

  get worldY(): number {
    return this.y;
  }

  snapToGrid(tileX: number, tileY: number): void {
    this.gridX = tileX;
    this.gridY = tileY;
    const x = tileX * this.tileSize + this.tileSize / 2;
    const y = tileY * this.tileSize + this.tileSize;
    this.setPosition(x, y);
    this.setDepth(characterDepth(y));
  }

  moveTo(worldX: number, worldY: number): void {
    this.setPosition(worldX, worldY);
    this.setDepth(characterDepth(worldY));
  }

  isBlocked(tileX: number, tileY: number): boolean {
    return this.deps.isBlocked(tileX, tileY);
  }

  face(dir: Direction): void {
    this.facing = dir;
    this.anims.stop();
    this.setFrame(IDLE_FRAME[dir]);
  }

  /** Plays the looping walk animation — used by {@link PatrolStrategy} via moveTo. */
  playWalk(dir: Direction): void {
    this.anims.play(actorAnimKey(this.textureKey, dir), true);
  }
}
