import { TestBed } from '@angular/core/testing';

import {
  detectTouchPlatform,
  provideInputStrategy,
} from './input-strategy.provider';
import { INPUT_STRATEGY, IS_TOUCH_PLATFORM } from './input-strategy.token';
import { KeyboardInputStrategy } from './keyboard-input.strategy';
import { TouchInputStrategy } from './touch-input.strategy';

const OVERRIDE_KEY = 'pkm_input_mode';

/**
 * Stub mínimo de `MediaQueryList` — alcanza con `.matches`; los demás métodos
 * no los usamos. Los `noop`s evitan errores si alguien los llama por accidente.
 */
function mockMatchMedia(matches: boolean): void {
  spyOn(window, 'matchMedia').and.returnValue({
    matches,
    media: '',
    onchange: null,
    addListener: () => undefined,
    removeListener: () => undefined,
    addEventListener: () => undefined,
    removeEventListener: () => undefined,
    dispatchEvent: () => false,
  } as MediaQueryList);
}

describe('detectTouchPlatform', () => {
  it('true cuando matchMedia coarse + no-hover matchea', () => {
    mockMatchMedia(true);
    expect(detectTouchPlatform()).toBeTrue();
  });

  it('false cuando matchMedia no matchea', () => {
    mockMatchMedia(false);
    expect(detectTouchPlatform()).toBeFalse();
  });
});

describe('provideInputStrategy', () => {
  beforeEach(() => {
    localStorage.clear();
  });

  afterEach(() => {
    localStorage.clear();
    const strategy = TestBed.inject(INPUT_STRATEGY, null);
    strategy?.destroy();
  });

  function configure(): void {
    TestBed.configureTestingModule({ providers: [provideInputStrategy()] });
  }

  it('platform coarse → IS_TOUCH_PLATFORM true → TouchInputStrategy', () => {
    mockMatchMedia(true);
    configure();
    expect(TestBed.inject(IS_TOUCH_PLATFORM)).toBeTrue();
    expect(TestBed.inject(INPUT_STRATEGY)).toBeInstanceOf(TouchInputStrategy);
  });

  it('platform fine → IS_TOUCH_PLATFORM false → KeyboardInputStrategy', () => {
    mockMatchMedia(false);
    configure();
    expect(TestBed.inject(IS_TOUCH_PLATFORM)).toBeFalse();
    expect(TestBed.inject(INPUT_STRATEGY)).toBeInstanceOf(KeyboardInputStrategy);
  });

  it('override "touch" fuerza táctil aunque la plataforma sea desktop', () => {
    mockMatchMedia(false);
    localStorage.setItem(OVERRIDE_KEY, 'touch');
    configure();
    expect(TestBed.inject(IS_TOUCH_PLATFORM)).toBeTrue();
    expect(TestBed.inject(INPUT_STRATEGY)).toBeInstanceOf(TouchInputStrategy);
  });

  it('override "keyboard" fuerza teclado aunque la plataforma sea coarse', () => {
    mockMatchMedia(true);
    localStorage.setItem(OVERRIDE_KEY, 'keyboard');
    configure();
    expect(TestBed.inject(IS_TOUCH_PLATFORM)).toBeFalse();
    expect(TestBed.inject(INPUT_STRATEGY)).toBeInstanceOf(KeyboardInputStrategy);
  });

  it('override inválido se ignora y cae al matchMedia', () => {
    mockMatchMedia(true);
    localStorage.setItem(OVERRIDE_KEY, 'bogus');
    configure();
    expect(TestBed.inject(IS_TOUCH_PLATFORM)).toBeTrue();
  });
});
