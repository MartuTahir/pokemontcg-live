import { InputStrategy } from '../../../../core/input/input-strategy';

import { Direction } from './direction';

/**
 * Everything the player {@link PlayerState} machine operates on, abstracted away
 * from Phaser (FD-12, #234).
 *
 * The states never touch a real `Phaser.GameObjects.Sprite`, a texture or the
 * GPU — they read input, query collision and command movement/animation through
 * this seam. That is what makes the State machine unit-testable with a plain
 * fake, exactly like {@link AssetLoader} let FD-10 test the asset queue without
 * booting a game.
 *
 * Coordinates come in two flavours:
 *  - **grid** (`gridX`/`gridY`): the logical tile the player occupies. Movement
 *    is strictly grid-locked — these are always integers.
 *  - **world** (`worldX`/`worldY`): the rendered pixel position, which only
 *    differs from the grid anchor mid-step while a {@link WalkState} interpolates.
 */
export interface PlayerContext {
  readonly inputStrategy: InputStrategy;

  /** Logical tile the player stands on (integer grid coordinates). */
  gridX: number;
  gridY: number;

  /** Direction the player currently faces (drives the idle frame). */
  facing: Direction;

  /** Pixels per tile (16). */
  readonly tileSize: number;

  /** Current rendered pixel position (equals the grid anchor when idle). */
  readonly worldX: number;
  readonly worldY: number;

  /** True when the destination tile blocks movement (collision or out of bounds). */
  isBlocked(tileX: number, tileY: number): boolean;

  /** False while an overlay/dialog has frozen input (`GameBridge.inputEnabled`). */
  isInputEnabled(): boolean;

  /** True while a dialog is keeping the player in {@link TalkingState}. */
  isDialogActive(): boolean;

  /** Land exactly on a tile: updates the grid coords and snaps the sprite. */
  snapToGrid(tileX: number, tileY: number): void;

  /** Move the sprite to an absolute pixel position mid-step (no grid change). */
  moveTo(worldX: number, worldY: number): void;

  /** Play the looping walk animation for a direction. */
  playWalk(dir: Direction): void;

  /** Show the static idle frame facing a direction. */
  playIdle(dir: Direction): void;
}
