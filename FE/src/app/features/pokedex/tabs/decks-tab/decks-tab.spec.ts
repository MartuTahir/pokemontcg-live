import { ComponentFixture, TestBed } from '@angular/core/testing';
import { of } from 'rxjs';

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

  function configure(decks: Deck[]): void {
    bridge = {
      closePokedex: jasmine.createSpy('closePokedex'),
      requestTeleport: jasmine.createSpy('requestTeleport'),
      openDeckBuilder: jasmine.createSpy('openDeckBuilder'),
    };
    TestBed.configureTestingModule({
      imports: [PokedexDecksTab],
      providers: [
        { provide: GameBridge, useValue: bridge },
        {
          provide: DeckService,
          useValue: {
            list: () => of(decks),
            get: (id: number) => of({ id, name: decks[0]?.name ?? '', lines: [] } as DeckDetail),
          },
        },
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
});
