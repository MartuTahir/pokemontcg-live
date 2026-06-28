import {
  ChangeDetectionStrategy,
  Component,
  computed,
  effect,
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
import { GbaModal } from '../../../../shared/ui-gba/gba-modal/gba-modal';
import { GbaToastService } from '../../../../shared/ui-gba/gba-toast/gba-toast.service';
import type { AttackView, PokemonSlotView } from '../board.models';

interface CostIcon {
  readonly type: ElementType;
  readonly missing: boolean;
}

interface AttackRow {
  readonly attack: AttackView;
  readonly costIcons: readonly CostIcon[];
  readonly canPay: boolean;
}

const ASLEEP_CONDITIONS = new Set(['ASLEEP', 'DORMIDO']);
const PARALYZED_CONDITIONS = new Set(['PARALYZED', 'PARALIZADO']);

/**
 * Modal unificado de la carta activa: arte de la carta + lista de ataques.
 * Se monta al nivel raíz del MatchBoard (fuera del `overflow:hidden` del board
 * section) para que el overlay `position:fixed` de gba-modal no sea recortado
 * por el contexto de apilamiento del tablero.
 */
@Component({
  selector: 'app-active-card-modal',
  imports: [GbaModal, GbaEnergyIcon, GbaButton, GbaBox],
  templateUrl: './active-card-modal.html',
  styleUrl: './active-card-modal.scss',
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class ActiveCardModal {
  private readonly actions = inject(PlayerActionService);
  private readonly toasts = inject(GbaToastService);

  readonly open = input.required<boolean>();
  readonly slot = input<PokemonSlotView | null>(null);
  readonly isPlayerOwned = input(false);
  readonly isMyTurn = input(false);
  readonly matchActive = input(false);
  readonly retreatedThisTurn = input(false);
  readonly bench = input<(PokemonSlotView | null)[]>([]);

  readonly closed = output<void>();
  readonly retreatBenchSelectRequested = output<string[]>();
  /** Emitido cuando el ataque requiere elegir banca rival antes de ejecutarse. */
  readonly benchTargetAttackRequested = output<AttackView>();

  private readonly imageFailed = signal(false);

  constructor() {
    effect(() => {
      if (this.open()) this.imageFailed.set(false);
    });
  }

  protected readonly label = computed(() => {
    const s = this.slot();
    if (!s) return 'Pokémon';
    return s.card.hp !== null ? `${s.card.name} — PS ${s.card.hp}` : s.card.name;
  });

  protected readonly showImage = computed<boolean>(() => {
    const s = this.slot();
    return !!(s?.card.imageUrlEs ?? s?.card.imageUrl) && !this.imageFailed();
  });

  protected readonly cardElementType = computed<ElementType | null>(() => {
    const s = this.slot();
    return s ? normalizeElementType(s.card.elementType) : null;
  });

  protected readonly attacks = computed<readonly AttackView[]>(
    () => this.slot()?.card.attacks ?? [],
  );
  protected readonly hasAttacks = computed(() => this.attacks().length > 0);
  protected readonly hasBench = computed(() => this.bench().some((s) => s !== null));

  protected readonly attachedTypes = computed<readonly string[]>(() =>
    (this.slot()?.attachedEnergies ?? []).map((energy) => energy.elementType),
  );

  protected readonly blockingCondition = computed<string | null>(() => {
    const conditions = this.slot()?.conditions ?? [];
    for (const condition of conditions) {
      const key = condition.trim().toUpperCase();
      if (ASLEEP_CONDITIONS.has(key) || PARALYZED_CONDITIONS.has(key)) return condition;
    }
    return null;
  });

  protected readonly rows = computed<readonly AttackRow[]>(() => {
    const attached = this.attachedTypes();
    return this.attacks().map((attack) => {
      const { canPay, missing } = matchAttackCost(attached, attack.energyCost);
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

  /**
   * Íconos del costo de retirada: N energías incoloras (una por `retreatCost`).
   * Las que exceden las energías adjuntas se marcan `missing` (mismo criterio
   * visual que `rows()`). Si `retreatCost === 0`, retirada gratis → sin íconos.
   */
  protected readonly retreatCostIcons = computed<readonly CostIcon[]>(() => {
    const cost = this.slot()?.card.retreatCost ?? 0;
    const available = this.slot()?.attachedEnergies.length ?? 0;
    return Array.from({ length: cost }, (_, i) => ({
      type: 'COLORLESS' as ElementType,
      missing: i >= available,
    }));
  });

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

  private disabledReason(row: AttackRow): string | null {
    if (!this.isMyTurn()) return 'No es tu turno';
    const blocking = this.blockingCondition();
    if (blocking) return `Tu Pokémon está ${this.conditionLabel(blocking)}`;
    if (!row.canPay) return 'Te faltan energías para este ataque';
    if (this.actions.pending()) return 'Esperá a que se resuelva el ataque anterior';
    return null;
  }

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

  private disabledRetreatReason(): string | null {
    if (!this.isMyTurn()) return 'No es tu turno';
    if (this.retreatedThisTurn()) return 'Ya retiraste tu Pokémon este turno';
    if (!this.hasBench()) return 'No tenés Pokémon en la banca';
    if ((this.slot()?.attachedEnergies.length ?? 0) < (this.slot()?.card.retreatCost ?? 0)) {
      return 'No tenés suficientes energías para retirar';
    }
    if (this.actions.pending()) return 'Esperá a que se resuelva la acción anterior';
    return null;
  }

  protected close(): void {
    this.closed.emit();
  }

  protected onImageError(event: Event): void {
    const img = event.target as HTMLImageElement;
    const fallback = this.slot()?.card.imageUrl ?? '';
    if (img.src !== fallback && fallback) {
      img.src = fallback;
    } else {
      this.imageFailed.set(true);
    }
  }

  protected onAttack(row: AttackRow): void {
    if (!this.isPlayerOwned()) return;
    const reason = this.disabledReason(row);
    if (reason) {
      this.toasts.show(reason, 'warning');
      return;
    }
    if (row.attack.requiresBenchTarget) {
      this.benchTargetAttackRequested.emit(row.attack);
      this.closed.emit();
      return;
    }
    this.actions.dispatch(new AttackCommand(row.attack.name, []));
    this.closed.emit();
  }

  protected onRetreat(): void {
    if (!this.isPlayerOwned()) return;
    const reason = this.disabledRetreatReason();
    if (reason) {
      this.toasts.show(reason, 'warning');
      return;
    }
    const cost = this.slot()?.card.retreatCost ?? 0;
    const energyIds = (this.slot()?.attachedEnergies ?? []).slice(-cost).map((e) => e.id);
    this.retreatBenchSelectRequested.emit(energyIds);
    this.closed.emit();
  }

  private conditionLabel(condition: string): string {
    const key = condition.trim().toUpperCase();
    if (ASLEEP_CONDITIONS.has(key)) return 'dormido';
    if (PARALYZED_CONDITIONS.has(key)) return 'paralizado';
    return condition;
  }
}
