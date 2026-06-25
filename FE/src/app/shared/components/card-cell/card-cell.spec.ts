import { ComponentFixture, TestBed } from '@angular/core/testing';

import type { Card } from '../../models/card.model';

import { CardCell } from './card-cell';

describe('CardCell (FD-21)', () => {
  let fixture: ComponentFixture<CardCell>;

  const card: Card = {
    id: 'xy1-10',
    name: 'Pansage',
    type: 'POKEMON_BASICO',
    elementType: 'GRASS',
    hp: 60,
    imageUrl: 'https://images.pokemontcg.io/xy1/10.png',
    setCode: 'xy1',
    cardNumber: '10',
  };

  beforeEach(() => {
    TestBed.configureTestingModule({ imports: [CardCell] });
  });

  function build(inputs: { card: Card; quantity?: number }): void {
    fixture = TestBed.createComponent(CardCell);
    fixture.componentRef.setInput('card', inputs.card);
    if (inputs.quantity !== undefined) {
      fixture.componentRef.setInput('quantity', inputs.quantity);
    }
    fixture.detectChanges();
  }

  function el(testId: string): HTMLElement | null {
    return fixture.nativeElement.querySelector(`[data-testid="${testId}"]`);
  }

  it('renderiza nombre + imagen de la carta', () => {
    build({ card });

    expect(el('card-cell-name')!.textContent!.trim()).toBe('Pansage');
    expect(el('card-cell-img')!.getAttribute('src')).toBe(card.imageUrl);
  });

  it('muestra el badge de cantidad cuando es > 0', () => {
    build({ card, quantity: 4 });

    expect(el('card-cell-qty')!.textContent).toContain('×4');
  });

  it('no muestra badge si quantity es 0 o ausente', () => {
    build({ card, quantity: 0 });
    expect(el('card-cell-qty')).toBeNull();

    build({ card });
    expect(el('card-cell-qty')).toBeNull();
  });

  it('emite pressed con la carta al hacer click', () => {
    build({ card, quantity: 1 });
    const spy = jasmine.createSpy('pressed');
    fixture.componentInstance.pressed.subscribe(spy);

    el('card-cell')!.click();

    expect(spy).toHaveBeenCalledOnceWith(card);
  });
});
