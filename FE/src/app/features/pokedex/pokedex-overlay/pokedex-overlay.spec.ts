import { WritableSignal, signal } from '@angular/core';
import { ComponentFixture, TestBed } from '@angular/core/testing';
import { of } from 'rxjs';

import { AuthService } from '../../../core/services/auth.service';
import { CardService } from '../../../core/services/card.service';
import { DeckService } from '../../../core/services/deck.service';
import { GameBridge } from '../../../core/services/game-bridge';
import { PokedexOverlay } from './pokedex-overlay';

describe('PokedexOverlay (#238)', () => {
  let fixture: ComponentFixture<PokedexOverlay>;
  let unlocked: WritableSignal<boolean>;

  function configure(isUnlocked: boolean): void {
    unlocked = signal(isUnlocked);
    TestBed.configureTestingModule({
      imports: [PokedexOverlay],
      providers: [
        {
          provide: GameBridge,
          useValue: {
            pokedexUnlocked: unlocked,
            pokedexOpen: signal(true),
            pokedexTab: signal('storage'),
            closePokedex: jasmine.createSpy('closePokedex'),
            selectPokedexTab: jasmine.createSpy('selectPokedexTab'),
          },
        },
        // Consumed once the (unlocked) tabs render.
        { provide: AuthService, useValue: { username: signal('ash') } },
        { provide: DeckService, useValue: { list: () => of([]) } },
        {
          provide: CardService,
          useValue: {
            searchCards: () => of({ content: [], total: 0, page: 1, size: 0 }),
          },
        },
      ],
    });
  }

  function build(): void {
    fixture = TestBed.createComponent(PokedexOverlay);
    fixture.detectChanges();
  }

  function el(testId: string): HTMLElement | null {
    return fixture.nativeElement.querySelector(`[data-testid="${testId}"]`);
  }

  it('bloquea la apertura sin pokedexUnlocked: muestra el gate y no las pestañas', () => {
    configure(false);
    build();

    expect(el('gate')).not.toBeNull();
    expect(el('pokedex')).toBeNull();
  });

  it('con pokedexUnlocked muestra las pestañas', () => {
    configure(true);
    build();

    expect(el('pokedex')).not.toBeNull();
    expect(el('gate')).toBeNull();
  });
});
