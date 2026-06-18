import { LocationConfig, LocationScene, resolveSpawnTile } from './location-scene';
import { OVERHEAD_DEPTH } from './player/player-depth';

interface FakeLayer {
  setCollisionByExclusion: jasmine.Spy;
  setDepth: jasmine.Spy;
  setVisible: jasmine.Spy;
}

/** Minimal TiledObject shape resolveSpawnTile reads. */
interface FakeObject {
  name: string;
  x: number;
  y: number;
}

/** A findObject mock backed by a fixed object list (mirrors Phaser's API). */
function lookup(objects: FakeObject[]) {
  return {
    findObject: (_layer: string, cb: (o: FakeObject) => boolean) =>
      objects.find(cb) ?? null,
  };
}

describe('resolveSpawnTile (FD-14 spawn selection)', () => {
  const objects: FakeObject[] = [
    { name: 'spawn', x: 119, y: 461.5 },
    { name: 'spawn_from_gym', x: 216, y: 248 },
    { name: 'spawn_from_centro', x: 248, y: 392 },
  ];

  it('prefers spawn_from_<source> when arriving from a known scene', () => {
    expect(resolveSpawnTile(lookup(objects), 'gym', 16, 16)).toEqual({
      tileX: 13,
      tileY: 15,
    });
  });

  it('falls back to the default spawn when no source is given (cold boot)', () => {
    expect(resolveSpawnTile(lookup(objects), undefined, 16, 16)).toEqual({
      tileX: 7,
      tileY: 28,
    });
  });

  it('falls back to the default spawn when the source-specific spawn is absent', () => {
    // Arriving "from pewter" but this map only defines a plain `spawn`.
    expect(resolveSpawnTile(lookup(objects), 'pewter', 16, 16)).toEqual({
      tileX: 7,
      tileY: 28,
    });
  });

  it('defaults to tile (0,0) when not even a default spawn exists', () => {
    expect(resolveSpawnTile(lookup([]), 'gym', 16, 16)).toEqual({
      tileX: 0,
      tileY: 0,
    });
  });
});

/** A concrete LocationScene with two tilesets and an overhead layer. */
class TestScene extends LocationScene {
  protected readonly config: LocationConfig = {
    key: 'centro',
    tilemapKey: 'centro',
    tilesets: [
      { name: 'interior', image: 'interior' },
      { name: 'extra', image: 'extra' },
    ],
    layers: ['ground', 'decoration', 'collision', 'overhead'],
    collisionLayer: 'collision',
    overheadLayer: 'overhead',
    playerTexture: 'player_m',
    exits: [],
    queueAssets: () => undefined,
  };

  constructor() {
    super('centro');
  }
}

describe('LocationScene (FD-14 shared base)', () => {
  let scene: TestScene;
  let layers: Record<string, FakeLayer>;
  let addTilesetImage: jasmine.Spy;
  let createLayer: jasmine.Spy;
  let setBounds: jasmine.Spy;
  let startFollow: jasmine.Spy;

  beforeEach(() => {
    layers = {};
    addTilesetImage = jasmine
      .createSpy('addTilesetImage')
      .and.callFake((name: string) => ({ name }));
    createLayer = jasmine.createSpy('createLayer').and.callFake((name: string) => {
      const layer: FakeLayer = {
        setCollisionByExclusion: jasmine.createSpy('setCollisionByExclusion'),
        setDepth: jasmine.createSpy('setDepth'),
        setVisible: jasmine.createSpy('setVisible'),
      };
      layers[name] = layer;
      return layer;
    });
    setBounds = jasmine.createSpy('setBounds');
    startFollow = jasmine.createSpy('startFollow');

    scene = new TestScene();
    (scene as unknown as { make: unknown }).make = {
      tilemap: () => ({
        addTilesetImage,
        createLayer,
        tileWidth: 16,
        tileHeight: 16,
        widthInPixels: 256,
        heightInPixels: 160,
      }),
    };
    (scene as unknown as { cameras: unknown }).cameras = {
      main: { setBounds, startFollow, setRoundPixels: jasmine.createSpy('setRoundPixels') },
    };
    // No input/bridge seams → renders the map but spawns no player.
    (scene as unknown as { registry: unknown }).registry = { get: () => undefined };

    scene.create();
  });

  it('binds every configured tileset by name', () => {
    expect(addTilesetImage).toHaveBeenCalledWith('interior', 'interior');
    expect(addTilesetImage).toHaveBeenCalledWith('extra', 'extra');
  });

  it('creates every configured layer in order', () => {
    const created = createLayer.calls.allArgs().map((a: unknown[]) => a[0]);
    expect(created).toEqual(['ground', 'decoration', 'collision', 'overhead']);
  });

  it('enables collision by exclusion and hides the collision layer', () => {
    expect(layers['collision'].setCollisionByExclusion).toHaveBeenCalledWith([-1]);
    expect(layers['collision'].setVisible).toHaveBeenCalledWith(false);
  });

  it('lifts the overhead layer above the character depth band', () => {
    expect(layers['overhead'].setDepth).toHaveBeenCalledWith(OVERHEAD_DEPTH);
  });

  it('sets camera bounds to the map size', () => {
    expect(setBounds).toHaveBeenCalledWith(0, 0, 256, 160);
  });

  it('does not spawn a player without the input/bridge seams', () => {
    expect(startFollow).not.toHaveBeenCalled();
  });
});
