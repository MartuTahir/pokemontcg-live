import { ComponentFixture, TestBed } from '@angular/core/testing';

import type { CardView } from '../board.models';
import { DiscardPile } from './discard-pile';

function makeCard(): CardView {
  return {
    id: 'xy1-1',
    name: 'Bulbasaur',
    kind: 'POKEMON_BASICO',
    elementType: 'grass',
    hp: 60,
    weaknessType: null,
    resistanceType: null,
    retreatCost: null,
    evolvesFrom: null,
    imageUrl: 'https://images.pokemontcg.io/xy1/1.png',
    attacks: [],
  };
}

describe('DiscardPile', () => {
  let fixture: ComponentFixture<DiscardPile>;

  beforeEach(() => {
    TestBed.configureTestingModule({ imports: [DiscardPile] });
    fixture = TestBed.createComponent(DiscardPile);
  });

  function host(): HTMLElement {
    return fixture.nativeElement;
  }
  function countEl(): HTMLElement | null {
    return host().querySelector('[data-testid="discard-pile-count"]');
  }
  function topEl(): HTMLElement | null {
    return host().querySelector('[data-testid="discard-pile-top"]');
  }

  it('muestra el slot vacío cuando no hay cartas y no es interactivo', () => {
    fixture.componentRef.setInput('count', 0);
    fixture.componentRef.setInput('topCard', null);
    fixture.detectChanges();

    expect(topEl()).toBeNull();
    expect(countEl()).toBeNull();
    expect(host().getAttribute('role')).toBe('presentation');
    expect(host().getAttribute('tabindex')).toBeNull();
  });

  it('renderiza top card + contador cuando hay cartas, y queda como botón accesible', () => {
    fixture.componentRef.setInput('topCard', makeCard());
    fixture.componentRef.setInput('count', 3);
    fixture.componentRef.setInput('ariaLabel', 'Tu descarte');
    fixture.detectChanges();

    expect(topEl()).not.toBeNull();
    expect(countEl()?.textContent?.trim()).toBe('3');
    expect(host().getAttribute('role')).toBe('button');
    expect(host().getAttribute('tabindex')).toBe('0');
    expect(host().getAttribute('aria-label')).toBe('Tu descarte — 3 cartas');
  });

  it('emite `pressed` al click cuando la pila tiene cartas', () => {
    fixture.componentRef.setInput('topCard', makeCard());
    fixture.componentRef.setInput('count', 1);
    fixture.detectChanges();

    let pressedCount = 0;
    fixture.componentInstance.pressed.subscribe(() => pressedCount++);

    host().click();
    expect(pressedCount).toBe(1);
  });

  it('no emite `pressed` cuando la pila está vacía', () => {
    fixture.componentRef.setInput('topCard', null);
    fixture.componentRef.setInput('count', 0);
    fixture.detectChanges();

    let pressedCount = 0;
    fixture.componentInstance.pressed.subscribe(() => pressedCount++);

    host().click();
    expect(pressedCount).toBe(0);
  });

  it('expone el targetState como data-attr para el hook de #402', () => {
    fixture.componentRef.setInput('topCard', makeCard());
    fixture.componentRef.setInput('count', 2);
    fixture.componentRef.setInput('targetState', 'valid');
    fixture.detectChanges();

    expect(host().getAttribute('data-target-state')).toBe('valid');
    expect(host().classList.contains('discard-pile--valid')).toBe(true);
  });
});
