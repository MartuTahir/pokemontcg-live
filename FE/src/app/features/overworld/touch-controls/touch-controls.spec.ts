import { ComponentFixture, TestBed } from '@angular/core/testing';
import { By } from '@angular/platform-browser';

import { INPUT_STRATEGY } from '../../../core/input/input-strategy.token';
import { KeyboardInputStrategy } from '../../../core/input/keyboard-input.strategy';
import { TouchInputStrategy } from '../../../core/input/touch-input.strategy';

import { TouchControls } from './touch-controls';

describe('TouchControls', () => {
  let fixture: ComponentFixture<TouchControls>;
  let strategy: TouchInputStrategy;

  function bootWith(provider: unknown): void {
    TestBed.configureTestingModule({
      imports: [TouchControls],
      providers: [{ provide: INPUT_STRATEGY, useValue: provider }],
    });
    fixture = TestBed.createComponent(TouchControls);
    fixture.detectChanges();
  }

  function dpadBtn(dir: 'up' | 'down' | 'left' | 'right'): HTMLButtonElement {
    return fixture.debugElement.query(By.css(`[data-testid="dpad-${dir}"]`))
      .nativeElement as HTMLButtonElement;
  }

  function actionBtn(id: 'a' | 'p' | 'esc'): HTMLButtonElement {
    return fixture.debugElement.query(
      By.css(`[data-testid="touch-${id}"] button`),
    ).nativeElement as HTMLButtonElement;
  }

  beforeEach(() => {
    strategy = new TouchInputStrategy();
  });

  afterEach(() => {
    strategy.destroy();
  });

  describe('cableado al TouchInputStrategy', () => {
    beforeEach(() => bootWith(strategy));

    it('renderiza el D-pad y los 3 botones de acción', () => {
      expect(dpadBtn('up')).toBeTruthy();
      expect(actionBtn('a')).toBeTruthy();
      expect(actionBtn('p')).toBeTruthy();
      expect(actionBtn('esc')).toBeTruthy();
    });

    it('pointerdown en el D-pad llama strategy.press(dir) y marca activo', () => {
      const target = dpadBtn('up');
      target.dispatchEvent(
        new PointerEvent('pointerdown', { pointerId: 1, bubbles: true }),
      );
      fixture.detectChanges();

      expect(strategy.isDown('up')).toBeTrue();
      expect(dpadBtn('up').classList.contains('gba-dpad__btn--active')).toBeTrue();
    });

    it('pointerup en el D-pad llama strategy.release(dir) y limpia activo', () => {
      const target = dpadBtn('left');
      target.dispatchEvent(new PointerEvent('pointerdown', { bubbles: true }));
      target.dispatchEvent(new PointerEvent('pointerup', { bubbles: true }));
      fixture.detectChanges();

      expect(strategy.isDown('left')).toBeFalse();
      expect(dpadBtn('left').classList.contains('gba-dpad__btn--active')).toBeFalse();
    });

    it('click en A dispara press+release de "interact" (justPressed por un frame)', () => {
      actionBtn('a').click();

      expect(strategy.justPressed('interact')).toBeTrue();
      expect(strategy.isDown('interact')).toBeFalse(); // release inmediato
    });

    it('click en P dispara press+release de "pokedex"', () => {
      const emissions: string[] = [];
      strategy.presses$.subscribe((a) => emissions.push(a));

      actionBtn('p').click();
      expect(emissions).toEqual(['pokedex']);
    });

    it('click en ESC dispara press+release de "esc"', () => {
      const emissions: string[] = [];
      strategy.presses$.subscribe((a) => emissions.push(a));

      actionBtn('esc').click();
      expect(emissions).toEqual(['esc']);
    });
  });

  describe('guard defensivo (montaje accidental con KeyboardInputStrategy)', () => {
    let kb: KeyboardInputStrategy;

    beforeEach(() => {
      kb = new KeyboardInputStrategy();
      bootWith(kb);
    });

    afterEach(() => kb.destroy());

    it('renderiza pero no rompe al recibir eventos del D-pad', () => {
      expect(() =>
        dpadBtn('up').dispatchEvent(new PointerEvent('pointerdown', { bubbles: true })),
      ).not.toThrow();
    });

    it('no rompe al hacer click en una acción', () => {
      expect(() => actionBtn('a').click()).not.toThrow();
    });
  });

  describe('accesibilidad', () => {
    beforeEach(() => bootWith(strategy));

    it('contenedor tiene role="group" y aria-label', () => {
      const container = fixture.debugElement.query(
        By.css('[data-testid="touch-controls"]'),
      ).nativeElement as HTMLElement;
      expect(container.getAttribute('role')).toBe('group');
      expect(container.getAttribute('aria-label')).toBeTruthy();
    });

    it('D-pad y acciones mantienen targets táctiles de al menos 44px', () => {
      for (const dir of ['up', 'down', 'left', 'right'] as const) {
        const styles = getComputedStyle(dpadBtn(dir));
        expect(parseFloat(styles.minWidth)).toBeGreaterThanOrEqual(44);
        expect(parseFloat(styles.minHeight)).toBeGreaterThanOrEqual(44);
      }

      for (const id of ['a', 'p', 'esc'] as const) {
        const styles = getComputedStyle(actionBtn(id));
        expect(parseFloat(styles.minWidth)).toBeGreaterThanOrEqual(44);
        expect(parseFloat(styles.minHeight)).toBeGreaterThanOrEqual(44);
      }
    });

    it('la capa táctil no bloquea huecos del canvas', () => {
      const host = fixture.nativeElement as HTMLElement;
      const container = fixture.debugElement.query(
        By.css('[data-testid="touch-controls"]'),
      ).nativeElement as HTMLElement;

      expect(getComputedStyle(host).pointerEvents).toBe('none');
      expect(getComputedStyle(container).pointerEvents).toBe('none');
    });
  });
});
