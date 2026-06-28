import { ComponentFixture, TestBed } from '@angular/core/testing';
import { of, throwError } from 'rxjs';

import { DeckService } from '../../../../core/services/deck.service';
import { GameBridge } from '../../../../core/services/game-bridge';
import { Deck, DeckDetail } from '../../../../shared/models/deck.model';
import { PokedexDecksTab } from './decks-tab';

describe('PokedexDecksTab (#238)', () => {
  let fixture: ComponentFixture<PokedexDecksTab>;
  let bridge: {
    closePokedex: jasmine.Spy;
    requestTeleport: jasmine.Spy;
    openDeckBuilder: jasmine.Spy;
  };
  let deckServiceSpy: {
    list: jasmine.Spy;
    get: jasmine.Spy;
    delete: jasmine.Spy;
  };

  function configure(decks: Deck[]): void {
    bridge = {
      closePokedex: jasmine.createSpy('closePokedex'),
      requestTeleport: jasmine.createSpy('requestTeleport'),
      openDeckBuilder: jasmine.createSpy('openDeckBuilder'),
    };
    deckServiceSpy = {
      list: jasmine.createSpy('list').and.returnValue(of(decks)),
      get: jasmine
        .createSpy('get')
        .and.callFake((id: number) =>
          of({ id, name: decks[0]?.name ?? '', lines: [] } as DeckDetail),
        ),
      delete: jasmine.createSpy('delete').and.returnValue(of(undefined)),
    };
    TestBed.configureTestingModule({
      imports: [PokedexDecksTab],
      providers: [
        { provide: GameBridge, useValue: bridge },
        { provide: DeckService, useValue: deckServiceSpy },
      ],
    });
  }

  function build(): void {
    fixture = TestBed.createComponent(PokedexDecksTab);
    fixture.detectChanges();
  }

  function el(testId: string): HTMLElement | null {
    return fixture.nativeElement.querySelector(`[data-testid="${testId}"]`);
  }

  it('"Ir al Centro" cierra la Pokédex y pide teleport a centro', () => {
    configure([]);
    build();

    el('go-centro')!.querySelector('button')!.click();

    expect(bridge.closePokedex).toHaveBeenCalled();
    expect(bridge.requestTeleport).toHaveBeenCalledWith('centro');
  });

  it('lista los mazos del jugador', () => {
    configure([{ id: 1, name: 'Mono Fuego', cardCount: 60 }]);
    build();

    const item = el('deck-item');
    expect(item).not.toBeNull();
    expect(item!.textContent).toContain('Mono Fuego');
    expect(item!.textContent).toContain('60');
  });

  it('sin mazos muestra el vacío', () => {
    configure([]);
    build();

    expect(el('empty')).not.toBeNull();
  });

  it('opens the selected deck in edit mode', () => {
    configure([{ id: 7, name: 'Mono Fuego', cardCount: 60 }]);
    build();

    el('deck-inspect-7')!.querySelector('button')!.click();
    fixture.detectChanges();
    el('edit')!.querySelector('button')!.click();

    expect(bridge.closePokedex).toHaveBeenCalled();
    expect(bridge.openDeckBuilder).toHaveBeenCalledOnceWith(7, 'pokedex');
  });

  it('muestra el botón ELIMINAR en la vista de detalle', () => {
    configure([{ id: 1, name: 'Mono Fuego', cardCount: 60 }]);
    build();

    el('deck-inspect-1')!.querySelector('button')!.click();
    fixture.detectChanges();

    expect(el('delete')).not.toBeNull();
  });

  it('abre el modal de confirmación al presionar ELIMINAR', () => {
    configure([{ id: 1, name: 'Mono Fuego', cardCount: 60 }]);
    build();

    el('deck-inspect-1')!.querySelector('button')!.click();
    fixture.detectChanges();
    el('delete')!.querySelector('button')!.click();
    fixture.detectChanges();

    expect(el('delete-confirm')).not.toBeNull();
    expect(el('delete-confirm-ok')).not.toBeNull();
    expect(el('delete-confirm-cancel')).not.toBeNull();
  });

  it('confirmar eliminar llama al servicio, muestra éxito con botón OK y vuelve a la lista al presionarlo', () => {
    configure([{ id: 2, name: 'Agua Fría', cardCount: 40 }]);
    build();

    el('deck-inspect-2')!.querySelector('button')!.click();
    fixture.detectChanges();
    el('delete')!.querySelector('button')!.click();
    fixture.detectChanges();
    el('delete-confirm-ok')!.querySelector('button')!.click();
    fixture.detectChanges();

    expect(deckServiceSpy.delete).toHaveBeenCalledOnceWith(2);
    // Success state: ELIMINAR hidden, OK button visible, modal still open.
    expect(el('delete-confirm-ok')).toBeNull();
    expect(el('delete-confirm-cancel')).not.toBeNull();
    expect(el('delete-confirm')).not.toBeNull();

    // Player presses OK → modal closes and returns to deck list.
    el('delete-confirm-cancel')!.querySelector('button')!.click();
    fixture.detectChanges();

    expect(el('deck-detail')).toBeNull();
  });

  it('cancelar eliminar cierra el modal sin llamar al servicio', () => {
    configure([{ id: 3, name: 'Roca Dura', cardCount: 20 }]);
    build();

    el('deck-inspect-3')!.querySelector('button')!.click();
    fixture.detectChanges();
    el('delete')!.querySelector('button')!.click();
    fixture.detectChanges();
    el('delete-confirm-cancel')!.querySelector('button')!.click();
    fixture.detectChanges();

    expect(deckServiceSpy.delete).not.toHaveBeenCalled();
    expect(el('deck-detail')).not.toBeNull();
  });

  it('error genérico al eliminar muestra mensaje en el modal sin romper la lista', () => {
    configure([{ id: 4, name: 'Fuego Rojo', cardCount: 30 }]);
    deckServiceSpy.delete.and.returnValue(
      throwError(() => Object.assign(new Error('500'), { status: 500 })),
    );
    build();

    el('deck-inspect-4')!.querySelector('button')!.click();
    fixture.detectChanges();
    el('delete')!.querySelector('button')!.click();
    fixture.detectChanges();
    el('delete-confirm-ok')!.querySelector('button')!.click();
    fixture.detectChanges();

    // Modal stays open showing error — not the list error.
    expect(el('delete-confirm')).not.toBeNull();
    // ELIMINAR button hidden, CERRAR visible.
    expect(el('delete-confirm-ok')).toBeNull();
    expect(el('delete-confirm-cancel')).not.toBeNull();
    // Main list error signal NOT set.
    expect(el('error')).toBeNull();
  });

  it('error 404 al eliminar muestra mensaje específico', () => {
    configure([{ id: 5, name: 'Agua Marina', cardCount: 25 }]);
    deckServiceSpy.delete.and.returnValue(
      throwError(() => Object.assign(new Error('404'), { status: 404 })),
    );
    build();

    el('deck-inspect-5')!.querySelector('button')!.click();
    fixture.detectChanges();
    el('delete')!.querySelector('button')!.click();
    fixture.detectChanges();
    el('delete-confirm-ok')!.querySelector('button')!.click();
    fixture.detectChanges();

    const body = el('delete-confirm')!.querySelector('[data-testid="gba-confirm-body"]');
    expect(body?.textContent).toContain('no existe');
  });
});
