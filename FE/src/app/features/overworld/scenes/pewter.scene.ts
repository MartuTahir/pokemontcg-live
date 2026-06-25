import { firstValueFrom } from 'rxjs';

import { DeckService } from '../../../core/services/deck.service';
import { GameBridge } from '../../../core/services/game-bridge';

import { LocationConfig, LocationScene, SceneExit } from './location-scene';
import { PEWTER_NPCS } from './npc/npc-config';
import {
  PEWTER_TILEMAP,
  PEWTER_TILESET_IMAGES,
  queuePewterAssets,
} from './pewter-assets';

/**
 * Gym gate copy. Lifted verbatim from the design-system "Error sin mazos" voice
 * (docs/design-system.md) and kept identical to the matchmaking empty-state, so
 * the player hears one consistent nudge toward the Centro across the whole app.
 */
const GYM_GATE_DIALOG = {
  speaker: 'Cartel',
  lines: [
    'Tu aventura no puede arrancar sin equipo.',
    '¡Acercate al Centro Pokémon para armar uno!',
  ],
};

/**
 * Maps the `buildings` collection-of-images gids (firstgid 1317) to the image
 * keys preloaded in FD-10 (pewter-assets.ts). Tiled places these tiles in the
 * `decoration` tile layer, but Phaser can't draw collection-of-images tiles
 * inside a tile layer — so we read the cells and place real Image objects
 * instead (#272, FD-11 plan A).
 */
const BUILDING_GID_TO_KEY: Record<number, string> = {
  1317: 'casa',
  1318: 'centro',
  1319: 'gym',
  1320: 'mart',
  1321: 'museo',
};

/** Pewter City configuration for the shared {@link LocationScene} base (FD-14). */
const PEWTER_CONFIG: LocationConfig = {
  key: 'pewter',
  tilemapKey: PEWTER_TILEMAP.key,
  tilesets: PEWTER_TILESET_IMAGES.map((t) => ({ name: t.key, image: t.key })),
  layers: ['ground', 'decoration', 'collision'],
  collisionLayer: 'collision',
  playerTexture: 'player_m',
  // Doors out of Pewter. The Gym is gated on the player owning ≥1 deck (FD-14).
  exits: [
    { door: 'npc_enfermera_door', target: 'centro' },
    { door: 'gym_door', target: 'gym', gated: true },
  ],
  npcs: PEWTER_NPCS,
  queueAssets: queuePewterAssets,
};

/**
 * PewterScene (key `'pewter'`) — Pewter City, the overworld hub (#233 / FD-11).
 *
 * All the tilemap/player/teleport behaviour lives in {@link LocationScene}; this
 * subclass only supplies {@link PEWTER_CONFIG} and overrides {@link placeExtras}
 * to render the collection-of-images buildings (#272), which are unique to the
 * open-world Pewter map.
 */
export class PewterScene extends LocationScene {
  protected readonly config = PEWTER_CONFIG;

  constructor() {
    super('pewter');
  }

  /**
   * Renders the collection-of-images buildings (#272). Phaser leaves these tiles
   * blank inside the `decoration` layer, so we scan that layer for building gids
   * and drop a real Image per cell. Tiled anchors oversized tile-layer tiles at
   * the cell's bottom-left, so we mirror that with `setOrigin(0, 1)` and y-sort
   * by the bottom edge — the convention FD-12's player (#234) reuses.
   */
  /**
   * Gym gate (FD-14, H5/H9): you can't enter the Gym without a deck. Checked
   * once, right before teleporting — never per step. Fetches `/decks` fresh each
   * time (cheap, and correct after the player just built a deck in the Centro).
   * Fail-closed: any missing seam or network error keeps the door shut.
   */
  protected override canTeleport(exit: SceneExit): boolean | Promise<boolean> {
    if (!exit.gated) return true;
    return this.checkGymGate();
  }

  private async checkGymGate(): Promise<boolean> {
    const decks = this.registry.get('decks') as DeckService | undefined;
    const bridge = this.registry.get('bridge') as GameBridge | undefined;
    if (!decks || !bridge) return false;

    try {
      const owned = await firstValueFrom(decks.list());
      if (owned.length > 0) return true;
      bridge.openDialog(GYM_GATE_DIALOG);
      return false;
    } catch {
      // Network/API failure: don't crash the scene and don't slip the player in.
      return false;
    }
  }

  protected override placeExtras(): void {
    const map = this.map;
    if (!map) return;
    const decoration = map.getLayer('decoration');
    if (!decoration) return;

    for (const row of decoration.data) {
      for (const tile of row) {
        const key = BUILDING_GID_TO_KEY[tile.index];
        if (!key) continue;
        const bottom = tile.pixelY + map.tileHeight;
        this.add.image(tile.pixelX, bottom, key).setOrigin(0, 1).setDepth(bottom);
      }
    }
  }
}
