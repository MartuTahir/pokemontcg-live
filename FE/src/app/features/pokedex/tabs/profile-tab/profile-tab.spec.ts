import { signal } from '@angular/core';
import { ComponentFixture, TestBed } from '@angular/core/testing';
import { of } from 'rxjs';

import { AuthService } from '../../../../core/services/auth.service';
import { DeckService } from '../../../../core/services/deck.service';
import { Deck } from '../../../../shared/models/deck.model';
import { PokedexProfileTab } from './profile-tab';

describe('PokedexProfileTab (#238)', () => {
  let fixture: ComponentFixture<PokedexProfileTab>;

  function configure(username: string | null, decks: Deck[]): void {
    TestBed.configureTestingModule({
      imports: [PokedexProfileTab],
      providers: [
        { provide: AuthService, useValue: { username: signal(username) } },
        { provide: DeckService, useValue: { list: () => of(decks) } },
      ],
    });
    fixture = TestBed.createComponent(PokedexProfileTab);
    fixture.detectChanges();
  }

  function el(testId: string): HTMLElement | null {
    return fixture.nativeElement.querySelector(`[data-testid="${testId}"]`);
  }

  it('muestra el username y la cantidad de mazos', () => {
    configure('ash', [
      { id: 1, name: 'A', cardCount: 60 },
      { id: 2, name: 'B', cardCount: 60 },
    ]);

    expect(el('username')!.textContent).toContain('ash');
    expect(el('deck-count')!.textContent).toContain('2 mazos');
  });

  it('singulariza con un solo mazo', () => {
    configure('ash', [{ id: 1, name: 'A', cardCount: 60 }]);
    expect(el('deck-count')!.textContent).toContain('1 mazo armado');
  });
});
