/**
 * Gym / Trainer Fan Club asset manifest + queue (FD-14).
 *
 * Loaded lazily the first time the player teleports in (§2.4) — never at boot.
 * Only the map-specific assets live here: the tilemap JSON and its
 * `trainer_fan_club` tileset image. Actor sprite sheets are already loaded
 * globally by BootScene (pewter-assets.ts), so they're omitted.
 */

import { AssetLoader } from './pewter-assets';

const ASSETS = 'assets';

export const GYM_TILEMAP = {
  key: 'gym',
  url: `${ASSETS}/maps/trainer_fan_club.json`,
};

/** 16×16 tileset referenced by trainer_fan_club.json (name `trainer_fan_club`). */
export const GYM_TILESET_IMAGES = [
  { key: 'trainer_fan_club', url: `${ASSETS}/tilesets/trainer_fan_club.png` },
] as const;

/** Map-specific keys this scene owns — unloaded on shutdown (FD-14 §2.4). */
export const GYM_OWNED_KEYS = {
  tilemap: [GYM_TILEMAP.key],
  images: GYM_TILESET_IMAGES.map((t) => t.key),
};

/** Queue the Gym's lazy assets onto the loader. */
export function queueGymAssets(load: AssetLoader): void {
  load.tilemapTiledJSON(GYM_TILEMAP.key, GYM_TILEMAP.url);
  for (const t of GYM_TILESET_IMAGES) load.image(t.key, t.url);
}
