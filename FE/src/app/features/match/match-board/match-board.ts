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
import { PlayerActionService } from '../application/player-action.service';
import { MatchService } from '../../../core/services/match.service';
import { MatchStateService } from '../../../core/services/match-state.service';
import { GbaToastService } from '../../../shared/ui-gba/gba-toast/gba-toast.service';
import type { BoardPosition } from '../domain/player-action';
import { GbaBox } from '../../../shared/ui-gba/gba-box/gba-box';
import { GbaButton } from '../../../shared/ui-gba/gba-button/gba-button';
import { GbaSlotEmpty } from '../../../shared/ui-gba/gba-slot-empty/gba-slot-empty';
import { GbaStatusBadge } from '../../../shared/ui-gba/gba-status-badge/gba-status-badge';
import { GbaTabs, type GbaTabItem } from '../../../shared/ui-gba/gba-tabs/gba-tabs';
import type { MatchState } from '../domain/match-state';
import { MatchActionPanel } from './action-panel/action-panel';
import { MatchChatPanel } from './chat-panel/match-chat-panel';
import type { CardView, PokemonSlotView } from './board.models';
import { CardPreview } from './card-preview/card-preview';
import { MatchBoardFacadeService } from './match-board.facade';
import { PokemonSlot } from './pokemon-slot/pokemon-slot';
import { MatchHpBar } from './hp-bar/hp-bar';
import { MatchEndOverlay } from './match-end-overlay/match-end-overlay';
import { SetupCoinFlip } from './setup-coin-flip/setup-coin-flip';
import { SetupChooseStarter } from './setup-choose-starter/setup-choose-starter';
import { MatchPlayerProfile } from './player-profile/player-profile';
import { PlayerHand, type HandDropEvent } from './player-hand/player-hand';
import { PrizesZone } from './prizes-zone/prizes-zone';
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
    GbaSlotEmpty,
    GbaStatusBadge,
    GbaTabs,
    MatchHpBar,
    MatchPlayerProfile,
    CardPreview,
    MatchEndOverlay,
    SetupCoinFlip,
    SetupChooseStarter,
    MatchActionPanel,
    MatchChatPanel,
    PlayerHand,
    PrizesZone,
    PokemonSlot,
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
    if (this.isPlacementPending()) return false;
    return !this.isMyTurn();
  });

  /** Carta cuyo preview ampliado está abierto. `null` cierra el overlay. */
  protected readonly previewCard = signal<CardView | null>(null);

  protected readonly previewOpen = computed(() => this.previewCard() !== null);

  private readonly playerHandRef = viewChild<PlayerHand>(PlayerHand);

  constructor() {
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
      const exists = this.myHand().some((c) => c.id === selectedId);
      if (!exists) ref.clearSelection();
    });
  }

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

  /**
   * Durante drag o hover muestra los slots válidos según fase y tipo de carta.
   * El drag tiene prioridad sobre el hover. En PLACEMENT_PENDING solo
   * POKEMON_BASICO puede ir al activo o banca. El hover además filtra por
   * estado real del tablero para no resaltar slots donde la carta no puede
   * aterrizar (p.ej. energía en banca vacía, básico en banca ocupada).
   */
  protected readonly normalizedValidTargets = computed(() => {
    const dragging = this._draggingCard();
    const hovered = this._hoveredCard();
    const active = dragging ?? hovered;
    if (active !== null) {
      if (this.isPlacementPending()) {
        const k = active.kind.toUpperCase();
        return normalizeSlotIds(k === 'POKEMON_BASICO' ? [...PLAYER_POKEMON_SLOTS] : []);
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
    return normalizeSlotIds(this.validTargets());
  });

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
    // ESC siempre limpia: cierra preview y deselecciona la mano. También
    // emite la cancelación del modo target si estaba activa.
    let handled = false;
    if (this.previewOpen()) {
      this.previewCard.set(null);
      handled = true;
    }
    this.playerHandRef()?.clearSelection();
    if (this.targetHighlightsActive()) {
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

  /**
   * Tap sobre un slot (móvil). Si hay una carta seleccionada en la mano,
   * delega a `PlayerHand.slotTapped` que decide si despacha o no.
   */
  protected onSlotTapped(slot: SlotId, event: Event): void {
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
    const command = this.isPlacementPending()
      ? buildSetupCommand(card, slot)
      : buildHandCommand(card, slot);
    if (command === null) return;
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
  protected readonly opponentBench = toSignal(this.facade.opponentBench$, { initialValue: [] as (PokemonSlotView | null)[] });
  protected readonly sharedStadium = toSignal(this.facade.sharedStadium$, { initialValue: null });
  private readonly currentTurnData = toSignal(this.facade.currentTurn$, { initialValue: null });

  protected readonly playerPrizesTaken = toSignal(this.facade.myPrizesTaken$, { initialValue: 0 });
  protected readonly opponentPrizesTaken = toSignal(this.facade.opponentPrizesTaken$, { initialValue: 0 });
  protected readonly opponentHandCount = toSignal(this.facade.opponentHandCount$, { initialValue: 0 });

  // MB-09 (#310) — premios restantes (face-down) de cada jugador.
  protected readonly playerPrizeCount = toSignal(this.facade.myPrizeCount$, { initialValue: 6 });
  protected readonly opponentPrizeCount = toSignal(this.facade.opponentPrizeCount$, { initialValue: 6 });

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

  // ---------------------------------------------------------------------------
  // Side panel toggle (mobile/tablet).
  // ---------------------------------------------------------------------------
  readonly sidePanelOpen = signal(false);

  toggleSidePanel(): void {
    this.sidePanelOpen.update((open) => !open);
  }

  // ---------------------------------------------------------------------------
  // Action panel â€” end turn (WS) y surrender (REST). #352.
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
  if (card.kind.toUpperCase() !== 'POKEMON_BASICO') return null;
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
 *
 * - `POKEMON_BASICO` + slot propio (activo o banca) → `PlaceBasicCommand`.
 *   El BE decide la posición exacta — el wire de PLACE_BASIC no la lleva.
 * - `ENERGIA_*` + slot propio (activo o banca) → `AttachEnergyCommand`.
 * - `ENTRENADOR*` + cualquier slot (o sin slot) → `PlayTrainerCommand` con
 *   `targets: []` (los targets reales los pedirá el modo de selección, fuera
 *   de #309).
 *
 * Combinaciones inválidas devuelven `null` — el backend es la fuente de
 * verdad y rechazará lo que igual logre colarse; este filtro es solo UX.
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

  if (kind === 'POKEMON_BASICO' && isPlayerBench(slot)) {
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

/**
 * Slots válidos del tablero para una carta según su tipo. Usado para encender
 * los highlights de drop durante el drag y para validar onBoardSlotDrop.
 */
export function validSlotsForCard(kind: string): readonly SlotId[] {
  const k = kind.toUpperCase();
  if (k === 'POKEMON_BASICO' || isPokemonEvolution(k) || k.startsWith('ENERGIA')) {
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

function isPokemonEvolution(kind: string): boolean {
  return kind === 'POKEMON_FASE_1' || kind === 'POKEMON_FASE_2' || kind === 'POKEMON_EX';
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
    return slots.filter((slot) => {
      const slotView = resolveSlotView(slot, myActive, myBench);
      return (
        slotView !== null &&
        slotView.card.name === card.evolvesFrom &&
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
