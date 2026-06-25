import * as Phaser from 'phaser';

import { Npc, NpcInit } from './npc';
import { NpcPool } from './npc-pool';
import { IdleStrategy } from './npc-routine';

interface FakeNpc {
  npc: Npc;
  rec: { resets: number; retires: number };
}

/** A stand-in for the Phaser-bound Npc, tracking reset/retire calls. */
function fakeNpc(textureKey: string): FakeNpc {
  const rec = { resets: 0, retires: 0 };
  const npc = {
    reusable: true,
    reset: () => (rec.resets += 1),
    retire: () => (rec.retires += 1),
    texture: { key: textureKey },
  } as unknown as Npc;
  return { npc, rec };
}

function init(textureKey: string): NpcInit {
  return {
    textureKey,
    tileX: 1,
    tileY: 1,
    facing: 'down',
    routine: () => new IdleStrategy(),
    onInteract: () => undefined,
    deps: { isBlocked: () => false, isPaused: () => false },
  };
}

const SCENE = {} as Phaser.Scene;

describe('NpcPool (FD-13 · Object Pool)', () => {
  it('builds a fresh NPC through the factory on a cold acquire', () => {
    const built = fakeNpc('profesor');
    const factory = jasmine.createSpy('factory').and.returnValue(built.npc);
    const pool = new NpcPool(factory);

    const npc = pool.acquire(SCENE, init('profesor'));

    expect(npc).toBe(built.npc);
    expect(factory).toHaveBeenCalledTimes(1);
  });

  it('reuses a released NPC instead of building a new one', () => {
    const built = fakeNpc('profesor');
    const factory = jasmine.createSpy('factory').and.returnValue(built.npc);
    const pool = new NpcPool(factory);

    const first = pool.acquire(SCENE, init('profesor'));
    pool.release('profesor', first);
    expect(pool.dormantCount('profesor')).toBe(1);

    const second = pool.acquire(SCENE, init('profesor'));

    expect(second).toBe(first); // same instance recycled
    expect(factory).toHaveBeenCalledTimes(1); // factory not called again
    expect(built.rec.resets).toBe(1); // re-homed via reset()
    expect(built.rec.retires).toBe(1); // parked once
    expect(pool.dormantCount('profesor')).toBe(0);
  });

  it('never recycles a sprite Phaser destroyed on scene shutdown', () => {
    const first = fakeNpc('enfermera').npc;
    const second = fakeNpc('enfermera').npc;
    const factory = jasmine.createSpy('factory').and.returnValues(first, second);
    const pool = new NpcPool(factory);

    pool.release('enfermera', pool.acquire(SCENE, init('enfermera')));
    // The scene shutdown destroys the parked sprite.
    (first as unknown as { reusable: boolean }).reusable = false;

    const fresh = pool.acquire(SCENE, init('enfermera'));

    expect(fresh).toBe(second); // dead sprite skipped, a new one built
    expect(factory).toHaveBeenCalledTimes(2);
  });

  it('keys the pool by texture — a different sprite is built fresh', () => {
    const factory = jasmine
      .createSpy('factory')
      .and.callFake((_s: Phaser.Scene, i: NpcInit) => fakeNpc(i.textureKey).npc);
    const pool = new NpcPool(factory);

    pool.release('profesor', pool.acquire(SCENE, init('profesor')));
    pool.acquire(SCENE, init('enfermera'));

    expect(factory).toHaveBeenCalledTimes(2); // no cross-texture reuse
    expect(pool.dormantCount('profesor')).toBe(1);
    expect(pool.dormantCount('enfermera')).toBe(0);
  });
});
