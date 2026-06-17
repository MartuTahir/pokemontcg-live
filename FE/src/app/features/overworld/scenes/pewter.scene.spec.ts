import { PewterScene } from './pewter.scene';

interface FakeLayer {
  setCollisionByExclusion: jasmine.Spy;
  setDepth: jasmine.Spy;
  setVisible: jasmine.Spy;
}

interface FakeTile {
  index: number;
  pixelX: number;
  pixelY: number;
}

interface ImageCall {
  x: number;
  y: number;
  key: string;
  origin?: [number, number];
  depth?: number;
}

/** Builds a decoration LayerData.data grid from a sparse gid map. */
function decorationGrid(
  cells: { gid: number; col: number; row: number }[],
  cols: number,
  rows: number,
): FakeTile[][] {
  const grid: FakeTile[][] = [];
  for (let row = 0; row < rows; row++) {
    const line: FakeTile[] = [];
    for (let col = 0; col < cols; col++) {
      line.push({ index: -1, pixelX: col * 16, pixelY: row * 16 });
    }
    grid.push(line);
  }
  for (const c of cells) grid[c.row][c.col].index = c.gid;
  return grid;
}

describe('PewterScene (#233 / #272)', () => {
  let scene: PewterScene;
  let layers: Record<string, FakeLayer>;
  let addTilesetImage: jasmine.Spy;
  let createLayer: jasmine.Spy;
  let setBounds: jasmine.Spy;
  let addImage: jasmine.Spy;
  let imageCalls: ImageCall[];
  let decoration: FakeTile[][];
  let startFollow: jasmine.Spy;

  function build(): void {
    layers = {};
    imageCalls = [];
    addTilesetImage = jasmine
      .createSpy('addTilesetImage')
      .and.returnValue({ name: 'overworld_main' });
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
    addImage = jasmine.createSpy('image').and.callFake((x: number, y: number, key: string) => {
      const rec: ImageCall = { x, y, key };
      imageCalls.push(rec);
      const fake = {
        setOrigin: (ox: number, oy: number) => {
          rec.origin = [ox, oy];
          return fake;
        },
        setDepth: (d: number) => {
          rec.depth = d;
          return fake;
        },
      };
      return fake;
    });

    scene = new PewterScene();
    (scene as unknown as { make: unknown }).make = {
      tilemap: () => ({
        addTilesetImage,
        createLayer,
        getLayer: (name: string) => (name === 'decoration' ? { data: decoration } : null),
        tileHeight: 16,
        widthInPixels: 640,
        heightInPixels: 560,
      }),
    };
    (scene as unknown as { add: unknown }).add = { image: addImage };
    (scene as unknown as { cameras: unknown }).cameras = {
      main: { setBounds, startFollow, setRoundPixels: jasmine.createSpy('setRoundPixels') },
    };
    // No input/bridge on the registry → the map renders but no player spawns
    // (the FD-12 player wiring is exercised by player-state.spec + visual run).
    (scene as unknown as { registry: unknown }).registry = { get: () => undefined };

    scene.create();
  }

  beforeEach(() => {
    decoration = decorationGrid([], 40, 35);
    build();
  });

  it('binds the overworld_main tileset by name', () => {
    expect(addTilesetImage).toHaveBeenCalledWith('overworld_main', 'overworld_main');
  });

  it('creates the four tile layers in order', () => {
    const created = createLayer.calls.allArgs().map((a: unknown[]) => a[0]);
    expect(created).toEqual(['ground', 'decoration', 'collision', 'overhead']);
  });

  it('enables collision by exclusion on the collision layer (no hard-coded IDs)', () => {
    expect(layers['collision'].setCollisionByExclusion).toHaveBeenCalledWith([-1]);
  });

  it('hides the collision layer (marker only — not rendered in-game)', () => {
    expect(layers['collision'].setVisible).toHaveBeenCalledWith(false);
    expect(layers['ground'].setVisible).not.toHaveBeenCalled();
  });

  it('lifts the overhead layer above the whole y-sort band (map height + 1)', () => {
    expect(layers['overhead'].setDepth).toHaveBeenCalledWith(561);
    expect(layers['ground'].setDepth).not.toHaveBeenCalled();
  });

  it('sets the camera bounds to the map size', () => {
    expect(setBounds).toHaveBeenCalledWith(0, 0, 640, 560);
  });

  it('does not spawn a player when the input/bridge seams are absent', () => {
    // Map-only render path (no registry wiring): camera must not follow anyone.
    expect(startFollow).not.toHaveBeenCalled();
  });

  describe('collection-of-images buildings (#272)', () => {
    beforeEach(() => {
      // casa (1317) at (27,11), museo (1321) at (9,7) — two of the real placements.
      decoration = decorationGrid(
        [
          { gid: 1317, col: 27, row: 11 },
          { gid: 1321, col: 9, row: 7 },
        ],
        40,
        35,
      );
      build();
    });

    it('maps each building gid to its preloaded image key', () => {
      const keys = imageCalls.map((c) => c.key).sort();
      expect(keys).toEqual(['casa', 'museo']);
    });

    it('anchors buildings bottom-left at the cell base (Tiled oversized-tile anchor)', () => {
      const casa = imageCalls.find((c) => c.key === 'casa')!;
      // cell (27,11): bottom-left = (27*16, (11+1)*16) = (432, 192)
      expect(casa.x).toBe(432);
      expect(casa.y).toBe(192);
      expect(casa.origin).toEqual([0, 1]);
    });

    it('y-sorts buildings by their bottom edge so the player can pass front/behind', () => {
      const casa = imageCalls.find((c) => c.key === 'casa')!;
      const museo = imageCalls.find((c) => c.key === 'museo')!;
      expect(casa.depth).toBe(192); // bottom Y of casa
      expect(museo.depth).toBe(128); // bottom Y of museo ((7+1)*16)
      // museo is higher up the map → lower depth → drawn behind a player below it
      expect(museo.depth!).toBeLessThan(casa.depth!);
    });

    it('ignores empty cells and non-building tiles', () => {
      expect(imageCalls.length).toBe(2);
    });
  });
});
