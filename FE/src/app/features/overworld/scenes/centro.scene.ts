import { CENTRO_OWNED_KEYS, CENTRO_TILEMAP, queueCentroAssets } from './centro-assets';
import { LocationConfig, LocationScene } from './location-scene';
import { CENTRO_NPCS } from './npc/npc-config';

/** Centro Pokémon configuration for the shared {@link LocationScene} (FD-14). */
const CENTRO_CONFIG: LocationConfig = {
  key: 'centro',
  tilemapKey: CENTRO_TILEMAP.key,
  tilesets: [{ name: 'interior', image: 'interior' }],
  layers: ['ground', 'decoration', 'collision', 'overhead'],
  collisionLayer: 'collision',
  overheadLayer: 'overhead',
  playerTexture: 'player_m',
  // The single door leads back out to Pewter.
  exits: [{ door: 'exit_door', target: 'pewter' }],
  npcs: CENTRO_NPCS,
  queueAssets: queueCentroAssets,
  ownedKeys: CENTRO_OWNED_KEYS,
};

/**
 * CentroScene (key `'centro'`) — the Pokémon Center interior (FD-08 map / FD-14).
 *
 * Pure configuration over {@link LocationScene}: the base builds the interior
 * tilemap (with its `overhead` layer drawn above the player), spawns the player
 * at `spawn_from_pewter` and wires the `exit_door` teleport back to Pewter.
 */
export class CentroScene extends LocationScene {
  protected readonly config = CENTRO_CONFIG;

  constructor() {
    super('centro');
  }
}
