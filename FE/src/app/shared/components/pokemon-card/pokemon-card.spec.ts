import { TestBed, ComponentFixture } from '@angular/core/testing';
import { CARD_TYPES, Card, CardType } from '../../models/card.model';
import { PokemonCard } from './pokemon-card';

/** Minimal Pokémon-shaped fixture; overridable per test. */
function makeCard(overrides: Partial<Card> = {}): Card {
  return {
    id: 'xy1-1',
    name: 'Venusaur-EX',
    type: 'POKEMON_EX',
    pokemonType: 'Grass',
    hp: 180,
    attacks: [{ name: 'Poison Powder', cost: ['Grass', 'Grass'], damage: '80', text: 'Poisoned.' }],
    weaknessType: 'Fire',
    retreatCost: 4,
    imageUrl: 'https://images.pokemontcg.io/xy1/1.png',
    setCode: 'xy1',
    cardNumber: '1',
    ...overrides,
  };
}

describe('PokemonCard', () => {
  let fixture: ComponentFixture<PokemonCard>;

  beforeEach(async () => {
    await TestBed.configureTestingModule({ imports: [PokemonCard] }).compileComponents();
    fixture = TestBed.createComponent(PokemonCard);
  });

  function render(card: Card): HTMLElement {
    fixture.componentRef.setInput('card', card);
    fixture.detectChanges();
    return fixture.nativeElement as HTMLElement;
  }

  it('should create', () => {
    render(makeCard());
    expect(fixture.componentInstance).toBeTruthy();
  });

  it('renders the card name', () => {
    const el = render(makeCard({ name: 'Pikachu' }));
    expect(el.textContent).toContain('Pikachu');
  });

  it('renders the image with the card name as alt text', () => {
    const el = render(makeCard({ imageUrl: 'https://images.pokemontcg.io/xy1/42.png', name: 'Charizard' }));
    const img = el.querySelector('img');
    expect(img?.getAttribute('src')).toBe('https://images.pokemontcg.io/xy1/42.png');
    expect(img?.getAttribute('alt')).toBe('Charizard');
  });

  it('renders the printed HP when no runtime hp override is given', () => {
    const el = render(makeCard({ hp: 180 }));
    expect(el.textContent).toContain('180');
  });

  it('prefers the runtime hp input over the printed hp', () => {
    fixture.componentRef.setInput('card', makeCard({ hp: 180 }));
    fixture.componentRef.setInput('hp', 60);
    fixture.detectChanges();
    const el = fixture.nativeElement as HTMLElement;
    expect(el.textContent).toContain('60');
  });

  it('renders each attack name and damage', () => {
    const el = render(
      makeCard({
        attacks: [
          { name: 'Vine Whip', cost: ['Grass'], damage: '30' },
          { name: 'Razor Leaf', cost: ['Grass', 'Colorless'], damage: '60' },
        ],
      }),
    );
    expect(el.textContent).toContain('Vine Whip');
    expect(el.textContent).toContain('30');
    expect(el.textContent).toContain('Razor Leaf');
    expect(el.textContent).toContain('60');
  });

  it('does not render an HP section for cards without hp (Trainer/Energy)', () => {
    const el = render(
      makeCard({ type: 'ENTRENADOR_OBJETO', name: 'Potion', hp: undefined, attacks: undefined, pokemonType: undefined }),
    );
    expect(el.querySelector('[data-testid="hp"]')).toBeNull();
  });

  // DoD: must render every card type of set xy1 without throwing.
  CARD_TYPES.forEach((type: CardType) => {
    it(`renders card type ${type}`, () => {
      const isPokemon = type.startsWith('POKEMON_');
      const el = render(
        makeCard({
          type,
          name: `Sample ${type}`,
          hp: isPokemon ? 100 : undefined,
          attacks: isPokemon ? [{ name: 'Tackle', cost: ['Colorless'], damage: '10' }] : undefined,
          pokemonType: isPokemon ? 'Colorless' : undefined,
        }),
      );
      expect(el.textContent).toContain(`Sample ${type}`);
    });
  });
});
