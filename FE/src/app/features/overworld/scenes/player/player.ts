import * as Phaser from 'phaser';

import { InputStrategy } from '../../../../core/input/input-strategy';

import { Direction } from './direction';
import { IdleState } from './idle.state';
import { PlayerContext } from './player-context';
import { characterDepth } from './player-depth';
import { PlayerState } from './player-state';

/** Default pixels per tile (GBA 16×16 grid). */
const TILE_SIZE = 16;

/**
 * Walk-cycle frame order for each direction, on the FD-05 sub-sheet layout
 * (`[down·A, down·B, down·C, up…, left…, right…]`, 12 frames). The center frame
 * is the standing pose, so the cycle is `[stand, footA, stand, footB]`.
 */
const WALK_FRAMES: Record<Direction, number[]> = {
  down: [1, 0, 1, 2],
  up: [4, 3, 4, 5],
  left: [7, 6, 7, 8],
  right: [10, 9, 10, 11],
};

/** Idle frame per direction — the center (standing) frame of each row. */
const IDLE_FRAME: Record<Direction, number> = {
  down: 1,
  up: 4,
  left: 7,
  right: 10,
};

const WALK_FRAME_RATE = 6;

/** Collaborators the scene wires into the player (FD-04 input, FD-11 collision, FD-03 bridge). */
export interface PlayerDeps {
  input: InputStrategy;
  isBlocked(tileX: number, tileY: number): boolean;
  isInputEnabled(): boolean;
  isDialogActive(): boolean;
}

/**
 * Grid-based overworld player (FD-12, #234).
 *
 * A `Phaser.GameObjects.Sprite` that delegates all behaviour to a State machine
 * ({@link IdleState} / {@link WalkState} / {@link TalkingState}). The sprite is
 * the only Phaser-aware part: it owns the texture, the directional animations
 * and the grid↔pixel mapping, and exposes the rest of itself as a pure
 * {@link PlayerContext} the states drive. Movement is strictly grid-locked.
 * Depth tracks the feet for y-sort against other characters, but sits in a band
 * above every building ({@link characterDepth}) so no building ever draws over
 * the player — buildings are scenery the player always walks in front of (#234).
 */
export class Player extends Phaser.GameObjects.Sprite implements PlayerContext {
  readonly tileSize = TILE_SIZE;
  readonly inputStrategy: InputStrategy;

  gridX: number;
  gridY: number;
  facing: Direction = 'down';

  private readonly deps: PlayerDeps;
  private readonly textureKey: string;
  private currentState: PlayerState;

  constructor(
    scene: Phaser.Scene,
    tileX: number,
    tileY: number,
    texture: string,
    deps: PlayerDeps,
  ) {
    super(scene, 0, 0, texture, IDLE_FRAME.down);

    this.inputStrategy = deps.input;
    this.deps = deps;
    this.textureKey = texture;
    this.gridX = tileX;
    this.gridY = tileY;

    // Bottom-center origin: the sprite's anchor sits on the tile's floor, so a
    // 16×24 sprite stands one tile tall with its feet on the grid cell.
    this.setOrigin(0.5, 1);
    this.ensureAnimations();
    this.snapToGrid(tileX, tileY);

    scene.add.existing(this);
    this.currentState = new IdleState(this);
  }

  // --- Per-frame driver ----------------------------------------------------

  /** Advance the State machine. Called by the scene's `update(time, delta)`. */
  step(delta: number): void {
    this.currentState = this.currentState.update(delta);
  }

  // --- PlayerContext: world position --------------------------------------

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

  // --- PlayerContext: collaborators ---------------------------------------

  isBlocked(tileX: number, tileY: number): boolean {
    return this.deps.isBlocked(tileX, tileY);
  }

  isInputEnabled(): boolean {
    return this.deps.isInputEnabled();
  }

  isDialogActive(): boolean {
    return this.deps.isDialogActive();
  }

  // --- PlayerContext: animation -------------------------------------------

  playWalk(dir: Direction): void {
    this.anims.play(this.animKey(dir), true);
  }

  playIdle(dir: Direction): void {
    this.anims.stop();
    this.setFrame(IDLE_FRAME[dir]);
  }

  // --- Animation setup -----------------------------------------------------

  private animKey(dir: Direction): string {
    return `${this.textureKey}_walk_${dir}`;
  }

  /** Register the four directional walk animations once per texture. */
  private ensureAnimations(): void {
    for (const dir of Object.keys(WALK_FRAMES) as Direction[]) {
      const key = this.animKey(dir);
      if (this.scene.anims.exists(key)) continue;
      this.scene.anims.create({
        key,
        frames: this.scene.anims.generateFrameNumbers(this.textureKey, {
          frames: WALK_FRAMES[dir],
        }),
        frameRate: WALK_FRAME_RATE,
        repeat: -1,
      });
    }
  }
}
