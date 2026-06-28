import { signal, WritableSignal } from '@angular/core';
import { CentroScene } from './centro.scene';
import { GymScene } from './gym.scene';
import {
  cameraBoundsForMap,
  doorArea,
  exitAt,
  LocationConfig,
  LocationScene,
  resolveSpawnTile,
  SceneExit,
} from './location-scene';
import { Player } from './player/player';
import { InputStrategy } from '../../../core/input/input-strategy';
import { GameBridge } from '../../../core/services/game-bridge';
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

describe('cameraBoundsForMap', () => {
  it('centers maps smaller than the logical viewport', () => {
    expect(cameraBoundsForMap(256, 160, 320, 240)).toEqual({
      x: -32,
      y: -40,
      width: 320,
      height: 240,
    });
  });

  it('keeps large maps scrollable with map-sized bounds', () => {
    expect(cameraBoundsForMap(640, 560, 320, 240)).toEqual({
      x: 0,
      y: 0,
      width: 640,
      height: 560,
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
      main: {
        width: 320,
        height: 240,
        setBounds,
        startFollow,
        setRoundPixels: jasmine.createSpy('setRoundPixels'),
      },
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

  it('centers a small interior map inside the logical viewport', () => {
    expect(setBounds).toHaveBeenCalledWith(-32, -40, 320, 240);
  });

  it('does not spawn a player without the input/bridge seams', () => {
    expect(startFollow).not.toHaveBeenCalled();
  });
});

describe('doorArea / exitAt (FD-14 overlap geometry)', () => {
  const exit: SceneExit = { door: 'd', target: 'pewter' };

  it('treats a point door (no width/height) as a single tile', () => {
    const a = doorArea({ x: 216.5, y: 233.5 }, exit, 16, 16);
    expect([a.minTileX, a.maxTileX, a.minTileY, a.maxTileY]).toEqual([13, 13, 14, 14]);
  });

  it('covers every tile a wide rect door spans (Centro exit_door = 2 tiles)', () => {
    const a = doorArea({ x: 112, y: 144, width: 32, height: 16 }, exit, 16, 16);
    expect([a.minTileX, a.maxTileX, a.minTileY, a.maxTileY]).toEqual([7, 8, 9, 9]);
  });

  it('matches the player anywhere inside a wide door', () => {
    const a = doorArea({ x: 112, y: 144, width: 32, height: 16 }, exit, 16, 16);
    expect(exitAt([a], 7, 9)).toBe(exit);
    expect(exitAt([a], 8, 9)).toBe(exit);
  });

  it('returns null when the player is off every door', () => {
    const a = doorArea({ x: 112, y: 144, width: 32, height: 16 }, exit, 16, 16);
    expect(exitAt([a], 8, 8)).toBeNull();
  });
});

/** A LocationScene whose player position the test drives directly. */
class TeleportTestScene extends LocationScene {
  protected readonly config: LocationConfig = {
    key: 'centro',
    tilemapKey: 'centro',
    tilesets: [{ name: 'interior', image: 'interior' }],
    layers: ['ground', 'collision'],
    collisionLayer: 'collision',
    playerTexture: 'player_m',
    exits: [
      { door: 'exit_door', target: 'pewter' },
      { door: 'locked_door', target: 'gym', gated: true },
    ],
    queueAssets: () => undefined,
  };

  constructor() {
    super('centro');
  }

  /** Drop a stand-in player on a tile, bypassing the real Phaser sprite. */
  placePlayerAt(tileX: number, tileY: number): void {
    this.player = { gridX: tileX, gridY: tileY, step: () => undefined } as unknown as Player;
  }
}

describe('LocationScene teleport flow (FD-14)', () => {
  let scene: TeleportTestScene;
  let sceneStart: jasmine.Spy;
  let fadeOut: jasmine.Spy;

  const doors = [
    { name: 'exit_door', x: 112, y: 144, width: 32, height: 16 },
    { name: 'locked_door', x: 64, y: 16, width: 0, height: 0 },
  ];

  beforeEach(() => {
    sceneStart = jasmine.createSpy('start');
    fadeOut = jasmine.createSpy('fadeOut');

    const fakeLayer = {
      setVisible: () => undefined,
      setCollisionByExclusion: () => undefined,
      setDepth: () => undefined,
    };

    scene = new TeleportTestScene();
    (scene as unknown as { make: unknown }).make = {
      tilemap: () => ({
        addTilesetImage: () => ({ name: 'interior' }),
        createLayer: () => fakeLayer,
        findObject: (_layer: string, cb: (o: { name?: string }) => boolean) =>
          doors.find(cb) ?? null,
        tileWidth: 16,
        tileHeight: 16,
        widthInPixels: 256,
        heightInPixels: 160,
      }),
    };
    (scene as unknown as { cameras: unknown }).cameras = {
      main: {
        setBounds: () => undefined,
        startFollow: () => undefined,
        setRoundPixels: () => undefined,
        fadeOut,
        once: (_event: string, cb: () => void) => cb(),
      },
    };
    (scene as unknown as { scene: unknown }).scene = { start: sceneStart };
    (scene as unknown as { registry: unknown }).registry = { get: () => undefined };

    scene.create();
  });

  it('teleports to the target, fading out, when the player steps on the door', () => {
    scene.placePlayerAt(8, 9); // inside exit_door (tiles 7-8, row 9)
    scene.update(0, 16);

    expect(fadeOut).toHaveBeenCalledWith(150);
    // `spawn: 'centro'` → Pewter drops the player in front of the door back here.
    expect(sceneStart).toHaveBeenCalledWith('pewter', { spawn: 'centro' });
  });

  it('does not teleport while the player is off the door', () => {
    scene.placePlayerAt(8, 8);
    scene.update(0, 16);
    expect(sceneStart).not.toHaveBeenCalled();
  });

  it('fires once on the rising edge (no re-trigger while standing on the door)', () => {
    scene.placePlayerAt(8, 9);
    scene.update(0, 16);
    scene.update(0, 16);
    expect(sceneStart).toHaveBeenCalledTimes(1);
  });

  it('blocks a gated door by default (fail-closed until a subclass overrides)', () => {
    scene.placePlayerAt(4, 1); // on locked_door (gated, no override)
    scene.update(0, 16);
    expect(sceneStart).not.toHaveBeenCalled();
  });

  it('teleports on a UI request (Pokédex "Ir al Centro") and consumes it', () => {
    let requested: string | null = 'pewter';
    const consume = jasmine.createSpy('consume').and.callFake(() => (requested = null));
    (scene as unknown as { bridge: unknown }).bridge = {
      teleportRequest: () => requested,
      consumeTeleport: consume,
    };

    scene.update(0, 16);

    expect(consume).toHaveBeenCalled();
    expect(sceneStart).toHaveBeenCalledWith('pewter', { spawn: 'centro' });
  });

  it('consumes but ignores a UI request to the scene we are already in', () => {
    let requested: string | null = 'centro'; // same as this scene's key
    const consume = jasmine.createSpy('consume').and.callFake(() => (requested = null));
    (scene as unknown as { bridge: unknown }).bridge = {
      teleportRequest: () => requested,
      consumeTeleport: consume,
    };

    scene.update(0, 16);

    expect(consume).toHaveBeenCalled();
    expect(sceneStart).not.toHaveBeenCalled();
  });
});

describe('Centro/Gym scenes (FD-14 config)', () => {
  function bindings(scene: LocationScene): { tilesets: string[]; layers: string[] } {
    const tilesets: string[] = [];
    const layers: string[] = [];
    (scene as unknown as { make: unknown }).make = {
      tilemap: () => ({
        addTilesetImage: (name: string) => {
          tilesets.push(name);
          return { name };
        },
        createLayer: (name: string) => {
          layers.push(name);
          return {
            setVisible: () => undefined,
            setCollisionByExclusion: () => undefined,
            setDepth: () => undefined,
          };
        },
        findObject: () => null,
        tileWidth: 16,
        tileHeight: 16,
        widthInPixels: 256,
        heightInPixels: 160,
      }),
    };
    (scene as unknown as { cameras: unknown }).cameras = {
      main: {
        setBounds: () => undefined,
        startFollow: () => undefined,
        setRoundPixels: () => undefined,
      },
    };
    (scene as unknown as { registry: unknown }).registry = { get: () => undefined };
    scene.create();
    return { tilesets, layers };
  }

  it('CentroScene binds the interior tileset and paints its 4 layers', () => {
    const { tilesets, layers } = bindings(new CentroScene());
    expect(tilesets).toEqual(['interior']);
    expect(layers).toEqual(['ground', 'decoration', 'collision', 'overhead']);
  });

  it('GymScene binds the trainer_fan_club tileset and paints its 4 layers', () => {
    const { tilesets, layers } = bindings(new GymScene());
    expect(tilesets).toEqual(['trainer_fan_club']);
    expect(layers).toEqual(['ground', 'decoration', 'collision', 'overhead']);
  });
});

describe('LocationScene asset unload (FD-14 §2.4)', () => {
  it('frees its owned tilemap + tileset on shutdown (interior scenes)', () => {
    const removeTilemap = jasmine.createSpy('tilemap.remove');
    const removeTexture = jasmine.createSpy('textures.remove');
    let shutdownCb: (() => void) | undefined;

    const scene = new CentroScene();
    (scene as unknown as { make: unknown }).make = {
      tilemap: () => ({
        addTilesetImage: (name: string) => ({ name }),
        createLayer: () => ({
          setVisible: () => undefined,
          setCollisionByExclusion: () => undefined,
          setDepth: () => undefined,
        }),
        findObject: () => null,
        tileWidth: 16,
        tileHeight: 16,
        widthInPixels: 256,
        heightInPixels: 160,
      }),
    };
    (scene as unknown as { cameras: unknown }).cameras = {
      main: {
        setBounds: () => undefined,
        startFollow: () => undefined,
        setRoundPixels: () => undefined,
      },
    };
    (scene as unknown as { registry: unknown }).registry = { get: () => undefined };
    (scene as unknown as { events: unknown }).events = {
      once: (_event: string, cb: () => void) => (shutdownCb = cb),
    };
    (scene as unknown as { cache: unknown }).cache = {
      tilemap: { remove: removeTilemap },
    };
    (scene as unknown as { textures: unknown }).textures = {
      exists: () => true,
      remove: removeTexture,
    };

    scene.create();
    shutdownCb?.(); // Phaser fires this when scene.stop() runs

    expect(removeTilemap).toHaveBeenCalledWith('centro');
    expect(removeTexture).toHaveBeenCalledWith('interior');
  });
});

class StepTriggerTestScene extends LocationScene {
  protected readonly config: LocationConfig = {
    key: 'pewter',
    tilemapKey: 'pewter',
    tilesets: [{ name: 'interior', image: 'interior' }],
    layers: ['ground', 'collision'],
    collisionLayer: 'collision',
    playerTexture: 'player_m',
    exits: [],
    npcs: {
      npcs: [],
      objects: [
        {
          object: 'step_door',
          interact: (bridge) => bridge.openDialog({ speaker: '', lines: ['Step dialog'] }),
          triggerOnStep: true,
        },
        {
          object: 'normal_door',
          interact: (bridge) => bridge.openDialog({ speaker: '', lines: ['Normal dialog'] }),
        },
      ],
    },
    queueAssets: () => undefined,
  };

  constructor() {
    super('pewter');
  }

  placePlayerAt(tileX: number, tileY: number): void {
    this.player = { gridX: tileX, gridY: tileY, step: () => undefined } as unknown as Player;
  }
}

describe('LocationScene step-trigger object flow', () => {
  let scene: StepTriggerTestScene;
  let openDialog: jasmine.Spy;
  let bridge: Partial<GameBridge>;
  let inputEnabledSignal: WritableSignal<boolean>;

  const objects = [
    { name: 'step_door', x: 80, y: 80, width: 16, height: 16 },
    { name: 'normal_door', x: 16, y: 16, width: 16, height: 16 },
  ];

  beforeEach(() => {
    openDialog = jasmine.createSpy('openDialog');
    inputEnabledSignal = signal(true);
    bridge = {
      inputEnabled: inputEnabledSignal,
      openDialog,
      teleportRequest: signal(null),
    };

    const fakeLayer = {
      setVisible: () => undefined,
      setCollisionByExclusion: () => undefined,
      setDepth: () => undefined,
    };

    scene = new StepTriggerTestScene();
    const mockMap = {
      addTilesetImage: () => ({ name: 'interior' }),
      createLayer: () => fakeLayer,
      findObject: (_layer: string, cb: (o: { name?: string }) => boolean) =>
        objects.find(cb) ?? null,
      tileWidth: 16,
      tileHeight: 16,
      widthInPixels: 256,
      heightInPixels: 160,
    } as unknown as Phaser.Tilemaps.Tilemap;

    (scene as unknown as { make: unknown }).make = {
      tilemap: () => mockMap,
    };
    (scene as unknown as { cameras: unknown }).cameras = {
      main: {
        setBounds: () => undefined,
        startFollow: () => undefined,
        setRoundPixels: () => undefined,
      },
    };
    const registryMap = new Map<string, unknown>();
    (scene as unknown as { registry: unknown }).registry = {
      get: (key: string) => registryMap.get(key),
      set: (key: string, val: unknown) => registryMap.set(key, val),
    };

    scene.create();

    // Setup player and call spawnNpcs manually
    scene.placePlayerAt(0, 0);
    const mockInput = { justPressed: () => false, update: () => undefined } as unknown as InputStrategy;
    (scene as unknown as { bridge: Partial<GameBridge> }).bridge = bridge;
    scene['spawnNpcs'](mockMap, mockInput, bridge as GameBridge);
  });

  it('triggers dialogue when player steps onto a triggerOnStep object', () => {
    // step_door is at x: 80, y: 80, which is shifted from tileY: 5 to tileY: 6
    scene.placePlayerAt(5, 6);
    scene.update(0, 16);

    expect(openDialog).toHaveBeenCalled();
  });

  it('does not trigger dialogue when player steps onto a non-triggerOnStep object', () => {
    // normal_door is at tileX: 1, tileY: 1 (no shift)
    scene.placePlayerAt(1, 1);
    scene.update(0, 16);

    expect(openDialog).not.toHaveBeenCalled();
  });

  it('only triggers once on the rising edge (no repeat triggers while standing on it)', () => {
    scene.placePlayerAt(5, 6);
    scene.update(0, 16);
    scene.update(0, 16);

    expect(openDialog).toHaveBeenCalledTimes(1);
  });

  it('does not trigger if input is disabled on the bridge', () => {
    inputEnabledSignal.set(false);
    scene.placePlayerAt(5, 6);
    scene.update(0, 16);

    expect(openDialog).not.toHaveBeenCalled();
  });
});

