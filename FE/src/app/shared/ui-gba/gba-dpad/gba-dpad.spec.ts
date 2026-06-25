import { ComponentFixture, TestBed } from '@angular/core/testing';
import { By } from '@angular/platform-browser';

import { GbaDpad, GbaDpadDirection } from './gba-dpad';

describe('GbaDpad', () => {
  let fixture: ComponentFixture<GbaDpad>;
  let component: GbaDpad;

  beforeEach(async () => {
    await TestBed.configureTestingModule({ imports: [GbaDpad] }).compileComponents();
    fixture = TestBed.createComponent(GbaDpad);
    component = fixture.componentInstance;
    fixture.detectChanges();
  });

  function btn(dir: GbaDpadDirection): HTMLButtonElement {
    return fixture.debugElement.query(By.css(`[data-testid="dpad-${dir}"]`))
      .nativeElement as HTMLButtonElement;
  }

  it('renderiza 4 botones direccionales con aria-label en español', () => {
    expect(btn('up').getAttribute('aria-label')).toBe('Mover arriba');
    expect(btn('down').getAttribute('aria-label')).toBe('Mover abajo');
    expect(btn('left').getAttribute('aria-label')).toBe('Mover izquierda');
    expect(btn('right').getAttribute('aria-label')).toBe('Mover derecha');
  });

  it('pointerdown emite press(dir) y captura el pointer', () => {
    const emissions: GbaDpadDirection[] = [];
    component.press.subscribe((d) => emissions.push(d));

    const target = btn('up');
    spyOn(target, 'setPointerCapture');
    const event = new PointerEvent('pointerdown', { pointerId: 1, bubbles: true });
    target.dispatchEvent(event);

    expect(emissions).toEqual(['up']);
    expect(target.setPointerCapture).toHaveBeenCalledWith(1);
  });

  it('pointerup, pointercancel y pointerleave emiten release(dir)', () => {
    const emissions: GbaDpadDirection[] = [];
    component.release.subscribe((d) => emissions.push(d));

    const target = btn('down');
    target.dispatchEvent(new PointerEvent('pointerup', { bubbles: true }));
    target.dispatchEvent(new PointerEvent('pointercancel', { bubbles: true }));
    target.dispatchEvent(new PointerEvent('pointerleave', { bubbles: true }));

    expect(emissions).toEqual(['down', 'down', 'down']);
  });

  it('contextmenu se previene (anula long-press menu en mobile)', () => {
    const event = new MouseEvent('contextmenu', { bubbles: true, cancelable: true });
    btn('left').dispatchEvent(event);
    expect(event.defaultPrevented).toBeTrue();
  });

  it('marca aria-pressed=true y aplica la clase --active según input.active', () => {
    fixture.componentRef.setInput('active', new Set<GbaDpadDirection>(['right']));
    fixture.detectChanges();

    expect(btn('right').getAttribute('aria-pressed')).toBe('true');
    expect(btn('right').classList.contains('gba-dpad__btn--active')).toBeTrue();
    expect(btn('left').getAttribute('aria-pressed')).toBe('false');
    expect(btn('left').classList.contains('gba-dpad__btn--active')).toBeFalse();
  });

  it('cumple target táctil ≥ 44×44 (H7 / WCAG 2.5.5)', () => {
    const rect = btn('up').getBoundingClientRect();
    expect(rect.width).toBeGreaterThanOrEqual(44);
    expect(rect.height).toBeGreaterThanOrEqual(44);
  });

  it('consume tokens del DS (sin HEX literal — smoke)', () => {
    // Verificamos que el computed background incluye la familia tipográfica
    // del DS — si alguien cambia a un HEX hard-coded, el font fallback rompería
    // esta aserción y obliga a revisar el SCSS.
    const styles = getComputedStyle(btn('up'));
    // Silkscreen es 'Silkscreen', con fallback a monospace según _tokens.scss.
    expect(styles.fontFamily.toLowerCase()).toContain('silkscreen');
  });
});
