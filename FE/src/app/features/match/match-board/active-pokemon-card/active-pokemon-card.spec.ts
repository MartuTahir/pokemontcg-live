import { ComponentFixture, TestBed } from '@angular/core/testing';

import type { CardView, PokemonSlotView } from '../board.models';
import { ActivePokemonCard } from './active-pokemon-card';

function makeCard(): CardView {
  return {
    id: 'card-1',
    name: 'Pikachu',
    kind: 'POKEMON_BASICO',
    elementType: 'LIGHTNING',
    hp: 60,
    weaknessType: null,
    resistanceType: null,
    retreatCost: 1,
    evolvesFrom: null,
    imageUrl: 'pikachu.png',
    attacks: [],
  };
}

function makeSlot(overrides: Partial<PokemonSlotView> = {}): PokemonSlotView {
  return {
    card: makeCard(),
    maxHp: 60,
    currentHp: 60,
    damage: 0,
    attachedEnergies: [],
    energyCount: 0,
    attachedTool: null,
    conditions: [],
    enteredPlayThisTurn: false,
    activeModifiers: [],
    ...overrides,
  };
}

describe('ActivePokemonCard', () => {
  let fixture: ComponentFixture<ActivePokemonCard>;
  let component: ActivePokemonCard;

  beforeEach(async () => {
    await TestBed.configureTestingModule({
      imports: [ActivePokemonCard],
    }).compileComponents();

    fixture = TestBed.createComponent(ActivePokemonCard);
    component = fixture.componentInstance;
    fixture.componentRef.setInput('ariaLabel', 'Tu Pokémon activo');
  });

  it('crea el componente', () => {
    fixture.componentRef.setInput('slot', null);
    fixture.detectChanges();
    expect(component).toBeTruthy();
  });

  it('renderiza el slot cuando hay un Pokémon', () => {
    fixture.componentRef.setInput('slot', makeSlot());
    fixture.detectChanges();
    const slotEl = fixture.nativeElement.querySelector('.active-card__slot');
    expect(slotEl).toBeTruthy();
  });

  it('emite slotClicked al clickear el slot con carta presente', () => {
    fixture.componentRef.setInput('slot', makeSlot());
    fixture.detectChanges();

    let emitted = false;
    component.slotClicked.subscribe(() => (emitted = true));

    const slotEl = fixture.nativeElement.querySelector('.active-card__slot') as HTMLElement;
    slotEl.click();
    expect(emitted).toBeTrue();
  });

  it('no emite slotClicked cuando slot es null', () => {
    fixture.componentRef.setInput('slot', null);
    fixture.detectChanges();

    let emitted = false;
    component.slotClicked.subscribe(() => (emitted = true));

    component['openModal']();
    expect(emitted).toBeFalse();
  });

  it('detiene propagación del click para no activar handlers del padre', () => {
    fixture.componentRef.setInput('slot', makeSlot());
    fixture.detectChanges();

    const parentClicked = jasmine.createSpy('parentClicked');
    fixture.nativeElement.addEventListener('click', parentClicked);

    const slotEl = fixture.nativeElement.querySelector('.active-card__slot') as HTMLElement;
    slotEl.dispatchEvent(new MouseEvent('click', { bubbles: true }));

    expect(parentClicked).not.toHaveBeenCalled();
  });

  it('muestra el badge de modifier sobre la carta activa (#500)', () => {
    fixture.componentRef.setInput(
      'slot',
      makeSlot({
        activeModifiers: [{ type: 'PREVENT_DAMAGE', owner: 'ONE', turnsRemaining: 1 }],
      }),
    );
    fixture.detectChanges();

    const stack = fixture.nativeElement.querySelector(
      '[data-testid="pokemon-slot-modifiers"]',
    ) as HTMLElement | null;
    expect(stack).not.toBeNull();
    expect(stack?.querySelectorAll('gba-modifier-badge').length).toBe(1);
  });

  it('emite slotClicked cuando pokemon-slot emite previewRequested', () => {
    fixture.componentRef.setInput('slot', makeSlot());
    fixture.detectChanges();

    let emitted = false;
    component.slotClicked.subscribe(() => (emitted = true));

    component['openModal']();
    expect(emitted).toBeTrue();
  });
});
