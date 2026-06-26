import { signal } from '@angular/core';
import { ComponentFixture, TestBed } from '@angular/core/testing';

import { AttackCommand } from '../../application/commands/attack.command';
import { PlayerActionService } from '../../application/player-action.service';
import { GbaToastService } from '../../../../shared/ui-gba/gba-toast/gba-toast.service';
import type { AttackView, CardView, PokemonSlotView } from '../board.models';
import { ActivePokemonCard } from './active-pokemon-card';

// ---------------------------------------------------------------------------
// Fixtures — Pokémon con ataques de costo conocido para ejercitar la lógica.
// ---------------------------------------------------------------------------

function makeAttack(overrides: Partial<AttackView> = {}): AttackView {
  return {
    name: 'Placaje',
    baseDamage: 10,
    energyCost: ['Colorless'],
    effectText: null,
    ...overrides,
  };
}

function makeEnergy(elementType: string): CardView {
  return {
    id: `energy-${elementType}-${Math.random()}`,
    name: `Energía ${elementType}`,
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

function makeCard(attacks: AttackView[]): CardView {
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
    attacks,
  };
}

function makeSlot(options: {
  attacks?: AttackView[];
  attachedEnergies?: CardView[];
  conditions?: string[];
}): PokemonSlotView {
  return {
    card: makeCard(options.attacks ?? [makeAttack()]),
    maxHp: 60,
    currentHp: 60,
    damage: 0,
    attachedEnergies: options.attachedEnergies ?? [],
    energyCount: options.attachedEnergies?.length ?? 0,
    attachedTool: null,
    conditions: options.conditions ?? [],
    enteredPlayThisTurn: false,
  };
}

describe('ActivePokemonCard', () => {
  let fixture: ComponentFixture<ActivePokemonCard>;
  let component: ActivePokemonCard;
  let pending: ReturnType<typeof signal<boolean>>;
  let dispatch: jasmine.Spy;
  let show: jasmine.Spy;

  beforeEach(async () => {
    pending = signal(false);
    dispatch = jasmine.createSpy('dispatch');
    show = jasmine.createSpy('show');

    await TestBed.configureTestingModule({
      imports: [ActivePokemonCard],
    })
      .overrideComponent(ActivePokemonCard, {
        set: {
          providers: [
            { provide: PlayerActionService, useValue: { pending, dispatch } },
            { provide: GbaToastService, useValue: { show } },
          ],
        },
      })
      .compileComponents();

    fixture = TestBed.createComponent(ActivePokemonCard);
    component = fixture.componentInstance;
    fixture.componentRef.setInput('ariaLabel', 'Tu Pokémon activo');
  });

  function setInputs(inputs: {
    slot?: PokemonSlotView | null;
    isPlayerOwned?: boolean;
    isMyTurn?: boolean;
    matchActive?: boolean;
    retreatedThisTurn?: boolean;
    bench?: (PokemonSlotView | null)[];
  }): void {
    if ('slot' in inputs) fixture.componentRef.setInput('slot', inputs.slot);
    if ('isPlayerOwned' in inputs) {
      fixture.componentRef.setInput('isPlayerOwned', inputs.isPlayerOwned);
    }
    if ('isMyTurn' in inputs) fixture.componentRef.setInput('isMyTurn', inputs.isMyTurn);
    if ('retreatedThisTurn' in inputs) {
      fixture.componentRef.setInput('retreatedThisTurn', inputs.retreatedThisTurn);
    }
    if ('bench' in inputs) fixture.componentRef.setInput('bench', inputs.bench);
    // Por defecto la partida está ACTIVE: la mayoría de los casos prueban juego
    // en curso. Los tests del gate de estado lo pasan explícito en false.
    fixture.componentRef.setInput('matchActive', inputs.matchActive ?? true);
    fixture.detectChanges();
  }

  function expand(): void {
    const slot = fixture.nativeElement.querySelector('.active-card__slot') as HTMLElement;
    slot.click();
    fixture.detectChanges();
  }

  function attackRows(): HTMLElement[] {
    return Array.from(
      fixture.nativeElement.querySelectorAll('[data-testid="active-card-attack"]'),
    );
  }

  function attackButtons(): HTMLElement[] {
    return Array.from(
      fixture.nativeElement.querySelectorAll('[data-testid="active-card-attack-btn"]'),
    );
  }

  // El click real que emite `pressed` vive en el <button> nativo interno de
  // <gba-button>, no en el host. Clickeamos ese para ejercitar el output.
  function clickAttack(index: number): void {
    const nativeButton = attackButtons()[index].querySelector('button') as HTMLButtonElement;
    nativeButton.click();
    fixture.detectChanges();
  }

  it('crea el componente', () => {
    setInputs({ slot: makeSlot({}) });
    expect(component).toBeTruthy();
  });

  // --- render de N ataques ---------------------------------------------------

  it('no renderiza ataques con 0 ataques al expandir', () => {
    setInputs({ slot: makeSlot({ attacks: [] }) });
    expand();
    expect(attackRows().length).toBe(0);
  });

  it('renderiza 1 ataque al expandir', () => {
    setInputs({ slot: makeSlot({ attacks: [makeAttack({ name: 'Rayo' })] }) });
    expand();
    expect(attackRows().length).toBe(1);
  });

  it('renderiza 2 ataques al expandir', () => {
    setInputs({
      slot: makeSlot({
        attacks: [makeAttack({ name: 'Rayo' }), makeAttack({ name: 'Trueno' })],
      }),
    });
    expand();
    expect(attackRows().length).toBe(2);
  });

  it('no renderiza ataques antes de expandir', () => {
    setInputs({ slot: makeSlot({ attacks: [makeAttack()] }) });
    expect(attackRows().length).toBe(0);
  });

  // --- toggle expand/collapse ------------------------------------------------

  it('togglea expandir y colapsar', () => {
    setInputs({ slot: makeSlot({ attacks: [makeAttack()] }) });
    expect(component['attacksExpanded']()).toBeFalse();

    expand();
    expect(component['attacksExpanded']()).toBeTrue();
    expect(attackRows().length).toBe(1);

    expand();
    expect(component['attacksExpanded']()).toBeFalse();
    expect(attackRows().length).toBe(0);
  });

  // --- gate por estado de la partida (no atacar fuera de ACTIVE) --------------

  it('no ofrece ataques cuando la partida no está activa (SETUP/WAITING)', () => {
    setInputs({
      slot: makeSlot({
        attacks: [makeAttack({ energyCost: ['Lightning'] })],
        attachedEnergies: [makeEnergy('lightning')],
      }),
      isPlayerOwned: true,
      isMyTurn: true,
      matchActive: false,
    });
    expand();
    expect(attackRows().length).toBe(0);
    expect(attackButtons().length).toBe(0);
  });

  // --- habilitación por turno ------------------------------------------------

  it('habilita el ataque cuando es mi turno y alcanza la energía', () => {
    setInputs({
      slot: makeSlot({
        attacks: [makeAttack({ energyCost: ['Lightning'] })],
        attachedEnergies: [makeEnergy('lightning')],
      }),
      isPlayerOwned: true,
      isMyTurn: true,
    });
    expand();
    const btn = attackButtons()[0];
    expect(btn.getAttribute('aria-disabled')).toBe('false');
  });

  it('deshabilita el ataque cuando no es mi turno', () => {
    setInputs({
      slot: makeSlot({
        attacks: [makeAttack({ energyCost: ['Lightning'] })],
        attachedEnergies: [makeEnergy('lightning')],
      }),
      isPlayerOwned: true,
      isMyTurn: false,
    });
    expand();
    const btn = attackButtons()[0];
    expect(btn.getAttribute('aria-disabled')).toBe('true');
  });

  // --- habilitación por energía ----------------------------------------------

  it('habilita cuando la energía alcanza (canPay true)', () => {
    setInputs({
      slot: makeSlot({
        attacks: [makeAttack({ energyCost: ['Lightning', 'Colorless'] })],
        attachedEnergies: [makeEnergy('lightning'), makeEnergy('water')],
      }),
      isPlayerOwned: true,
      isMyTurn: true,
    });
    expand();
    expect(attackButtons()[0].getAttribute('aria-disabled')).toBe('false');
  });

  it('deshabilita cuando falta energía (canPay false)', () => {
    setInputs({
      slot: makeSlot({
        attacks: [makeAttack({ energyCost: ['Lightning', 'Lightning'] })],
        attachedEnergies: [makeEnergy('lightning')],
      }),
      isPlayerOwned: true,
      isMyTurn: true,
    });
    expand();
    expect(attackButtons()[0].getAttribute('aria-disabled')).toBe('true');
  });

  it('marca el ícono faltante con la clase --missing', () => {
    setInputs({
      slot: makeSlot({
        attacks: [makeAttack({ energyCost: ['Lightning', 'Lightning'] })],
        attachedEnergies: [makeEnergy('lightning')],
      }),
      isPlayerOwned: true,
      isMyTurn: true,
    });
    expand();
    const missing = fixture.nativeElement.querySelectorAll(
      '.active-card__cost-icon--missing',
    );
    expect(missing.length).toBe(1);
  });

  // --- habilitación por status -----------------------------------------------

  it('ASLEEP bloquea el ataque', () => {
    setInputs({
      slot: makeSlot({
        attacks: [makeAttack({ energyCost: ['Colorless'] })],
        attachedEnergies: [makeEnergy('lightning')],
        conditions: ['ASLEEP'],
      }),
      isPlayerOwned: true,
      isMyTurn: true,
    });
    expand();
    expect(attackButtons()[0].getAttribute('aria-disabled')).toBe('true');
  });

  it('PARALYZED bloquea el ataque', () => {
    setInputs({
      slot: makeSlot({
        attacks: [makeAttack({ energyCost: ['Colorless'] })],
        attachedEnergies: [makeEnergy('lightning')],
        conditions: ['PARALYZED'],
      }),
      isPlayerOwned: true,
      isMyTurn: true,
    });
    expand();
    expect(attackButtons()[0].getAttribute('aria-disabled')).toBe('true');
  });

  it('CONFUSED no bloquea el ataque', () => {
    setInputs({
      slot: makeSlot({
        attacks: [makeAttack({ energyCost: ['Colorless'] })],
        attachedEnergies: [makeEnergy('lightning')],
        conditions: ['CONFUSED'],
      }),
      isPlayerOwned: true,
      isMyTurn: true,
    });
    expand();
    expect(attackButtons()[0].getAttribute('aria-disabled')).toBe('false');
  });

  // --- click habilitado → dispatch ------------------------------------------

  it('despacha un AttackCommand con el nombre correcto al clickear habilitado', () => {
    setInputs({
      slot: makeSlot({
        attacks: [makeAttack({ name: 'Impactrueno', energyCost: ['Lightning'] })],
        attachedEnergies: [makeEnergy('lightning')],
      }),
      isPlayerOwned: true,
      isMyTurn: true,
    });
    expand();
    clickAttack(0);

    expect(dispatch).toHaveBeenCalledTimes(1);
    const command = dispatch.calls.mostRecent().args[0] as AttackCommand;
    expect(command).toEqual(jasmine.any(AttackCommand));
    expect(command.action).toEqual({
      type: 'ATTACK',
      attackName: 'Impactrueno',
      selectedTargets: [],
    });
    expect(show).not.toHaveBeenCalled();
  });

  it('no despacha cuando pending() es true (muestra el toast del motivo)', () => {
    pending.set(true);
    setInputs({
      slot: makeSlot({
        attacks: [makeAttack({ energyCost: ['Lightning'] })],
        attachedEnergies: [makeEnergy('lightning')],
      }),
      isPlayerOwned: true,
      isMyTurn: true,
    });
    expand();
    clickAttack(0);

    expect(dispatch).not.toHaveBeenCalled();
    expect(show).toHaveBeenCalledWith('Esperá a que se resuelva el ataque anterior', 'warning');
  });

  // --- click deshabilitado → toast ------------------------------------------

  it('muestra toast con el motivo y no despacha al clickear deshabilitado (no es tu turno)', () => {
    setInputs({
      slot: makeSlot({
        attacks: [makeAttack({ energyCost: ['Lightning'] })],
        attachedEnergies: [makeEnergy('lightning')],
      }),
      isPlayerOwned: true,
      isMyTurn: false,
    });
    expand();
    clickAttack(0);

    expect(dispatch).not.toHaveBeenCalled();
    expect(show).toHaveBeenCalledWith('No es tu turno', 'warning');
  });

  it('muestra toast por status dormido al clickear deshabilitado', () => {
    setInputs({
      slot: makeSlot({
        attacks: [makeAttack({ energyCost: ['Lightning'] })],
        attachedEnergies: [makeEnergy('lightning')],
        conditions: ['ASLEEP'],
      }),
      isPlayerOwned: true,
      isMyTurn: true,
    });
    expand();
    clickAttack(0);

    expect(dispatch).not.toHaveBeenCalled();
    expect(show).toHaveBeenCalledWith('Tu Pokémon está dormido', 'warning');
  });

  it('muestra toast por energías faltantes al clickear deshabilitado', () => {
    setInputs({
      slot: makeSlot({
        attacks: [makeAttack({ energyCost: ['Lightning', 'Lightning'] })],
        attachedEnergies: [makeEnergy('lightning')],
      }),
      isPlayerOwned: true,
      isMyTurn: true,
    });
    expand();
    clickAttack(0);

    expect(dispatch).not.toHaveBeenCalled();
    expect(show).toHaveBeenCalledWith('Te faltan energías para este ataque', 'warning');
  });

  // --- retirada — lógica (RF-01b) --------------------------------------------

  it('canRetreat() es false cuando ya retiró este turno', () => {
    setInputs({
      slot: makeSlot({ attachedEnergies: [makeEnergy('colorless')] }),
      isPlayerOwned: true,
      isMyTurn: true,
      retreatedThisTurn: true,
      bench: [makeSlot({})],
    });
    expect(component['canRetreat']()).toBeFalse();
  });

  it('canRetreat() es false sin Pokémon en banca', () => {
    setInputs({
      slot: makeSlot({ attachedEnergies: [makeEnergy('colorless')] }),
      isPlayerOwned: true,
      isMyTurn: true,
      retreatedThisTurn: false,
      bench: [null, null],
    });
    expect(component['canRetreat']()).toBeFalse();
  });

  it('canRetreat() es false sin energías suficientes para el costo', () => {
    setInputs({
      slot: makeSlot({ attachedEnergies: [] }),
      isPlayerOwned: true,
      isMyTurn: true,
      retreatedThisTurn: false,
      bench: [makeSlot({})],
    });
    expect(component['canRetreat']()).toBeFalse();
  });

  it('canRetreat() es true cuando se cumplen todas las condiciones', () => {
    setInputs({
      slot: makeSlot({ attachedEnergies: [makeEnergy('colorless')] }),
      isPlayerOwned: true,
      isMyTurn: true,
      retreatedThisTurn: false,
      bench: [makeSlot({})],
    });
    expect(component['canRetreat']()).toBeTrue();
  });

  it('toggleEnergySelection agrega una energía al set si no supera el costo', () => {
    setInputs({ slot: makeSlot({ attachedEnergies: [makeEnergy('colorless')] }) });
    component['toggleEnergySelection']('energy-colorless-1');
    expect(component['selectedEnergyIds']().has('energy-colorless-1')).toBeTrue();
  });

  it('toggleEnergySelection elimina la energía si ya estaba seleccionada', () => {
    setInputs({ slot: makeSlot({ attachedEnergies: [makeEnergy('colorless')] }) });
    component['toggleEnergySelection']('energy-colorless-1');
    component['toggleEnergySelection']('energy-colorless-1');
    expect(component['selectedEnergyIds']().has('energy-colorless-1')).toBeFalse();
  });

  it('onRetreat() con costo 0 emite retreatBenchSelectRequested sin energías', () => {
    const emitted: string[][] = [];
    fixture.componentInstance.retreatBenchSelectRequested.subscribe((ids) => emitted.push(ids));
    const zeroSlot: PokemonSlotView = {
      ...makeSlot({}),
      card: { ...makeSlot({}).card, retreatCost: 0 },
    };
    setInputs({
      slot: zeroSlot,
      isPlayerOwned: true,
      isMyTurn: true,
      retreatedThisTurn: false,
      bench: [makeSlot({})],
    });
    component['onRetreat']();
    expect(emitted).toEqual([[]]);
    expect(component['retreatMode']()).toBe('idle');
  });

  it('onRetreat() con costo > 0 entra en modo selectEnergies', () => {
    setInputs({
      slot: makeSlot({ attachedEnergies: [makeEnergy('colorless')] }),
      isPlayerOwned: true,
      isMyTurn: true,
      retreatedThisTurn: false,
      bench: [makeSlot({})],
    });
    component['onRetreat']();
    expect(component['retreatMode']()).toBe('selectEnergies');
  });

  it('onCancelRetreat() vuelve a idle y limpia la selección', () => {
    setInputs({ slot: makeSlot({ attachedEnergies: [makeEnergy('colorless')] }) });
    component['toggleEnergySelection']('energy-colorless-1');
    component['retreatMode'].set('selectEnergies');
    component['onCancelRetreat']();
    expect(component['retreatMode']()).toBe('idle');
    expect(component['selectedEnergyIds']().size).toBe(0);
  });

  it('disabledRetreatReason() devuelve mensaje cuando ya retiró este turno', () => {
    setInputs({ retreatedThisTurn: true, isMyTurn: true, bench: [makeSlot({})] });
    expect(component['disabledRetreatReason']()).toBe('Ya retiraste tu Pokémon este turno');
  });

  // --- read-only (rival) -----------------------------------------------------

  it('no renderiza ningún botón cuando isPlayerOwned=false', () => {
    setInputs({
      slot: makeSlot({
        attacks: [makeAttack({ name: 'Rayo' }), makeAttack({ name: 'Trueno' })],
      }),
      isPlayerOwned: false,
      isMyTurn: false,
    });
    expand();
    expect(attackRows().length).toBe(2);
    expect(attackButtons().length).toBe(0);
  });
});
