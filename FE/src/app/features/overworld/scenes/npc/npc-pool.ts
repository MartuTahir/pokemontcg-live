import * as Phaser from 'phaser';

import { Npc, NpcInit } from './npc';

/** Builds an {@link Npc} for a scene — seam so the pool unit-tests without Phaser. */
export type NpcFactory = (scene: Phaser.Scene, init: NpcInit) => Npc;

/**
 * Object Pool for overworld NPCs (FD-13).
 *
 * NPC routines are cheap, but the sprites — texture, animations, GPU handles —
 * are not, and the same actor sheet is reused across maps (a nurse in the Centro,
 * another elsewhere). Instead of allocating and destroying a sprite every time
 * the player crosses a door, the pool keeps dormant {@link Npc}s keyed by texture
 * and re-homes one onto the new scene via {@link Npc.reset}. Lives at game scope
 * (one per overworld), so it survives scene shutdowns.
 *
 * The pool never destroys sprites; {@link release} parks them. They die with the
 * Phaser game itself, which is the only moment the GPU resources should be freed.
 */
export class NpcPool {
  private readonly free = new Map<string, Npc[]>();

  constructor(
    private readonly factory: NpcFactory = (scene, init) => new Npc(scene, init),
  ) {}

  /** Borrows a dormant NPC for `init.textureKey` (re-homed to `scene`), or builds one. */
  acquire(scene: Phaser.Scene, init: NpcInit): Npc {
    const bucket = this.free.get(init.textureKey);
    // Skip any sprite Phaser destroyed while it sat in the pool (scene shutdown).
    while (bucket && bucket.length > 0) {
      const recycled = bucket.pop() as Npc;
      if (recycled.reusable) {
        recycled.reset(scene, init);
        return recycled;
      }
    }
    return this.factory(scene, init);
  }

  /** Parks an NPC back in the pool, dormant, keyed by its texture for reuse. */
  release(textureKey: string, npc: Npc): void {
    npc.retire();
    // A sprite destroyed by the scene shutdown can't be recycled — drop it.
    if (!npc.reusable) return;
    const bucket = this.free.get(textureKey);
    if (bucket) {
      bucket.push(npc);
    } else {
      this.free.set(textureKey, [npc]);
    }
  }

  /** Count of dormant NPCs for a texture — for assertions and diagnostics. */
  dormantCount(textureKey: string): number {
    return this.free.get(textureKey)?.length ?? 0;
  }
}
