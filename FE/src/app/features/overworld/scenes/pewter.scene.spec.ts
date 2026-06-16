import { PewterScene } from './pewter.scene';

interface FakeLayer {
  setCollisionByExclusion: jasmine.Spy;
  setDepth: jasmine.Spy;
  setVisible: jasmine.Spy;
}

describe('PewterScene (#233)', () => {
  let scene: PewterScene;
  let layers: Record<string, FakeLayer>;
  let addTilesetImage: jasmine.Spy;
  let createLayer: jasmine.Spy;
  let setBounds: jasmine.Spy;

  beforeEach(() => {
    layers = {};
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

    scene = new PewterScene();
    (scene as unknown as { make: unknown }).make = {
      tilemap: () => ({
        addTilesetImage,
        createLayer,
        widthInPixels: 640,
        heightInPixels: 560,
      }),
    };
    (scene as unknown as { cameras: unknown }).cameras = { main: { setBounds } };

    scene.create();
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

  it('lifts the overhead layer above the player', () => {
    expect(layers['overhead'].setDepth).toHaveBeenCalledWith(10);
    expect(layers['ground'].setDepth).not.toHaveBeenCalled();
  });

  it('sets the camera bounds to the map size', () => {
    expect(setBounds).toHaveBeenCalledWith(0, 0, 640, 560);
  });
});
