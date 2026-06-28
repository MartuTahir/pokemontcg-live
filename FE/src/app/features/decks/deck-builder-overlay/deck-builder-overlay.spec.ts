import { provideHttpClient } from '@angular/common/http';
import { provideHttpClientTesting } from '@angular/common/http/testing';
import { ComponentFixture, TestBed } from '@angular/core/testing';
import { By } from '@angular/platform-browser';
import { of } from 'rxjs';

import { CardService } from '../../../core/services/card.service';
import { DeckService } from '../../../core/services/deck.service';
import { GameBridge } from '../../../core/services/game-bridge';
import type { Card } from '../../../shared/models/card.model';
import type { DeckDetail, DeckValidationResult } from '../../../shared/models/deck.model';
import type { DraftLine } from '../domain/deck-draft';
import { DeckBuilderOverlay } from './deck-builder-overlay';

const STUB_CARD: Card = {
  id: 'xy1-1',
  name: 'Bulbasaur',
  type: 'POKEMON_BASICO',
  elementType: 'GRASS',
  hp: 60,
  cardNumber: '1',
  imageUrl: '',
  setCode: 'xy1',
  attacks: [],
};

const ENERGY_CARD: Card = {
  ...STUB_CARD,
  id: 'xy1-90',
  name: 'Energía Planta',
  type: 'ENERGIA_BASICA',
};

interface ComponentUnderTest {
  addCard(card: Card): void;
  removeCard(card: Card): void;
  undo(): void;
  redo(): void;
  save(): void;
  lines(): DraftLine[];
  canUndo(): boolean;
  canRedo(): boolean;
  _draft: { set(v: ReadonlyMap<string, DraftLine>): void };
  name: { set(v: string): void };
}

describe('DeckBuilderOverlay', () => {
  let fixture: ComponentFixture<DeckBuilderOverlay>;
  let component: ComponentUnderTest;
  let deckServiceSpy: jasmine.SpyObj<DeckService>;
  let cardServiceSpy: jasmine.SpyObj<CardService>;
  let bridge: GameBridge;

  beforeEach(async () => {
    deckServiceSpy = jasmine.createSpyObj('DeckService', ['get', 'create', 'update', 'validate']);
    cardServiceSpy = jasmine.createSpyObj('CardService', ['searchCards']);
    cardServiceSpy.searchCards.and.returnValue(
      of({ content: [], page: 1, size: 100, total: 0 }),
    );

    await TestBed.configureTestingModule({
      imports: [DeckBuilderOverlay],
      providers: [
        provideHttpClient(),
        provideHttpClientTesting(),
        { provide: DeckService, useValue: deckServiceSpy },
        { provide: CardService, useValue: cardServiceSpy },
      ],
    }).compileComponents();

    fixture = TestBed.createComponent(DeckBuilderOverlay);
    component = fixture.componentInstance as unknown as ComponentUnderTest;
    bridge = TestBed.inject(GameBridge);
    fixture.detectChanges();
  });

  it('el botón Guardar está deshabilitado con el mazo vacío', () => {
    fixture.detectChanges();
    const saveBtn = fixture.debugElement.query(By.css('[data-testid="save"]'));
    expect(saveBtn.componentInstance.disabled()).toBeTrue();
  });

  it('muestra el catálogo y el panel de mazo simultáneamente (layout split)', () => {
    expect(fixture.nativeElement.querySelector('[aria-label="Catálogo de cartas"]')).toBeTruthy();
    expect(fixture.nativeElement.querySelector('[aria-label="Mazo en construcción"]')).toBeTruthy();
  });

  it('el contador de cartas muestra N/60', () => {
    component.addCard(STUB_CARD);
    fixture.detectChanges();
    const counter = fixture.nativeElement.querySelector('[data-testid="counter"]');
    expect(counter.textContent).toContain('1');
    expect(counter.textContent).toContain('60');
  });

  it('undo después de agregar una carta deja el draft vacío', () => {
    component.addCard(STUB_CARD);
    fixture.detectChanges();
    expect(component.lines().length).toBe(1);

    component.undo();
    fixture.detectChanges();
    expect(component.lines().length).toBe(0);
  });

  it('canUndo es true después de agregar una carta', () => {
    component.addCard(STUB_CARD);
    fixture.detectChanges();
    expect(component.canUndo()).toBeTrue();
  });

  it('canRedo es true después de hacer undo', () => {
    component.addCard(STUB_CARD);
    component.undo();
    fixture.detectChanges();
    expect(component.canRedo()).toBeTrue();
  });

  it('no deja pasar de 4 copias por carta: se clava en 4', () => {
    for (let i = 0; i < 6; i++) component.addCard(STUB_CARD);
    fixture.detectChanges();

    const line = component.lines().find((l) => l.card.id === STUB_CARD.id);
    expect(line?.quantity).toBe(4);
  });

  it('la Energía Básica no tiene tope de copias', () => {
    for (let i = 0; i < 6; i++) component.addCard(ENERGY_CARD);
    fixture.detectChanges();

    const line = component.lines().find((l) => l.card.id === ENERGY_CARD.id);
    expect(line?.quantity).toBe(6);
  });

  xit('muestra el panel de violaciones cuando el mazo es inválido', () => {
    component.addCard(STUB_CARD);
    fixture.detectChanges();
    const violations = fixture.debugElement.query(By.css('[data-testid="violations"]'));
    expect(violations).toBeTruthy();
  });

  xit('el botón Guardar está habilitado con 60 cartas válidas y nombre', () => {
    const draft = new Map<string, DraftLine>();
    for (let i = 1; i <= 60; i++) {
      const card: Card = { ...STUB_CARD, id: `xy1-${i}`, name: `Carta ${i}` };
      draft.set(card.id, { card, quantity: 1 });
    }
    component._draft.set(draft);
    component.name.set('Mi mazo');
    fixture.detectChanges();

    const saveBtn = fixture.debugElement.query(By.css('[data-testid="save"]'));
    expect(saveBtn.componentInstance.disabled()).toBeFalse();
  });

  it('save llama a DeckService.create cuando el mazo es válido', () => {
    const mockDetail: DeckDetail = { id: 1, name: 'Mi mazo', lines: [] };
    const mockValidation: DeckValidationResult = { valid: true, violations: [] };
    deckServiceSpy.create.and.returnValue(of(mockDetail));
    deckServiceSpy.validate.and.returnValue(of(mockValidation));

    const draft = new Map<string, DraftLine>();
    for (let i = 1; i <= 60; i++) {
      const card: Card = { ...STUB_CARD, id: `xy1-${i}`, name: `Carta ${i}` };
      draft.set(card.id, { card, quantity: 1 });
    }
    component._draft.set(draft);
    component.name.set('Mi mazo');
    fixture.detectChanges();

    component.save();
    expect(deckServiceSpy.create).toHaveBeenCalledOnceWith(
      jasmine.objectContaining({ name: 'Mi mazo' }),
    );
  });

  it('carga un mazo existente y lo guarda mediante update', async () => {
    const existing: DeckDetail = {
      id: 7,
      name: 'Mazo existente',
      lines: [
        { card: STUB_CARD, quantity: 4 },
        { card: ENERGY_CARD, quantity: 56 },
      ],
    };
    deckServiceSpy.get.and.returnValue(of(existing));
    deckServiceSpy.update.and.returnValue(of(existing));
    deckServiceSpy.validate.and.returnValue(of({ valid: true, violations: [] }));

    bridge.openDeckBuilder(7, 'pokedex');
    fixture.detectChanges();
    await fixture.whenStable();
    fixture.detectChanges();

    expect(deckServiceSpy.get).toHaveBeenCalledOnceWith(7);
    component.save();
    expect(deckServiceSpy.update).toHaveBeenCalledOnceWith(
      7,
      jasmine.objectContaining({ name: 'Mazo existente' }),
    );
    expect(bridge.deckBuilderOpen()).toBeFalse();
    expect(bridge.pokedexOpen()).toBeTrue();
    expect(bridge.pokedexTab()).toBe('decks');
  });
});
