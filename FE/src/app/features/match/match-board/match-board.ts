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
import { AttackCommand } from '../application/commands/attack.command';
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
import { MatchDeckService } from '../../../core/services/match-deck.service';
import { MatchStateService } from '../../../core/services/match-state.service';
import { SoundService } from '../../../core/services/sound.service';
import { GbaToast } from '../../../shared/ui-gba/gba-toast/gba-toast';
import { GbaToastService } from '../../../shared/ui-gba/gba-toast/gba-toast.service';
import type { BoardPosition, TargetRef } from '../domain/player-action';
import type { AttackView } from './board.models';
import { GbaBox } from '../../../shared/ui-gba/gba-box/gba-box';
import { GbaButton } from '../../../shared/ui-gba/gba-button/gba-button';
import { GbaCardBack } from '../../../shared/ui-gba/gba-card-back/gba-card-back';
import { GbaSlotEmpty } from '../../../shared/ui-gba/gba-slot-empty/gba-slot-empty';
import { GbaStatusBadge } from '../../../shared/ui-gba/gba-status-badge/gba-status-badge';
import { GbaTabs, type GbaTabItem } from '../../../shared/ui-gba/gba-tabs/gba-tabs';
import type { StatusConditionName } from '../domain/match-event';
import type { ElementType } from '../../../shared/models/card.model';
import type { MatchState, MatchStatusName } from '../domain/match-state';
import { ActiveCardModal } from './active-card-modal/active-card-modal';
import { ActivePokemonCard } from './active-pokemon-card/active-pokemon-card';
import { MatchActionLog } from './match-action-log/match-action-log';
import { MatchActionPanel } from './action-panel/action-panel';
import { MatchChatPanel } from './chat-panel/match-chat-panel';
import type { CardView, PokemonSlotView } from './board.models';
import { CardPreview } from './card-preview/card-preview';
import type { CardPreviewAction } from './card-preview/card-preview';
import { DiscardPile } from './discard-pile/discard-pile';
import { DiscardPreview } from './discard-preview/discard-preview';
import { DeckSelection } from './deck-selection/deck-selection';
import { MatchBoardFacadeService } from './match-board.facade';
import { PokemonSlot } from './pokemon-slot/pokemon-slot';
import { MatchHpBar } from './hp-bar/hp-bar';
import { MatchEndOverlay } from './match-end-overlay/match-end-overlay';
import { SetupCoinFlip } from './setup-coin-flip/setup-coin-flip';
import { SetupChooseStarter } from './setup-choose-starter/setup-choose-starter';
import { SetupMulliganBonus } from './setup-mulligan-bonus/setup-mulligan-bonus';
import { MulliganOverlay } from './mulligan-overlay/mulligan-overlay';
import { SuddenDeathOverlay } from './sudden-death-overlay/sudden-death-overlay';
import { CoinFlipOverlay } from './coin-flip-overlay/coin-flip-overlay';
import { MatchPlayerProfile } from './player-profile/player-profile';
import { HandCard } from './player-hand/hand-card/hand-card';
import { PlayerHand, type HandDropEvent } from './player-hand/player-hand';
import { PrizesZone } from './prizes-zone/prizes-zone';
import { renderTrainerToast, TRAINER_EFFECT_CATALOG, type TargetMode } from './trainer-effect-catalog';
import { MatchChatService } from './match-chat.service';
import {
  STATUS_EFFECT_DURATION_MS,
  StatusEffectOverlay,
} from './status-effect-overlay/status-effect-overlay';
import { DeckSearchOverlay } from './deck-search-overlay/deck-search-overlay';
import { DrawCardAnimationLayer } from './draw-card-animation/draw-card-animation-layer';
import {
  detectDrawCues,
  type DrawCue,
  type DrawSide,
  type DrawSnapshot,
} from './draw-card-animation/draw-cue';
import {
  FLOATING_TEXT_DURATION_MS,
  GbaFloatingText,
} from '../../../shared/ui-gba/gba-floating-text/gba-floating-text';
import {
  ATTACK_EFFECT_DURATION_MS,
  AttackEffectOverlay,
} from './attack-effect-overlay/attack-effect-overlay';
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
    DeckSelection,
    MatchEndOverlay,
    SetupCoinFlip,
    SetupChooseStarter,
    SetupMulliganBonus,
    MulliganOverlay,
    SuddenDeathOverlay,
    CoinFlipOverlay,
    MatchActionLog,
    MatchActionPanel,
    MatchChatPanel,
    PlayerHand,
    PrizesZone,
    PokemonSlot,
    ActiveCardModal,
    ActivePokemonCard,
    StatusEffectOverlay,
    GbaFloatingText,
    AttackEffectOverlay,
    DeckSearchOverlay,
    DrawCardAnimationLayer,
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
  private readonly deckService = inject(MatchDeckService);
  private readonly destroyRef = inject(DestroyRef);
  protected readonly sound = inject(SoundService);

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
  /** #464 — `true` cuando le toca a este jugador elegir bench para forced switch. */
  protected readonly youNeedsForcedSwitch = toSignal(this.facade.youNeedsForcedSwitch$, { initialValue: false });
  /** #464 — `true` cuando el rival está eligiendo bench para forced switch. */
  protected readonly opponentNeedsForcedSwitch = toSignal(this.facade.opponentNeedsForcedSwitch$, { initialValue: false });
  /** #464 Cat. B — spec de búsqueda de mazo; solo presente para el atacante. */
  protected readonly pendingDeckSearch = toSignal(this.facade.pendingDeckSearch$, { initialValue: null });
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
    // #464 — pausa por forced switch o deck search: la mano no es jugable.
    if (this.youNeedsForcedSwitch() || this.opponentNeedsForcedSwitch()) return true;
    if (this.pendingDeckSearch() !== null) return true;
    // #464 Cat. A — selección de banca rival para bench target damage.
    if (this._pendingBenchTargetAttack() !== null) return true;
    // #442 — durante la selección de banca para retirada, la mano no es jugable.
    if (this._retreatBenchTargets().length > 0) return true;
    // #445 — durante la selección de cartas del mazo (Great Ball / Professor's Letter).
    if (this._pendingDeckTargetTrainer() !== null) return true;
    if (this.isPlacementPending()) return false;
    return !this.isMyTurn();
  });

  /** Carta cuyo preview ampliado está abierto. `null` cierra el overlay. */
  protected readonly previewCard = signal<CardView | null>(null);

  protected readonly previewOpen = computed(() => this.previewCard() !== null);

  /**
   * Acción primaria del preview según la fase del juego.
   * - AWAIT_REPLACEMENT: "Seleccionar" despacha PromoteCommand con el benchIndex.
   * - Modo retirada: "Seleccionar" despacha RetreatCommand con el benchIndex y
   *   las energías ya elegidas.
   * Devuelve `null` fuera de esas fases → el botón no se renderiza.
   */
  protected readonly previewPrimaryAction = computed<CardPreviewAction | null>(() => {
    const card = this.previewCard();
    if (!card) return null;

    if (this.youNeedsReplacement()) {
      const benchIndex = this.myBench().findIndex((s) => s !== null && s.card.id === card.id);
      if (benchIndex === -1) return null;
      return {
        label: 'Seleccionar',
        handler: () => {
          this.actions.dispatch(new PromoteCommand(benchIndex as BoardBenchIndex));
          this.closePreview();
        },
      };
    }

    if (this.youNeedsForcedSwitch()) {
      const benchIndex = this.myBench().findIndex((s) => s !== null && s.card.id === card.id);
      if (benchIndex === -1) return null;
      return {
        label: 'Seleccionar',
        handler: () => {
          this.actions.dispatch(new PromoteCommand(benchIndex as BoardBenchIndex));
          this.closePreview();
        },
      };
    }

    if (this._retreatBenchTargets().length > 0) {
      const benchIndex = this.myBench().findIndex((s) => s !== null && s.card.id === card.id);
      if (benchIndex === -1) return null;
      const slotId = benchSlotId('player', benchIndex as BoardBenchIndex);
      if (!this.validTargetSet().has(slotId)) return null;
      const energyIds = this._retreatEnergyIds();
      return {
        label: 'Seleccionar',
        handler: () => {
          this.actions.dispatch(new RetreatCommand({ slot: 'BENCH', benchIndex }, energyIds));
          this.cancelRetreatSelection();
          this.closePreview();
        },
      };
    }

    // #464 Cat. A — bench target damage: el preview de una banca rival muestra
    // "Seleccionar" para despachar el ataque con ese slot como target.
    const pendingAttack = this._pendingBenchTargetAttack();
    if (pendingAttack !== null) {
      const benchIndex = this.opponentBench().findIndex((s) => s !== null && s.card.id === card.id);
      if (benchIndex === -1) return null;
      const slotId = benchSlotId('opponent', benchIndex as BoardBenchIndex);
      if (!this.validTargetSet().has(slotId)) return null;
      return {
        label: 'Seleccionar',
        handler: () => {
          const ref = buildOppBenchTargetRef(benchIndex, this.youSlot());
          this.actions.dispatch(new AttackCommand(pendingAttack.name, [ref]));
          this.cancelBenchTargetAttack();
          this.closePreview();
        },
      };
    }

    return null;
  });

  /**
   * PS actuales del Pokémon en preview si está en banca (propia o rival). Se
   * pasa al `card-preview` para mostrar la barra de vida en el overlay.
   */
  protected readonly previewSlotHp = computed<{ current: number; max: number } | null>(() => {
    const card = this.previewCard();
    if (!card) return null;
    for (const s of [...this.myBench(), ...this.opponentBench()]) {
      if (s !== null && s.card.id === card.id && s.currentHp !== null && s.maxHp !== null) {
        return { current: s.currentHp, max: s.maxHp };
      }
    }
    return null;
  });

  /** Slot activo cuyo modal de ataques está abierto. `null` = cerrado. */
  protected readonly activeCardSlot = signal<PokemonSlotView | null>(null);
  protected readonly activeCardIsPlayer = signal(false);
  protected readonly activeCardModalOpen = computed(() => this.activeCardSlot() !== null);

  /** Pila de descarte abierta en el preview (`null` = cerrado). */
  private readonly _openDiscard = signal<'player' | 'opponent' | null>(null);
  protected readonly openDiscard = this._openDiscard.asReadonly();
  protected readonly statusEffect = signal<{
    readonly condition: StatusConditionName;
    readonly target: 'player' | 'opponent';
  } | null>(null);
  private statusEffectClearHandle: ReturnType<typeof setTimeout> | null = null;

  // #502 — feedback de daño (−N) por lado: el golpe al defensor y el recoil del
  // atacante pueden coexistir, así que cada activo tiene su propio signal/timer.
  protected readonly playerDamage = signal<number | null>(null);
  protected readonly opponentDamage = signal<number | null>(null);
  private playerDamageClearHandle: ReturnType<typeof setTimeout> | null = null;
  private opponentDamageClearHandle: ReturnType<typeof setTimeout> | null = null;

  // #435 — impacto de ataque por tipo de elemento sobre el activo defensor.
  protected readonly attackEffect = signal<{
    readonly elementType: ElementType;
    readonly target: 'player' | 'opponent';
  } | null>(null);
  private attackEffectClearHandle: ReturnType<typeof setTimeout> | null = null;

  protected readonly discardPreviewOpen = computed(() => this._openDiscard() !== null);

  /**
   * #402 — Trainer en curso con target en el tablero. Mientras está set, el
   * board entra en modo selección: las clases CSS `valid`/`invalid` se aplican
   * a los slots según el catálogo de la carta y el click despacha el comando.
   */
  private readonly _pendingBoardTargetTrainer = signal<CardView | null>(null);

  /**
   * #402 — Trainer en curso con target en el descarte propio (Max Revive). Al
   * estar set, el slot del descarte propio pulsa y la preview se abre en modo
   * selección con sólo las Pokémon eligibles.
   */
  private readonly _pendingDiscardTargetTrainer = signal<CardView | null>(null);

  private readonly _pendingDeckTargetTrainer = signal<CardView | null>(null);
  protected readonly deckEligibleCards = signal<readonly CardView[]>([]);
  protected readonly deckSelectionOpen = computed(() => this._pendingDeckTargetTrainer() !== null);
  protected readonly deckMaxSelect = computed(() => {
    const id = this._pendingDeckTargetTrainer()?.id;
    return id ? (TRAINER_EFFECT_CATALOG[id]?.maxSelect ?? 1) : 1;
  });
  protected readonly pendingDeckTrainerId = computed(() =>
    this._pendingDeckTargetTrainer()?.id ?? '',
  );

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
  private readonly drawAnimationLayer = viewChild<DrawCardAnimationLayer>(DrawCardAnimationLayer);

  /** #516 — Snapshot anterior de mazo/mano para detectar robos. `null` en el primer frame. */
  private prevDrawSnapshot: DrawSnapshot | null = null;

  constructor() {
    this.destroyRef.onDestroy(() => this.clearPlayedTrainerTimer());
    this.destroyRef.onDestroy(() => this.clearStatusEffectTimer());
    this.destroyRef.onDestroy(() => this.clearDamageFeedbackTimers());
    this.destroyRef.onDestroy(() => this.clearAttackEffectTimer());

    this.matchState.errors$
      .pipe(takeUntilDestroyed(this.destroyRef))
      .subscribe((rejection) => {
        if (rejection.actionType === 'PLAY_TRAINER') {
          this.rollbackPlayedTrainerVisual();
        }
      });

    this.facade.statusEffect$
      .pipe(takeUntilDestroyed(this.destroyRef))
      .subscribe((effectCue) => {
        this.clearStatusEffectTimer();
        this.statusEffect.set(effectCue);
        this.statusEffectClearHandle = setTimeout(() => {
          this.statusEffect.set(null);
          this.statusEffectClearHandle = null;
        }, STATUS_EFFECT_DURATION_MS[effectCue.condition] + 50);
      });

    this.facade.damageFeedback$
      .pipe(takeUntilDestroyed(this.destroyRef))
      .subscribe((cue) => this.setDamageFeedback(cue.target, cue.amount));

    this.facade.attackEffect$
      .pipe(takeUntilDestroyed(this.destroyRef))
      .subscribe((effectCue) => {
        this.clearAttackEffectTimer();
        this.attackEffect.set(effectCue);
        this.attackEffectClearHandle = setTimeout(() => {
          this.attackEffect.set(null);
          this.attackEffectClearHandle = null;
        }, ATTACK_EFFECT_DURATION_MS[effectCue.elementType] + 50);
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

    // #443 — Toast de aviso cuando el rival queda eligiendo reemplazo tras KO.
    // Se dispara una sola vez por transición false→true; el toast se auto-descarta.
    let prevOpponentNeedsReplacement = false;
    effect(() => {
      const current = this.opponentNeedsReplacement();
      if (current && !prevOpponentNeedsReplacement) {
        this.toasts.show('El rival está eligiendo su nuevo Pokémon activo…', 'info');
      }
      prevOpponentNeedsReplacement = current;
    });

    // #464 — Toast cuando el rival está eligiendo su bench para forced switch.
    let prevOpponentNeedsForcedSwitch = false;
    effect(() => {
      const current = this.opponentNeedsForcedSwitch();
      if (current && !prevOpponentNeedsForcedSwitch) {
        this.toasts.show('El rival está eligiendo qué Pokémon traer…', 'info');
      }
      prevOpponentNeedsForcedSwitch = current;
    });

    // #516 — Detección genérica de robo desde mazo hacia mano y disparo de
    // la animación CSS. Se basa en deltas de mazo y mano entre snapshots
    // consecutivos; el primer frame nunca anima (descarta reconnect/reload).
    effect(() => {
      const curr: DrawSnapshot = {
        playerDeck: this.playerDeckCount(),
        playerHand: this.myHand().length,
        opponentDeck: this.opponentDeckCount(),
        opponentHand: this.opponentHandCount(),
      };
      const cues = detectDrawCues(this.prevDrawSnapshot, curr);
      this.prevDrawSnapshot = curr;
      if (cues.length === 0) return;
      // Salir del ciclo de change-detection para no bloquear el frame ni
      // medir rects mientras Angular está aplicando el binding actual.
      queueMicrotask(() => this.playDrawCues(cues));
    });
  }

  private playDrawCues(cues: readonly DrawCue[]): void {
    const layer = this.drawAnimationLayer();
    if (!layer) return;
    for (const cue of cues) {
      const origin = this.deckSlotElement(cue.side);
      const dest = this.drawDestinationElement(cue.side);
      if (origin === null || dest === null) continue;
      layer.enqueue(cue, origin, dest);
    }
  }

  private deckSlotElement(side: DrawSide): Element | null {
    const selector =
      side === 'player'
        ? '[data-slot="player-deck"]'
        : '[data-slot="opponent-deck"]';
    return document.querySelector(selector);
  }

  private drawDestinationElement(side: DrawSide): Element | null {
    // Jugador local: zona de mano (no se revela ninguna carta).
    // Rival: perfil con contador de mano, único feedback visible del rival.
    const selector =
      side === 'player'
        ? '[data-testid="match-board-hand"]'
        : '[data-slot="opponent-profile"]';
    return document.querySelector(selector);
  }

  /** #464 Cat. A — ataque con BenchTargetDamage en curso: guarda el ataque hasta que el jugador elija banca rival. */
  private readonly _pendingBenchTargetAttack = signal<AttackView | null>(null);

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
    // #438 — Si el motor está esperando que promueva un Pokémon de banca tras
    // un KO/Cassius, ese pedido es el único highlight que importa: solo se
    // habilitan los slots de banca ocupados; el resto queda inválido.
    if (this.youNeedsReplacement()) {
      const occupied = BOARD_BENCH_INDEXES
        .filter((i) => this.myBench()[i] != null)
        .map((i) => benchSlotId('player', i));
      return normalizeSlotIds(occupied);
    }
    // #464 — Forced switch: el defensor elige bench propio (misma mecánica que
    // AWAIT_REPLACEMENT, pero disparada por un efecto de ataque rival).
    if (this.youNeedsForcedSwitch()) {
      const occupied = BOARD_BENCH_INDEXES
        .filter((i) => this.myBench()[i] != null)
        .map((i) => benchSlotId('player', i));
      return normalizeSlotIds(occupied);
    }
    // #464 Cat. A — bench target damage: resalta los slots de banca rival ocupados.
    if (this._pendingBenchTargetAttack() !== null) {
      const occupied = BOARD_BENCH_INDEXES
        .filter((i) => this.opponentBench()[i] != null)
        .map((i) => benchSlotId('opponent', i));
      return normalizeSlotIds(occupied);
    }
    // #402 — Si hay un Trainer pendiente de target en el tablero, ese pedido
    // pisa cualquier otro highlight (drag/hover/evolución/retirada): los slots
    // que cumplen el contrato del catálogo se prenden y todos los demás
    // quedan en `invalid` para que el click claramente caiga en el correcto.
    const pendingTrainer = this._pendingBoardTargetTrainer();
    if (pendingTrainer !== null) {
      return normalizeSlotIds(
        boardTargetSlotsForTrainer(pendingTrainer, {
          myActive: this.myActive(),
          myBench: this.myBench(),
          opponentActive: this.opponentActive(),
          opponentBench: this.opponentBench(),
        }),
      );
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
      // #402 — Al arrastrar un Trainer con `mode: 'board'`, prendemos los
      // slots elegibles del lado que toca antes incluso de soltar para que el
      // usuario sepa adónde puede ir.
      const draggingSpec = TRAINER_EFFECT_CATALOG[active.id];
      if (draggingSpec?.mode === 'board') {
        return normalizeSlotIds(
          boardTargetSlotsForTrainer(active, {
            myActive: this.myActive(),
            myBench: this.myBench(),
            opponentActive: this.opponentActive(),
            opponentBench: this.opponentBench(),
          }),
        );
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

  /** #464 Cat. A — el modal de la carta activa indica que el ataque necesita elegir banca rival. */
  protected onBenchTargetAttackRequested(attack: AttackView): void {
    const hasOppBench = this.opponentBench().some((s) => s !== null);
    if (!hasOppBench) {
      this.actions.dispatch(new AttackCommand(attack.name, []));
      return;
    }
    this._pendingBenchTargetAttack.set(attack);
    this.toasts.show('Seleccioná un Pokémon de la banca rival para atacar', 'info');
  }

  private cancelBenchTargetAttack(): void {
    this._pendingBenchTargetAttack.set(null);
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
    if (this._pendingDeckTargetTrainer() !== null) {
      this.exitDeckTargetMode();
      handled = true;
    }
    if (this._pendingDiscardTargetTrainer() !== null) {
      this.exitDiscardTargetMode();
      handled = true;
    }
    if (this._pendingBoardTargetTrainer() !== null) {
      this.exitBoardTargetMode();
      handled = true;
    }
    if (this.previewOpen()) {
      this.previewCard.set(null);
      handled = true;
    }
    this.playerHandRef()?.clearSelection();
    if (this._pendingBenchTargetAttack() !== null) {
      this.cancelBenchTargetAttack();
      handled = true;
    }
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
    const insideDiscardPile =
      target instanceof Element && target.closest('app-discard-pile') !== null;
    const insideDiscardPreview =
      target instanceof Element && target.closest('app-discard-preview') !== null;

    if (!insideHand && !insideTargetSlot) {
      this.playerHandRef()?.clearSelection();
    }

    // #402 — Click fuera del board/descarte cancela el modo selección de
    // Trainer en curso (board o discard). El click DENTRO de un slot/carta
    // se maneja en sus handlers específicos (no cancelar dos veces).
    const inAnyValidTarget = insideTargetSlot || insideDiscardPile || insideDiscardPreview;
    if (this._pendingBoardTargetTrainer() !== null && !inAnyValidTarget) {
      this.exitBoardTargetMode();
    }
    if (this._pendingDiscardTargetTrainer() !== null && !inAnyValidTarget) {
      this.exitDiscardTargetMode();
    }

    if (this._pendingBenchTargetAttack() !== null && !insideTargetSlot) {
      this.cancelBenchTargetAttack();
    }
    if (this.targetHighlightsActive() && !insideTargetSlot
        && this._pendingBoardTargetTrainer() === null
        && this._pendingBenchTargetAttack() === null) {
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
    // #402 — Cerrar la preview durante un Max Revive pendiente cancela la
    // selección (la carta vuelve a la mano). Sin pendiente, el slot se
    // limpia normalmente.
    if (this._pendingDiscardTargetTrainer() !== null) {
      this.exitDiscardTargetMode();
      return;
    }
    this._openDiscard.set(null);
  }

  /**
   * #402 — El usuario eligió una carta del descarte propio como target del
   * Trainer en curso (Max Revive). Despacha el PLAY_TRAINER con el
   * `discardTargetCardId` correspondiente y cierra el modo selección.
   */
  protected onDiscardCardSelected(card: CardView): void {
    const pending = this._pendingDiscardTargetTrainer();
    if (pending === null) return;
    this.showPlayedTrainer(pending, 'player-tool');
    this.actions.dispatch(new PlayTrainerCommand(pending.id, [], card.id));
    this._pendingDiscardTargetTrainer.set(null);
    this._openDiscard.set(null);
  }

  /**
   * #402 — Estado visual del slot del descarte propio durante un Max Revive
   * pendiente: pulsa en dorado para indicar dónde tocar.
   */
  protected readonly playerDiscardPileTargetState = computed<'valid' | null>(() =>
    this._pendingDiscardTargetTrainer() !== null ? 'valid' : null,
  );

  /**
   * #402 — Ids de cartas elegibles cuando la preview corresponde al descarte
   * propio Y hay un Trainer discard-mode en curso. `null` en cualquier otro
   * caso, que en el componente significa "modo lectura".
   */
  protected readonly discardEligibleIds = computed<readonly string[] | null>(() => {
    const pending = this._pendingDiscardTargetTrainer();
    if (pending === null) return null;
    if (this._openDiscard() !== 'player') return null;
    return discardEligibleIdsForTrainer(pending, this.playerDiscardPile());
  });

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
    // #464 Cat. A — bench target damage: el atacante elige un slot de banca rival.
    const pendingBenchAttack = this._pendingBenchTargetAttack();
    if (pendingBenchAttack !== null) {
      if (!slot.startsWith('opponent-bench-')) return;
      event.stopPropagation();
      const index = Number.parseInt(slot.slice('opponent-bench-'.length), 10);
      if (Number.isNaN(index) || this.opponentBench()[index] == null) return;
      const ref = buildOppBenchTargetRef(index, this.youSlot());
      this.actions.dispatch(new AttackCommand(pendingBenchAttack.name, [ref]));
      this.cancelBenchTargetAttack();
      return;
    }
    // #438 — Si el motor está esperando que promueva tras un KO/Cassius, el
    // único tap aceptado es sobre un bench propio ocupado.
    if (this.youNeedsReplacement()) {
      if (!slot.startsWith('player-bench-')) return;
      event.stopPropagation();
      const index = Number.parseInt(slot.slice('player-bench-'.length), 10);
      if (Number.isNaN(index) || this.myBench()[index] == null) return;
      this.actions.dispatch(new PromoteCommand(index));
      return;
    }
    // #464 — Forced switch: misma mecánica de tap → PromoteCommand.
    if (this.youNeedsForcedSwitch()) {
      if (!slot.startsWith('player-bench-')) return;
      event.stopPropagation();
      const index = Number.parseInt(slot.slice('player-bench-'.length), 10);
      if (Number.isNaN(index) || this.myBench()[index] == null) return;
      this.actions.dispatch(new PromoteCommand(index));
      return;
    }
    // #402 — Trainer board-mode en curso: si el slot está dentro de los
    // eligibles, despacha el PLAY_TRAINER con ese target; si no, ignora
    // (el highlight ya muestra que no es válido).
    const pendingTrainer = this._pendingBoardTargetTrainer();
    if (pendingTrainer !== null) {
      if (!this.validTargetSet().has(slot)) return;
      const ref = slotIdToBoardTargetRef(slot, this.youSlot());
      if (ref === null) return;
      event.stopPropagation();
      this.showPlayedTrainer(pendingTrainer, 'player-tool');
      this.actions.dispatch(new PlayTrainerCommand(pendingTrainer.id, [ref]));
      this._pendingBoardTargetTrainer.set(null);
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

    const mode = trainerTargetMode(card);

    if (mode === 'board') {
      // #402 — Si soltaron la carta directamente sobre un slot eligible,
      // despachamos sin pasar por el modo de selección (atajo de UX). Si
      // cayó en un slot inválido o en `player-tool` (drop genérico),
      // entramos al modo highlight + click.
      const directRef = slotIdToBoardTargetRef(slot, this.youSlot());
      if (directRef !== null && this.isBoardTargetSlotForCard(card, slot)) {
        this.showPlayedTrainer(card, slot);
        this.actions.dispatch(new PlayTrainerCommand(card.id, [directRef]));
        return;
      }
      // #535 — Si la carta no tiene targets válidos en el estado actual,
      // avisamos al jugador con un toast y NO entramos al modo selección, así
      // la carta vuelve sola a la mano sin que el jugador tenga que tappear
      // afuera para cancelar.
      const blockedReason = this.boardTrainerBlockedReason(card);
      if (blockedReason !== null) {
        this.toasts.show(blockedReason, 'warning');
        return;
      }
      this.enterBoardTargetMode(card);
      return;
    }

    if (mode === 'discard') {
      this.enterDiscardTargetMode(card);
      return;
    }

    if (mode === 'deck') {
      this.enterDeckTargetMode(card);
      return;
    }

    const command = buildHandCommand(card, slot);
    if (command === null) return;
    if (command instanceof PlayTrainerCommand) {
      this.showPlayedTrainer(card, slot);
    }
    this.actions.dispatch(command);
  }

  /**
   * #402 — `true` cuando `slot` está dentro de los targets elegibles del
   * Trainer board-mode `card` para el estado actual del tablero.
   */
  private isBoardTargetSlotForCard(card: CardView, slot: SlotId): boolean {
    const slots = boardTargetSlotsForTrainer(card, {
      myActive: this.myActive(),
      myBench: this.myBench(),
      opponentActive: this.opponentActive(),
      opponentBench: this.opponentBench(),
    });
    return slots.includes(slot);
  }

  /**
   * #535 — Devuelve el motivo por el cual una carta board-mode no se puede
   * jugar en el estado actual (cero targets elegibles), o `null` si tiene al
   * menos un target válido. El mensaje se muestra en un toast y la carta vuelve
   * sola a la mano. Se centraliza acá para no diluir la regla en
   * `dispatchFromCard`.
   */
  private boardTrainerBlockedReason(card: CardView): string | null {
    const slots = boardTargetSlotsForTrainer(card, {
      myActive: this.myActive(),
      myBench: this.myBench(),
      opponentActive: this.opponentActive(),
      opponentBench: this.opponentBench(),
    });
    if (slots.length > 0) return null;
    // xy1-115 (Cassius): el único motivo posible es no tener Banca para
    // promover el reemplazo del Activo (las demás eligibilidades ya pasan).
    if (card.id === 'xy1-115') {
      return 'No podés jugar a Cassius: necesitás un Pokémon en la Banca para reemplazar al Activo.';
    }
    return 'No hay un Pokémon válido para jugar esta carta.';
  }

  /**
   * #402 — Entra al modo "elegí target en el tablero": guarda la carta como
   * pendiente y la oculta de la mano para que sea claro que está en cola.
   * Los highlights se activan automáticamente vía `normalizedValidTargets`.
   */
  private enterBoardTargetMode(card: CardView): void {
    this.exitDiscardTargetMode();
    this.previewCard.set(null);
    this.playerHandRef()?.clearSelection();
    this.hideHandCard(card.id);
    this._pendingBoardTargetTrainer.set(card);
  }

  private exitBoardTargetMode(): void {
    const pending = this._pendingBoardTargetTrainer();
    if (pending === null) return;
    this.restoreHandCard(pending.id);
    this._pendingBoardTargetTrainer.set(null);
  }

  /**
   * #402 — Entra al modo "elegí carta del descarte" (Max Revive): oculta la
   * carta, marca la pila como target activo y auto-abre la preview en modo
   * selección con los ids elegibles.
   */
  private enterDiscardTargetMode(card: CardView): void {
    this.exitBoardTargetMode();
    this.previewCard.set(null);
    this.playerHandRef()?.clearSelection();
    this.hideHandCard(card.id);
    this._pendingDiscardTargetTrainer.set(card);
    this._openDiscard.set('player');
  }

  private exitDiscardTargetMode(): void {
    const pending = this._pendingDiscardTargetTrainer();
    if (pending === null) return;
    this.restoreHandCard(pending.id);
    this._pendingDiscardTargetTrainer.set(null);
    if (this._openDiscard() === 'player') {
      this._openDiscard.set(null);
    }
  }

  private enterDeckTargetMode(card: CardView): void {
    this.exitBoardTargetMode();
    this.exitDiscardTargetMode();
    this.previewCard.set(null);
    this.playerHandRef()?.clearSelection();
    this.hideHandCard(card.id);
    this._pendingDeckTargetTrainer.set(card);
    const matchId = this.matchState.activeMatchId();
    if (matchId === null) return;
    const expectedId = card.id;
    this.deckService
      .getEligibleCards(matchId, card.id)
      .pipe(takeUntilDestroyed(this.destroyRef))
      .subscribe({
        next: (cards) => {
          // Guard: descarta respuestas tardías si el jugador ya cambió de entrenador.
          if (this._pendingDeckTargetTrainer()?.id === expectedId) {
            this.deckEligibleCards.set(cards);
          }
        },
        error: () => {
          this.exitDeckTargetMode();
          this.toasts.show('No se pudo cargar el mazo. Intentá de nuevo.', 'error');
        },
      });
  }

  protected exitDeckTargetMode(): void {
    const pending = this._pendingDeckTargetTrainer();
    if (pending === null) return;
    this.restoreHandCard(pending.id);
    this._pendingDeckTargetTrainer.set(null);
    this.deckEligibleCards.set([]);
  }

  protected onDeckCardsConfirmed(ids: readonly string[]): void {
    const pending = this._pendingDeckTargetTrainer();
    if (pending === null) return;
    // enterDeckTargetMode ya ocultó la carta (count +1). showPlayedTrainer la
    // oculta otra vez; compensamos con un restore previo para quedar en count=1
    // y no esconder copias adicionales de la misma carta que estén en mano.
    this.restoreHandCard(pending.id);
    this.showPlayedTrainer(pending, 'player-tool');
    this.actions.dispatch(new PlayTrainerCommand(pending.id, [], undefined, [...ids]));
    this._pendingDeckTargetTrainer.set(null);
    this.deckEligibleCards.set([]);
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
  protected readonly playerStatusEffect = computed(() => {
    const effectCue = this.statusEffect();
    return effectCue?.target === 'player' ? effectCue.condition : null;
  });
  protected readonly opponentStatusEffect = computed(() => {
    const effectCue = this.statusEffect();
    return effectCue?.target === 'opponent' ? effectCue.condition : null;
  });
  protected readonly playerDamageText = computed(() => {
    const amount = this.playerDamage();
    return amount === null ? null : `−${amount}`;
  });
  protected readonly opponentDamageText = computed(() => {
    const amount = this.opponentDamage();
    return amount === null ? null : `−${amount}`;
  });
  protected readonly playerAttackEffect = computed(() => {
    const effectCue = this.attackEffect();
    return effectCue?.target === 'player' ? effectCue.elementType : null;
  });
  protected readonly opponentAttackEffect = computed(() => {
    const effectCue = this.attackEffect();
    return effectCue?.target === 'opponent' ? effectCue.elementType : null;
  });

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


  private showPlayedTrainer(card: CardView, slot: SlotId): void {
    this.clearPlayedTrainerTimer();
    this.hideHandCard(card.id);
    this.previousPlayerDiscardTop.set(this.playerDiscardTop());
    this.optimisticPlayerDiscardTop.set(null);
    this.playedTrainerCard.set(card);
    this.playedTrainerSlot.set(slot);
    this.playedTrainerClearHandle = setTimeout(() => {
      this.restoreHandCard(card.id);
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

  private clearStatusEffectTimer(): void {
    if (this.statusEffectClearHandle !== null) {
      clearTimeout(this.statusEffectClearHandle);
      this.statusEffectClearHandle = null;
    }
  }

  /**
   * #502 — Muestra el `−N` sobre el activo del lado dado y lo limpia tras la
   * animación. Reinicia el timer si llega otro golpe al mismo lado (re-trigger).
   */
  private setDamageFeedback(side: 'player' | 'opponent', amount: number): void {
    if (side === 'player') {
      if (this.playerDamageClearHandle !== null) clearTimeout(this.playerDamageClearHandle);
      this.playerDamage.set(amount);
      this.playerDamageClearHandle = setTimeout(() => {
        this.playerDamage.set(null);
        this.playerDamageClearHandle = null;
      }, FLOATING_TEXT_DURATION_MS + 50);
    } else {
      if (this.opponentDamageClearHandle !== null) clearTimeout(this.opponentDamageClearHandle);
      this.opponentDamage.set(amount);
      this.opponentDamageClearHandle = setTimeout(() => {
        this.opponentDamage.set(null);
        this.opponentDamageClearHandle = null;
      }, FLOATING_TEXT_DURATION_MS + 50);
    }
  }

  private clearDamageFeedbackTimers(): void {
    if (this.playerDamageClearHandle !== null) {
      clearTimeout(this.playerDamageClearHandle);
      this.playerDamageClearHandle = null;
    }
    if (this.opponentDamageClearHandle !== null) {
      clearTimeout(this.opponentDamageClearHandle);
      this.opponentDamageClearHandle = null;
    }
  }

  private clearAttackEffectTimer(): void {
    if (this.attackEffectClearHandle !== null) {
      clearTimeout(this.attackEffectClearHandle);
      this.attackEffectClearHandle = null;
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

/**
 * #402 — Mode del catálogo de cartas de Entrenador. Devuelve `null` cuando la
 * carta no está catalogada (las cartas no implementadas siguen el flujo
 * histórico de `buildHandCommand`).
 */
export function trainerTargetMode(card: CardView): TargetMode | null {
  return TRAINER_EFFECT_CATALOG[card.id]?.mode ?? null;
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

  // xy1-129 — Team Flare Grunt: descarta una Energía del Pokémon Activo rival.
  // Solo aplica si el target tiene energía adjunta para descartar.
  if (card.id === 'xy1-129' && pokemon.energyCount === 0) {
    return 'Ese Pokemon no tiene Energia para descartar.';
  }

  return null;
}

/**
 * #402 — Slots elegibles para una carta de Entrenador con `mode: 'board'`.
 * Lee el lado (self/opponent) del catálogo y filtra por elegibilidad fina.
 */
export interface BoardTargetingState {
  readonly myActive: PokemonSlotView | null;
  readonly myBench: readonly (PokemonSlotView | null)[];
  readonly opponentActive: PokemonSlotView | null;
  readonly opponentBench: readonly (PokemonSlotView | null)[];
}

export function boardTargetSlotsForTrainer(
  card: CardView,
  state: BoardTargetingState,
): readonly SlotId[] {
  const spec = TRAINER_EFFECT_CATALOG[card.id];
  if (spec?.mode !== 'board') return [];
  const side = spec.side ?? 'self';
  const owner: 'player' | 'opponent' = side === 'self' ? 'player' : 'opponent';
  const active = side === 'self' ? state.myActive : state.opponentActive;
  const bench = side === 'self' ? state.myBench : state.opponentBench;

  const slots: SlotId[] = [];
  // #535 — Cassius sobre el Activo propio queda inválido si no hay Pokémon de
  // Banca para promover el reemplazo: mandaríamos al Activo al mazo y el juego
  // se quedaría sin Pokémon en juego ni reemplazo posible. El BE rechaza la
  // jugada igual; acá solo cortamos el affordance para no ofrecer un target
  // que no se puede resolver.
  const activeBlockedByEmptyBench =
    card.id === 'xy1-115' &&
    side === 'self' &&
    BOARD_BENCH_INDEXES.every((index) => (bench[index] ?? null) === null);
  if (
    active !== null &&
    !activeBlockedByEmptyBench &&
    trainerTargetInvalidReason(card, active) === null
  ) {
    slots.push(activeSlotId(owner));
  }
  BOARD_BENCH_INDEXES.forEach((index) => {
    const slot = bench[index] ?? null;
    if (slot !== null && trainerTargetInvalidReason(card, slot) === null) {
      slots.push(benchSlotId(owner, index));
    }
  });
  return slots;
}

/**
 * #402 — Mapea un `SlotId` del board (activo o banca, propio o rival) a un
 * `TargetRef` que el BE entiende. Devuelve `null` para slots que no son
 * targets válidos de Pokémon (tool, estadio).
 */
export function slotIdToBoardTargetRef(slot: SlotId, youSlot: 1 | 2): TargetRef | null {
  if (slot === 'shared-stadium' || slot === 'player-tool' || slot === 'opponent-tool') {
    return null;
  }
  const isPlayer = slot.startsWith('player-');
  const owner: 1 | 2 = isPlayer ? youSlot : ((youSlot === 1 ? 2 : 1) as 1 | 2);
  if (slot === 'player-active' || slot === 'opponent-active') {
    return { ownerSlot: owner, position: { slot: 'ACTIVE', benchIndex: 0 } };
  }
  const benchMatch = slot.match(/-bench-(\d)$/);
  if (benchMatch) {
    return {
      ownerSlot: owner,
      position: { slot: 'BENCH', benchIndex: Number(benchMatch[1]) },
    };
  }
  return null;
}

/**
 * #402 — Ids de cartas del descarte propio elegibles como target. Para Max
 * Revive solo cuentan las Pokémon. Otras cartas con `mode: 'discard'` deberán
 * extender el switch cuando se implementen.
 */
export function discardEligibleIdsForTrainer(
  card: CardView,
  pile: readonly CardView[],
): readonly string[] {
  if (card.id === 'xy1-120') {
    return pile
      .filter((c) => c.kind.toUpperCase().startsWith('POKEMON_'))
      .map((c) => c.id);
  }
  return [];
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

/** Construye el TargetRef para un slot de banca del rival. */
function buildOppBenchTargetRef(benchIndex: number, youSlot: 1 | 2): TargetRef {
  const oppSlot: 1 | 2 = youSlot === 1 ? 2 : 1;
  return {
    ownerSlot: oppSlot,
    position: { slot: 'BENCH', benchIndex },
  };
}
