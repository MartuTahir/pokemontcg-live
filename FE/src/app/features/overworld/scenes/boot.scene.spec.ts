import { BootScene } from './boot.scene';

/** Minimal fakes for the Phaser surface BootScene touches — lets us exercise
 * preload()/create() without booting a real WebGL game. */
function fakeGraphics() {
  return {
    fillStyle: () => undefined,
    fillRect: () => undefined,
    lineStyle: () => undefined,
    strokeRect: () => undefined,
    clear: () => undefined,
    destroy: () => undefined,
  };
}
function fakeText() {
  const t = { setOrigin: () => t, setText: () => t, destroy: () => undefined };
  return t;
}

describe('BootScene (#232)', () => {
  let scene: BootScene;

  beforeEach(() => {
    scene = new BootScene();
    (scene as unknown as { cameras: unknown }).cameras = {
      main: { width: 320, height: 240, setBackgroundColor: () => undefined },
    };
    (scene as unknown as { add: unknown }).add = {
      graphics: () => fakeGraphics(),
      text: () => fakeText(),
    };
  });

  it('preloads the Pewter tilemap and wires the progress bar', () => {
    const load = jasmine.createSpyObj('LoaderPlugin', [
      'on',
      'image',
      'spritesheet',
      'tilemapTiledJSON',
    ]);
    (scene as unknown as { load: unknown }).load = load;

    scene.preload();

    expect(load.tilemapTiledJSON).toHaveBeenCalledWith(
      'pewter',
      'assets/maps/pewter_city.json',
    );
    const events = load.on.calls.allArgs().map((a: unknown[]) => a[0]);
    expect(events).toContain('progress');
    expect(events).toContain('complete');
  });

  it('hands off to the Pewter scene on create when there is no match origin', () => {
    const start = jasmine.createSpy('start');
    (scene as unknown as { scene: unknown }).scene = { start };
    (scene as unknown as { registry: unknown }).registry = {
      get: () => ({ consumeMatchOrigin: () => null }),
    };

    scene.create();

    expect(start).toHaveBeenCalledWith('pewter', { spawn: 'pewter' });
  });

  it('returns the player to the recorded match origin scene (#364)', () => {
    const start = jasmine.createSpy('start');
    const consume = jasmine.createSpy('consumeMatchOrigin').and.returnValue('gym');
    (scene as unknown as { scene: unknown }).scene = { start };
    (scene as unknown as { registry: unknown }).registry = {
      get: () => ({ consumeMatchOrigin: consume }),
    };

    scene.create();

    expect(consume).toHaveBeenCalled();
    expect(start).toHaveBeenCalledWith('gym', { spawn: 'pewter' });
  });

  it('falls back to Pewter when the bridge is not on the registry', () => {
    const start = jasmine.createSpy('start');
    (scene as unknown as { scene: unknown }).scene = { start };
    (scene as unknown as { registry: unknown }).registry = { get: () => undefined };

    scene.create();

    expect(start).toHaveBeenCalledWith('pewter', { spawn: 'pewter' });
  });
});
