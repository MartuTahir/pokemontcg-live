import { GYM_OWNED_KEYS, GYM_TILEMAP, queueGymAssets } from './gym-assets';
import { LocationConfig, LocationScene } from './location-scene';
import { GYM_NPCS } from './npc/npc-config';

/** Gym / Trainer Fan Club configuration for the shared {@link LocationScene}. */
const GYM_CONFIG: LocationConfig = {
  key: 'gym',
  tilemapKey: GYM_TILEMAP.key,
  tilesets: [{ name: 'trainer_fan_club', image: 'trainer_fan_club' }],
  layers: ['ground', 'decoration', 'collision', 'overhead'],
  collisionLayer: 'collision',
  overheadLayer: 'overhead',
  playerTexture: 'player_m',
  // The single door leads back out to Pewter.
  exits: [{ door: 'exit_door', target: 'pewter' }],
  npcs: GYM_NPCS,
  queueAssets: queueGymAssets,
  ownedKeys: GYM_OWNED_KEYS,
};

/**
 * GymScene (key `'gym'`) — the Gym / Trainer Fan Club interior (FD-09 / FD-14).
 *
 * Pure configuration over {@link LocationScene}. The *entry* gate (≥1 deck) is
 * enforced on the Pewter side, before teleporting in, so this scene only needs
 * to render and wire its door back out to Pewter.
 */
export class GymScene extends LocationScene {
  protected readonly config = GYM_CONFIG;

  constructor() {
    super('gym');
  }

  /** Reaching the Gym ends the onboarding hints (FD-13 onboarding). */
  override create(): void {
    super.create();
    this.bridge?.markGymVisited();
  }
}
