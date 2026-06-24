import { EMPTY, Observable } from 'rxjs';

import { InputAction } from '../../../../core/input/input-action';
import { InputStrategy } from '../../../../core/input/input-strategy';

import { Interactable } from './interactable';
import { InteractorTarget, NpcInteractor } from './npc-interactor';

/** InputStrategy double whose `interact` edge the test toggles. */
class FakeInput implements InputStrategy {
  pressed = false;
  readonly presses$: Observable<InputAction> = EMPTY;

  isDown(): boolean {
    return false;
  }
  justPressed(action: InputAction): boolean {
    return action === 'interact' && this.pressed;
  }
  update(): void {
    /* no-op */
  }
  destroy(): void {
    /* no-op */
  }
}

/** Interactable spy that occupies a single tile. */
function spyAt(tileX: number, tileY: number): Interactable & { fired: number } {
  return {
    fired: 0,
    occupies: (x, y) => x === tileX && y === tileY,
    interact() {
      this.fired++;
    },
  };
}

describe('NpcInteractor (FD-13 interaction)', () => {
  const target: InteractorTarget = { gridX: 5, gridY: 5, facing: 'right' };

  it('fires the interactable on the tile the player faces', () => {
    const input = new FakeInput();
    input.pressed = true;
    const facing = spyAt(6, 5); // the tile to the right of the player
    const interactor = new NpcInteractor(input, target, () => true, [facing]);

    interactor.update();

    expect(facing.fired).toBe(1);
  });

  it('does nothing when interact is not pressed this frame', () => {
    const input = new FakeInput(); // pressed = false
    const facing = spyAt(6, 5);
    const interactor = new NpcInteractor(input, target, () => true, [facing]);

    interactor.update();

    expect(facing.fired).toBe(0);
  });

  it('stays silent while the world is frozen (an overlay is open)', () => {
    const input = new FakeInput();
    input.pressed = true;
    const facing = spyAt(6, 5);
    const interactor = new NpcInteractor(input, target, () => false, [facing]);

    interactor.update();

    expect(facing.fired).toBe(0);
  });

  it('ignores an interactable the player is not facing', () => {
    const input = new FakeInput();
    input.pressed = true;
    const behind = spyAt(4, 5); // the tile behind the right-facing player
    const interactor = new NpcInteractor(input, target, () => true, [behind]);

    interactor.update();

    expect(behind.fired).toBe(0);
  });

  it('fires only the first matching interactable, once per press', () => {
    const input = new FakeInput();
    input.pressed = true;
    const first = spyAt(6, 5);
    const second = spyAt(6, 5);
    const interactor = new NpcInteractor(input, target, () => true, [first, second]);

    interactor.update();

    expect(first.fired).toBe(1);
    expect(second.fired).toBe(0);
  });
});
