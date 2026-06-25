import { ComponentFixture, TestBed } from '@angular/core/testing';
import { provideHttpClient } from '@angular/common/http';
import { provideHttpClientTesting } from '@angular/common/http/testing';
import { of } from 'rxjs';

import { DeckService } from '../../../core/services/deck.service';
import type { Deck } from '../../../shared/models/deck.model';

import { CreateView } from './create-view';

describe('CreateView (FD-21)', () => {
  let fixture: ComponentFixture<CreateView>;

  function deck(partial: Partial<Deck> & { id: number; cardCount: number }): Deck {
    return {
      name: `Mazo ${partial.id}`,
      ...partial,
    } as Deck;
  }

  function mockDecks(decks: readonly Deck[]): jasmine.SpyObj<DeckService> {
    const spy = jasmine.createSpyObj<DeckService>('DeckService', ['list']);
    spy.list.and.returnValue(of([...decks]));
    return spy;
  }

  function mountWith(spy: jasmine.SpyObj<DeckService>): void {
    TestBed.configureTestingModule({
      imports: [CreateView],
      providers: [
        provideHttpClient(),
        provideHttpClientTesting(),
        { provide: DeckService, useValue: spy },
      ],
    });
    fixture = TestBed.createComponent(CreateView);
    fixture.detectChanges();
  }

  function el(testId: string): HTMLElement | null {
    return fixture.nativeElement.querySelector(`[data-testid="${testId}"]`);
  }

  it('lista todos los mazos del jugador y marca los bloqueados', () => {
    mountWith(mockDecks([
      deck({ id: 1, cardCount: 60 }),
      deck({ id: 2, cardCount: 60 }),
      deck({ id: 3, cardCount: 42 }),
    ]));

    expect(el('create-row-1')).not.toBeNull();
    expect(el('create-row-2')).not.toBeNull();
    expect(el('create-row-3')).not.toBeNull();
    expect(el('create-row-3')!.classList.contains('create-view__row--blocked'))
      .toBeTrue();
  });

  it('selecciona un mazo legal al click y deshabilita CREAR MESA mientras no haya selección', () => {
    mountWith(mockDecks([
      deck({ id: 1, cardCount: 60 }),
    ]));

    const confirm = el('create-confirm')!.querySelector('button')!;
    expect(confirm.disabled).toBeTrue();

    el('create-row-1')!.click();
    fixture.detectChanges();

    expect(confirm.disabled).toBeFalse();
    expect(el('create-row-1')!.classList.contains('create-view__row--selected'))
      .toBeTrue();
  });

  it('ignora el click en filas bloqueadas', () => {
    mountWith(mockDecks([
      deck({ id: 1, cardCount: 60 }),
      deck({ id: 2, cardCount: 42 }),
    ]));

    el('create-row-2')!.click();
    fixture.detectChanges();

    expect(el('create-row-2')!.classList.contains('create-view__row--selected'))
      .toBeFalse();
  });

  it('emite requestCreate con el id del mazo seleccionado en modo crear', () => {
    mountWith(mockDecks([
      deck({ id: 7, cardCount: 60 }),
    ]));
    const spy = jasmine.createSpy('requestCreate');
    fixture.componentInstance.requestCreate.subscribe(spy);

    el('create-row-7')!.click();
    fixture.detectChanges();
    el('create-confirm')!.querySelector('button')!.click();

    expect(spy).toHaveBeenCalledOnceWith(7);
  });

  it('en modo join emite requestJoin con matchId + deckId y cambia el label del botón', () => {
    mountWith(mockDecks([deck({ id: 7, cardCount: 60 })]));
    fixture.componentRef.setInput('joinMatchId', 99);
    fixture.detectChanges();

    expect(el('create-confirm')!.textContent).toContain('UNIRME');

    const spy = jasmine.createSpy('requestJoin');
    fixture.componentInstance.requestJoin.subscribe(spy);

    el('create-row-7')!.click();
    fixture.detectChanges();
    el('create-confirm')!.querySelector('button')!.click();

    expect(spy).toHaveBeenCalledOnceWith({ matchId: 99, deckId: 7 });
  });

  it('muestra empty + CTA al Centro Pokémon cuando no hay mazos legales', () => {
    mountWith(mockDecks([
      deck({ id: 1, cardCount: 42 }),
    ]));
    const spy = jasmine.createSpy('requestDeckBuilder');
    fixture.componentInstance.requestDeckBuilder.subscribe(spy);

    expect(el('create-empty')).not.toBeNull();
    expect(el('create-confirm')).toBeNull();

    el('create-cta-builder')!.querySelector('button')!.click();

    expect(spy).toHaveBeenCalledTimes(1);
  });

  it('emite back al apretar ATRÁS', () => {
    mountWith(mockDecks([deck({ id: 1, cardCount: 60 })]));
    const spy = jasmine.createSpy('back');
    fixture.componentInstance.back.subscribe(spy);

    el('create-back')!.querySelector('button')!.click();

    expect(spy).toHaveBeenCalledTimes(1);
  });
});
