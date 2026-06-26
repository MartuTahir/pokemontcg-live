import { ComponentFixture, TestBed } from '@angular/core/testing';

import type { Card } from '../../models/card.model';

import { CardDetail } from './card-detail';

describe('CardDetail (FD-21)', () => {
  let fixture: ComponentFixture<CardDetail>;

  function build(card: Card): void {
    TestBed.configureTestingModule({ imports: [CardDetail] });
    fixture = TestBed.createComponent(CardDetail);
    fixture.componentRef.setInput('card', card);
    fixture.detectChanges();
  }

  function el(testId: string): HTMLElement | null {
    return fixture.nativeElement.querySelector(`[data-testid="${testId}"]`);
  }

  it('renderiza nombre + HP cuando hay HP', () => {
    build({
      id: 'xy1-10',
      name: 'Pansage',
      type: 'POKEMON_BASICO',
      elementType: 'GRASS',
      hp: 60,
      imageUrl: 'x.png',
      setCode: 'xy1',
      cardNumber: '10',
    });

    expect(el('card-detail-name')!.textContent!.trim()).toBe('Pansage');
    expect(el('card-detail-hp')!.textContent).toContain('60');
  });

  it('oculta HP en cartas que no lo tienen (Energía Básica)', () => {
    build({
      id: 'xy1-132',
      name: 'Grass Energy',
      type: 'ENERGIA_BASICA',
      elementType: 'GRASS',
      imageUrl: 'x.png',
      setCode: 'xy1',
      cardNumber: '132',
    });

    expect(el('card-detail-hp')).toBeNull();
  });

  it('renderiza los ataques con damage y texto', () => {
    build({
      id: 'xy1-10',
      name: 'Pansage',
      type: 'POKEMON_BASICO',
      hp: 60,
      attacks: [
        { name: 'Vine Whip', cost: ['Grass'], damage: '10' },
        { name: 'Leech Seed', cost: ['Grass', 'Colorless'], damage: '20', text: 'Curá 10.' },
      ],
      imageUrl: 'x.png',
      setCode: 'xy1',
    });

    const attacksSection = el('card-detail-attacks');
    expect(attacksSection).not.toBeNull();
    expect(attacksSection!.textContent).toContain('Vine Whip');
    expect(attacksSection!.textContent).toContain('10');
    expect(attacksSection!.textContent).toContain('Leech Seed');
    expect(attacksSection!.textContent).toContain('Curá 10.');
  });

  it('traduce el tipo canónico a etiqueta humana', () => {
    build({
      id: 'xy1-1',
      name: 'Venusaur-EX',
      type: 'POKEMON_EX',
      hp: 180,
      imageUrl: 'x.png',
      setCode: 'xy1',
    });

    expect(el('card-detail')!.textContent).toContain('Pokémon EX');
  });

  it('usa imageUrlEs cuando el backend la provee', () => {
    build({
      id: 'xy1-10',
      name: 'Pansage',
      type: 'POKEMON_BASICO',
      hp: 60,
      imageUrl: 'https://images.pokemontcg.io/xy1/10.png',
      imageUrlEs: 'https://assets.tcgdex.net/es/xy/xy1/10/high.webp',
      setCode: 'xy1',
      cardNumber: '10',
    });

    const img = fixture.nativeElement.querySelector('img') as HTMLImageElement;
    expect(img.src).toBe('https://assets.tcgdex.net/es/xy/xy1/10/high.webp');
  });

  it('cae a imageUrl cuando imageUrlEs es undefined', () => {
    const fallback = 'https://images.pokemontcg.io/xy1/1.png';
    build({
      id: 'xy1-1',
      name: 'Venusaur-EX',
      type: 'POKEMON_EX',
      hp: 180,
      imageUrl: fallback,
      setCode: 'xy1',
    });

    const img = fixture.nativeElement.querySelector('img') as HTMLImageElement;
    expect(img.src).toBe(fallback);
  });
});
