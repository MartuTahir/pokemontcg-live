import { ComponentFixture, TestBed } from '@angular/core/testing';

import type { CardView } from '../../board.models';
import { HandCard, kindToLabel, normalizeElementType } from './hand-card';

function makeCard(overrides: Partial<CardView> = {}): CardView {
  return {
    id: 'c1',
    name: 'Charmander',
    kind: 'POKEMON_BASICO',
    elementType: 'fire',
    hp: 70,
    weaknessType: null,
    resistanceType: null,
    retreatCost: null,
    evolvesFrom: null,
    ...overrides,
  };
}

describe('HandCard (MB-03)', () => {
  let fixture: ComponentFixture<HandCard>;

  beforeEach(() => {
    TestBed.configureTestingModule({ imports: [HandCard] });
    fixture = TestBed.createComponent(HandCard);
  });

  function setCard(card: CardView): void {
    fixture.componentRef.setInput('card', card);
    fixture.detectChanges();
  }

  it('pinta nombre y label de tipo desde la CardView', () => {
    setCard(makeCard({ name: 'Pikachu', kind: 'POKEMON_BASICO' }));
    const root = fixture.nativeElement as HTMLElement;
    expect(root.querySelector('[data-testid="hand-card-name"]')?.textContent?.trim()).toBe(
      'Pikachu',
    );
    expect(root.querySelector('[data-testid="hand-card-kind"]')?.textContent?.trim()).toBe(
      'Básico',
    );
  });

  it('renderiza el ícono de energía con el ElementType normalizado', () => {
    setCard(makeCard({ elementType: 'water' }));
    const icon = (fixture.nativeElement as HTMLElement).querySelector('gba-energy-icon');
    expect(icon).not.toBeNull();
    expect(icon?.getAttribute('aria-label')).toBe('Agua');
  });

  it('cae a COLORLESS cuando elementType es desconocido', () => {
    setCard(makeCard({ elementType: 'pokemon' }));
    const icon = (fixture.nativeElement as HTMLElement).querySelector('gba-energy-icon');
    expect(icon?.getAttribute('aria-label')).toBe('Incoloro');
  });

  it('aplica la clase host hand-card--selected cuando selected=true', () => {
    fixture.componentRef.setInput('card', makeCard());
    fixture.componentRef.setInput('selected', true);
    fixture.detectChanges();
    expect((fixture.nativeElement as HTMLElement).classList).toContain('hand-card--selected');
  });

  it('expone data-card-id en el host', () => {
    setCard(makeCard({ id: 'abc-123' }));
    expect((fixture.nativeElement as HTMLElement).dataset['cardId']).toBe('abc-123');
  });
});

describe('normalizeElementType', () => {
  it('uppercase de valores válidos', () => {
    expect(normalizeElementType('fire')).toBe('FIRE');
    expect(normalizeElementType('Lightning')).toBe('LIGHTNING');
  });

  it('cae a COLORLESS para basura', () => {
    expect(normalizeElementType('')).toBe('COLORLESS');
    expect(normalizeElementType('unknown')).toBe('COLORLESS');
  });
});

describe('kindToLabel', () => {
  it('mapea los tipos canónicos del engine', () => {
    expect(kindToLabel('POKEMON_BASICO')).toBe('Básico');
    expect(kindToLabel('ENERGIA_BASICA')).toBe('Energía');
    expect(kindToLabel('ENTRENADOR_ESTADIO')).toBe('Estadio');
  });

  it('devuelve el kind original si no lo conoce', () => {
    expect(kindToLabel('MYSTERY_CARD')).toBe('MYSTERY_CARD');
  });
});
