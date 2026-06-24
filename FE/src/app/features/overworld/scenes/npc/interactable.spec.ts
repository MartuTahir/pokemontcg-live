import { MapInteractable } from './interactable';

describe('MapInteractable (FD-13 non-NPC objects)', () => {
  it('occupies every tile inside its rectangle', () => {
    const it = new MapInteractable(2, 3, 4, 4, () => undefined);

    expect(it.occupies(2, 3)).toBeTrue();
    expect(it.occupies(4, 4)).toBeTrue();
    expect(it.occupies(3, 4)).toBeTrue();
  });

  it('does not occupy tiles outside its rectangle', () => {
    const it = new MapInteractable(2, 3, 4, 4, () => undefined);

    expect(it.occupies(1, 3)).toBeFalse();
    expect(it.occupies(5, 4)).toBeFalse();
    expect(it.occupies(3, 2)).toBeFalse();
  });

  it('runs its action when interacted with', () => {
    let fired = 0;
    const it = new MapInteractable(0, 0, 0, 0, () => (fired += 1));

    it.interact();

    expect(fired).toBe(1);
  });
});
