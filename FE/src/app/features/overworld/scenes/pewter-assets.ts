/**
 * Pewter City asset manifest + queue (#232 / FD-10).
 *
 * Pewter is the only location preloaded at boot. Centro and Gym load lazily when
 * the player teleports into them (FD-14), per the §2.4 "only the active scene"
 * rule — preloading every map up front would waste memory and stall the boot.
 *
 * The queue takes an {@link AssetLoader} (a minimal slice of Phaser's
 * LoaderPlugin) so it can be unit-tested with a mock loader, no real Phaser game
 * required — same seam philosophy as PhaserGameFactory (FD-01).
 */

export interface AssetLoader {
  image(key: string, url: string): unknown;
  spritesheet(
    key: string,
    url: string,
    config: { frameWidth: number; frameHeight: number },
  ): unknown;
  tilemapTiledJSON(key: string, url: string): unknown;
}

const ASSETS = 'assets';

/** Overworld actor sheets — 16×24 frames (FD-05 spec). */
const SPRITE_FRAME = { frameWidth: 16, frameHeight: 24 };
export const PEWTER_SPRITES = [
  { key: 'player_m', url: `${ASSETS}/sprites/player/player_male.png` },
  { key: 'player_f', url: `${ASSETS}/sprites/player/player_female.png` },
  { key: 'profesor', url: `${ASSETS}/sprites/npcs/profesor.png` },
  { key: 'npc_f2', url: `${ASSETS}/sprites/npcs/npc_f2.png` },
  { key: 'npc_m2', url: `${ASSETS}/sprites/npcs/npc_m2.png` },
  { key: 'enfermera', url: `${ASSETS}/sprites/npcs/enfermera.png` },
] as const;

/** Standard 16×16 tileset images referenced by pewter_city.json. */
export const PEWTER_TILESET_IMAGES = [
  { key: 'overworld_main', url: `${ASSETS}/tilesets/overworld_main.png` },
] as const;

/** buildings.tsx is a Collection of Images — each building is its own image. */
export const PEWTER_BUILDING_IMAGES = [
  { key: 'casa', url: `${ASSETS}/buildings/casa.png` },
  { key: 'centro', url: `${ASSETS}/buildings/centro.png` },
  { key: 'gym', url: `${ASSETS}/buildings/gym.png` },
  { key: 'mart', url: `${ASSETS}/buildings/mart.png` },
  { key: 'museo', url: `${ASSETS}/buildings/museo.png` },
] as const;

export const PEWTER_TILEMAP = { key: 'pewter', url: `${ASSETS}/maps/pewter_city.json` };

/** Queue every Pewter asset onto the loader. FD-11 binds them into the tilemap. */
export function queuePewterAssets(load: AssetLoader): void {
  load.tilemapTiledJSON(PEWTER_TILEMAP.key, PEWTER_TILEMAP.url);
  for (const t of PEWTER_TILESET_IMAGES) load.image(t.key, t.url);
  for (const b of PEWTER_BUILDING_IMAGES) load.image(b.key, b.url);
  for (const s of PEWTER_SPRITES) load.spritesheet(s.key, s.url, SPRITE_FRAME);
}
