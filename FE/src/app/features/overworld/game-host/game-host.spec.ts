import { ComponentFixture, TestBed } from '@angular/core/testing';

import { GameHost } from './game-host';
import { PhaserGameFactory } from './phaser-game.factory';

describe('GameHost (#230)', () => {
  let fixture: ComponentFixture<GameHost>;
  let component: GameHost;
  let fakeGame: {
    destroy: jasmine.Spy;
    scale: { refresh: jasmine.Spy };
  };
  let factory: { create: jasmine.Spy };

  beforeEach(() => {
    fakeGame = {
      destroy: jasmine.createSpy('destroy'),
      scale: { refresh: jasmine.createSpy('refresh') },
    };
    factory = {
      create: jasmine.createSpy('create').and.returnValue(fakeGame),
    };

    TestBed.configureTestingModule({
      imports: [GameHost],
      providers: [{ provide: PhaserGameFactory, useValue: factory }],
    });

    fixture = TestBed.createComponent(GameHost);
    component = fixture.componentInstance;
    fixture.detectChanges(); // resolves viewChild + runs ngAfterViewInit (boots fake game)
  });

  it('renders the canvas host and boots the game exactly once', () => {
    const host = fixture.nativeElement.querySelector(
      '[data-testid="game-host"]',
    );
    expect(host).withContext('canvas host element should render').not.toBeNull();
    expect(factory.create).toHaveBeenCalledTimes(1);
  });

  it('boots at the 320×240 base resolution with pixel-art FIT scaling', () => {
    const config = factory.create.calls.mostRecent().args[0];
    expect(config.width).toBe(320);
    expect(config.height).toBe(240);
    expect(config.pixelArt).toBeTrue();
    expect(config.roundPixels).toBeTrue();
  });

  it('calls destroy(true) on ngOnDestroy to free the canvas and textures', () => {
    component.ngOnDestroy();
    expect(fakeGame.destroy).toHaveBeenCalledWith(true, false);
  });

  it('refreshes the Scale Manager on window resize', () => {
    window.dispatchEvent(new Event('resize'));
    expect(fakeGame.scale.refresh).toHaveBeenCalled();
  });

  it('removes the resize listener on destroy (no leak)', () => {
    component.ngOnDestroy();
    fakeGame.scale.refresh.calls.reset();
    window.dispatchEvent(new Event('resize'));
    expect(fakeGame.scale.refresh).not.toHaveBeenCalled();
  });
});
