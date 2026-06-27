import { ComponentFixture, TestBed } from '@angular/core/testing';

import { GbaModifierBadge, type ModifierBadgeView } from './gba-modifier-badge';

describe('GbaModifierBadge', () => {
  let fixture: ComponentFixture<GbaModifierBadge>;

  function mount(modifier: ModifierBadgeView): HTMLElement {
    fixture = TestBed.createComponent(GbaModifierBadge);
    fixture.componentRef.setInput('modifier', modifier);
    fixture.detectChanges();
    return fixture.nativeElement as HTMLElement;
  }

  beforeEach(() => {
    TestBed.configureTestingModule({ imports: [GbaModifierBadge] });
  });

  it('renderiza los tres modifiers defensivos con token positivo', () => {
    const cases: readonly [ModifierBadgeView, string][] = [
      [{ type: 'PREVENT_DAMAGE', turnsRemaining: 1 }, 'prevent-damage'],
      [
        { type: 'DAMAGE_REDUCTION', turnsRemaining: 2, amount: 20 },
        'damage-reduction',
      ],
      [{ type: 'PARRY_ON_ATTACK', turnsRemaining: 1 }, 'parry-on-attack'],
    ];

    for (const [modifier, key] of cases) {
      const host = mount(modifier);
      expect(host.classList).toContain('gba-modifier-badge--defensive');
      expect(host.getAttribute('data-modifier-type')).toBe(key);
    }
  });

  it('renderiza los cuatro bloqueos con token de advertencia', () => {
    const cases: readonly [ModifierBadgeView, string][] = [
      [{ type: 'DISABLE_ATTACK', turnsRemaining: 1 }, 'disable-attack'],
      [{ type: 'DISABLE_RETREAT', turnsRemaining: 1 }, 'disable-retreat'],
      [{ type: 'DISABLE_ABILITY', turnsRemaining: 1 }, 'disable-ability'],
      [
        { type: 'REUSE_LOCK', turnsRemaining: 1, attackName: 'Lanzallamas' },
        'reuse-lock',
      ],
    ];

    for (const [modifier, key] of cases) {
      const host = mount(modifier);
      expect(host.classList).toContain('gba-modifier-badge--block');
      expect(host.getAttribute('data-modifier-type')).toBe(key);
    }
  });

  it('expone el texto humano por aria-label y title (tooltip accesible)', () => {
    const host = mount({ type: 'DISABLE_RETREAT', turnsRemaining: 1 });
    expect(host.getAttribute('aria-label')).toBe('No puede retirarse el próximo turno');
    expect(host.getAttribute('title')).toBe('No puede retirarse el próximo turno');
  });

  it('interpola el monto en DAMAGE_REDUCTION', () => {
    const host = mount({ type: 'DAMAGE_REDUCTION', turnsRemaining: 2, amount: 30 });
    expect(host.getAttribute('aria-label')).toBe('Reduce el daño recibido en 30');
  });

  it('interpola el nombre del ataque en REUSE_LOCK', () => {
    const host = mount({
      type: 'REUSE_LOCK',
      turnsRemaining: 1,
      attackName: 'Lanzallamas',
    });
    expect(host.getAttribute('aria-label')).toBe('No puede volver a usar Lanzallamas');
  });

  it('muestra los turnos restantes cuando son mayores a cero', () => {
    const host = mount({ type: 'DAMAGE_REDUCTION', turnsRemaining: 2, amount: 20 });
    expect(host.textContent).toContain('2');
  });

  it('omite el contador cuando turnsRemaining es cero', () => {
    const host = mount({ type: 'PREVENT_DAMAGE', turnsRemaining: 0 });
    expect(host.querySelector('.gba-modifier-badge__turns')).toBeNull();
  });

  it('cae a un fallback accesible para un tipo desconocido', () => {
    const host = mount({ type: 'FUTURE_MODIFIER', turnsRemaining: 1 });
    expect(host.classList).toContain('gba-modifier-badge--unknown');
    expect(host.getAttribute('aria-label')).toBe('Efecto activo');
  });
});
