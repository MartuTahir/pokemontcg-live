import { InputStrategy } from '../../../../core/input/input-strategy';
import { DIRECTION_DELTA } from '../player/direction';

import { Interactable } from './interactable';

/** The tile the player currently faces — the cell one step ahead of them. */
export interface FacedTile {
  tileX: number;
  tileY: number;
}

/** Minimal player view the interactor reads (decoupled from the Phaser sprite). */
export interface InteractorTarget {
  gridX: number;
  gridY: number;
  facing: keyof typeof DIRECTION_DELTA;
}

/**
 * Triggers NPC/object interactions in the overworld (FD-13).
 *
 * Polled once per frame from the scene's `update`, alongside the player and the
 * input flush. On the rising edge of `interact` (E / touch `A`) it looks at the
 * tile the player faces and fires the {@link Interactable} sitting there — an NPC
 * or a map object. It stays silent while the world is frozen (a dialog/overlay is
 * open) so closing a dialog with the advance key can't immediately re-trigger it.
 *
 * It owns no Phaser state: the player is read through {@link InteractorTarget} and
 * the "is the world accepting input?" gate is injected, so it unit-tests with
 * plain fakes — the same seam discipline as the player's State machine.
 */
export class NpcInteractor {
  constructor(
    private readonly input: InputStrategy,
    private readonly target: InteractorTarget,
    private readonly isEnabled: () => boolean,
    private readonly interactables: readonly Interactable[],
  ) {}

  /** Faced tile = the player's cell plus one step in their facing direction. */
  private facedTile(): FacedTile {
    const { dx, dy } = DIRECTION_DELTA[this.target.facing];
    return { tileX: this.target.gridX + dx, tileY: this.target.gridY + dy };
  }

  update(): void {
    if (!this.isEnabled()) return;
    if (!this.input.justPressed('interact')) return;

    const { tileX, tileY } = this.facedTile();
    for (const it of this.interactables) {
      if (it.occupies(tileX, tileY)) {
        it.interact();
        return; // one interaction per press
      }
    }
  }
}
