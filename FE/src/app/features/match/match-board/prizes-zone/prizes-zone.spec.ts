import { ComponentFixture, TestBed } from '@angular/core/testing';

import { PrizesZone } from './prizes-zone';

describe('PrizesZone (MB-09)', () => {
  let fixture: ComponentFixture<PrizesZone>;

  beforeEach(() => {
    TestBed.configureTestingModule({ imports: [PrizesZone] });
    fixture = TestBed.createComponent(PrizesZone);
  });

  function setRemaining(remaining: number): void {
    fixture.componentRef.setInput('remaining', remaining);
    fixture.detectChanges();
  }

  function slots(): HTMLElement[] {
    return Array.from(
      (fixture.nativeElement as HTMLElement).querySelectorAll('[data-prize-index]'),
    );
  }

  it('renderiza siempre 6 slots de premio', () => {
    setRemaining(6);
    expect(slots().length).toBe(6);
  });

  it('arranca con los 6 slots boca abajo (remaining=6)', () => {
    setRemaining(6);
    expect(slots().every((s) => s.dataset['state'] === 'face-down')).toBeTrue();
  });

  it('marca los primeros N como face-down y el resto como taken', () => {
    setRemaining(4);
    const states = slots().map((s) => s.dataset['state']);
    expect(states).toEqual([
      'face-down',
      'face-down',
      'face-down',
      'face-down',
      'taken',
      'taken',
    ]);
  });

  it('todos los slots están taken cuando remaining=0', () => {
    setRemaining(0);
    expect(slots().every((s) => s.dataset['state'] === 'taken')).toBeTrue();
  });

  it('expone el remaining como data-attr en el host (para tests/CSS)', () => {
    setRemaining(3);
    expect((fixture.nativeElement as HTMLElement).dataset['remaining']).toBe('3');
  });

  it('refleja inmediatamente bajas de remaining en el render', () => {
    setRemaining(6);
    setRemaining(5);
    const states = slots().map((s) => s.dataset['state']);
    expect(states).toEqual([
      'face-down',
      'face-down',
      'face-down',
      'face-down',
      'face-down',
      'taken',
    ]);
  });

  it('aplica la clase --flipping al slot recién reclamado', () => {
    setRemaining(6);
    setRemaining(5);
    const flipping = slots().filter((s) =>
      s.classList.contains('prizes-zone__slot--flipping'),
    );
    expect(flipping.length).toBe(1);
    expect(flipping[0].dataset['prizeIndex']).toBe('5');
  });

  it('mirror=true ordena los slots desde el extremo opuesto', () => {
    fixture.componentRef.setInput('mirror', true);
    setRemaining(5);
    const states = slots().map((s) => s.dataset['state']);
    // Con mirror, el primer slot reclamado queda en el extremo visual 0.
    expect(states).toEqual([
      'taken',
      'face-down',
      'face-down',
      'face-down',
      'face-down',
      'face-down',
    ]);
  });

  it('no aplica --flipping cuando arranca con remaining < 6 (sin transición previa)', () => {
    setRemaining(4);
    const flipping = slots().filter((s) =>
      s.classList.contains('prizes-zone__slot--flipping'),
    );
    expect(flipping.length).toBe(0);
  });

  it('expone aria-label en el host', () => {
    fixture.componentRef.setInput('ariaLabel', 'Tus premios');
    fixture.detectChanges();
    expect((fixture.nativeElement as HTMLElement).getAttribute('aria-label')).toBe(
      'Tus premios',
    );
  });
});
