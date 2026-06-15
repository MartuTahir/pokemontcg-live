import {
  AssetLoader,
  PEWTER_BUILDING_IMAGES,
  PEWTER_SPRITES,
  PEWTER_TILEMAP,
  PEWTER_TILESET_IMAGES,
  queuePewterAssets,
} from './pewter-assets';

describe('pewter-assets · queuePewterAssets (#232)', () => {
  let load: jasmine.SpyObj<AssetLoader>;

  beforeEach(() => {
    load = jasmine.createSpyObj<AssetLoader>('AssetLoader', [
      'image',
      'spritesheet',
      'tilemapTiledJSON',
    ]);
    queuePewterAssets(load);
  });

  it('queues the Pewter tilemap JSON', () => {
    expect(load.tilemapTiledJSON).toHaveBeenCalledOnceWith(
      PEWTER_TILEMAP.key,
      PEWTER_TILEMAP.url,
    );
  });

  it('queues every tileset and building image', () => {
    const expected = PEWTER_TILESET_IMAGES.length + PEWTER_BUILDING_IMAGES.length;
    expect(load.image).toHaveBeenCalledTimes(expected);
    for (const b of PEWTER_BUILDING_IMAGES) {
      expect(load.image).toHaveBeenCalledWith(b.key, b.url);
    }
  });

  it('queues every actor as a 16×24 spritesheet', () => {
    expect(load.spritesheet).toHaveBeenCalledTimes(PEWTER_SPRITES.length);
    for (const s of PEWTER_SPRITES) {
      expect(load.spritesheet).toHaveBeenCalledWith(s.key, s.url, {
        frameWidth: 16,
        frameHeight: 24,
      });
    }
  });

  it('does NOT preload Centro or Gym maps (lazy load, §2.4)', () => {
    const urls = load.tilemapTiledJSON.calls
      .allArgs()
      .concat(load.image.calls.allArgs())
      .map((args) => args[1] as string);
    expect(urls.some((u) => u.includes('centro_pokemon'))).toBeFalse();
    expect(urls.some((u) => u.includes('trainer_fan_club'))).toBeFalse();
  });
});
