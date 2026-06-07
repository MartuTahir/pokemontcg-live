import { ComponentFixture, TestBed } from '@angular/core/testing';
import { ActivatedRoute, convertToParamMap } from '@angular/router';
import { of } from 'rxjs';

import { CardService } from '../../../../core/services/card.service';
import { DeckService } from '../../../../core/services/deck.service';
import type { Card } from '../../../../shared/models/card.model';
import type { DeckDetail } from '../../../../shared/models/deck.model';
import { DeckBuilderPage } from './deck-builder-page';

function card(id: string, name: string, type: Card['type']): Card {
  return { id, name, type, imageUrl: '', setCode: 'xy1' };
}

const PIKACHU = card('xy1-1', 'Pikachu', 'POKEMON_BASICO');
const CHARIZARD_EX = card('xy1-2', 'Charizard-EX', 'POKEMON_EX');
const FIRE_ENERGY = card('xy1-90', 'Energía Fuego', 'ENERGIA_BASICA');
const CATALOG = [PIKACHU, CHARIZARD_EX, FIRE_ENERGY];

const SAVED_DETAIL: DeckDetail = {
  id: 7,
  name: 'Mi mazo',
  lines: [],
};

describe('DeckBuilderPage (#72)', () => {
  let fixture: ComponentFixture<DeckBuilderPage>;
  let deckService: jasmine.SpyObj<DeckService>;

  beforeEach(async () => {
    deckService = jasmine.createSpyObj<DeckService>('DeckService', [
      'get',
      'create',
      'update',
      'validate',
    ]);
    deckService.create.and.returnValue(of(SAVED_DETAIL));
    deckService.validate.and.returnValue(of({ valid: true, violations: [] }));

    const cardService = jasmine.createSpyObj<CardService>('CardService', ['searchCards']);
    cardService.searchCards.and.returnValue(
      of({ content: CATALOG, total: CATALOG.length, page: 1, size: 100 }),
    );

    await TestBed.configureTestingModule({
      imports: [DeckBuilderPage],
      providers: [
        { provide: CardService, useValue: cardService },
        { provide: DeckService, useValue: deckService },
        {
          provide: ActivatedRoute,
          useValue: { snapshot: { paramMap: convertToParamMap({}) } },
        },
      ],
    }).compileComponents();

    fixture = TestBed.createComponent(DeckBuilderPage);
    fixture.detectChanges();
  });

  function element<T extends HTMLElement>(testId: string): T | null {
    return fixture.nativeElement.querySelector(`[data-testid="${testId}"]`);
  }

  function clickAdd(cardId: string, times: number): void {
    const button = element<HTMLButtonElement>(`add-${cardId}`)!;
    for (let i = 0; i < times; i++) button.click();
    fixture.detectChanges();
  }

  function typeName(name: string): void {
    const input = element<HTMLInputElement>('deck-name')!;
    input.value = name;
    input.dispatchEvent(new Event('input'));
    fixture.detectChanges();
  }

  function buildValidDeck(): void {
    clickAdd(PIKACHU.id, 4);
    clickAdd(FIRE_ENERGY.id, 56);
    typeName('Mi mazo');
  }

  it('agregar una carta actualiza el contador en vivo', () => {
    expect(element('total-counter')!.textContent).toContain('0/60');

    clickAdd(PIKACHU.id, 1);

    expect(element('total-counter')!.textContent).toContain('1/60');
    expect(element('basics-counter')!.textContent).toContain('1 Pokémon Básico');
  });

  it('mazo inválido: Guardar deshabilitado y violaciones RF-04 visibles', () => {
    clickAdd(PIKACHU.id, 1);
    typeName('Incompleto');

    const violations = element('violations')!;
    expect(violations.textContent).toContain('agregá 59');
    expect(element<HTMLButtonElement>('save')!.disabled).toBeTrue();
    expect(deckService.create).not.toHaveBeenCalled();
  });

  it('mazo válido de 60: Guardar habilitado y llama a DeckService.create', () => {
    buildValidDeck();

    const save = element<HTMLButtonElement>('save')!;
    expect(save.disabled).toBeFalse();
    expect(element('valid-badge')).not.toBeNull();

    save.click();
    fixture.detectChanges();

    expect(deckService.create).toHaveBeenCalledWith({
      name: 'Mi mazo',
      lines: [
        { cardId: PIKACHU.id, quantity: 4 },
        { cardId: FIRE_ENERGY.id, quantity: 56 },
      ],
    });
    expect(element('saved')).not.toBeNull();
  });

  it('más de 4 copias del mismo nombre: línea resaltada y violación visible', () => {
    clickAdd(CHARIZARD_EX.id, 5);

    expect(element('over-limit')).not.toBeNull();
    expect(element('violations')!.textContent).toContain('Charizard-EX');
    expect(element<HTMLButtonElement>('save')!.disabled).toBeTrue();
  });
});
