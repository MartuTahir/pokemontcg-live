import * as Phaser from 'phaser';

import { InputStrategy } from '../../../../core/input/input-strategy';

import {
  actorAnimKey,
  ensureActorAnimations,
  IDLE_FRAME,
  TILE_SIZE,
} from '../actor-frames';

import { Direction } from './direction';
import { IdleState } from './idle.state';
import { PlayerContext } from './player-context';
import { characterDepth } from './player-depth';
import { PlayerState } from './player-state';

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
    ensureActorAnimations(scene, texture);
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
    this.anims.play(actorAnimKey(this.textureKey, dir), true);
  }

  playIdle(dir: Direction): void {
    this.anims.stop();
    this.setFrame(IDLE_FRAME[dir]);
  }
}
