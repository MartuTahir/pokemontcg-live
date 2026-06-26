import {
  ChangeDetectionStrategy,
  Component,
  computed,
  inject,
  input,
  output,
  signal,
} from '@angular/core';

import { AttackCommand } from '../../application/commands/attack.command';
import { PlayerActionService } from '../../application/player-action.service';
import { matchAttackCost } from '../../utils/attack-cost-matcher';
import { type ElementType, normalizeElementType } from '../../../../shared/models/card.model';
import { GbaBox } from '../../../../shared/ui-gba/gba-box/gba-box';
import { GbaButton } from '../../../../shared/ui-gba/gba-button/gba-button';
import { GbaEnergyIcon } from '../../../../shared/ui-gba/gba-energy-icon/gba-energy-icon';
import { GbaToastService } from '../../../../shared/ui-gba/gba-toast/gba-toast.service';
import type { AttackView, PokemonSlotView } from '../board.models';
import { PokemonSlot } from '../pokemon-slot/pokemon-slot';

/** Ícono de costo de un ataque, marcado en rojo si la energía no está cubierta. */
interface CostIcon {
  readonly type: ElementType;
  readonly missing: boolean;
}

/** Fila renderizable de un ataque: ya trae el costo evaluado contra las energías. */
interface AttackRow {
  readonly attack: AttackView;
  readonly costIcons: readonly CostIcon[];
  readonly canPay: boolean;
}

/** Conditions que impiden atacar (resueltas en el FE para feedback inmediato). */
const ASLEEP_CONDITIONS = new Set(['ASLEEP', 'DORMIDO']);
const PARALYZED_CONDITIONS = new Set(['PARALYZED', 'PARALIZADO']);

/**
 * Issue #354 (PR B) — Carta del Pokémon activo con su lista de ataques.
 *
 * Envuelve `<app-pokemon-slot>` y agrega un popover tap-to-expand con los
 * ataques de la carta. En el activo propio (`isPlayerOwned`) cada ataque trae
 * un botón para lanzarlo; en el activo del rival la lista es read-only (sin
 * botones en el DOM).
 *
 * El FE NUNCA es fuente de verdad de las reglas: `matchAttackCost` y las
 * conditions solo controlan el feedback (habilitado/deshabilitado + toast). El
 * backend revalida cada `AttackCommand`. Por eso el botón se deja siempre
 * clickeable (deshabilitado solo visualmente) — así un click "deshabilitado"
 * puede explicar el motivo con un toast en lugar de tragarse el evento.
 */
@Component({
  selector: 'app-active-pokemon-card',
  imports: [PokemonSlot, GbaEnergyIcon, GbaButton, GbaBox],
  templateUrl: './active-pokemon-card.html',
  styleUrl: './active-pokemon-card.scss',
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class ActivePokemonCard {
  private readonly actions = inject(PlayerActionService);
  private readonly toasts = inject(GbaToastService);

  readonly slot = input<PokemonSlotView | null>(null);
  /** `true`: botones de ataque interactivos. `false`: lista read-only (sin botones). */
  readonly isPlayerOwned = input(false);
  readonly isMyTurn = input(false);
  /**
   * `true` solo cuando la partida está en juego (estado ACTIVE). Fuera de eso
   * (WAITING/SETUP/FINISHED) NO se ofrecen ataques: el BE los rechazaría con
   * "La partida no está en curso", y durante el SETUP el tap del activo es para
   * colocar cartas, no para atacar.
   */
  readonly matchActive = input(false);
  /** Whether the authenticated player has already retreated this turn (RF-01b). */
  readonly retreatedThisTurn = input(false);
  /** Own bench — needed to verify at least one bench slot is available. */
  readonly bench = input<(PokemonSlotView | null)[]>([]);
  /** Se reenvía tal cual al `<app-pokemon-slot>` interno. */
  readonly ariaLabel = input.required<string>();

  /** Emits the IDs of the energies the player chose to discard; MatchBoard then activates bench selection. */
  readonly retreatBenchSelectRequested = output<string[]>();

  protected readonly attacksExpanded = signal(false);
  protected readonly retreatMode = signal<'idle' | 'selectEnergies'>('idle');
  protected readonly selectedEnergyIds = signal<Set<string>>(new Set());

  protected readonly attacks = computed<readonly AttackView[]>(
    () => this.slot()?.card.attacks ?? [],
  );
  protected readonly hasAttacks = computed(() => this.attacks().length > 0);
  protected readonly hasBench = computed(() => this.bench().some((s) => s !== null));
  protected readonly energiesReady = computed(
    () => this.selectedEnergyIds().size === (this.slot()?.card.retreatCost ?? 0),
  );

  /** Tipos de las energías unidas (en mayúsculas) para evaluar costos. */
  protected readonly attachedTypes = computed<readonly string[]>(() =>
    (this.slot()?.attachedEnergies ?? []).map((energy) => energy.elementType),
  );

  /** Primer condition que bloquea el ataque, o `null` si ninguno lo hace. */
  protected readonly blockingCondition = computed<string | null>(() => {
    const conditions = this.slot()?.conditions ?? [];
    for (const condition of conditions) {
      const key = condition.trim().toUpperCase();
      if (ASLEEP_CONDITIONS.has(key) || PARALYZED_CONDITIONS.has(key)) {
        return condition;
      }
    }
    return null;
  });

  protected readonly rows = computed<readonly AttackRow[]>(() => {
    const attached = this.attachedTypes();
    return this.attacks().map((attack) => {
      const { canPay, missing } = matchAttackCost(attached, attack.energyCost);
      // Contador de faltantes por tipo: marcamos los primeros N íconos de cada
      // tipo como missing y decrementamos a medida que los consumimos.
      const missingByType = new Map<ElementType, number>();
      for (const type of missing) {
        missingByType.set(type, (missingByType.get(type) ?? 0) + 1);
      }
      const costIcons: CostIcon[] = attack.energyCost.map((raw) => {
        const type = normalizeElementType(raw);
        const remaining = missingByType.get(type) ?? 0;
        if (remaining > 0) {
          missingByType.set(type, remaining - 1);
          return { type, missing: true };
        }
        return { type, missing: false };
      });
      return { attack, costIcons, canPay };
    });
  });

  /** Un ataque es jugable si es mío, es mi turno, no estoy bloqueado, alcanza la energía y no hay otra acción en vuelo. */
  protected canPlay(row: AttackRow): boolean {
    return (
      this.matchActive() &&
      this.isPlayerOwned() &&
      this.isMyTurn() &&
      !this.blockingCondition() &&
      row.canPay &&
      !this.actions.pending()
    );
  }

  /** Motivo (en orden de prioridad) por el que un ataque no se puede jugar, o `null` si se puede. */
  protected disabledReason(row: AttackRow): string | null {
    if (!this.isMyTurn()) return 'No es tu turno';

    const blocking = this.blockingCondition();
    if (blocking) return `Tu Pokémon está ${this.conditionLabel(blocking)}`;

    if (!row.canPay) return 'Te faltan energías para este ataque';

    if (this.actions.pending()) return 'Esperá a que se resuelva el ataque anterior';

    return null;
  }

  // NO frenamos la propagación: el slot del tablero ya escucha el tap para
  // colocar/jugar cartas (`onSlotTapped`). Si lo cortáramos, romperíamos esa
  // mecánica. Solo togglear la lista de ataques; el evento sigue su curso.
  protected toggleExpand(): void {
    this.attacksExpanded.update((expanded) => !expanded);
  }

  /** Whether the Retreat button can be pressed right now. */
  protected canRetreat(): boolean {
    return (
      this.matchActive() &&
      this.isPlayerOwned() &&
      this.isMyTurn() &&
      !this.actions.pending() &&
      !this.retreatedThisTurn() &&
      this.hasBench() &&
      (this.slot()?.attachedEnergies.length ?? 0) >= (this.slot()?.card.retreatCost ?? 0)
    );
  }

  /** Human-readable reason the Retreat button is disabled, or null if enabled. */
  protected disabledRetreatReason(): string | null {
    if (!this.isMyTurn()) return 'No es tu turno';
    if (this.retreatedThisTurn()) return 'Ya retiraste tu Pokémon este turno';
    if (!this.hasBench()) return 'No tenés Pokémon en la banca';
    if (
      (this.slot()?.attachedEnergies.length ?? 0) < (this.slot()?.card.retreatCost ?? 0)
    ) {
      return 'No tenés suficientes energías para retirar';
    }
    if (this.actions.pending()) return 'Esperá a que se resuelva la acción anterior';
    return null;
  }

  protected toggleEnergySelection(energyId: string, event?: Event): void {
    event?.stopPropagation();
    const set = new Set(this.selectedEnergyIds());
    if (set.has(energyId)) {
      set.delete(energyId);
    } else if (set.size < (this.slot()?.card.retreatCost ?? 0)) {
      set.add(energyId);
    }
    this.selectedEnergyIds.set(set);
  }

  protected onRetreat(event?: Event): void {
    event?.stopPropagation();
    if (!this.isPlayerOwned()) return;

    const reason = this.disabledRetreatReason();
    if (reason) {
      this.toasts.show(reason, 'warning');
      return;
    }

    if ((this.slot()?.card.retreatCost ?? 0) === 0) {
      this.retreatBenchSelectRequested.emit([]);
      return;
    }

    this.retreatMode.set('selectEnergies');
  }

  protected onConfirmEnergies(event?: Event): void {
    event?.stopPropagation();
    this.retreatBenchSelectRequested.emit([...this.selectedEnergyIds()]);
    this.selectedEnergyIds.set(new Set());
    this.retreatMode.set('idle');
  }

  protected onCancelRetreat(event?: Event): void {
    event?.stopPropagation();
    this.selectedEnergyIds.set(new Set());
    this.retreatMode.set('idle');
  }

  protected onAttack(row: AttackRow, event?: Event): void {
    // `gba-button` emite `pressed` como `void`, así que `event` puede no venir.
    // El stopPropagation real para no togglear el popover se hace en el (click)
    // del elemento en el template; acá solo lo cubrimos si llega un evento.
    event?.stopPropagation();
    if (!this.isPlayerOwned()) return;

    const reason = this.disabledReason(row);
    if (reason) {
      this.toasts.show(reason, 'warning');
      return;
    }

    this.actions.dispatch(new AttackCommand(row.attack.name, []));
  }

  protected energyType(raw: string): ElementType {
    return normalizeElementType(raw);
  }

  private conditionLabel(condition: string): string {
    const key = condition.trim().toUpperCase();
    if (ASLEEP_CONDITIONS.has(key)) return 'dormido';
    if (PARALYZED_CONDITIONS.has(key)) return 'paralizado';
    return condition;
  }
}
