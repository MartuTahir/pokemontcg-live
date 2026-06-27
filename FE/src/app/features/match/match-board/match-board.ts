import {
  ChangeDetectionStrategy,
  Component,
  DestroyRef,
  HostListener,
  computed,
  effect,
  inject,
  input,
  output,
  signal,
  viewChild,
} from '@angular/core';
import { takeUntilDestroyed, toSignal } from '@angular/core/rxjs-interop';
import { CdkDragDrop, CdkDropList, CdkDropListGroup } from '@angular/cdk/drag-drop';

import { AttachEnergyCommand } from '../application/commands/attach-energy.command';
import { ConfirmPlacementCommand } from '../application/commands/confirm-placement.command';
import { EndTurnCommand } from '../application/commands/end-turn.command';
import { EvolveCommand } from '../application/commands/evolve.command';
import { PlaceActiveSetupCommand } from '../application/commands/place-active-setup.command';
import { PlaceBenchSetupCommand } from '../application/commands/place-bench-setup.command';
import { PlaceBasicCommand } from '../application/commands/place-basic.command';
import { PlayTrainerCommand } from '../application/commands/play-trainer.command';
import { PromoteCommand } from '../application/commands/promote.command';
import { TakePrizeCommand } from '../application/commands/take-prize.command';
import { RetreatCommand } from '../application/commands/retreat.command';
import { PlayerActionService } from '../application/player-action.service';
import { MatchService } from '../../../core/services/match.service';
import { MatchStateService } from '../../../core/services/match-state.service';
import { GbaToast } from '../../../shared/ui-gba/gba-toast/gba-toast';
import { GbaToastService } from '../../../shared/ui-gba/gba-toast/gba-toast.service';
import type { BoardPosition, TargetRef } from '../domain/player-action';
import { GbaBox } from '../../../shared/ui-gba/gba-box/gba-box';
import { GbaButton } from '../../../shared/ui-gba/gba-button/gba-button';
import { GbaCardBack } from '../../../shared/ui-gba/gba-card-back/gba-card-back';
import { GbaSlotEmpty } from '../../../shared/ui-gba/gba-slot-empty/gba-slot-empty';
import { GbaStatusBadge } from '../../../shared/ui-gba/gba-status-badge/gba-status-badge';
import { GbaTabs, type GbaTabItem } from '../../../shared/ui-gba/gba-tabs/gba-tabs';
import type { MatchState, MatchStatusName } from '../domain/match-state';
import { ActiveCardModal } from './active-card-modal/active-card-modal';
import { ActivePokemonCard } from './active-pokemon-card/active-pokemon-card';
import { MatchActionLog } from './match-action-log/match-action-log';
import { MatchActionPanel } from './action-panel/action-panel';
import { MatchChatPanel } from './chat-panel/match-chat-panel';
import type { CardView, PokemonSlotView, TargetOption } from './board.models';
import { CardPreview } from './card-preview/card-preview';
import { DiscardPile } from './discard-pile/discard-pile';
import { DiscardPreview } from './discard-preview/discard-preview';
import { MatchTargetSelectionModal } from './target-selection-modal/target-selection-modal';
import { MatchBoardFacadeService } from './match-board.facade';
import { PokemonSlot } from './pokemon-slot/pokemon-slot';
import { MatchHpBar } from './hp-bar/hp-bar';
import { MatchEndOverlay } from './match-end-overlay/match-end-overlay';
import { SetupCoinFlip } from './setup-coin-flip/setup-coin-flip';
import { SetupChooseStarter } from './setup-choose-starter/setup-choose-starter';
import { SetupMulliganBonus } from './setup-mulligan-bonus/setup-mulligan-bonus';
import { MulliganOverlay } from './mulligan-overlay/mulligan-overlay';
import { MatchPlayerProfile } from './player-profile/player-profile';
import { HandCard } from './player-hand/hand-card/hand-card';
import { PlayerHand, type HandDropEvent } from './player-hand/player-hand';
import { PrizesZone } from './prizes-zone/prizes-zone';
import { renderTrainerToast } from './trainer-effect-catalog';
import { MatchChatService } from './match-chat.service';
import {
  activeSlotId,
  benchSlotId,
  BOARD_BENCH_INDEXES,
  type BoardBenchIndex,
  type BenchSlotId,
  isSlotId,
  normalizeSlotIds,
  type SlotId,
  type TargetSlotState,
  targetSlotState,
} from './target-slot';

/**
 * MB-02 + MB-03 — Tablero conectado al stream del WebSocket.
 *
 * Render visual de un `MatchState` ya filtrado por perspectiva por el
 * `MatchStateService` (#217). Esta pieza no toca WebSocket — los streams
 * vienen del `MatchBoardFacadeService` (#307) y el dispatch de acciones
 * lo encapsula `PlayerActionService` (#315). El tablero:
 *  - Pinta zonas (RF-01) siguiendo el north-star.
 *  - Lee HP / premios / turno / mano desde el facade.
 *  - Renderiza la mano y traduce drop/tap → command.
 */
@Component({
  selector: 'app-match-board',
  imports: [
    CdkDropListGroup,
    CdkDropList,
    GbaBox,
    GbaButton,
    GbaCardBack,
    GbaSlotEmpty,
    GbaToast,
    GbaStatusBadge,
    GbaTabs,
    MatchHpBar,
    MatchPlayerProfile,
    HandCard,
    CardPreview,
    DiscardPile,
    DiscardPreview,
    MatchEndOverlay,
    SetupCoinFlip,
    SetupChooseStarter,
    SetupMulliganBonus,
    MulliganOverlay,
    MatchActionLog,
    MatchActionPanel,
    MatchTargetSelectionModal,
    MatchChatPanel,
    PlayerHand,
    PrizesZone,
    PokemonSlot,
    ActiveCardModal,
    ActivePokemonCard,
  ],
  templateUrl: './match-board.html',
  styleUrl: './match-board.scss',
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class MatchBoard {
  private readonly facade = inject(MatchBoardFacadeService);
  private readonly actions = inject(PlayerActionService);
  private readonly chat = inject(MatchChatService);
  private readonly matchService = inject(MatchService);
  private readonly matchState = inject(MatchStateService);
  private readonly toasts = inject(GbaToastService);
  private readonly destroyRef = inject(DestroyRef);

  protected readonly actionsPending = this.actions.pending;

  readonly state = input<MatchState | null>(null);

  readonly validTargets = input<readonly SlotId[]>([]);

  readonly targetSelectionCancelled = output<void>();

  /** Mano del jugador desde el facade. Arranca vacía hasta el primer frame. */
  protected readonly myHand = toSignal(this.facade.myHand$, {
    initialValue: [] as CardView[],
  });
  protected readonly isMyTurn = toSignal(this.facade.isMyTurn$, { initialValue: false });
  protected readonly youNeedsReplacement = toSignal(this.facade.youNeedsReplacement$, { initialValue: false });
  protected readonly opponentNeedsReplacement = toSignal(this.facade.opponentNeedsReplacement$, { initialValue: false });
  /** #409 — `true` cuando le toca a este jugador elegir su carta de premio. */
  protected readonly youNeedsPrizeSelection = toSignal(this.facade.youNeedsPrizeSelection$, { initialValue: false });
  /** #409 — `true` cuando el rival está eligiendo su carta de premio. */
  protected readonly opponentNeedsPrizeSelection = toSignal(this.facade.opponentNeedsPrizeSelection$, { initialValue: false });
  /** Estado de alto nivel de la partida; los ataques solo se ofrecen en ACTIVE. */
  protected readonly matchStatus = toSignal(this.facade.matchStatus$, {
    initialValue: 'WAITING' as MatchStatusName,
  });

  protected readonly setupPhase = toSignal(this.facade.setupPhase$, { initialValue: null });

  /** `true` durante PLACEMENT_PENDING: ambos jugadores colocan sus básicos directamente en el tablero. */
  protected readonly isPlacementPending = computed(() => this.setupPhase() === 'PLACEMENT_PENDING');

  /** Countdown de 30s durante PLACEMENT_PENDING. Se resetea al entrar a la fase. */
  protected readonly setupSecondsLeft = signal(30);

  /** `true` cuando el jugador ya tiene un activo colocado (derivado del estado del BE). */
  protected readonly setupActiveCardPlaced = computed(() => this.myActive() !== null);

  /** `true` cuando el jugador ya confirmó su listo pero el rival aún no. */
  protected readonly setupConfirmed = toSignal(this.facade.setupConfirmed$, { initialValue: false });

  /** `true` mientras hay una acción en vuelo, no es mi turno, O estamos en setup sin placement. */
  protected readonly handDisabled = computed(() => {
    if (this.actions.pending()) return true;
    if (this.youNeedsReplacement() || this.opponentNeedsReplacement()) return true;
    // #409 — cualquier pausa de selección de premio (mía o del rival) bloquea
    // el resto de las acciones hasta que se resuelva.
    if (this.youNeedsPrizeSelection() || this.opponentNeedsPrizeSelection()) return true;
    // #442 — durante la selección de banca para retirada, la mano no es jugable.
    if (this._retreatBenchTargets().length > 0) return true;
    if (this.isPlacementPending()) return false;
    return !this.isMyTurn();
  });

  /** Carta cuyo preview ampliado está abierto. `null` cierra el overlay. */
  protected readonly previewCard = signal<CardView | null>(null);

  protected readonly previewOpen = computed(() => this.previewCard() !== null);

  /** Slot activo cuyo modal de ataques está abierto. `null` = cerrado. */
  protected readonly activeCardSlot = signal<PokemonSlotView | null>(null);
  protected readonly activeCardIsPlayer = signal(false);
  protected readonly activeCardModalOpen = computed(() => this.activeCardSlot() !== null);

  /** Pila de descarte abierta en el preview (`null` = cerrado). */
  private readonly _openDiscard = signal<'player' | 'opponent' | null>(null);
  protected readonly openDiscard = this._openDiscard.asReadonly();

  protected readonly discardPreviewOpen = computed(() => this._openDiscard() !== null);

  protected readonly activeDiscardPile = computed<CardView[]>(() => {
    const which = this._openDiscard();
    if (which === 'player') return this.playerDiscardPile();
    if (which === 'opponent') return this.opponentDiscardPile();
    return [];
  });

  protected readonly activeDiscardOwnerLabel = computed<string>(() => {
    const which = this._openDiscard();
    if (which === 'player') return this.playerUsername();
    if (which === 'opponent') return this.opponentUsername();
    return '';
  });

  private readonly playerHandRef = viewChild<PlayerHand>(PlayerHand);

  constructor() {
    this.destroyRef.onDestroy(() => this.clearPlayedTrainerTimer());

    this.matchState.errors$
      .pipe(takeUntilDestroyed(this.destroyRef))
      .subscribe((rejection) => {
        if (rejection.actionType === 'PLAY_TRAINER') {
          this.rollbackPlayedTrainerVisual();
        }
      });

    // #402 — narración de Trainers jugados: el BE manda PLAY_CARD con el id de
    // la carta y el nombre del Pokémon objetivo (o null para 'none'). Buscamos
    // la línea en el catálogo y la pintamos como toast info.
    this.facade.playCardEvent$
      .pipe(takeUntilDestroyed(this.destroyRef))
      .subscribe((event) => {
        const text = renderTrainerToast(event.cardId, event.targetCardName);
        if (text !== null) this.toasts.show(text, 'info');
      });

    effect((onCleanup) => {
      if (!this.isPlacementPending()) return;
      this.setupSecondsLeft.set(30);
      const handle = setInterval(() => {
        this.setupSecondsLeft.update((s) => Math.max(0, s - 1));
      }, 1000);
      onCleanup(() => clearInterval(handle));
    });

    effect(() => {
      const ref = this.playerHandRef();
      if (!ref) return;
      const selectedId = ref.selectedCardId();
      if (selectedId === null) return;
      const exists = this.visibleMyHand().some((c) => c.id === selectedId);
      if (!exists) ref.clearSelection();
    });
  }

  /** Energy IDs the player selected to pay the retreat cost. Cleared after dispatch or cancel. */
  private readonly _retreatEnergyIds = signal<string[]>([]);

  /** Bench slot IDs highlighted as valid retreat targets. Empty = not in retreat-bench-select mode. */
  private readonly _retreatBenchTargets = signal<SlotId[]>([]);

  /** Carta que se está arrastrando en este momento; `null` fuera del drag. */
  private readonly _draggingCard = signal<CardView | null>(null);

  /** Carta sobre la que está el cursor (hover desktop); `null` si ninguna. */
  private readonly _hoveredCard = signal<CardView | null>(null);

  protected onCardDragStarted(card: CardView): void {
    this._draggingCard.set(card);
    this._hoveredCard.set(null);
  }

  protected onCardDragEnded(): void {
    this._draggingCard.set(null);
  }

  protected onCardHovered(card: CardView): void {
    this._hoveredCard.set(card);
  }

  protected onCardHoverEnded(): void {
    this._hoveredCard.set(null);
  }

  /** Carta seleccionada (tap) en la mano; `null` si no hay selección activa. */
  private readonly _selectedHandCard = computed<CardView | null>(() => {
    const ref = this.playerHandRef();
    if (!ref) return null;
    const selectedId = ref.selectedCardId();
    if (!selectedId) return null;
    return this.visibleMyHand().find((c) => c.id === selectedId) ?? null;
  });

  /**
   * Durante drag, hover o tap-select muestra los slots válidos según fase y tipo.
   * El drag tiene prioridad sobre el hover. En PLACEMENT_PENDING solo POKEMON_BASICO
   * puede ir al activo o banca. Filtra por estado real del tablero para evoluciones,
   * energías y básicos. Durante selección de banca para retirada, usa los bench
   * slots ocupados.
   */
  protected readonly normalizedValidTargets = computed(() => {
    if (this.youNeedsReplacement()) {
      const occupied = BOARD_BENCH_INDEXES
        .filter((i) => this.myBench()[i] != null)
        .map((i) => benchSlotId('player', i));
      return normalizeSlotIds(occupied);
    }
    const dragging = this._draggingCard();
    const hovered = this._hoveredCard();
    const active = dragging ?? hovered;
    if (active !== null) {
      if (this.isPlacementPending()) {
        const k = active.kind.toUpperCase();
        return normalizeSlotIds(isBasicPokemonKind(k) ? [...PLAYER_POKEMON_SLOTS] : []);
      }
      if (isPokemonEvolution(active.kind.toUpperCase())) {
        return normalizeSlotIds(validEvolutionSlots(active, this.myActive(), this.myBench()));
      }
      const rawSlots = validSlotsForCard(active.kind);
      const filtered = filterSlotsByBoardState(
        active,
        rawSlots,
        this.myActive(),
        this.myBench(),
      );
      return normalizeSlotIds([...filtered]);
    }
    const selected = this._selectedHandCard();
    if (selected !== null && isPokemonEvolution(selected.kind.toUpperCase())) {
      return normalizeSlotIds(validEvolutionSlots(selected, this.myActive(), this.myBench()));
    }
    const retreatTargets = this._retreatBenchTargets();
    if (retreatTargets.length > 0) {
      return normalizeSlotIds(retreatTargets);
    }
    return normalizeSlotIds(this.validTargets());
  });

  /**
   * Called by `ActivePokemonCard` when the player has confirmed their energy
   * selection (or immediately when retreat cost is 0). Activates bench
   * highlights so the player can pick the incoming Pokémon.
   */
  protected onRetreatBenchSelectRequested(energyIds: string[]): void {
    this._retreatEnergyIds.set(energyIds);
    const occupiedBenchSlots = this.myBench()
      .map((slot, i) => (slot !== null ? benchSlotId('player', i as BoardBenchIndex) : null))
      .filter((id): id is BenchSlotId => id !== null);
    this._retreatBenchTargets.set(occupiedBenchSlots);
  }

  private cancelRetreatSelection(): void {
    this._retreatEnergyIds.set([]);
    this._retreatBenchTargets.set([]);
  }

  protected readonly targetHighlightsActive = computed(
    () => this.normalizedValidTargets().length > 0,
  );

  protected readonly validTargetSet = computed(
    () => new Set<SlotId>(this.normalizedValidTargets()),
  );

  /** Índices fijos de la Banca (RF-01: hasta 5 slots por jugador). */
  protected readonly benchSlots = BOARD_BENCH_INDEXES;

  protected readonly playerActiveSlotId = activeSlotId('player');
  protected readonly opponentActiveSlotId = activeSlotId('opponent');

  protected playerBenchSlotId(index: BoardBenchIndex): BenchSlotId {
    return benchSlotId('player', index);
  }

  protected opponentBenchSlotId(index: BoardBenchIndex): BenchSlotId {
    return benchSlotId('opponent', index);
  }

  protected targetState(slotId: SlotId): TargetSlotState {
    return targetSlotState(
      slotId,
      this.targetHighlightsActive(),
      this.validTargetSet(),
    );
  }

  protected isValidTarget(slotId: SlotId): boolean {
    return this.targetState(slotId) === 'valid';
  }

  protected isInvalidTarget(slotId: SlotId): boolean {
    return this.targetState(slotId) === 'invalid';
  }

  @HostListener('document:keydown.escape', ['$event'])
  protected onTargetSelectionEscape(event: Event): void {
    if (!(event instanceof KeyboardEvent)) return;
    let handled = false;
    if (this.previewOpen()) {
      this.previewCard.set(null);
      handled = true;
    }
    this.playerHandRef()?.clearSelection();
    if (this._retreatBenchTargets().length > 0) {
      this.cancelRetreatSelection();
      handled = true;
    } else if (this.targetHighlightsActive()) {
      this.cancelTargetSelection();
      handled = true;
    }
    if (handled) {
      event.preventDefault();
    }
  }

  @HostListener('document:click', ['$event'])
  protected onTargetSelectionClick(event: MouseEvent): void {
    const target = event.target;
    const insideHand = target instanceof Element && target.closest('app-player-hand') !== null;
    const insideTargetSlot =
      target instanceof Element && target.closest('.match-board__target-slot') !== null;

    if (!insideHand && !insideTargetSlot) {
      this.playerHandRef()?.clearSelection();
    }

    if (this.targetHighlightsActive() && !insideTargetSlot) {
      this.cancelTargetSelection();
    }
  }

  private cancelTargetSelection(): void {
    this.targetSelectionCancelled.emit();
  }

  // ---------------------------------------------------------------------------
  // Mano del jugador — wiring con commands.
  // ---------------------------------------------------------------------------

  protected onHandCardSelected(card: CardView): void {
    this.previewCard.set(card);
  }

  protected onPreviewRequested(card: CardView): void {
    // #442 — en modo retirada, el tap en banca debe despachar RetreatCommand
    // en lugar de abrir el preview (pokemon-slot hace stopPropagation, por lo
    // que onSlotTapped nunca se llama; interceptamos aquí).
    if (this._retreatBenchTargets().length > 0) {
      const benchIndex = this.myBench().findIndex(
        (slot) => slot !== null && slot.card.id === card.id,
      );
      if (benchIndex !== -1) {
        const slotId = benchSlotId('player', benchIndex as BoardBenchIndex);
        if (this.validTargetSet().has(slotId)) {
          this.actions.dispatch(
            new RetreatCommand({ slot: 'BENCH', benchIndex }, this._retreatEnergyIds()),
          );
          this.cancelRetreatSelection();
        }
      }
      return;
    }
    this.previewCard.set(card);
  }

  protected onHandDrop(event: HandDropEvent): void {
    this.dispatchFromCard(event.card, event.slot);
  }

  /**
   * Drop CDK sobre un slot del tablero. Lee la carta del `item.data` del CDK
   * y el slot del `data-slot` del elemento destino.
   */
  protected onBoardSlotDrop(event: CdkDragDrop<unknown>): void {
    this._draggingCard.set(null);
    const card = event.item.data as CardView | undefined;
    if (!card) return;
    const slotAttr = event.container.element.nativeElement.dataset['slot'];
    if (!slotAttr || !isSlotId(slotAttr)) return;
    this.dispatchFromCard(card, slotAttr);
  }

  protected onHandTap(event: HandDropEvent): void {
    this.previewCard.set(null);
    this.dispatchFromCard(event.card, event.slot);
  }

  protected onPlayerDiscardPressed(): void {
    this._openDiscard.set('player');
  }

  protected onOpponentDiscardPressed(): void {
    this._openDiscard.set('opponent');
  }

  protected onDiscardPreviewClosed(): void {
    this._openDiscard.set(null);
  }

  /**
   * #409 — el jugador tapeó una carta de su pila de premios durante
   * `AWAIT_PRIZE_SELECTION`. Despachamos el comando con el índice lógico
   * que emitió `<app-prizes-zone>`. La validación (rango + ownership +
   * fase) la hace el BE; si el index es inválido, viene `ACTION_REJECTED`.
   */
  protected onPrizeSelected(prizeIndex: number): void {
    if (!this.youNeedsPrizeSelection()) return;
    this.actions.dispatch(new TakePrizeCommand(prizeIndex));
  }

  protected onSlotTapped(slot: SlotId, event: Event): void {
    if (this.youNeedsReplacement()) {
      if (!slot.startsWith('player-bench-')) return;
      event.stopPropagation();
      const index = Number.parseInt(slot.slice('player-bench-'.length), 10);
      if (Number.isNaN(index) || this.myBench()[index] == null) return;
      this.actions.dispatch(new PromoteCommand(index));
      return;
    }
    if (this._retreatBenchTargets().length > 0 && this.validTargetSet().has(slot)) {
      event.stopPropagation();
      const benchIndex = parseBenchIndex(slot);
      if (benchIndex !== null) {
        this.actions.dispatch(
          new RetreatCommand({ slot: 'BENCH', benchIndex }, this._retreatEnergyIds()),
        );
        this.cancelRetreatSelection();
      }
      return;
    }

    const handRef = this.playerHandRef();
    if (!handRef) return;
    if (handRef.selectedCardId() === null) return;
    event.stopPropagation();
    handRef.slotTapped(slot);
  }

  /**
   * Traduce (CardView, SlotId) → ConcreteCommand y despacha. Durante
   * PLACEMENT_PENDING rutea a los comandos de setup; en partida activa usa los
   * comandos de juego normales.
   */
  private dispatchFromCard(card: CardView, slot: SlotId): void {
    if (this.isPlacementPending()) {
      const setupCommand = buildSetupCommand(card, slot);
      if (setupCommand === null) return;
      this.actions.dispatch(setupCommand);
      return;
    }

    if (requiresTrainerTarget(card)) {
      this.openTargetModal(card);
      return;
    }

    const command = buildHandCommand(card, slot);
    if (command === null) return;
    if (command instanceof PlayTrainerCommand) {
      this.showPlayedTrainer(card, slot);
    }
    this.actions.dispatch(command);
  }

  protected onConfirmPlacement(): void {
    this.actions.dispatch(new ConfirmPlacementCommand());
  }

  // ---------------------------------------------------------------------------
  // Datos de perfil / HP / turno desde el facade (MB-02 #329).
  // ---------------------------------------------------------------------------

  protected readonly playerUsername = toSignal(this.facade.myUsername$, { initialValue: 'Tú' });
  protected readonly opponentUsername = toSignal(this.facade.opponentUsername$, { initialValue: 'Rival' });

  protected readonly myActive = toSignal(this.facade.myActivePokemon$, { initialValue: null });
  protected readonly opponentActive = toSignal(this.facade.opponentActivePokemon$, { initialValue: null });
  protected readonly myBench = toSignal(this.facade.myBench$, { initialValue: [] as (PokemonSlotView | null)[] });
  protected readonly myRetreatedThisTurn = toSignal(this.facade.myRetreatedThisTurn$, { initialValue: false });
  protected readonly opponentBench = toSignal(this.facade.opponentBench$, { initialValue: [] as (PokemonSlotView | null)[] });
  protected readonly sharedStadium = toSignal(this.facade.sharedStadium$, { initialValue: null });
  protected readonly youSlot = toSignal(this.facade.youSlot$, { initialValue: 1 as 1 | 2 });
  private readonly currentTurnData = toSignal(this.facade.currentTurn$, { initialValue: null });

  protected readonly playerPrizesTaken = toSignal(this.facade.myPrizesTaken$, { initialValue: 0 });
  protected readonly opponentPrizesTaken = toSignal(this.facade.opponentPrizesTaken$, { initialValue: 0 });
  protected readonly opponentHandCount = toSignal(this.facade.opponentHandCount$, { initialValue: 0 });
  protected readonly playerDiscardTop = toSignal(this.facade.myDiscardTop$, { initialValue: null });
  protected readonly opponentDiscardTop = toSignal(this.facade.opponentDiscardTop$, { initialValue: null });
  protected readonly playerDiscardPile = toSignal(this.facade.myDiscardPile$, { initialValue: [] as CardView[] });
  protected readonly opponentDiscardPile = toSignal(this.facade.opponentDiscardPile$, { initialValue: [] as CardView[] });

  protected readonly playerPrizeCount = toSignal(this.facade.myPrizeCount$, { initialValue: 6 });
  protected readonly opponentPrizeCount = toSignal(this.facade.opponentPrizeCount$, { initialValue: 6 });
  protected readonly playerDeckCount = toSignal(this.facade.myDeckCount$, { initialValue: 0 });
  protected readonly opponentDeckCount = toSignal(this.facade.opponentDeckCount$, { initialValue: 0 });

  protected readonly playerHpCurrent = computed(() => this.myActive()?.currentHp ?? 0);
  protected readonly playerHpMax = computed(() => this.myActive()?.maxHp ?? 0);
  protected readonly opponentHpCurrent = computed(() => this.opponentActive()?.currentHp ?? 0);
  protected readonly opponentHpMax = computed(() => this.opponentActive()?.maxHp ?? 0);
  protected readonly playerActiveConditions = computed(() => this.myActive()?.conditions ?? []);
  protected readonly opponentActiveConditions = computed(() => this.opponentActive()?.conditions ?? []);

  // ---------------------------------------------------------------------------
  // Side panel — tabs Registro/Chat.
  // ---------------------------------------------------------------------------
  protected readonly tabItems: readonly GbaTabItem[] = [
    { id: 'registro', label: 'Registro', controls: 'side-panel-registro' },
    { id: 'chat', label: 'Chat', controls: 'side-panel-chat' },
  ];
  protected readonly activeTab = signal<'registro' | 'chat'>('registro');

  protected readonly playedTrainerCard = signal<CardView | null>(null);
  protected readonly playedTrainerSlot = signal<SlotId | null>(null);
  private readonly optimisticPlayerDiscardTop = signal<CardView | null>(null);
  private readonly previousPlayerDiscardTop = signal<CardView | null>(null);
  private readonly hiddenHandCardCounts = signal<Readonly<Record<string, number>>>({});
  private playedTrainerClearHandle: ReturnType<typeof setTimeout> | null = null;

  protected readonly visibleMyHand = computed(() => {
    const hidden = { ...this.hiddenHandCardCounts() };
    return this.myHand().filter((card) => {
      const remaining = hidden[card.id] ?? 0;
      if (remaining <= 0) return true;
      hidden[card.id] = remaining - 1;
      return false;
    });
  });

  protected readonly visiblePlayerDiscardTop = computed(() => {
    const optimistic = this.optimisticPlayerDiscardTop();
    if (optimistic !== null) return optimistic;

    const top = this.playerDiscardTop();
    const played = this.playedTrainerCard();
    if (top !== null && played !== null && top.id === played.id) {
      return this.previousPlayerDiscardTop();
    }
    return top;
  });

  protected readonly visiblePlayerDiscardCount = computed(() =>
    this.playerDiscardPile().length,
  );

  protected onTabChange(id: string): void {
    if (id === 'registro' || id === 'chat') {
      this.activeTab.set(id);
    }
  }

  protected readonly turnLabel = computed(() => {
    const turn = this.currentTurnData();
    if (!turn) return '—';
    if (turn.phase === 'BETWEEN_TURNS') return `Turno ${turn.turnNumber}`;
    return `Turno ${turn.turnNumber} · ${turn.phase}`;
  });

  closePreview(): void {
    this.previewCard.set(null);
  }

  protected onPlayerActiveClicked(): void {
    this.activeCardSlot.set(this.myActive());
    this.activeCardIsPlayer.set(true);
  }

  protected onOpponentActiveClicked(): void {
    this.activeCardSlot.set(this.opponentActive());
    this.activeCardIsPlayer.set(false);
  }

  protected closeActiveCardModal(): void {
    this.activeCardSlot.set(null);
  }

  // ---------------------------------------------------------------------------
  // Side panel toggle (mobile/tablet).
  // ---------------------------------------------------------------------------
  readonly sidePanelOpen = signal(false);

  toggleSidePanel(): void {
    this.sidePanelOpen.update((open) => !open);
  }

  // ---------------------------------------------------------------------------
  // Target selection modal (MB-10) — arma targets visibles y confirma PLAY_TRAINER.
  // ---------------------------------------------------------------------------
  readonly targetModalOpen = signal(false);
  readonly targetModalCardName = signal('');
  readonly targetModalTargets = signal<TargetOption[]>([]);
  private readonly pendingTargetTrainer = signal<CardView | null>(null);

  private openTargetModal(card: CardView): void {
    this.pendingTargetTrainer.set(card);
    this.targetModalCardName.set(card.name);
    this.targetModalTargets.set(buildTrainerTargetOptions({
      card,
      youSlot: this.youSlot(),
      myActive: this.myActive(),
      myBench: this.myBench(),
    }));
    this.previewCard.set(null);
    this.playerHandRef()?.clearSelection();
    this.targetModalOpen.set(true);
  }

  onTargetSelected(target: TargetRef): void {
    const card = this.pendingTargetTrainer();
    this.closeTargetModal();
    if (card === null) return;
    this.showPlayedTrainer(card, 'player-tool');
    this.actions.dispatch(new PlayTrainerCommand(card.id, [target]));
  }

  onTargetModalCancelled(): void {
    this.closeTargetModal();
  }

  private closeTargetModal(): void {
    this.targetModalOpen.set(false);
    this.targetModalCardName.set('');
    this.targetModalTargets.set([]);
    this.pendingTargetTrainer.set(null);
  }

  private showPlayedTrainer(card: CardView, slot: SlotId): void {
    this.clearPlayedTrainerTimer();
    this.hideHandCard(card.id);
    this.previousPlayerDiscardTop.set(this.playerDiscardTop());
    this.optimisticPlayerDiscardTop.set(null);
    this.playedTrainerCard.set(card);
    this.playedTrainerSlot.set(slot);
    this.playedTrainerClearHandle = setTimeout(() => {
      this.optimisticPlayerDiscardTop.set(card);
      this.playedTrainerCard.set(null);
      this.playedTrainerSlot.set(null);
      this.playedTrainerClearHandle = null;
    }, PLAYED_TRAINER_VISIBLE_MS);
  }

  private clearPlayedTrainerTimer(): void {
    if (this.playedTrainerClearHandle !== null) {
      clearTimeout(this.playedTrainerClearHandle);
      this.playedTrainerClearHandle = null;
    }
  }

  private rollbackPlayedTrainerVisual(): void {
    const card = this.playedTrainerCard() ?? this.optimisticPlayerDiscardTop();
    this.clearPlayedTrainerTimer();
    this.playedTrainerCard.set(null);
    this.playedTrainerSlot.set(null);
    this.optimisticPlayerDiscardTop.set(null);
    this.previousPlayerDiscardTop.set(null);
    if (card !== null) {
      this.restoreHandCard(card.id);
    }
  }

  private hideHandCard(cardId: string): void {
    this.hiddenHandCardCounts.update((counts) => ({
      ...counts,
      [cardId]: (counts[cardId] ?? 0) + 1,
    }));
  }

  private restoreHandCard(cardId: string): void {
    this.hiddenHandCardCounts.update((counts) => {
      const next = { ...counts };
      const remaining = (next[cardId] ?? 0) - 1;
      if (remaining > 0) {
        next[cardId] = remaining;
      } else {
        delete next[cardId];
      }
      return next;
    });
  }

  // ---------------------------------------------------------------------------
  // Action panel — end turn (WS) y surrender (REST). #352.
  // ---------------------------------------------------------------------------

  protected onEndTurnRequested(): void {
    this.actions.dispatch(new EndTurnCommand());
  }

  protected onSurrenderConfirmed(): void {
    const id = this.matchState.activeMatchId();
    if (id === null) return;
    this.matchService
      .surrender(id)
      .pipe(takeUntilDestroyed(this.destroyRef))
      .subscribe({
        error: () => this.toasts.show('No se pudo rendir. Intentalo de nuevo.', 'error'),
      });
  }
}

/**
 * Traducción pura `(card, slot)` → comando de setup. Solo válido durante
 * PLACEMENT_PENDING. Acepta únicamente POKEMON_BASICO hacia activo o banca.
 */
export function buildSetupCommand(
  card: CardView,
  slot: SlotId,
): PlaceActiveSetupCommand | PlaceBenchSetupCommand | null {
  if (!isBasicPokemonKind(card.kind)) return null;
  if (slot === 'player-active') return new PlaceActiveSetupCommand(card.id);
  if (isPlayerBench(slot)) {
    const index = Number.parseInt(slot.slice('player-bench-'.length), 10);
    if (Number.isNaN(index)) return null;
    return new PlaceBenchSetupCommand(card.id, index);
  }
  return null;
}

/**
 * Traducción pura `(card, slot)` → `PlayerActionCommand`. Vive afuera de la
 * clase para poder testearla sin instanciar el componente.
 */
export function buildHandCommand(
  card: CardView,
  slot: SlotId,
):
  | PlaceBasicCommand
  | EvolveCommand
  | AttachEnergyCommand
  | PlayTrainerCommand
  | null {
  const kind = card.kind.toUpperCase();

  if (isBasicPokemonKind(kind) && isPlayerBench(slot)) {
    const index = Number.parseInt(slot.slice('player-bench-'.length), 10);
    if (Number.isNaN(index)) return null;
    return new PlaceBasicCommand(card.id, index);
  }

  if (isPokemonEvolution(kind) && isPlayerOwnPokemonSlot(slot)) {
    const position = slotToBoardPosition(slot);
    if (position === null) return null;
    return new EvolveCommand(card.id, position);
  }

  if (kind.startsWith('ENERGIA') && isPlayerOwnPokemonSlot(slot)) {
    const position = slotToBoardPosition(slot);
    if (position === null) return null;
    return new AttachEnergyCommand(card.id, position);
  }

  if (kind === 'ENTRENADOR_ESTADIO' && slot === 'shared-stadium') {
    return new PlayTrainerCommand(card.id, []);
  }

  if (isItemTrainer(kind) && slot === 'player-tool') {
    return new PlayTrainerCommand(card.id, []);
  }

  return null;
}

export function requiresTrainerTarget(card: CardView): boolean {
  const kind = card.kind.toUpperCase();
  return kind === 'ENTRENADOR_HERRAMIENTA' || TARGETED_TRAINER_IDS.has(card.id);
}

interface TrainerTargetBuildInput {
  readonly card: CardView;
  readonly youSlot: 1 | 2;
  readonly myActive: PokemonSlotView | null;
  readonly myBench: readonly (PokemonSlotView | null)[];
}

export function buildTrainerTargetOptions(input: TrainerTargetBuildInput): TargetOption[] {
  if (!requiresTrainerTarget(input.card)) return [];

  const active = ownTargetOption({
    card: input.card,
    label: 'Tu activo',
    youSlot: input.youSlot,
    position: { slot: 'ACTIVE', benchIndex: 0 },
    pokemon: input.myActive,
  });

  const bench = BOARD_BENCH_INDEXES.map((index) =>
    ownTargetOption({
      card: input.card,
      label: `Tu banca ${index + 1}`,
      youSlot: input.youSlot,
      position: { slot: 'BENCH', benchIndex: index },
      pokemon: input.myBench[index] ?? null,
    }),
  );

  return [active, ...bench];
}

function ownTargetOption(input: {
  readonly card: CardView;
  readonly label: string;
  readonly youSlot: 1 | 2;
  readonly position: BoardPosition;
  readonly pokemon: PokemonSlotView | null;
}): TargetOption {
  const ref: TargetRef = { ownerSlot: input.youSlot, position: input.position };
  const pokemon = input.pokemon;

  if (pokemon === null) {
    return {
      ref,
      label: `${input.label} - vacio`,
      valid: false,
      invalidReason: 'No hay Pokemon en ese slot.',
    };
  }

  const invalidReason = trainerTargetInvalidReason(input.card, pokemon);
  return {
    ref,
    label: `${input.label} - ${pokemon.card.name}`,
    valid: invalidReason === null,
    invalidReason: invalidReason ?? undefined,
  };
}

function trainerTargetInvalidReason(card: CardView, pokemon: PokemonSlotView): string | null {
  const kind = card.kind.toUpperCase();

  if (kind === 'ENTRENADOR_HERRAMIENTA' && pokemon.attachedTool !== null) {
    return 'Ese Pokemon ya tiene una Herramienta.';
  }

  if (card.id === 'xy1-116' && pokemon.enteredPlayThisTurn) {
    return 'Ese Pokemon entro en juego este turno.';
  }

  if (card.id === 'xy1-128' && pokemon.energyCount === 0) {
    return 'Ese Pokemon no tiene Energia unida.';
  }

  return null;
}

/**
 * Slots propios donde una carta de evolución puede jugarse: solo los que tienen
 * un Pokémon cuyo nombre coincide con `card.evolvesFrom` (case-insensitive) y
 * que no entró en juego este turno (RF-01b).
 */
export function validEvolutionSlots(
  card: CardView,
  myActive: PokemonSlotView | null,
  myBench: readonly (PokemonSlotView | null)[],
): SlotId[] {
  const target = card.evolvesFrom?.toLowerCase() ?? null;
  if (target === null) return [];
  const result: SlotId[] = [];
  if (myActive !== null && !myActive.enteredPlayThisTurn && myActive.card.name.toLowerCase() === target) {
    result.push('player-active');
  }
  for (const i of BOARD_BENCH_INDEXES) {
    const slot = myBench[i];
    if (slot != null && !slot.enteredPlayThisTurn && slot.card.name.toLowerCase() === target) {
      result.push(`player-bench-${i}` as SlotId);
    }
  }
  return result;
}

/**
 * Slots válidos del tablero para una carta según su tipo. Usado para encender
 * los highlights de drop durante el drag y para validar onBoardSlotDrop.
 */
export function validSlotsForCard(kind: string): readonly SlotId[] {
  const k = kind.toUpperCase();
  if (isBasicPokemonKind(k) || isPokemonEvolution(k) || k.startsWith('ENERGIA')) {
    return PLAYER_POKEMON_SLOTS;
  }
  if (k === 'ENTRENADOR_ESTADIO') return ['shared-stadium'];
  if (isItemTrainer(k)) return ['player-tool'];
  return [];
}

const PLAYER_POKEMON_SLOTS: readonly SlotId[] = [
  'player-active',
  'player-bench-0',
  'player-bench-1',
  'player-bench-2',
  'player-bench-3',
  'player-bench-4',
];

const TARGETED_TRAINER_IDS = new Set(['xy1-115', 'xy1-116', 'xy1-128']);

export const PLAYED_TRAINER_VISIBLE_MS = 3000;

function isPokemonEvolution(kind: string): boolean {
  return kind === 'POKEMON_FASE_1' || kind === 'POKEMON_FASE_2' || kind === 'MEGA_EX';
}

function isBasicPokemonKind(kind: string): boolean {
  const normalized = kind.toUpperCase();
  return normalized === 'POKEMON_BASICO' || normalized === 'POKEMON_EX';
}

function isItemTrainer(kind: string): boolean {
  return (
    kind === 'ENTRENADOR_OBJETO' ||
    kind === 'ENTRENADOR_PARTIDARIO' ||
    kind === 'ENTRENADOR_HERRAMIENTA'
  );
}

/**
 * Filtra los slots válidos por estado real del tablero para el hover (no drag).
 * Replica las reglas de juego visibles en el estado para no resaltar slots
 * donde la carta seguramente NO puede aterrizar:
 *
 * - POKEMON_BASICO → banca vacía (o activo vacío durante colocación).
 * - Evoluciones     → slot cuyo Pokémon en juego matchea `evolvesFrom` Y no
 *                     entró este turno (`enteredPlayThisTurn === false`).
 * - Energías        → cualquier slot con un Pokémon presente.
 * - Entrenadores    → sus slots designados sin filtrado adicional (no hay
 *                     suficiente info en el estado para refinar más).
 */
function filterSlotsByBoardState(
  card: CardView,
  slots: readonly SlotId[],
  myActive: PokemonSlotView | null,
  myBench: readonly (PokemonSlotView | null)[],
): readonly SlotId[] {
  const k = card.kind.toUpperCase();

  if (isPokemonEvolution(k)) {
    const target = card.evolvesFrom?.toLowerCase() ?? null;
    if (target === null) return [];
    return slots.filter((slot) => {
      const slotView = resolveSlotView(slot, myActive, myBench);
      return (
        slotView !== null &&
        slotView.card.name.toLowerCase() === target &&
        !slotView.enteredPlayThisTurn
      );
    });
  }

  if (k.startsWith('ENERGIA')) {
    return slots.filter((slot) => resolveSlotView(slot, myActive, myBench) !== null);
  }

  if (k === 'POKEMON_BASICO') {
    return slots.filter((slot) => {
      if (slot === 'player-active') return myActive === null;
      if (slot.startsWith('player-bench-')) {
        const idx = Number.parseInt(slot.slice('player-bench-'.length), 10);
        return !Number.isNaN(idx) && myBench[idx] == null;
      }
      return false;
    });
  }

  return slots;
}

function resolveSlotView(
  slot: SlotId,
  myActive: PokemonSlotView | null,
  myBench: readonly (PokemonSlotView | null)[],
): PokemonSlotView | null {
  if (slot === 'player-active') return myActive;
  if (slot.startsWith('player-bench-')) {
    const idx = Number.parseInt(slot.slice('player-bench-'.length), 10);
    return Number.isNaN(idx) ? null : (myBench[idx] ?? null);
  }
  return null;
}

function isPlayerBench(slot: SlotId): boolean {
  return slot.startsWith('player-bench-');
}

function isPlayerOwnPokemonSlot(slot: SlotId): boolean {
  return slot === 'player-active' || isPlayerBench(slot);
}

function slotToBoardPosition(slot: SlotId): BoardPosition | null {
  if (slot === 'player-active') {
    return { slot: 'ACTIVE', benchIndex: 0 };
  }
  if (isPlayerBench(slot)) {
    const index = Number.parseInt(slot.slice('player-bench-'.length), 10);
    if (Number.isNaN(index)) return null;
    return { slot: 'BENCH', benchIndex: index };
  }
  return null;
}

function parseBenchIndex(slot: SlotId): number | null {
  if (!isPlayerBench(slot)) return null;
  const index = Number.parseInt(slot.slice('player-bench-'.length), 10);
  return Number.isNaN(index) ? null : index;
}
