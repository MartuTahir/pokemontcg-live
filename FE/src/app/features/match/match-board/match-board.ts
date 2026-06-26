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
import { CdkDropList, CdkDropListGroup } from '@angular/cdk/drag-drop';

import { AttachEnergyCommand } from '../application/commands/attach-energy.command';
import { EndTurnCommand } from '../application/commands/end-turn.command';
import { PlaceBasicCommand } from '../application/commands/place-basic.command';
import { PlayTrainerCommand } from '../application/commands/play-trainer.command';
import { PlayerActionService } from '../application/player-action.service';
import { MatchService } from '../../../core/services/match.service';
import { MatchStateService } from '../../../core/services/match-state.service';
import { GbaToastService } from '../../../shared/ui-gba/gba-toast/gba-toast.service';
import type { BoardPosition } from '../domain/player-action';
import { GbaBox } from '../../../shared/ui-gba/gba-box/gba-box';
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
    GbaSlotEmpty,
    GbaStatusBadge,
    GbaTabs,
    MatchHpBar,
    MatchPlayerProfile,
    CardPreview,
    MatchEndOverlay,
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

  /** `true` mientras hay una acción en vuelo o no es mi turno: bloquea drag/tap. */
  protected readonly handDisabled = computed(
    () => this.actions.pending() || !this.isMyTurn(),
  );

  /** Carta cuyo preview ampliado está abierto. `null` cierra el overlay. */
  protected readonly previewCard = signal<CardView | null>(null);

  protected readonly previewOpen = computed(() => this.previewCard() !== null);

  private readonly playerHandRef = viewChild<PlayerHand>(PlayerHand);

  constructor() {
    // Si el facade cambia de mano (acción aplicada, nuevo frame), la selección
    // anterior puede quedar colgada. Limpiamos cuando el id seleccionado deja
    // de estar en mano para no quedar despachando contra cartas viejas.
    effect(() => {
      const ref = this.playerHandRef();
      if (!ref) return;
      const selectedId = ref.selectedCardId();
      if (selectedId === null) return;
      const exists = this.myHand().some((c) => c.id === selectedId);
      if (!exists) ref.clearSelection();
    });
  }

  protected readonly normalizedValidTargets = computed(() =>
    normalizeSlotIds(this.validTargets()),
  );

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
   * Traduce (CardView, SlotId) → ConcreteCommand y despacha. Conoce solo el
   * subset de acciones que se disparan desde la mano (PLACE_BASIC,
   * ATTACH_ENERGY, PLAY_TRAINER). Evolve y abilities aterrizan en MB-04+.
   */
  private dispatchFromCard(card: CardView, slot: SlotId): void {
    const command = buildHandCommand(card, slot);
    if (command === null) return;
    this.actions.dispatch(command);
  }

  // ---------------------------------------------------------------------------
  // Datos de perfil / HP / turno desde el facade (MB-02 #329).
  // ---------------------------------------------------------------------------

  protected readonly playerUsername = toSignal(this.facade.myUsername$, { initialValue: 'Tú' });
  protected readonly opponentUsername = toSignal(this.facade.opponentUsername$, { initialValue: 'Rival' });

  protected readonly myActive = toSignal(this.facade.myActivePokemon$, { initialValue: null });
  protected readonly opponentActive = toSignal(this.facade.opponentActivePokemon$, { initialValue: null });
  protected readonly myBench = toSignal(this.facade.myBench$, { initialValue: [] as PokemonSlotView[] });
  protected readonly opponentBench = toSignal(this.facade.opponentBench$, { initialValue: [] as PokemonSlotView[] });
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
  | AttachEnergyCommand
  | PlayTrainerCommand
  | null {
  const kind = card.kind.toUpperCase();

  if (kind === 'POKEMON_BASICO' && isPlayerOwnPokemonSlot(slot)) {
    return new PlaceBasicCommand(card.id);
  }

  if (kind.startsWith('ENERGIA') && isPlayerOwnPokemonSlot(slot)) {
    const position = slotToBoardPosition(slot);
    if (position === null) return null;
    return new AttachEnergyCommand(card.id, position);
  }

  if (kind.startsWith('ENTRENADOR')) {
    return new PlayTrainerCommand(card.id, []);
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
