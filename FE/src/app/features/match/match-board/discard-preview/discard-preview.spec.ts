import { ComponentFixture, TestBed } from '@angular/core/testing';

import type { CardView } from '../board.models';
import { DiscardPreview } from './discard-preview';

function makeCard(id: string, name: string): CardView {
  return {
    id,
    name,
    kind: 'POKEMON_BASICO',
    elementType: 'fire',
    hp: 60,
    weaknessType: null,
    resistanceType: null,
    retreatCost: null,
    evolvesFrom: null,
    imageUrl: `https://images.pokemontcg.io/xy1/${id}.png`,
    attacks: [],
  };
}

describe('DiscardPreview', () => {
  let fixture: ComponentFixture<DiscardPreview>;

  beforeEach(() => {
    TestBed.configureTestingModule({ imports: [DiscardPreview] });
    fixture = TestBed.createComponent(DiscardPreview);
    document.body.appendChild(fixture.nativeElement);
  });

  function modalLabel(): string | null {
    return document.querySelector('[data-testid="overlay"]')?.getAttribute('aria-label') ?? null;
  }
  function grid(): Element | null {
    return document.querySelector('[data-testid="discard-preview-grid"]');
  }
  function emptyMsg(): Element | null {
    return document.querySelector('[data-testid="discard-preview-empty"]');
  }
  function cells(): HTMLElement[] {
    return Array.from(document.querySelectorAll('.discard-preview__cell'));
  }

  it('arma el aria-label del overlay con el nombre del jugador y la cantidad', () => {
    fixture.componentRef.setInput('open', true);
    fixture.componentRef.setInput('ownerLabel', 'Martina');
    fixture.componentRef.setInput('pile', [makeCard('a', 'Charmander'), makeCard('b', 'Squirtle')]);
    fixture.detectChanges();

    expect(modalLabel()).toBe('Descarte de Martina (2)');
  });

  it('renderiza las cartas con la más reciente primero', () => {
    fixture.componentRef.setInput('open', true);
    fixture.componentRef.setInput('pile', [
      makeCard('first', 'Charmander'),
      makeCard('last', 'Squirtle'),
    ]);
    fixture.detectChanges();

    expect(grid()).not.toBeNull();
    expect(cells().length).toBe(2);
    expect(cells()[0].getAttribute('data-card-id')).toBe('last');
    expect(cells()[1].getAttribute('data-card-id')).toBe('first');
  });

  it('muestra el mensaje de pila vacía cuando no hay cartas', () => {
    fixture.componentRef.setInput('open', true);
    fixture.componentRef.setInput('pile', []);
    fixture.detectChanges();

    expect(grid()).toBeNull();
    expect(emptyMsg()).not.toBeNull();
  });

  it('emite `closed` al hacer click en el overlay (fuera del marco)', () => {
    fixture.componentRef.setInput('open', true);
    fixture.componentRef.setInput('pile', [makeCard('a', 'Charmander')]);
    fixture.detectChanges();

    let closedCount = 0;
    fixture.componentInstance.closed.subscribe(() => closedCount++);

    const overlay = document.querySelector('[data-testid="overlay"]') as HTMLElement;
    overlay.click();

    expect(closedCount).toBe(1);
  });
});
