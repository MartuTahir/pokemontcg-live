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
    imageUrl: '',
    attacks: [],
    ...overrides,
  };
}

describe('HandCard (MB-03 + imageUrl)', () => {
  let fixture: ComponentFixture<HandCard>;

  beforeEach(() => {
    TestBed.configureTestingModule({ imports: [HandCard] });
    fixture = TestBed.createComponent(HandCard);
  });

  function setCard(card: CardView): void {
    fixture.componentRef.setInput('card', card);
    fixture.detectChanges();
  }

  function el(testId: string): HTMLElement | null {
    return (fixture.nativeElement as HTMLElement).querySelector(`[data-testid="${testId}"]`);
  }

  // --- Placeholder (imageUrl vacío) --------------------------------------

  it('pinta el placeholder con nombre y label de tipo cuando imageUrl está vacío', () => {
    setCard(makeCard({ name: 'Pikachu', kind: 'POKEMON_BASICO' }));
    expect(el('hand-card-placeholder')).not.toBeNull();
    expect(el('hand-card-image')).toBeNull();
    expect(el('hand-card-name')?.textContent?.trim()).toBe('Pikachu');
    expect(el('hand-card-kind')?.textContent?.trim()).toBe('Básico');
  });

  it('renderiza el ícono de energía con el ElementType normalizado en el placeholder', () => {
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

  // --- Imagen real -------------------------------------------------------

  it('renderiza la imagen real cuando imageUrl está presente', () => {
    setCard(makeCard({
      name: 'Charizard',
      imageUrl: 'https://images.pokemontcg.io/xy1/11_hires.png',
    }));

    const img = el('hand-card-image') as HTMLImageElement | null;
    expect(img).not.toBeNull();
    expect(img?.getAttribute('src')).toBe('https://images.pokemontcg.io/xy1/11_hires.png');
    expect(img?.getAttribute('alt')).toBe('Charizard');
    expect(el('hand-card-placeholder')).toBeNull();
  });

  it('cae al placeholder cuando la imagen falla en cargar', () => {
    setCard(makeCard({
      imageUrl: 'https://images.pokemontcg.io/xy1/broken.png',
    }));
    expect(el('hand-card-image')).not.toBeNull();
    expect(el('hand-card-placeholder')).toBeNull();

    const img = el('hand-card-image') as HTMLImageElement;
    img.dispatchEvent(new Event('error'));
    fixture.detectChanges();

    expect(el('hand-card-image')).toBeNull();
    expect(el('hand-card-placeholder')).not.toBeNull();
  });

  // --- Estados visuales --------------------------------------------------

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
