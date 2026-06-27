import { ComponentFixture, TestBed } from '@angular/core/testing';

import { DrawCardAnimationLayer } from './draw-card-animation-layer';
import type { DrawCue } from './draw-cue';

function fakeRect(x: number, y: number, w: number, h: number): DOMRect {
  return {
    x,
    y,
    width: w,
    height: h,
    top: y,
    left: x,
    right: x + w,
    bottom: y + h,
    toJSON() {
      return {};
    },
  } as DOMRect;
}

function elementWithRect(rect: DOMRect): Element {
  const el = document.createElement('div');
  spyOn(el, 'getBoundingClientRect').and.returnValue(rect);
  return el;
}

describe('DrawCardAnimationLayer', () => {
  let fixture: ComponentFixture<DrawCardAnimationLayer>;
  let layer: DrawCardAnimationLayer;
  let originalMatchMedia: typeof window.matchMedia;

  beforeEach(() => {
    originalMatchMedia = window.matchMedia;
    // Default: reduce-motion NOT activo, animaciones permitidas.
    (window as { matchMedia: typeof window.matchMedia }).matchMedia = ((
      query: string,
    ) =>
      ({
        matches: false,
        media: query,
        onchange: null,
        addListener: () => undefined,
        removeListener: () => undefined,
        addEventListener: () => undefined,
        removeEventListener: () => undefined,
        dispatchEvent: () => false,
      }) as unknown as MediaQueryList) as typeof window.matchMedia;

    TestBed.configureTestingModule({
      imports: [DrawCardAnimationLayer],
    });
    fixture = TestBed.createComponent(DrawCardAnimationLayer);
    layer = fixture.componentInstance;
    fixture.detectChanges();
  });

  afterEach(() => {
    (window as { matchMedia: typeof window.matchMedia }).matchMedia =
      originalMatchMedia;
  });

  function flightNodes(): NodeListOf<Element> {
    return fixture.nativeElement.querySelectorAll(
      '[data-testid="draw-card-flight"]',
    );
  }

  it('renderiza N cartas temporales por cue con dorso aria-hidden', () => {
    const origin = elementWithRect(fakeRect(10, 10, 60, 84));
    const dest = elementWithRect(fakeRect(500, 600, 200, 120));
    const cue: DrawCue = { side: 'player', count: 3 };

    layer.enqueue(cue, origin, dest);
    fixture.detectChanges();

    const flights = flightNodes();
    expect(flights.length).toBe(3);
    flights.forEach((node) => {
      const cardBack = node.querySelector('gba-card-back');
      expect(cardBack).not.toBeNull();
      expect(cardBack?.getAttribute('aria-hidden')).toBe('true');
    });
  });

  it('marca el host de la capa como aria-hidden y no captura punteros', () => {
    expect(fixture.nativeElement.getAttribute('aria-hidden')).toBe('true');
    const styles = getComputedStyle(fixture.nativeElement);
    expect(styles.pointerEvents).toBe('none');
  });

  it('limpia el nodo cuando dispara animationend', () => {
    const origin = elementWithRect(fakeRect(0, 0, 60, 84));
    const dest = elementWithRect(fakeRect(300, 400, 200, 120));
    layer.enqueue({ side: 'player', count: 1 }, origin, dest);
    fixture.detectChanges();

    const flight = flightNodes()[0];
    expect(flight).toBeDefined();

    flight.dispatchEvent(new AnimationEvent('animationend'));
    fixture.detectChanges();

    expect(flightNodes().length).toBe(0);
  });

  it('no encola flights si prefers-reduced-motion está activo', () => {
    (window as { matchMedia: typeof window.matchMedia }).matchMedia = ((
      query: string,
    ) =>
      ({
        matches: true,
        media: query,
        onchange: null,
        addListener: () => undefined,
        removeListener: () => undefined,
        addEventListener: () => undefined,
        removeEventListener: () => undefined,
        dispatchEvent: () => false,
      }) as unknown as MediaQueryList) as typeof window.matchMedia;

    const origin = elementWithRect(fakeRect(0, 0, 60, 84));
    const dest = elementWithRect(fakeRect(300, 400, 200, 120));
    layer.enqueue({ side: 'opponent', count: 5 }, origin, dest);
    fixture.detectChanges();

    expect(flightNodes().length).toBe(0);
  });

  it('aplica delay incremental por carta para secuenciar el robo múltiple', () => {
    const origin = elementWithRect(fakeRect(0, 0, 60, 84));
    const dest = elementWithRect(fakeRect(300, 400, 200, 120));
    layer.enqueue({ side: 'player', count: 3 }, origin, dest);
    fixture.detectChanges();

    const flights = Array.from(flightNodes()) as HTMLElement[];
    expect(flights[0].style.getPropertyValue('--draw-delay')).toBe('0ms');
    expect(flights[1].style.getPropertyValue('--draw-delay')).toBe('100ms');
    expect(flights[2].style.getPropertyValue('--draw-delay')).toBe('200ms');
  });
});
