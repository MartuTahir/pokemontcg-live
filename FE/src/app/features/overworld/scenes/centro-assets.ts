/**
 * Centro Pokémon asset manifest + queue (FD-14).
 *
 * Loaded lazily the first time the player teleports in (§2.4) — never at boot.
 * Only the map-specific assets live here: the tilemap JSON and its `interior`
 * tileset image. The actor sprite sheets (player, nurse, …) are already loaded
 * globally by BootScene (pewter-assets.ts), so they're intentionally omitted.
 */

import { AssetLoader } from './pewter-assets';

const ASSETS = 'assets';

export const CENTRO_TILEMAP = {
  key: 'centro',
  url: `${ASSETS}/maps/centro_pokemon.json`,
};

/** 16×16 tileset referenced by centro_pokemon.json (name `interior`). */
export const CENTRO_TILESET_IMAGES = [
  { key: 'interior', url: `${ASSETS}/tilesets/interior.png` },
] as const;

/** Map-specific keys this scene owns — unloaded on shutdown (FD-14 §2.4). */
export const CENTRO_OWNED_KEYS = {
  tilemap: [CENTRO_TILEMAP.key],
  images: CENTRO_TILESET_IMAGES.map((t) => t.key),
};

/** Queue Centro's lazy assets onto the loader. */
export function queueCentroAssets(load: AssetLoader): void {
  load.tilemapTiledJSON(CENTRO_TILEMAP.key, CENTRO_TILEMAP.url);
  for (const t of CENTRO_TILESET_IMAGES) load.image(t.key, t.url);
}
