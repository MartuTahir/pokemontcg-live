import { ComponentFixture, fakeAsync, TestBed, tick } from '@angular/core/testing';

import type { PokemonSlotView } from '../board.models';
import { PokemonSlot } from './pokemon-slot';

function slotView(overrides: Partial<PokemonSlotView> = {}): PokemonSlotView {
  return {
    card: {
      id: 'p-charmander',
      name: 'Charmander',
      kind: 'POKEMON_BASICO',
      elementType: 'fire',
      hp: 70,
      weaknessType: null,
      resistanceType: null,
      retreatCost: 1,
      evolvesFrom: null,
      imageUrl: 'https://images.pokemontcg.io/xy1/10_hires.png',
      attacks: [],
    },
    maxHp: 70,
    currentHp: 70,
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

function energyCard(id: string, elementType: string) {
  return {
    id,
    name: 'Energía',
    kind: 'ENERGIA_BASICA',
    elementType,
    hp: null,
    weaknessType: null,
    resistanceType: null,
    retreatCost: null,
    evolvesFrom: null,
    imageUrl: '',
    attacks: [],
  };
}

describe('PokemonSlot (MB-04b)', () => {
  let fixture: ComponentFixture<PokemonSlot>;

  function el(testId: string): HTMLElement | null {
    return fixture.nativeElement.querySelector(`[data-testid="${testId}"]`);
  }

  function create(slot: PokemonSlotView | null, ariaLabel = 'Slot'): void {
    TestBed.configureTestingModule({ imports: [PokemonSlot] });
    fixture = TestBed.createComponent(PokemonSlot);
    fixture.componentRef.setInput('slot', slot);
    fixture.componentRef.setInput('ariaLabel', ariaLabel);
    fixture.detectChanges();
  }

  it('muestra gba-slot-empty cuando slot es null', () => {
    create(null, 'Banca libre');
    expect(fixture.nativeElement.querySelector('gba-slot-empty')).not.toBeNull();
    expect(el('pokemon-slot-occupied')).toBeNull();
  });

  it('muestra el contenedor ocupado cuando hay un Pokémon', () => {
    create(slotView());
    expect(el('pokemon-slot-occupied')).not.toBeNull();
    expect(fixture.nativeElement.querySelector('gba-slot-empty')).toBeNull();
  });

  it('muestra la imagen cuando imageUrl está disponible', () => {
    create(slotView());
    const img = el('pokemon-slot-image') as HTMLImageElement | null;
    expect(img).not.toBeNull();
    expect(img?.getAttribute('src')).toBe('https://images.pokemontcg.io/xy1/10_hires.png');
    expect(img?.getAttribute('alt')).toBe('Charmander');
  });

  it('cae al fallback cuando imageUrl está vacío', () => {
    create(slotView({ card: { ...slotView().card, imageUrl: '' } }));
    expect(el('pokemon-slot-image')).toBeNull();
    expect(el('pokemon-slot-fallback')).not.toBeNull();
    expect(el('pokemon-slot-name')?.textContent?.trim()).toBe('Charmander');
  });

  it('cae al fallback cuando la imagen dispara error', () => {
    create(slotView());
    const img = el('pokemon-slot-image') as HTMLImageElement;
    img.dispatchEvent(new Event('error'));
    fixture.detectChanges();
    expect(el('pokemon-slot-image')).toBeNull();
    expect(el('pokemon-slot-fallback')).not.toBeNull();
  });

  it('no muestra la sección de energías si el Pokémon no tiene adheridas', () => {
    create(slotView({ attachedEnergies: [] }));
    expect(el('pokemon-slot-energies')).toBeNull();
  });

  it('muestra N íconos de energía cuando hay energías adheridas', () => {
    create(
      slotView({
        attachedEnergies: [energyCard('e1', 'fire'), energyCard('e2', 'colorless')],
        energyCount: 2,
      }),
    );
    const energies = el('pokemon-slot-energies');
    expect(energies).not.toBeNull();
    expect(energies?.querySelectorAll('gba-energy-icon').length).toBe(2);
  });

  it('propaga el ariaLabel al contenedor ocupado', () => {
    create(slotView(), 'Tu Pokémon activo');
    expect(el('pokemon-slot-occupied')?.getAttribute('aria-label')).toBe('Tu Pokémon activo');
  });

  it('propaga el ariaLabel al gba-slot-empty cuando está vacío', () => {
    create(null, 'Banca libre');
    const empty = fixture.nativeElement.querySelector('gba-slot-empty');
    expect(empty?.getAttribute('arialabel') ?? empty?.getAttribute('aria-label')).toBeTruthy();
  });

  describe('modifiers turn-spanning (#500)', () => {
    it('no muestra la sección de modifiers cuando activeModifiers está vacío', () => {
      create(slotView({ activeModifiers: [] }));
      expect(el('pokemon-slot-modifiers')).toBeNull();
    });

    it('muestra un badge cuando hay un modifier activo', () => {
      create(
        slotView({
          activeModifiers: [{ type: 'PREVENT_DAMAGE', owner: 'ONE', turnsRemaining: 1 }],
        }),
      );
      const stack = el('pokemon-slot-modifiers');
      expect(stack).not.toBeNull();
      expect(stack?.querySelectorAll('gba-modifier-badge').length).toBe(1);
    });

    it('apila un badge por cada modifier activo', () => {
      create(
        slotView({
          activeModifiers: [
            { type: 'DISABLE_RETREAT', owner: 'TWO', turnsRemaining: 1 },
            { type: 'DAMAGE_REDUCTION', owner: 'TWO', turnsRemaining: 2, amount: 20 },
          ],
        }),
      );
      expect(el('pokemon-slot-modifiers')?.querySelectorAll('gba-modifier-badge').length).toBe(2);
    });

    it('oculta los badges cuando el Pokémon deja de tener modifiers', () => {
      create(
        slotView({
          activeModifiers: [{ type: 'PREVENT_DAMAGE', owner: 'ONE', turnsRemaining: 1 }],
        }),
      );
      expect(el('pokemon-slot-modifiers')).not.toBeNull();

      fixture.componentRef.setInput('slot', slotView({ activeModifiers: [] }));
      fixture.detectChanges();
      expect(el('pokemon-slot-modifiers')).toBeNull();
    });
  });

  describe('efecto de daño', () => {
    function setSlot(slot: PokemonSlotView): void {
      fixture.componentRef.setInput('slot', slot);
      fixture.detectChanges();
    }

    it('muestra el sprite de impacto cuando el daño aumenta', () => {
      create(slotView({ damage: 0 }));
      expect(el('pokemon-slot-damage-fx')).toBeNull();

      setSlot(slotView({ damage: 20, currentHp: 50 }));

      const fx = el('pokemon-slot-damage-fx') as HTMLImageElement | null;
      expect(fx).not.toBeNull();
      expect(fx?.getAttribute('src')).toContain('kuzu420-anime-16926_512.gif');
    });

    it('oculta el sprite tras una sola pasada del GIF', fakeAsync(() => {
      create(slotView({ damage: 0 }));
      setSlot(slotView({ damage: 20, currentHp: 50 }));
      expect(el('pokemon-slot-damage-fx')).not.toBeNull();

      tick(600);
      fixture.detectChanges();
      expect(el('pokemon-slot-damage-fx')).toBeNull();
    }));

    it('no anima en el render inicial aunque la carta ya tenga daño', () => {
      create(slotView({ damage: 30, currentHp: 40 }));
      expect(el('pokemon-slot-damage-fx')).toBeNull();
    });

    it('no anima si el daño no cambia', () => {
      create(slotView({ damage: 10, currentHp: 60 }));
      setSlot(slotView({ damage: 10, currentHp: 60 }));
      expect(el('pokemon-slot-damage-fx')).toBeNull();
    });

    it('muestra el número con el daño del golpe (delta)', () => {
      create(slotView({ damage: 0 }));
      setSlot(slotView({ damage: 10, currentHp: 60 }));

      const number = el('pokemon-slot-damage-number');
      expect(number).not.toBeNull();
      expect(number?.textContent?.trim()).toBe('-10');
    });

    it('usa el delta, no el daño acumulado, para el número', () => {
      create(slotView({ damage: 20, currentHp: 50 })); // ceba sin animar
      setSlot(slotView({ damage: 50, currentHp: 20 }));

      expect(el('pokemon-slot-damage-number')?.textContent?.trim()).toBe('-30');
    });

    it('oculta el número de daño cuando termina la animación', fakeAsync(() => {
      create(slotView({ damage: 0 }));
      setSlot(slotView({ damage: 10, currentHp: 60 }));
      expect(el('pokemon-slot-damage-number')).not.toBeNull();

      tick(1100);
      fixture.detectChanges();
      expect(el('pokemon-slot-damage-number')).toBeNull();
    }));
  });
});
