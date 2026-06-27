import { ComponentFixture, TestBed } from '@angular/core/testing';

import { PlayerActionService } from '../../application/player-action.service';
import { GbaToastService } from '../../../../shared/ui-gba/gba-toast/gba-toast.service';
import type { AttackView, CardView, PokemonSlotView } from '../board.models';
import { ActiveCardModal } from './active-card-modal';

function makeAttack(): AttackView {
  return {
    name: 'Placaje',
    baseDamage: 30,
    energyCost: ['COLORLESS'],
    effectText: null,
  };
}

function makeEnergy(id: string): CardView {
  return {
    id,
    name: 'Energía Incolora',
    kind: 'ENERGIA_BASICA',
    elementType: 'COLORLESS',
    hp: null,
    weaknessType: null,
    resistanceType: null,
    retreatCost: null,
    evolvesFrom: null,
    imageUrl: 'energy.png',
    attacks: [],
  };
}

function makeCard(retreatCost: number): CardView {
  return {
    id: 'card-1',
    name: 'Pikachu',
    kind: 'POKEMON_BASICO',
    elementType: 'LIGHTNING',
    hp: 60,
    weaknessType: null,
    resistanceType: null,
    retreatCost,
    evolvesFrom: null,
    imageUrl: 'pikachu.png',
    attacks: [makeAttack()],
  };
}

function makeSlot(retreatCost: number, energies: CardView[]): PokemonSlotView {
  return {
    card: makeCard(retreatCost),
    maxHp: 60,
    currentHp: 60,
    damage: 0,
    attachedEnergies: energies,
    energyCount: energies.length,
    attachedTool: null,
    conditions: [],
    enteredPlayThisTurn: false,
    activeModifiers: [],
  };
}

describe('ActiveCardModal — retreat zone (#454)', () => {
  let fixture: ComponentFixture<ActiveCardModal>;

  beforeEach(async () => {
    await TestBed.configureTestingModule({
      imports: [ActiveCardModal],
      providers: [
        {
          provide: PlayerActionService,
          useValue: { pending: () => false, dispatch: jasmine.createSpy('dispatch') },
        },
        { provide: GbaToastService, useValue: { show: jasmine.createSpy('show') } },
      ],
    }).compileComponents();

    fixture = TestBed.createComponent(ActiveCardModal);
  });

  function setup(retreatCost: number, energies: CardView[]): void {
    fixture.componentRef.setInput('open', true);
    fixture.componentRef.setInput('slot', makeSlot(retreatCost, energies));
    fixture.componentRef.setInput('isPlayerOwned', true);
    fixture.componentRef.setInput('matchActive', true);
    fixture.detectChanges();
  }

  it('rotula el botón de retirada en español ("Retirada")', () => {
    setup(0, []);
    const btn = fixture.nativeElement.querySelector(
      '[data-testid="active-card-retreat-btn"]',
    ) as HTMLElement;
    expect(btn.textContent?.trim()).toBe('Retirada');
  });

  it('muestra un ícono de costo por cada energía de retirada', () => {
    setup(2, [makeEnergy('e1'), makeEnergy('e2')]);
    const icons = fixture.nativeElement.querySelectorAll(
      '[data-testid="active-card-retreat-cost"] gba-energy-icon',
    );
    expect(icons.length).toBe(2);
  });

  it('marca como faltantes los íconos que exceden las energías adjuntas', () => {
    setup(2, [makeEnergy('e1')]);
    const missing = fixture.nativeElement.querySelectorAll(
      '[data-testid="active-card-retreat-cost"] .active-card-modal__cost-icon--missing',
    );
    expect(missing.length).toBe(1);
  });

  it('no muestra íconos cuando la retirada es gratis (retreatCost === 0)', () => {
    setup(0, []);
    const cost = fixture.nativeElement.querySelector(
      '[data-testid="active-card-retreat-cost"]',
    );
    expect(cost).toBeNull();
  });
});

describe('ActiveCardModal — layout de ataques (#454)', () => {
  let fixture: ComponentFixture<ActiveCardModal>;

  beforeEach(async () => {
    await TestBed.configureTestingModule({
      imports: [ActiveCardModal],
      providers: [
        {
          provide: PlayerActionService,
          useValue: { pending: () => false, dispatch: jasmine.createSpy('dispatch') },
        },
        { provide: GbaToastService, useValue: { show: jasmine.createSpy('show') } },
      ],
    }).compileComponents();

    fixture = TestBed.createComponent(ActiveCardModal);
  });

  function setup(isPlayerOwned: boolean): void {
    fixture.componentRef.setInput('open', true);
    fixture.componentRef.setInput('slot', makeSlot(0, []));
    fixture.componentRef.setInput('isPlayerOwned', isPlayerOwned);
    fixture.componentRef.setInput('matchActive', true);
    fixture.detectChanges();
  }

  it('integra el daño dentro del botón de ataque (propio)', () => {
    setup(true);
    const btn = fixture.nativeElement.querySelector(
      '[data-testid="active-card-attack-btn"]',
    ) as HTMLElement;
    const damage = btn.querySelector('.active-card-modal__attack-damage');
    expect(damage?.textContent?.trim()).toBe('30');
  });

  it('no deja el daño como elemento suelto fuera del botón', () => {
    setup(true);
    const li = fixture.nativeElement.querySelector(
      '[data-testid="active-card-attack"]',
    ) as HTMLElement;
    // El daño debe vivir dentro del botón, no como hijo directo del <li>.
    const looseDamage = li.querySelector(
      ':scope > .active-card-modal__attack-damage',
    );
    expect(looseDamage).toBeNull();
  });

  it('muestra nombre y daño en el span de solo lectura para ataques del rival', () => {
    setup(false);
    const readonly = fixture.nativeElement.querySelector(
      '.active-card-modal__attack-readonly',
    ) as HTMLElement;
    expect(readonly).toBeTruthy();
    expect(
      readonly.querySelector('.active-card-modal__attack-name')?.textContent?.trim(),
    ).toBe('Placaje');
    expect(
      readonly.querySelector('.active-card-modal__attack-damage')?.textContent?.trim(),
    ).toBe('30');
  });
});
