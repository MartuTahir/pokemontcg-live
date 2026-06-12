import { ComponentFixture, TestBed } from '@angular/core/testing';
import { of, throwError } from 'rxjs';

import { CardService } from '../../../../core/services/card.service';
import { Card, PagedResponse } from '../../../../shared/models/card.model';
import { CardsPage } from './cards-page';

function makeCard(overrides: Partial<Card> = {}): Card {
  return {
    id: 'xy1-1',
    name: 'Venusaur-EX',
    type: 'POKEMON_EX',
    imageUrl: 'https://images.pokemontcg.io/xy1/1.png',
    setCode: 'xy1',
    ...overrides,
  };
}

function page(
  content: Card[],
  pageNumber: number,
  size: number,
  total: number,
): PagedResponse<Card> {
  return { content, page: pageNumber, size, total };
}

describe('CardsPage', () => {
  let fixture: ComponentFixture<CardsPage>;
  let searchCards: jasmine.Spy;

  function build(): HTMLElement {
    fixture = TestBed.createComponent(CardsPage);
    fixture.detectChanges();
    return fixture.nativeElement as HTMLElement;
  }

  function configure(spy: jasmine.Spy): void {
    searchCards = spy;
    TestBed.configureTestingModule({
      imports: [CardsPage],
      providers: [{ provide: CardService, useValue: { searchCards } }],
    });
  }

  function renderedCards(el: HTMLElement): NodeListOf<Element> {
    return el.querySelectorAll('app-pokemon-card');
  }

  it('loads every page from the catalog and renders one card per result', () => {
    configure(
      jasmine
        .createSpy('searchCards')
        .and.returnValues(
          of(page([makeCard({ id: 'a', name: 'Bulbasaur' }), makeCard({ id: 'b', name: 'Ivysaur' })], 1, 2, 3)),
          of(page([makeCard({ id: 'c', name: 'Venusaur' })], 2, 2, 3)),
        ),
    );

    const el = build();

    expect(searchCards).toHaveBeenCalledTimes(2);
    expect(renderedCards(el).length).toBe(3);
  });

  it('filters the grid by name (case-insensitive, client-side)', () => {
    configure(
      jasmine
        .createSpy('searchCards')
        .and.returnValue(
          of(
            page(
              [
                makeCard({ id: 'a', name: 'Pikachu' }),
                makeCard({ id: 'b', name: 'Raichu' }),
                makeCard({ id: 'c', name: 'Charizard' }),
              ],
              1,
              100,
              3,
            ),
          ),
        ),
    );

    const el = build();
    const input = el.querySelector<HTMLInputElement>('input[type="search"]')!;
    input.value = 'chu';
    input.dispatchEvent(new Event('input'));
    fixture.detectChanges();

    expect(renderedCards(el).length).toBe(2);
  });

  it('filters the grid by card type', () => {
    configure(
      jasmine
        .createSpy('searchCards')
        .and.returnValue(
          of(
            page(
              [
                makeCard({ id: 'a', name: 'Pikachu', type: 'POKEMON_BASICO' }),
                makeCard({ id: 'b', name: 'Potion', type: 'ENTRENADOR_OBJETO' }),
              ],
              1,
              100,
              2,
            ),
          ),
        ),
    );

    const el = build();
    const select = el.querySelector<HTMLSelectElement>('select')!;
    select.value = 'ENTRENADOR_OBJETO';
    select.dispatchEvent(new Event('change'));
    fixture.detectChanges();

    expect(renderedCards(el).length).toBe(1);
  });

  it('shows a count of the cards currently visible', () => {
    configure(
      jasmine
        .createSpy('searchCards')
        .and.returnValue(of(page([makeCard({ id: 'a' }), makeCard({ id: 'b' })], 1, 100, 2))),
    );

    const el = build();

    expect(el.querySelector('[data-testid="count"]')?.textContent).toContain('2');
  });

  it('shows an error message when the catalog fails to load', () => {
    configure(
      jasmine.createSpy('searchCards').and.returnValue(throwError(() => new Error('network'))),
    );

    const el = build();

    expect(el.querySelector('[data-testid="error"]')).not.toBeNull();
    expect(renderedCards(el).length).toBe(0);
  });
});
