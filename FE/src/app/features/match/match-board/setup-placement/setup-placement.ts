import { AsyncPipe } from '@angular/common';
import {
  ChangeDetectionStrategy,
  Component,
  DestroyRef,
  OnDestroy,
  OnInit,
  computed,
  inject,
  signal,
} from '@angular/core';
import { toSignal } from '@angular/core/rxjs-interop';

import { PlaceActiveSetupCommand } from '../../application/commands/place-active-setup.command';
import { PlaceBenchSetupCommand } from '../../application/commands/place-bench-setup.command';
import { PlayerActionService } from '../../application/player-action.service';
import { GbaBox } from '../../../../shared/ui-gba/gba-box/gba-box';
import { GbaButton } from '../../../../shared/ui-gba/gba-button/gba-button';
import { GbaModal } from '../../../../shared/ui-gba/gba-modal/gba-modal';
import { GbaSlotEmpty } from '../../../../shared/ui-gba/gba-slot-empty/gba-slot-empty';
import type { CardView } from '../board.models';
import { MatchBoardFacadeService } from '../match-board.facade';

const TIMEOUT_SECONDS = 30;
const MAX_BENCH_SLOTS = 5;

/**
 * Setup overlay RF-01a paso 3 — colocación de activo y banca (#349).
 *
 * Visible para AMBOS jugadores mientras `setupPhase === 'PLACEMENT_PENDING'`.
 * El jugador debe elegir un Básico de la mano para el slot activo (obligatorio)
 * y puede agregar hasta 5 Básicos adicionales a la banca (opcional, irreversible).
 * El BE transiciona a ACTIVE cuando ambos jugadores colocan su activo.
 */
@Component({
  selector: 'app-setup-placement',
  imports: [AsyncPipe, GbaModal, GbaBox, GbaButton, GbaSlotEmpty],
  templateUrl: './setup-placement.html',
  styleUrl: './setup-placement.scss',
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class SetupPlacement implements OnInit, OnDestroy {
  private readonly facade = inject(MatchBoardFacadeService);
  private readonly actions = inject(PlayerActionService);
  private readonly destroyRef = inject(DestroyRef);

  protected readonly secondsLeft = signal(TIMEOUT_SECONDS);

  protected readonly setupPhase = toSignal(this.facade.setupPhase$, { initialValue: null });

  /** Visible para ambos jugadores en PLACEMENT_PENDING. */
  protected readonly open = computed(() => this.setupPhase() === 'PLACEMENT_PENDING');

  private readonly hand = toSignal(this.facade.myHand$, { initialValue: [] as CardView[] });

  protected readonly basics = computed(() =>
    this.hand().filter((c) => c.kind.toUpperCase() === 'POKEMON_BASICO'),
  );

  /** Carta colocada en el slot activo (ya enviada al BE). */
  protected readonly activeCard = signal<CardView | null>(null);

  /** Cartas colocadas en la banca (ya enviadas al BE — irreversible). */
  protected readonly benchCards = signal<CardView[]>([]);

  /** IDs ya colocados para excluirlos de la selección. */
  protected readonly chosenIds = computed(() => {
    const ids = new Set<string>();
    const active = this.activeCard();
    if (active) ids.add(active.id);
    this.benchCards().forEach((c) => ids.add(c.id));
    return ids;
  });

  /** Básicos aún no colocados. */
  protected readonly availableBasics = computed(() =>
    this.basics().filter((c) => !this.chosenIds().has(c.id)),
  );

  protected readonly benchIndexes = Array.from({ length: MAX_BENCH_SLOTS }, (_, i) => i);

  protected readonly canAddToBench = computed(
    () => this.activeCard() !== null && this.benchCards().length < MAX_BENCH_SLOTS,
  );

  private countdownHandle: ReturnType<typeof setInterval> | null = null;

  ngOnInit(): void {
    this.countdownHandle = setInterval(() => {
      this.secondsLeft.update((s) => Math.max(0, s - 1));
    }, 1000);
    this.destroyRef.onDestroy(() => this.clearCountdown());
  }

  ngOnDestroy(): void {
    this.clearCountdown();
  }

  protected onCardTap(card: CardView): void {
    if (!this.activeCard()) {
      this.activeCard.set(card);
      this.actions.dispatch(new PlaceActiveSetupCommand(card.id));
    } else if (this.canAddToBench()) {
      const nextIndex = this.benchCards().length;
      this.benchCards.update((b) => [...b, card]);
      this.actions.dispatch(new PlaceBenchSetupCommand(card.id, nextIndex));
    }
  }

  private clearCountdown(): void {
    if (this.countdownHandle !== null) {
      clearInterval(this.countdownHandle);
      this.countdownHandle = null;
    }
  }
}
