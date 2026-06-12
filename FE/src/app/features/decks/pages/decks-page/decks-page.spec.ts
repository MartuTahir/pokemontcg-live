import { ComponentFixture, TestBed } from '@angular/core/testing';
import { provideRouter } from '@angular/router';
import { of, throwError } from 'rxjs';

import { DeckService } from '../../../../core/services/deck.service';
import type { Deck } from '../../../../shared/models/deck.model';
import { DecksPage } from './decks-page';

function deck(overrides: Partial<Deck> = {}): Deck {
  return {
    id: 1,
    name: 'Mazo Fuego',
    cardCount: 60,
    updatedAt: '2026-06-01T10:00:00Z',
    ...overrides,
  };
}

describe('DecksPage (#71)', () => {
  let fixture: ComponentFixture<DecksPage>;
  let deckService: jasmine.SpyObj<DeckService>;

  function configure(): void {
    deckService = jasmine.createSpyObj<DeckService>('DeckService', ['list', 'delete']);
    TestBed.configureTestingModule({
      imports: [DecksPage],
      providers: [
        provideRouter([]),
        { provide: DeckService, useValue: deckService },
      ],
    });
  }

  function build(): HTMLElement {
    fixture = TestBed.createComponent(DecksPage);
    fixture.detectChanges();
    return fixture.nativeElement as HTMLElement;
  }

  function element<T extends HTMLElement>(testId: string): T | null {
    return fixture.nativeElement.querySelector(`[data-testid="${testId}"]`);
  }

  it('renderiza una fila por mazo de la lista', () => {
    configure();
    deckService.list.and.returnValue(
      of([
        deck({ id: 1, name: 'Mazo Fuego' }),
        deck({ id: 2, name: 'Mazo Agua' }),
      ]),
    );

    const el = build();

    const rows = el.querySelectorAll('[data-testid="deck-row"]');
    expect(rows.length).toBe(2);
    expect(el.textContent).toContain('Mazo Fuego');
    expect(el.textContent).toContain('Mazo Agua');
  });

  it('marca completo el mazo de 60 e incompleto el que no llega', () => {
    configure();
    deckService.list.and.returnValue(
      of([
        deck({ id: 1, cardCount: 60 }),
        deck({ id: 2, cardCount: 40 }),
      ]),
    );

    build();

    expect(element('badge-complete')).not.toBeNull();
    expect(element('badge-incomplete')).not.toBeNull();
  });

  it('muestra el estado vacío cuando no hay mazos', () => {
    configure();
    deckService.list.and.returnValue(of([]));

    build();

    expect(element('empty')).not.toBeNull();
  });

  it('muestra un mensaje de error cuando la lista falla', () => {
    configure();
    deckService.list.and.returnValue(throwError(() => new Error('network')));

    build();

    expect(element('error')).not.toBeNull();
  });

  it('eliminar pide confirmación, llama a DeckService.delete y refresca', () => {
    configure();
    deckService.list.and.returnValues(
      of([deck({ id: 1, name: 'Mazo Fuego' })]),
      of([]),
    );
    deckService.delete.and.returnValue(of(void 0));

    build();

    // Primer click: pide confirmación, sin borrar todavía.
    element<HTMLButtonElement>('delete-1')!.click();
    fixture.detectChanges();
    expect(element('confirm')).not.toBeNull();
    expect(deckService.delete).not.toHaveBeenCalled();

    // Confirmar: dispara delete y vuelve a listar.
    element<HTMLButtonElement>('confirm-delete-1')!.click();
    fixture.detectChanges();

    expect(deckService.delete).toHaveBeenCalledWith(1);
    expect(deckService.list).toHaveBeenCalledTimes(2);
    expect(element('empty')).not.toBeNull();
  });

  it('cancelar oculta la confirmación sin borrar', () => {
    configure();
    deckService.list.and.returnValue(of([deck({ id: 1 })]));
    deckService.delete.and.returnValue(of(void 0));

    build();

    element<HTMLButtonElement>('delete-1')!.click();
    fixture.detectChanges();
    element<HTMLButtonElement>('cancel-delete')!.click();
    fixture.detectChanges();

    expect(element('confirm')).toBeNull();
    expect(deckService.delete).not.toHaveBeenCalled();
  });
});
