import { ComponentFixture, TestBed, fakeAsync, tick } from '@angular/core/testing';
import { computed, signal } from '@angular/core';
import { BehaviorSubject, Subject, of, throwError } from 'rxjs';

import { MatchService } from '../../../core/services/match.service';
import { MatchStateService } from '../../../core/services/match-state.service';
import { SoundService } from '../../../core/services/sound.service';
import { GbaToastService } from '../../../shared/ui-gba/gba-toast/gba-toast.service';
import type { ActionRejected } from '../domain/action-rejected';
import type { CoinFlipForEffectEvent, CoinFlipResolvedEvent, PlayCardEvent } from '../domain/match-event';
import { PlayerActionService } from '../application/player-action.service';
import {
  AttachEnergyCommand,
  EndTurnCommand,
  EvolveCommand,
  PlaceBasicCommand,
  PlayTrainerCommand,
  PromoteCommand,
  RetreatCommand,
  type PlayerActionCommand,
} from '../application/commands';
import { BOARD_EMPTY_FIXTURE } from './board.empty.fixture';
import { BOARD_MIDGAME_FIXTURE } from './board.midgame.fixture';
import type { CardView, PokemonSlotView } from './board.models';
import {
  MatchBoard,
  PLAYED_TRAINER_VISIBLE_MS,
  boardTargetSlotsForTrainer,
  buildHandCommand,
  buildSetupCommand,
  discardEligibleIdsForTrainer,
  slotIdToBoardTargetRef,
  trainerTargetMode,
  validEvolutionSlots,
  validSlotsForCard,
} from './match-board';
import { PlaceActiveSetupCommand } from '../application/commands/place-active-setup.command';
import { PlaceBenchSetupCommand } from '../application/commands/place-bench-setup.command';
import { MatchBoardFacadeService } from './match-board.facade';
import { PointerCoarseDetector } from './player-hand/pointer-coarse-detector';
import type { SlotId } from './target-slot';
import type { PendingDeckSearch, TurnPhaseName } from '../domain/match-state';
import type { AttackEffectCue, DamageFeedbackCue, StatusEffectCue } from './match-board.facade';

/**
 * Stubs por default para `MatchBoardFacadeService` cuando un describe no quiere
 * armar un `StubFacade` completo. Cada stream emite el valor "vacío" típico de
 * antes del primer frame del WS. Los tests sobrescriben solo los streams que
 * les interesan via `{ ...NULL_FACADE, miStream$: of(...) }`.
 */
const NULL_FACADE: Partial<MatchBoardFacadeService> = {
  myHand$: of([]),
  myDiscardTop$: of(null),
  myActivePokemon$: of(null),
  myBench$: of([]),
  myPrizeCount$: of(0),
  myDeckCount$: of(0),
  myPrizesTaken$: of(0),
  opponentActivePokemon$: of(null),
  opponentBench$: of([]),
  opponentHandCount$: of(0),
  opponentDiscardTop$: of(null),
  myDiscardPile$: of([]),
  opponentDiscardPile$: of([]),
  playCardEvent$: new Subject(),
  opponentPrizeCount$: of(6),
  opponentDeckCount$: of(0),
  opponentPrizesTaken$: of(0),
  isMyTurn$: of(false),
  matchStatus$: of('WAITING'),
  isMatchFinished$: of(false),
  matchOutcome$: of(null),
  matchEndReason$: of(null),
  actionLog$: of([]),
  myUsername$: of('Tú'),
  opponentUsername$: of('Rival'),
  currentTurn$: of(null),
  setupPhase$: of(null),
  setupConfirmed$: of(false),
  mulliganBonusAvailable$: of(null),
  myMulligansDeclared$: of([]),
  sharedStadium$: of(null),
  youSlot$: of(1 as 1 | 2),
  coinFlipChooserSlot$: of(null),
  coinFlipWinnerSlot$: of(null),
  youNeedsReplacement$: of(false),
  opponentNeedsReplacement$: of(false),
  youNeedsPrizeSelection$: of(false),
  opponentNeedsPrizeSelection$: of(false),
  youNeedsForcedSwitch$: of(false),
  opponentNeedsForcedSwitch$: of(false),
  pendingDeckSearch$: of(null),
  myRetreatedThisTurn$: of(false),
  suddenDeathRound$: new Subject<number>(),
  coinFlipForEffect$: new Subject<CoinFlipForEffectEvent>(),
  coinFlipSetup$: new Subject<CoinFlipResolvedEvent>(),
  statusEffect$: new Subject<StatusEffectCue>(),
  damageFeedback$: new Subject<DamageFeedbackCue>(),
  attackEffect$: new Subject<AttackEffectCue>(),
  leaveMatch: jasmine.createSpy('leaveMatch'),
};

function makeCard(overrides: Partial<CardView> = {}): CardView {
  return {
    id: 'card-1',
    name: 'Charmander',
    kind: 'POKEMON_BASICO',
    elementType: 'fire',
    hp: 70,
    weaknessType: null,
    resistanceType: null,
    retreatCost: null,
    evolvesFrom: null,
    imageUrl: 'https://images.pokemontcg.io/xy1/card-1_hires.png',
    attacks: [],
    ...overrides,
  };
}

function makePokemonSlot(overrides: Partial<PokemonSlotView> = {}): PokemonSlotView {
  return {
    card: makeCard({ id: 'p-slot', name: 'Bulbasaur', kind: 'POKEMON_BASICO' }),
    maxHp: 70,
    currentHp: 70,
    damage: 0,
    attachedEnergies: [],
    energyCount: 0,
    attachedTool: null,
    conditions: [],
    enteredPlayThisTurn: false,
    ...overrides,
  };
}

class StubFacade {
  readonly myHand$ = new BehaviorSubject<CardView[]>([]);
  readonly myDiscardTop$ = new BehaviorSubject<CardView | null>(null);
  readonly isMyTurn$ = new BehaviorSubject<boolean>(true);
  readonly myActivePokemon$ = new BehaviorSubject<PokemonSlotView | null>(null);
  readonly opponentActivePokemon$ = new BehaviorSubject<PokemonSlotView | null>(null);
  readonly myPrizesTaken$ = new BehaviorSubject<number>(0);
  readonly opponentPrizesTaken$ = new BehaviorSubject<number>(0);
  readonly opponentHandCount$ = new BehaviorSubject<number>(0);
  readonly opponentDiscardTop$ = new BehaviorSubject<CardView | null>(null);
  readonly myDiscardPile$ = new BehaviorSubject<CardView[]>([]);
  readonly opponentDiscardPile$ = new BehaviorSubject<CardView[]>([]);
  readonly playCardEvent$ = new Subject<PlayCardEvent>();
  readonly myPrizeCount$ = new BehaviorSubject<number>(6);
  readonly opponentPrizeCount$ = new BehaviorSubject<number>(6);
  readonly myDeckCount$ = new BehaviorSubject<number>(0);
  readonly opponentDeckCount$ = new BehaviorSubject<number>(0);
  readonly currentTurn$ = new BehaviorSubject<{
    turnNumber: number;
    phase: TurnPhaseName;
  } | null>(null);
  readonly setupPhase$ = new BehaviorSubject<string | null>(null);
  readonly setupConfirmed$ = new BehaviorSubject<boolean>(false);
  readonly mulliganBonusAvailable$ = new BehaviorSubject<number | null>(null);
  readonly myMulligansDeclared$ = of([]);
  readonly myUsername$ = of('Tú');
  readonly opponentUsername$ = of('Rival');
  readonly myBench$ = new BehaviorSubject<(PokemonSlotView | null)[]>([]);
  readonly opponentBench$ = of([] as PokemonSlotView[]);
  readonly matchStatus$ = of('WAITING' as const);
  readonly isMatchFinished$ = of(false);
  readonly matchOutcome$ = of(null);
  readonly matchEndReason$ = of(null);
  readonly actionLog$ = of([]);
  readonly sharedStadium$ = of(null);
  readonly youSlot$ = of(1 as 1 | 2);
  readonly coinFlipChooserSlot$ = of(null);
  readonly coinFlipWinnerSlot$ = of(null);
  readonly youNeedsReplacement$ = new BehaviorSubject<boolean>(false);
  readonly opponentNeedsReplacement$ = new BehaviorSubject<boolean>(false);
  readonly youNeedsPrizeSelection$ = new BehaviorSubject<boolean>(false);
  readonly opponentNeedsPrizeSelection$ = new BehaviorSubject<boolean>(false);
  readonly youNeedsForcedSwitch$ = new BehaviorSubject<boolean>(false);
  readonly opponentNeedsForcedSwitch$ = new BehaviorSubject<boolean>(false);
  readonly pendingDeckSearch$ = new BehaviorSubject<PendingDeckSearch | null>(null);
  readonly myRetreatedThisTurn$ = new BehaviorSubject<boolean>(false);
  readonly suddenDeathRound$ = new Subject<number>();
  readonly coinFlipForEffect$ = new Subject<CoinFlipForEffectEvent>();
  readonly coinFlipSetup$ = new Subject<CoinFlipResolvedEvent>();
  readonly statusEffect$ = new Subject<StatusEffectCue>();
  readonly damageFeedback$ = new Subject<DamageFeedbackCue>();
  readonly attackEffect$ = new Subject<AttackEffectCue>();
  readonly leaveMatch = jasmine.createSpy('leaveMatch');
}

class StubPlayerActions {
  private readonly _pending = signal(false);
  readonly pending = this._pending.asReadonly();
  readonly dispatch = jasmine.createSpy('dispatch');
  setPending(value: boolean): void {
    this._pending.set(value);
  }
}

class FakeCoarseDetector {
  readonly _isCoarse = signal(false);
  readonly isCoarse = this._isCoarse.asReadonly();
}

class StubMatchService {
  surrender = jasmine.createSpy('surrender').and.returnValue(of({
    id: 0,
    status: 'FINISHED',
    winner: 0,
    endReason: '',
  }));
}

class StubMatchState {
  private readonly _activeMatchId = signal<number | null>(42);
  readonly activeMatchId = this._activeMatchId.asReadonly();
  readonly isConnected = computed(() => this._activeMatchId() !== null);
  readonly errors$ = new Subject<ActionRejected>();
  setActiveMatchId(id: number | null): void {
    this._activeMatchId.set(id);
  }
}

class StubToasts {
  readonly show = jasmine.createSpy('show');
  // El componente <gba-toast/> ahora vive dentro del template de MatchBoard y
  // lee la cola del servicio como signal — el stub la expone vacía.
  readonly toasts = signal<never[]>([]).asReadonly();
  readonly dismiss = jasmine.createSpy('dismiss');
}

class StubSoundService {
  private readonly _enabled = signal(true);
  readonly enabled = this._enabled.asReadonly();
  readonly toggle = jasmine.createSpy('toggle').and.callFake(() => {
    this._enabled.set(!this._enabled());
  });
}

describe('MatchBoard (MB-01 + MB-02 + MB-03)', () => {
  let fixture: ComponentFixture<MatchBoard>;
  let facade: StubFacade;
  let actions: StubPlayerActions;
  let coarse: FakeCoarseDetector;
  let matchService: StubMatchService;
  let matchState: StubMatchState;
  let toasts: StubToasts;

  beforeEach(() => {
    facade = new StubFacade();
    actions = new StubPlayerActions();
    coarse = new FakeCoarseDetector();
    matchService = new StubMatchService();
    matchState = new StubMatchState();
    toasts = new StubToasts();

    TestBed.configureTestingModule({
      imports: [MatchBoard],
      providers: [
        { provide: MatchBoardFacadeService, useValue: facade },
        { provide: PlayerActionService, useValue: actions },
        { provide: PointerCoarseDetector, useValue: coarse },
        { provide: MatchService, useValue: matchService },
        { provide: MatchStateService, useValue: matchState },
        { provide: GbaToastService, useValue: toasts },
        { provide: SoundService, useClass: StubSoundService },
      ],
    });
    fixture = TestBed.createComponent(MatchBoard);
    fixture.detectChanges();
  });

  function el(testId: string): HTMLElement | null {
    return fixture.nativeElement.querySelector(`[data-testid="${testId}"]`);
  }

  function slotById(slotId: SlotId): HTMLElement {
    return fixture.nativeElement.querySelector(`[data-slot="${slotId}"]`);
  }

  function setValidTargets(validTargets: readonly SlotId[]): void {
    fixture.componentRef.setInput('validTargets', validTargets);
    fixture.detectChanges();
  }

  function setHand(cards: readonly CardView[]): void {
    facade.myHand$.next([...cards]);
    fixture.detectChanges();
  }

  function handCardEls(): HTMLElement[] {
    return Array.from(
      fixture.nativeElement.querySelectorAll('[data-slot="player-hand-card"]'),
    );
  }

  // ---------------------------------------------------------------------------
  // MB-01 — Esqueleto.
  // ---------------------------------------------------------------------------

  it('se monta y expone el contenedor raíz del tablero', () => {
    expect(el('match-board')).not.toBeNull();
  });

  it('arranca con `state()` en null (sin frame del WS todavía)', () => {
    expect(fixture.componentInstance.state()).toBeNull();
  });

  it('expone las tres regiones del root grid (board, side, hand)', () => {
    expect(el('match-board-board')).not.toBeNull();
    expect(el('match-board-side')).not.toBeNull();
    expect(el('match-board-hand')).not.toBeNull();
  });

  it('dibuja las 9 celdas del board grid 3×3 mirror', () => {
    const cells = Array.from<HTMLElement>(
      fixture.nativeElement.querySelectorAll('[data-board-cell]'),
    ).map((node) => node.dataset['boardCell']);
    expect(cells.length).toBe(9);
  });

  it('marca las celdas de la fila 2 como eje central del espejo', () => {
    expect(fixture.nativeElement.querySelectorAll('.match-board__cell--seam').length).toBe(3);
  });

  it('renderiza la pokébola watermark detrás del board', () => {
    const pokeball = el('match-board-pokeball');
    expect(pokeball?.getAttribute('aria-hidden')).toBe('true');
  });

  it('pone 5 slots en la banca de cada jugador (RF-01)', () => {
    expect(el('match-board-player-bench')?.querySelectorAll('gba-slot-empty').length).toBe(5);
    expect(el('match-board-opponent-bench')?.querySelectorAll('gba-slot-empty').length).toBe(5);
  });

  it('asigna ids visuales únicos a los slots targeteables del tablero', () => {
    const ids = Array.from<HTMLElement>(
      fixture.nativeElement.querySelectorAll('.match-board__target-slot'),
    ).map((node) => node.dataset['slot']);
    expect(ids).toContain('player-active');
    expect(ids).toContain('player-bench-0');
    expect(ids).toContain('shared-stadium');
    expect(new Set(ids).size).toBe(ids.length);
  });

  // ---------------------------------------------------------------------------
  // Highlights de targets.
  // ---------------------------------------------------------------------------

  it('mantiene los highlights apagados cuando no hay selección activa', () => {
    expect(slotById('player-active').dataset['targetState']).toBe('idle');
    expect(slotById('opponent-active').dataset['targetState']).toBe('idle');
  });

  it('ilumina targets válidos y atenúa slots inválidos', () => {
    setValidTargets(['player-active', 'opponent-bench-2']);
    expect(slotById('player-active').classList).toContain('match-board__target-slot--valid');
    expect(slotById('opponent-bench-2').classList).toContain('match-board__target-slot--valid');
    expect(slotById('player-bench-0').classList).toContain('match-board__target-slot--invalid');
  });

  it('deduplica los targets recibidos antes de calcular highlights', () => {
    setValidTargets(['player-active', 'player-active']);
    expect(slotById('player-active').dataset['targetState']).toBe('valid');
  });

  it('no emite cancelación al clickear slots cuando hay selección activa', () => {
    let cancelled = 0;
    fixture.componentInstance.targetSelectionCancelled.subscribe(() => cancelled++);
    setValidTargets(['player-active']);
    slotById('player-active').click();
    fixture.detectChanges();
    expect(cancelled).toBe(0);
  });

  it('emite cancelación al clickear fuera de los slots con selección activa', () => {
    let cancelled = 0;
    fixture.componentInstance.targetSelectionCancelled.subscribe(() => cancelled++);
    setValidTargets(['player-active']);
    document.dispatchEvent(new MouseEvent('click', { bubbles: true }));
    fixture.detectChanges();
    expect(cancelled).toBe(1);
  });

  it('no emite cancelación por click cuando los highlights están apagados', () => {
    let cancelled = 0;
    fixture.componentInstance.targetSelectionCancelled.subscribe(() => cancelled++);
    document.dispatchEvent(new MouseEvent('click', { bubbles: true }));
    fixture.detectChanges();
    expect(cancelled).toBe(0);
  });

  it('drag de carta de evolución resalta el slot cuyo pokemon coincide y atenúa los demás', () => {
    const bulbasaur = makePokemonSlot({ card: makeCard({ name: 'Bulbasaur' }), enteredPlayThisTurn: false });
    facade.myActivePokemon$.next(bulbasaur);
    const ivysaur = makeCard({ kind: 'POKEMON_FASE_1', evolvesFrom: 'Bulbasaur' });
    fixture.detectChanges();

    // eslint-disable-next-line @typescript-eslint/no-explicit-any
    (fixture.componentInstance as any).onCardDragStarted(ivysaur);
    fixture.detectChanges();

    expect(slotById('player-active').dataset['targetState']).toBe('valid');
    expect(slotById('player-bench-0').dataset['targetState']).toBe('invalid');
  });

  it('drag de carta de evolución es case-insensitive al comparar nombres', () => {
    const weedle = makePokemonSlot({ card: makeCard({ name: 'weedle' }), enteredPlayThisTurn: false });
    facade.myActivePokemon$.next(weedle);
    const kakuna = makeCard({ kind: 'POKEMON_FASE_1', evolvesFrom: 'WEEDLE' });
    fixture.detectChanges();

    // eslint-disable-next-line @typescript-eslint/no-explicit-any
    (fixture.componentInstance as any).onCardDragStarted(kakuna);
    fixture.detectChanges();

    expect(slotById('player-active').dataset['targetState']).toBe('valid');
    expect(slotById('player-bench-0').dataset['targetState']).toBe('invalid');
  });

  it('emite cancelación con ESC cuando hay selección activa', () => {
    let cancelled = 0;
    fixture.componentInstance.targetSelectionCancelled.subscribe(() => cancelled++);
    setValidTargets(['player-active']);
    const event = new KeyboardEvent('keydown', { key: 'Escape', bubbles: true, cancelable: true });
    document.dispatchEvent(event);
    fixture.detectChanges();
    expect(cancelled).toBe(1);
    expect(event.defaultPrevented).toBeTrue();
  });

  // ---------------------------------------------------------------------------
  // MB-02 — Datos del facade (turno, HP, premios).
  // ---------------------------------------------------------------------------

  it('muestra "—" en el chip de turno antes del primer frame del WS', () => {
    const chip = el('match-board-turn-chip');
    expect(chip?.textContent?.trim()).toBe('—');
  });

  it('muestra "Turno N · FASE" cuando el facade emite currentTurn', () => {
    facade.currentTurn$.next({ turnNumber: 3, phase: 'MAIN' });
    fixture.detectChanges();
    expect(el('match-board-turn-chip')?.textContent?.trim()).toBe('Turno 3 · MAIN');
  });

  it('oculta el sufijo de fase cuando la fase es BETWEEN_TURNS', () => {
    facade.currentTurn$.next({ turnNumber: 2, phase: 'BETWEEN_TURNS' });
    fixture.detectChanges();
    expect(el('match-board-turn-chip')?.textContent?.trim()).toBe('Turno 2');
  });

  // ---------------------------------------------------------------------------
  // Mano del jugador — MB-03.
  // ---------------------------------------------------------------------------

  it('renderiza tantas cartas como las que emite myHand$ del facade', () => {
    setHand([makeCard({ id: 'a' }), makeCard({ id: 'b' }), makeCard({ id: 'c' })]);
    expect(handCardEls().length).toBe(3);
  });

  it('arranca sin cartas en la mano si el facade no emitió todavía', () => {
    expect(handCardEls().length).toBe(0);
  });

  it('abre el preview con la imagen real de la carta al clickear', () => {
    const card = makeCard({
      id: 'a',
      name: 'Bulbasaur',
      imageUrl: 'https://images.pokemontcg.io/xy1/1_hires.png',
    });
    setHand([card]);

    handCardEls()[0].click();
    fixture.detectChanges();

    const img = fixture.nativeElement.querySelector(
      '[data-testid="card-preview-image"]',
    ) as HTMLImageElement | null;
    expect(img?.getAttribute('src')).toBe('https://images.pokemontcg.io/xy1/1_hires.png');
    expect(img?.getAttribute('alt')).toBe('Bulbasaur');
  });

  it('abre el preview con placeholder cuando la carta no tiene imageUrl', () => {
    const card = makeCard({ id: 'a', name: 'Bulbasaur', imageUrl: '' });
    setHand([card]);

    handCardEls()[0].click();
    fixture.detectChanges();

    const name = fixture.nativeElement.querySelector('[data-testid="card-preview-name"]');
    expect(name?.textContent?.trim()).toBe('Bulbasaur');
  });

  it('cierra el preview cuando el overlay emite closed', () => {
    setHand([makeCard({ imageUrl: '' })]);
    handCardEls()[0].click();
    fixture.detectChanges();
    fixture.componentInstance.closePreview();
    fixture.detectChanges();
    expect(
      fixture.nativeElement.querySelector('[data-testid="card-preview-name"]'),
    ).toBeNull();
    expect(
      fixture.nativeElement.querySelector('[data-testid="card-preview-image"]'),
    ).toBeNull();
  });

  it('despacha PlaceBasicCommand cuando un POKEMON_BASICO cae sobre player-bench-2', () => {
    const card = makeCard({ id: 'p-bulba', kind: 'POKEMON_BASICO' });
    setHand([card]);
    fixture.componentInstance['onHandDrop']({ card, slot: 'player-bench-2' });

    expect(actions.dispatch).toHaveBeenCalledTimes(1);
    const command = actions.dispatch.calls.mostRecent().args[0] as PlayerActionCommand;
    expect(command).toBeInstanceOf(PlaceBasicCommand);
    expect(command.action).toEqual({ type: 'PLACE_BASIC', cardId: 'p-bulba', benchIndex: 2 });
  });

  it('despacha AttachEnergyCommand cuando una ENERGIA cae sobre player-active', () => {
    const card = makeCard({ id: 'e-fire', kind: 'ENERGIA_BASICA' });
    setHand([card]);
    fixture.componentInstance['onHandDrop']({ card, slot: 'player-active' });

    const command = actions.dispatch.calls.mostRecent().args[0] as PlayerActionCommand;
    expect(command).toBeInstanceOf(AttachEnergyCommand);
    expect(command.action).toEqual({
      type: 'ATTACH_ENERGY',
      energyCardId: 'e-fire',
      target: { slot: 'ACTIVE', benchIndex: 0 },
    });
  });

  it('despacha PlayTrainerCommand para ENTRENADOR_OBJETO soltado en player-tool', () => {
    const card = makeCard({ id: 't-potion', kind: 'ENTRENADOR_OBJETO' });
    setHand([card]);
    fixture.componentInstance['onHandDrop']({ card, slot: 'player-tool' });

    const command = actions.dispatch.calls.mostRecent().args[0] as PlayerActionCommand;
    expect(command).toBeInstanceOf(PlayTrainerCommand);
  });

  it('mantiene el Entrenador en el slot 3 segundos antes de limpiarlo', fakeAsync(() => {
    const card = makeCard({
      id: 't-potion',
      name: 'Pocion',
      kind: 'ENTRENADOR_OBJETO',
      imageUrl: '',
    });
    setHand([card]);

    fixture.componentInstance['onHandDrop']({ card, slot: 'player-tool' });
    fixture.detectChanges();

    expect(el('match-board-played-trainer-card')).not.toBeNull();
    expect(slotById('player-tool').textContent).toContain('Pocion');

    tick(PLAYED_TRAINER_VISIBLE_MS - 1);
    fixture.detectChanges();
    expect(el('match-board-played-trainer-card')).not.toBeNull();

    tick(1);
    fixture.detectChanges();
    expect(el('match-board-played-trainer-card')).toBeNull();
  }));

  it('oculta de la mano visible la copia del Entrenador jugado', () => {
    const potion = makeCard({
      id: 't-potion',
      name: 'Pocion',
      kind: 'ENTRENADOR_OBJETO',
      imageUrl: '',
    });
    const energy = makeCard({ id: 'e-fire', name: 'Energia', kind: 'ENERGIA_BASICA' });
    setHand([potion, energy]);

    fixture.componentInstance['onHandDrop']({ card: potion, slot: 'player-tool' });
    fixture.detectChanges();

    expect(handCardEls().length).toBe(1);
    expect(handCardEls()[0].dataset['cardId']).toBe('e-fire');
  });

  it('oculta solo una copia si hay Entrenadores repetidos en mano', () => {
    const potion = makeCard({
      id: 't-potion',
      name: 'Pocion',
      kind: 'ENTRENADOR_OBJETO',
      imageUrl: '',
    });
    setHand([potion, potion]);

    fixture.componentInstance['onHandDrop']({ card: potion, slot: 'player-tool' });
    fixture.detectChanges();

    expect(handCardEls().length).toBe(1);
    expect(handCardEls()[0].textContent).toContain('Pocion');
  });

  it('muestra el Entrenador arriba del descarte recien cuando termina la pausa visual', fakeAsync(() => {
    const card = makeCard({
      id: 't-potion',
      name: 'Pocion',
      kind: 'ENTRENADOR_OBJETO',
      imageUrl: '',
    });
    const oldDiscard = makeCard({
      id: 't-old',
      name: 'Carta vieja',
      kind: 'ENTRENADOR_OBJETO',
      imageUrl: '',
    });
    facade.myDiscardTop$.next(oldDiscard);
    setHand([card]);

    fixture.componentInstance['onHandDrop']({ card, slot: 'player-tool' });
    fixture.detectChanges();

    expect(el('discard-pile-top')).not.toBeNull();
    expect(
      fixture.nativeElement.querySelector('[data-slot="player-discard"]')?.textContent,
    ).toContain('Carta vieja');

    tick(PLAYED_TRAINER_VISIBLE_MS);
    fixture.detectChanges();
    expect(el('discard-pile-top')).not.toBeNull();
    expect(
      fixture.nativeElement.querySelector('[data-slot="player-discard"]')?.textContent,
    ).toContain('Pocion');
  }));

  it('restaura la mano y limpia el descarte optimista si el backend rechaza el Entrenador', fakeAsync(() => {
    const card = makeCard({
      id: 't-potion',
      name: 'Pocion',
      kind: 'ENTRENADOR_OBJETO',
      imageUrl: '',
    });
    setHand([card]);

    fixture.componentInstance['onHandDrop']({ card, slot: 'player-tool' });
    tick(PLAYED_TRAINER_VISIBLE_MS);
    matchState.errors$.next({
      matchId: 42,
      actionType: 'PLAY_TRAINER',
      errorCode: 'RULE_VIOLATION',
      reason: 'No podes jugar ese entrenador ahora.',
    });
    fixture.detectChanges();

    expect(handCardEls().length).toBe(1);
    expect(handCardEls()[0].textContent).toContain('Pocion');
    expect(el('discard-pile-top')).toBeNull();
  }));

  it('#402 — drop en player-tool con un Trainer board-mode entra a modo selección (sin despachar)', () => {
    const card = makeCard({ id: 'xy1-128', name: 'Super Potion', kind: 'ENTRENADOR_OBJETO' });
    facade.myActivePokemon$.next(makePokemonSlot({ energyCount: 1 }));
    fixture.detectChanges();

    fixture.componentInstance['onHandDrop']({ card, slot: 'player-tool' });
    fixture.detectChanges();

    expect(actions.dispatch).not.toHaveBeenCalled();
    // El highlight de slot válido lo conduce normalizedValidTargets — el active
    // queda como target válido porque tiene energía.
    expect(fixture.componentInstance['validTargetSet']().has('player-active')).toBeTrue();
  });

  it('#402 — drop directo en un slot válido despacha PLAY_TRAINER sin pasar por modo selección', () => {
    const card = makeCard({ id: 'xy1-128', name: 'Super Potion', kind: 'ENTRENADOR_OBJETO' });
    facade.myActivePokemon$.next(makePokemonSlot({ energyCount: 1 }));
    fixture.detectChanges();

    fixture.componentInstance['onHandDrop']({ card, slot: 'player-active' });

    expect(actions.dispatch).toHaveBeenCalledTimes(1);
    const command = actions.dispatch.calls.mostRecent().args[0] as PlayerActionCommand;
    expect(command).toBeInstanceOf(PlayTrainerCommand);
    expect(command.action).toEqual({
      type: 'PLAY_TRAINER',
      trainerCardId: 'xy1-128',
      targets: [{ ownerSlot: 1, position: { slot: 'ACTIVE', benchIndex: 0 } }],
    });
  });

  it('#402 — click en slot válido durante modo selección dispara PLAY_TRAINER y limpia el pending', () => {
    const card = makeCard({ id: 'xy1-128', name: 'Super Potion', kind: 'ENTRENADOR_OBJETO' });
    facade.myActivePokemon$.next(makePokemonSlot({ energyCount: 1 }));
    setHand([card]);
    fixture.detectChanges();

    fixture.componentInstance['onHandDrop']({ card, slot: 'player-tool' });
    fixture.detectChanges();

    fixture.componentInstance['onSlotTapped']('player-active', new Event('click'));

    expect(actions.dispatch).toHaveBeenCalledTimes(1);
    const command = actions.dispatch.calls.mostRecent().args[0] as PlayerActionCommand;
    expect(command).toBeInstanceOf(PlayTrainerCommand);
    expect(command.action.type === 'PLAY_TRAINER' && command.action.targets[0]).toEqual({
      ownerSlot: 1,
      position: { slot: 'ACTIVE', benchIndex: 0 },
    });
  });

  it('#402 — ESC cancela el modo selección y devuelve la carta a la mano', () => {
    const card = makeCard({ id: 'xy1-115', name: 'Cassius', kind: 'ENTRENADOR_PARTIDARIO' });
    facade.myActivePokemon$.next(makePokemonSlot());
    // #535 — Cassius requiere Banca para ofrecer al Activo como target.
    facade.myBench$.next([makePokemonSlot(), null, null, null, null]);
    setHand([card]);
    fixture.detectChanges();

    fixture.componentInstance['onHandDrop']({ card, slot: 'player-tool' });
    fixture.detectChanges();
    expect(fixture.componentInstance['validTargetSet']().has('player-active')).toBeTrue();

    fixture.componentInstance['onTargetSelectionEscape'](
      new KeyboardEvent('keydown', { key: 'Escape' }),
    );
    fixture.detectChanges();

    expect(actions.dispatch).not.toHaveBeenCalled();
    expect(fixture.componentInstance['validTargetSet']().has('player-active')).toBeFalse();
    expect(handCardEls().length).toBe(1);
  });

  it('#535 — Cassius sin Banca: muestra toast y deja la carta en la mano sin entrar al modo selección', () => {
    const card = makeCard({ id: 'xy1-115', name: 'Cassius', kind: 'ENTRENADOR_PARTIDARIO' });
    facade.myActivePokemon$.next(makePokemonSlot());
    facade.myBench$.next([null, null, null, null, null]);
    setHand([card]);
    fixture.detectChanges();

    toasts.show.calls.reset();
    fixture.componentInstance['onHandDrop']({ card, slot: 'player-tool' });
    fixture.detectChanges();

    expect(actions.dispatch).not.toHaveBeenCalled();
    expect(fixture.componentInstance['validTargetSet']().has('player-active')).toBeFalse();
    expect(handCardEls().length).toBe(1);
    expect(toasts.show).toHaveBeenCalledTimes(1);
    const [message, type] = toasts.show.calls.mostRecent().args;
    expect(message).toContain('Cassius');
    expect(message).toContain('Banca');
    expect(type).toBe('warning');
  });

  it('#402 — Trainer discard-mode (Max Revive) abre el preview con eligibleIds y despacha al elegir', () => {
    const trainer = makeCard({ id: 'xy1-120', name: 'Max Revive', kind: 'ENTRENADOR_OBJETO' });
    const pokemonInDiscard = makeCard({ id: 'xy1-1', name: 'Bulbasaur', kind: 'POKEMON_BASICO' });
    const trainerInDiscard = makeCard({ id: 'xy1-99', name: 'Other', kind: 'ENTRENADOR_OBJETO' });
    facade.myDiscardPile$.next([trainerInDiscard, pokemonInDiscard]);
    setHand([trainer]);
    fixture.detectChanges();

    fixture.componentInstance['onHandDrop']({ card: trainer, slot: 'player-tool' });
    fixture.detectChanges();

    expect(fixture.componentInstance['discardPreviewOpen']()).toBeTrue();
    expect(fixture.componentInstance['discardEligibleIds']()).toEqual(['xy1-1']);
    expect(fixture.componentInstance['playerDiscardPileTargetState']()).toBe('valid');

    fixture.componentInstance['onDiscardCardSelected'](pokemonInDiscard);

    expect(actions.dispatch).toHaveBeenCalledTimes(1);
    const command = actions.dispatch.calls.mostRecent().args[0] as PlayerActionCommand;
    expect(command).toBeInstanceOf(PlayTrainerCommand);
    expect(command.action).toEqual({
      type: 'PLAY_TRAINER',
      trainerCardId: 'xy1-120',
      targets: [],
      discardTargetCardId: 'xy1-1',
    });
    expect(fixture.componentInstance['discardPreviewOpen']()).toBeFalse();
    expect(fixture.componentInstance['playerDiscardPileTargetState']()).toBeNull();
  });

  it('no despacha si la combinación carta-slot no mapea a un command', () => {
    const card = makeCard({ id: 'e-fire', kind: 'ENERGIA_BASICA' });
    setHand([card]);
    fixture.componentInstance['onHandDrop']({ card, slot: 'opponent-active' });
    expect(actions.dispatch).not.toHaveBeenCalled();
  });

  it('handDisabled es true cuando la action service está pending', () => {
    actions.setPending(true);
    fixture.detectChanges();
    expect(fixture.componentInstance['handDisabled']()).toBeTrue();
  });

  it('handDisabled es true cuando no es mi turno', () => {
    facade.isMyTurn$.next(false);
    fixture.detectChanges();
    expect(fixture.componentInstance['handDisabled']()).toBeTrue();
  });

  // #442 — retirada: mano bloqueada y tap en banca ejecuta retreat.

  it('#442 handDisabled es true mientras _retreatBenchTargets no está vacío', () => {
    facade.isMyTurn$.next(true);
    fixture.detectChanges();
    expect(fixture.componentInstance['handDisabled']()).toBeFalse();

    fixture.componentInstance['_retreatBenchTargets'].set(['player-bench-0']);
    fixture.detectChanges();
    expect(fixture.componentInstance['handDisabled']()).toBeTrue();

    fixture.componentInstance['_retreatBenchTargets'].set([]);
    fixture.detectChanges();
    expect(fixture.componentInstance['handDisabled']()).toBeFalse();
  });

  it('#442 onPreviewRequested en modo retirada abre el preview con botón Seleccionar', () => {
    const benchPokemon = makePokemonSlot({ card: makeCard({ id: 'bench-mon' }) });
    facade.isMyTurn$.next(true);
    facade.myBench$.next([null, benchPokemon, null, null, null]);
    fixture.componentInstance['_retreatBenchTargets'].set(['player-bench-1']);
    fixture.componentInstance['_retreatEnergyIds'].set(['energy-1']);
    fixture.detectChanges();

    fixture.componentInstance['onPreviewRequested'](benchPokemon.card);
    fixture.detectChanges();

    expect(fixture.componentInstance['previewCard']()).toBe(benchPokemon.card);
    expect(fixture.componentInstance['previewPrimaryAction']()).not.toBeNull();
    expect(actions.dispatch).not.toHaveBeenCalled();
  });

  it('#442 botón Seleccionar en preview de retirada despacha RetreatCommand y cierra preview', () => {
    const benchPokemon = makePokemonSlot({ card: makeCard({ id: 'bench-mon' }) });
    facade.isMyTurn$.next(true);
    facade.myBench$.next([null, benchPokemon, null, null, null]);
    fixture.componentInstance['_retreatBenchTargets'].set(['player-bench-1']);
    fixture.componentInstance['_retreatEnergyIds'].set(['energy-1']);
    fixture.detectChanges();

    fixture.componentInstance['onPreviewRequested'](benchPokemon.card);
    fixture.detectChanges();

    fixture.componentInstance['previewPrimaryAction']()!.handler();
    fixture.detectChanges();

    expect(actions.dispatch).toHaveBeenCalledTimes(1);
    const command = actions.dispatch.calls.mostRecent().args[0] as RetreatCommand;
    expect(command).toBeInstanceOf(RetreatCommand);
    expect(command.action.type).toBe('RETREAT');
    expect(fixture.componentInstance['previewCard']()).toBeNull();
    expect(fixture.componentInstance['_retreatBenchTargets']().length).toBe(0);
  });

  it('#448 onPreviewRequested en AWAIT_REPLACEMENT abre el preview con botón Seleccionar', () => {
    const benchPokemon = makePokemonSlot({ card: makeCard({ id: 'bench-mon-448' }) });
    facade.youNeedsReplacement$.next(true);
    facade.myBench$.next([null, benchPokemon, null, null, null]);
    fixture.detectChanges();

    fixture.componentInstance['onPreviewRequested'](benchPokemon.card);
    fixture.detectChanges();

    expect(fixture.componentInstance['previewCard']()).toBe(benchPokemon.card);
    expect(fixture.componentInstance['previewPrimaryAction']()).not.toBeNull();
    expect(actions.dispatch).not.toHaveBeenCalled();
  });

  it('#448 botón Seleccionar en preview de AWAIT_REPLACEMENT despacha PromoteCommand y cierra preview', () => {
    const benchPokemon = makePokemonSlot({ card: makeCard({ id: 'bench-mon-448' }) });
    facade.youNeedsReplacement$.next(true);
    facade.myBench$.next([null, benchPokemon, null, null, null]);
    fixture.detectChanges();

    fixture.componentInstance['onPreviewRequested'](benchPokemon.card);
    fixture.detectChanges();

    fixture.componentInstance['previewPrimaryAction']()!.handler();
    fixture.detectChanges();

    expect(actions.dispatch).toHaveBeenCalledTimes(1);
    const command = actions.dispatch.calls.mostRecent().args[0] as PromoteCommand;
    expect(command).toBeInstanceOf(PromoteCommand);
    expect(command.action).toEqual({ type: 'PROMOTE', benchIndex: 1 });
    expect(fixture.componentInstance['previewCard']()).toBeNull();
  });

  // ---------------------------------------------------------------------------
  // Fixtures de input (compat MB-01).
  // ---------------------------------------------------------------------------

  it('renderiza el esqueleto con el fixture vacío como input', () => {
    fixture.componentRef.setInput('state', BOARD_EMPTY_FIXTURE);
    fixture.detectChanges();
    expect(fixture.componentInstance.state()).toBe(BOARD_EMPTY_FIXTURE);
    expect(el('match-board-board')).not.toBeNull();
  });

  it('renderiza el esqueleto con el fixture mid-game como input', () => {
    fixture.componentRef.setInput('state', BOARD_MIDGAME_FIXTURE);
    fixture.detectChanges();
    expect(fixture.componentInstance.state()).toBe(BOARD_MIDGAME_FIXTURE);
    expect(
      fixture.nativeElement.querySelectorAll('[data-board-cell]').length,
    ).toBe(9);
  });

  // ---------------------------------------------------------------------------
  // Side panel.
  // ---------------------------------------------------------------------------

  it('arranca con la tab "registro" activa por default', () => {
    expect(el('match-board-side-body')?.querySelector('#side-panel-registro')).not.toBeNull();
    expect(el('match-board-side-body')?.querySelector('#side-panel-chat')).toBeNull();
  });

  it('alterna a la tab "chat" cuando emite activeIdChange', () => {
    fixture.componentInstance['onTabChange']('chat');
    fixture.detectChanges();
    expect(el('match-board-side-body')?.querySelector('#side-panel-chat')).not.toBeNull();
  });

  it('alterna el side panel con toggleSidePanel()', () => {
    expect(fixture.componentInstance.sidePanelOpen()).toBeFalse();
    fixture.componentInstance.toggleSidePanel();
    expect(fixture.componentInstance.sidePanelOpen()).toBeTrue();
  });

  // ---------------------------------------------------------------------------
  // Zona de premios (MB-09 #310)
  // ---------------------------------------------------------------------------

  it('renderiza la zona de premios del jugador con el remaining del facade', () => {
    facade.myPrizeCount$.next(4);
    fixture.detectChanges();
    const zone = el('match-board-player-prizes');
    expect(zone).not.toBeNull();
    expect(zone?.dataset['remaining']).toBe('4');
  });

  it('renderiza la zona de premios del rival con el remaining del facade', () => {
    facade.opponentPrizeCount$.next(2);
    fixture.detectChanges();
    const zone = el('match-board-opponent-prizes');
    expect(zone).not.toBeNull();
    expect(zone?.dataset['remaining']).toBe('2');
  });

  // ---------------------------------------------------------------------------
  // Action panel — end turn (WS) y surrender (REST). #352.
  // ---------------------------------------------------------------------------

  it('onEndTurnRequested despacha un EndTurnCommand', () => {
    fixture.componentInstance['onEndTurnRequested']();
    expect(actions.dispatch).toHaveBeenCalledTimes(1);
    const command = actions.dispatch.calls.mostRecent().args[0] as PlayerActionCommand;
    expect(command).toBeInstanceOf(EndTurnCommand);
    expect(command.action).toEqual({ type: 'END_TURN' });
  });

  it('onSurrenderConfirmed llama matchService.surrender(activeMatchId) cuando hay match', () => {
    fixture.componentInstance['onSurrenderConfirmed']();
    expect(matchService.surrender).toHaveBeenCalledOnceWith(42);
    expect(toasts.show).not.toHaveBeenCalled();
  });

  it('onSurrenderConfirmed no llama surrender si no hay match activo', () => {
    matchState.setActiveMatchId(null);
    fixture.componentInstance['onSurrenderConfirmed']();
    expect(matchService.surrender).not.toHaveBeenCalled();
  });

  it('onSurrenderConfirmed muestra toast de error si el POST falla', () => {
    matchService.surrender.and.returnValue(throwError(() => new Error('boom')));
    fixture.componentInstance['onSurrenderConfirmed']();
    expect(toasts.show).toHaveBeenCalledTimes(1);
    const [, type] = toasts.show.calls.mostRecent().args;
    expect(type).toBe('error');
  });
});

// ---------------------------------------------------------------------------
// Función pura buildHandCommand — testeable sin componente.
// ---------------------------------------------------------------------------

describe('MatchBoard (MB-02) — stream WS reactivo', () => {
  let fixture: ComponentFixture<MatchBoard>;

  function el(testId: string): HTMLElement | null {
    return fixture.nativeElement.querySelector(`[data-testid="${testId}"]`);
  }

  function setup(overrides: Partial<MatchBoardFacadeService> = {}): void {
    TestBed.configureTestingModule({
      imports: [MatchBoard],
      providers: [
        { provide: MatchBoardFacadeService, useValue: { ...NULL_FACADE, ...overrides } },
        { provide: PlayerActionService, useValue: new StubPlayerActions() },
        { provide: PointerCoarseDetector, useValue: new FakeCoarseDetector() },
        { provide: MatchService, useValue: new StubMatchService() },
        { provide: MatchStateService, useValue: new StubMatchState() },
        { provide: GbaToastService, useValue: new StubToasts() },
      ],
    });
    fixture = TestBed.createComponent(MatchBoard);
    fixture.detectChanges();
  }

  function activeView(conditions: string[] = []): PokemonSlotView {
    return {
      card: {
        id: 'xy1-1',
        name: 'Venusaur',
        kind: 'pokemon',
        elementType: 'grass',
        hp: 70,
        weaknessType: null,
        resistanceType: null,
        retreatCost: null,
        evolvesFrom: null,
        imageUrl: '',
        attacks: [],
      },
      currentHp: 70,
      maxHp: 70,
      damage: 0,
      attachedEnergies: [],
      energyCount: 0,
      attachedTool: null,
      conditions,
      enteredPlayThisTurn: false,
    };
  }

  it('muestra "—" en el chip de turno antes del primer frame del WS', () => {
    setup();
    expect(el('match-board-turn-chip')?.textContent?.trim()).toBe('—');
  });

  it('muestra turno y fase cuando llega el primer frame del WS', () => {
    setup({ currentTurn$: of({ turnNumber: 5, phase: 'MAIN' as TurnPhaseName }) });
    expect(el('match-board-turn-chip')?.textContent?.trim()).toBe('Turno 5 · MAIN');
  });

  it('refleja cambios de turno en tiempo real sin full-refresh (AC #2)', () => {
    const turn$ = new BehaviorSubject<{ turnNumber: number; phase: TurnPhaseName } | null>(
      { turnNumber: 1, phase: 'DRAW' },
    );
    setup({ currentTurn$: turn$.asObservable() });
    expect(el('match-board-turn-chip')?.textContent?.trim()).toBe('Turno 1 · DRAW');

    turn$.next({ turnNumber: 2, phase: 'MAIN' });
    fixture.detectChanges();
    expect(el('match-board-turn-chip')?.textContent?.trim()).toBe('Turno 2 · MAIN');
  });

  // -------------------------------------------------------------------------
  // HP (MB-02)
  // -------------------------------------------------------------------------

  it('alimenta la HP del jugador activo desde myActivePokemon$', () => {
    setup({
      myActivePokemon$: of({
        ...activeView(),
        currentHp: 50,
        damage: 20,
      }),
    });
    expect(fixture.componentInstance['playerHpCurrent']()).toBe(50);
    expect(fixture.componentInstance['playerHpMax']()).toBe(70);
  });

  it('alimenta la HP del rival activo desde opponentActivePokemon$', () => {
    setup({
      opponentActivePokemon$: of(activeView()),
    });
    expect(fixture.componentInstance['opponentHpCurrent']()).toBe(70);
    expect(fixture.componentInstance['opponentHpMax']()).toBe(70);
  });

  // -------------------------------------------------------------------------
  // Condition badges (MB-08, #316)
  // -------------------------------------------------------------------------

  it('muestra badges para múltiples condiciones del Pokémon activo propio', () => {
    setup({ myActivePokemon$: of(activeView(['ENVENENADO', 'QUEMADO'])) });

    const statuses = el('match-board-player-statuses') as HTMLElement;
    const badges = statuses.querySelectorAll('gba-status-badge');

    expect(badges.length).toBe(2);
    expect(statuses.textContent).toContain('Veneno');
    expect(statuses.textContent).toContain('Quemado');
  });

  it('muestra badges para las condiciones del Pokémon activo rival', () => {
    setup({ opponentActivePokemon$: of(activeView(['CONFUNDIDO'])) });

    const statuses = el('match-board-opponent-statuses') as HTMLElement;

    expect(statuses.querySelectorAll('gba-status-badge').length).toBe(1);
    expect(statuses.textContent).toContain('Confusión');
  });

  it('quita el badge cuando el stream informa que la condición fue curada', () => {
    const active$ = new BehaviorSubject<PokemonSlotView | null>(
      activeView(['ENVENENADO']),
    );
    setup({ myActivePokemon$: active$.asObservable() });
    expect(el('match-board-player-statuses')?.querySelectorAll('gba-status-badge').length)
      .toBe(1);

    active$.next(activeView([]));
    fixture.detectChanges();

    expect(el('match-board-player-statuses')?.querySelectorAll('gba-status-badge').length)
      .toBe(0);
  });

  it('muestra el username del jugador desde myUsername$ (#328)', () => {
    setup({ myUsername$: of('Ash') });
    const name = fixture.nativeElement.querySelector(
      'app-player-profile[data-slot="player-profile"] [data-testid="player-profile-name"]',
    );
    expect(name?.textContent?.trim()).toBe('Ash');
  });

  it('muestra el username del rival desde opponentUsername$ (#328)', () => {
    setup({ opponentUsername$: of('Gary') });
    const name = fixture.nativeElement.querySelector(
      'app-player-profile[data-slot="opponent-profile"] [data-testid="player-profile-name"]',
    );
    expect(name?.textContent?.trim()).toBe('Gary');
  });
});

describe('buildHandCommand', () => {
  const baseCard = (overrides: Partial<CardView>): CardView => ({
    id: 'c',
    name: 'X',
    kind: 'POKEMON_BASICO',
    elementType: 'fire',
    hp: null,
    weaknessType: null,
    resistanceType: null,
    retreatCost: null,
    evolvesFrom: null,
    imageUrl: '',
    attacks: [],
    ...overrides,
  });

  it('POKEMON_BASICO + player-bench-N → PlaceBasicCommand con benchIndex correcto', () => {
    const cmd = buildHandCommand(baseCard({ id: 'p', kind: 'POKEMON_BASICO' }), 'player-bench-3');
    expect(cmd).toBeInstanceOf(PlaceBasicCommand);
    expect((cmd as PlaceBasicCommand).action).toEqual({ type: 'PLACE_BASIC', cardId: 'p', benchIndex: 3 });
  });

  it('POKEMON_EX + player-bench-N → PlaceBasicCommand porque cuenta como Básico', () => {
    const cmd = buildHandCommand(baseCard({ id: 'ex', kind: 'POKEMON_EX' }), 'player-bench-1');
    expect(cmd).toBeInstanceOf(PlaceBasicCommand);
    expect((cmd as PlaceBasicCommand).action).toEqual({
      type: 'PLACE_BASIC',
      cardId: 'ex',
      benchIndex: 1,
    });
  });

  it('POKEMON_BASICO + player-active → null (solo la banca acepta básicos en partida)', () => {
    const cmd = buildHandCommand(baseCard({ id: 'p', kind: 'POKEMON_BASICO' }), 'player-active');
    expect(cmd).toBeNull();
  });

  it('POKEMON_BASICO + slot del rival, estadio o activo → null', () => {
    expect(buildHandCommand(baseCard({ kind: 'POKEMON_BASICO' }), 'opponent-active')).toBeNull();
    expect(buildHandCommand(baseCard({ kind: 'POKEMON_BASICO' }), 'opponent-bench-0')).toBeNull();
    expect(buildHandCommand(baseCard({ kind: 'POKEMON_BASICO' }), 'shared-stadium')).toBeNull();
  });

  it('ENERGIA_BASICA + player-bench-2 → AttachEnergy con BENCH idx=2', () => {
    const cmd = buildHandCommand(
      baseCard({ id: 'e', kind: 'ENERGIA_BASICA' }),
      'player-bench-2',
    ) as AttachEnergyCommand;
    expect(cmd).toBeInstanceOf(AttachEnergyCommand);
    expect(cmd.action).toEqual({
      type: 'ATTACH_ENERGY',
      energyCardId: 'e',
      target: { slot: 'BENCH', benchIndex: 2 },
    });
  });

  it('ENERGIA_ESPECIAL + player-active → AttachEnergy con ACTIVE', () => {
    const cmd = buildHandCommand(
      baseCard({ id: 'e', kind: 'ENERGIA_ESPECIAL' }),
      'player-active',
    ) as AttachEnergyCommand;
    expect(cmd.action.type).toBe('ATTACH_ENERGY');
  });

  it('ENERGIA en slot del rival → null (no se puede adherir al rival)', () => {
    expect(
      buildHandCommand(baseCard({ kind: 'ENERGIA_BASICA' }), 'opponent-active'),
    ).toBeNull();
  });

  it('ENTRENADOR_OBJETO + player-tool → PlayTrainer con targets vacíos', () => {
    const cmd = buildHandCommand(
      baseCard({ id: 't', kind: 'ENTRENADOR_OBJETO' }),
      'player-tool',
    ) as PlayTrainerCommand;
    expect(cmd).toBeInstanceOf(PlayTrainerCommand);
    expect(cmd.action).toEqual({ type: 'PLAY_TRAINER', trainerCardId: 't', targets: [] });
  });

  it('ENTRENADOR_OBJETO + shared-stadium → null (slot incorrecto)', () => {
    expect(
      buildHandCommand(baseCard({ kind: 'ENTRENADOR_OBJETO' }), 'shared-stadium'),
    ).toBeNull();
  });

  it('ENTRENADOR_ESTADIO + shared-stadium → PlayTrainer', () => {
    const cmd = buildHandCommand(
      baseCard({ id: 's', kind: 'ENTRENADOR_ESTADIO' }),
      'shared-stadium',
    ) as PlayTrainerCommand;
    expect(cmd).toBeInstanceOf(PlayTrainerCommand);
    expect(cmd.action).toEqual({ type: 'PLAY_TRAINER', trainerCardId: 's', targets: [] });
  });

  it('ENTRENADOR_ESTADIO + player-tool → null (slot incorrecto)', () => {
    expect(
      buildHandCommand(baseCard({ kind: 'ENTRENADOR_ESTADIO' }), 'player-tool'),
    ).toBeNull();
  });

  it('ENTRENADOR_HERRAMIENTA + player-tool → PlayTrainer', () => {
    expect(
      buildHandCommand(baseCard({ kind: 'ENTRENADOR_HERRAMIENTA' }), 'player-tool'),
    ).toBeInstanceOf(PlayTrainerCommand);
  });

  it('POKEMON_FASE_1 + player-bench-2 → EvolveCommand con BENCH idx=2', () => {
    const cmd = buildHandCommand(
      baseCard({ id: 'ivysaur', kind: 'POKEMON_FASE_1' }),
      'player-bench-2',
    ) as EvolveCommand;
    expect(cmd).toBeInstanceOf(EvolveCommand);
    expect(cmd.action).toEqual({
      type: 'EVOLVE',
      evolutionCardId: 'ivysaur',
      target: { slot: 'BENCH', benchIndex: 2 },
    });
  });

  it('POKEMON_FASE_2 + player-active → EvolveCommand con ACTIVE', () => {
    const cmd = buildHandCommand(
      baseCard({ id: 'venusaur', kind: 'POKEMON_FASE_2' }),
      'player-active',
    ) as EvolveCommand;
    expect(cmd).toBeInstanceOf(EvolveCommand);
    expect(cmd.action).toEqual({
      type: 'EVOLVE',
      evolutionCardId: 'venusaur',
      target: { slot: 'ACTIVE', benchIndex: 0 },
    });
  });

  it('POKEMON_FASE_1 + slot del rival → null', () => {
    expect(
      buildHandCommand(baseCard({ kind: 'POKEMON_FASE_1' }), 'opponent-bench-0'),
    ).toBeNull();
  });

  it('POKEMON_EX + player-active → null (no se trata como evolución)', () => {
    expect(buildHandCommand(baseCard({ kind: 'POKEMON_EX' }), 'player-active')).toBeNull();
  });

  it('kind sin regla definida → null', () => {
    expect(
      buildHandCommand(baseCard({ kind: 'DESCONOCIDO' }), 'player-bench-0'),
    ).toBeNull();
  });
});

describe('trainer target helpers (#402)', () => {
  const baseCard = (overrides: Partial<CardView>): CardView => makeCard(overrides);
  const baseState = () => ({
    myActive: null,
    myBench: [] as readonly (PokemonSlotView | null)[],
    opponentActive: null,
    opponentBench: [] as readonly (PokemonSlotView | null)[],
  });

  it('trainerTargetMode lee el catálogo y devuelve null para cartas sin clasificar', () => {
    expect(trainerTargetMode(baseCard({ id: 'xy1-128' }))).toBe('board');
    expect(trainerTargetMode(baseCard({ id: 'xy1-120' }))).toBe('discard');
    expect(trainerTargetMode(baseCard({ id: 'xy1-122' }))).toBe('none');
    expect(trainerTargetMode(baseCard({ id: 'no-existe' }))).toBeNull();
  });

  it('boardTargetSlotsForTrainer lista slots propios elegibles para Super Potion', () => {
    const slots = boardTargetSlotsForTrainer(
      baseCard({ id: 'xy1-128', kind: 'ENTRENADOR_OBJETO' }),
      {
        ...baseState(),
        myActive: makePokemonSlot({ energyCount: 1 }),
        myBench: [null, makePokemonSlot({ energyCount: 2 })],
      },
    );

    expect(slots).toContain('player-active');
    expect(slots).toContain('player-bench-1');
    expect(slots).not.toContain('player-bench-0');
  });

  it('boardTargetSlotsForTrainer mira el lado rival cuando side="opponent" (Team Flare Grunt)', () => {
    const slots = boardTargetSlotsForTrainer(
      baseCard({ id: 'xy1-129', kind: 'ENTRENADOR_PARTIDARIO' }),
      {
        ...baseState(),
        opponentActive: makePokemonSlot({ energyCount: 2 }),
        opponentBench: [makePokemonSlot({ energyCount: 0 })],
      },
    );

    expect(slots).toContain('opponent-active');
    expect(slots).not.toContain('opponent-bench-0');
    expect(slots).not.toContain('player-active');
  });

  it('#535 boardTargetSlotsForTrainer Cassius: bloquea el Activo propio si no hay Banca', () => {
    const slots = boardTargetSlotsForTrainer(
      baseCard({ id: 'xy1-115', kind: 'ENTRENADOR_PARTIDARIO' }),
      {
        ...baseState(),
        myActive: makePokemonSlot(),
        myBench: [null, null, null, null, null],
      },
    );

    expect(slots).not.toContain('player-active');
    expect(slots).toEqual([]);
  });

  it('#535 boardTargetSlotsForTrainer Cassius: permite Activo y Banca cuando hay Pokémon en Banca', () => {
    const slots = boardTargetSlotsForTrainer(
      baseCard({ id: 'xy1-115', kind: 'ENTRENADOR_PARTIDARIO' }),
      {
        ...baseState(),
        myActive: makePokemonSlot(),
        myBench: [makePokemonSlot(), null, null, null, null],
      },
    );

    expect(slots).toContain('player-active');
    expect(slots).toContain('player-bench-0');
  });

  it('boardTargetSlotsForTrainer filtra Herramientas según attachedTool', () => {
    const slots = boardTargetSlotsForTrainer(
      baseCard({ id: 'xy1-121', kind: 'ENTRENADOR_HERRAMIENTA' }),
      {
        ...baseState(),
        myActive: makePokemonSlot({ attachedTool: makeCard({ id: 'tool-x' }) }),
        myBench: [makePokemonSlot({ attachedTool: null })],
      },
    );

    expect(slots).not.toContain('player-active');
    expect(slots).toContain('player-bench-0');
  });

  it('slotIdToBoardTargetRef mapea slots a TargetRef con ownerSlot correcto', () => {
    expect(slotIdToBoardTargetRef('player-active', 2)).toEqual({
      ownerSlot: 2,
      position: { slot: 'ACTIVE', benchIndex: 0 },
    });
    expect(slotIdToBoardTargetRef('opponent-bench-3', 1)).toEqual({
      ownerSlot: 2,
      position: { slot: 'BENCH', benchIndex: 3 },
    });
    expect(slotIdToBoardTargetRef('shared-stadium', 1)).toBeNull();
    expect(slotIdToBoardTargetRef('player-tool', 1)).toBeNull();
  });

  it('discardEligibleIdsForTrainer (Max Revive): solo Pokémon de la pila', () => {
    const eligible = discardEligibleIdsForTrainer(
      baseCard({ id: 'xy1-120', kind: 'ENTRENADOR_OBJETO' }),
      [
        makeCard({ id: 'pok-1', kind: 'POKEMON_BASICO' }),
        makeCard({ id: 'energy', kind: 'ENERGIA_BASICA' }),
        makeCard({ id: 'trainer', kind: 'ENTRENADOR_OBJETO' }),
        makeCard({ id: 'pok-2', kind: 'POKEMON_FASE_1' }),
      ],
    );

    expect(eligible).toEqual(['pok-1', 'pok-2']);
  });

  it('discardEligibleIdsForTrainer devuelve [] para cartas no discard-mode', () => {
    expect(
      discardEligibleIdsForTrainer(
        baseCard({ id: 'xy1-128' }),
        [makeCard({ id: 'pok-1', kind: 'POKEMON_BASICO' })],
      ),
    ).toEqual([]);
  });

  describe('boardTargetSlotsForTrainer — Evosoda (xy1-116) (#538)', () => {
    const evosoda = (): CardView => baseCard({ id: 'xy1-116', kind: 'ENTRENADOR_OBJETO' });

    it('slot activo asentado es elegible', () => {
      const slots = boardTargetSlotsForTrainer(evosoda(), {
        ...baseState(),
        myActive: makePokemonSlot({ enteredPlayThisTurn: false }),
      });
      expect(slots).toContain('player-active');
    });

    it('slot activo con enteredPlayThisTurn=true no es elegible', () => {
      const slots = boardTargetSlotsForTrainer(evosoda(), {
        ...baseState(),
        myActive: makePokemonSlot({ enteredPlayThisTurn: true }),
      });
      expect(slots).not.toContain('player-active');
    });

    it('slot de banca asentado es elegible', () => {
      const slots = boardTargetSlotsForTrainer(evosoda(), {
        ...baseState(),
        myBench: [makePokemonSlot({ enteredPlayThisTurn: false }), null],
      });
      expect(slots).toContain('player-bench-0');
      expect(slots).not.toContain('player-bench-1');
    });

    it('slot de banca con enteredPlayThisTurn=true no es elegible', () => {
      const slots = boardTargetSlotsForTrainer(evosoda(), {
        ...baseState(),
        myBench: [makePokemonSlot({ enteredPlayThisTurn: true })],
      });
      expect(slots).not.toContain('player-bench-0');
    });

    it('no habilita slots del rival', () => {
      const slots = boardTargetSlotsForTrainer(evosoda(), {
        ...baseState(),
        opponentActive: makePokemonSlot({ enteredPlayThisTurn: false }),
      });
      expect(slots).not.toContain('opponent-active');
    });
  });
});

// ---------------------------------------------------------------------------
// validSlotsForCard — testeable sin componente.
// ---------------------------------------------------------------------------

describe('validSlotsForCard', () => {
  it('POKEMON_BASICO → slots propios de Pokémon', () => {
    const slots = validSlotsForCard('POKEMON_BASICO');
    expect(slots).toContain('player-active');
    expect(slots).toContain('player-bench-0');
    expect(slots).not.toContain('opponent-active');
    expect(slots).not.toContain('shared-stadium');
  });

  it('POKEMON_FASE_1 → mismos slots que básico', () => {
    const slots = validSlotsForCard('POKEMON_FASE_1');
    expect(slots).toContain('player-active');
    expect(slots).toContain('player-bench-4');
  });

  it('POKEMON_EX → slots propios de Pokémon porque cuenta como Básico', () => {
    const slots = validSlotsForCard('POKEMON_EX');
    expect(slots).toContain('player-active');
    expect(slots).toContain('player-bench-4');
  });

  it('ENERGIA_BASICA → slots propios de Pokémon', () => {
    const slots = validSlotsForCard('ENERGIA_BASICA');
    expect(slots).toContain('player-active');
    expect(slots).toContain('player-bench-2');
    expect(slots).not.toContain('player-tool');
  });

  it('ENTRENADOR_ESTADIO → solo shared-stadium', () => {
    expect(validSlotsForCard('ENTRENADOR_ESTADIO')).toEqual(['shared-stadium']);
  });

  it('ENTRENADOR_OBJETO → solo player-tool', () => {
    expect(validSlotsForCard('ENTRENADOR_OBJETO')).toEqual(['player-tool']);
  });

  it('ENTRENADOR_HERRAMIENTA → solo player-tool', () => {
    expect(validSlotsForCard('ENTRENADOR_HERRAMIENTA')).toEqual(['player-tool']);
  });

  it('kind sin regla → array vacío (sin highlights)', () => {
    expect(validSlotsForCard('DESCONOCIDO')).toEqual([]);
  });
});

describe('MatchBoard (MB-??) — bench replacement (AWAIT_REPLACEMENT)', () => {
  let fixture: ComponentFixture<MatchBoard>;
  let facade: StubFacade;
  let actions: StubPlayerActions;

  function setup(overrides: Partial<MatchBoardFacadeService> = {}): void {
    facade = new StubFacade();
    actions = new StubPlayerActions();
    TestBed.configureTestingModule({
      imports: [MatchBoard],
      providers: [
        { provide: MatchBoardFacadeService, useValue: { ...facade, ...overrides } },
        { provide: PlayerActionService, useValue: actions },
        { provide: PointerCoarseDetector, useValue: new FakeCoarseDetector() },
        { provide: MatchService, useValue: new StubMatchService() },
        { provide: MatchStateService, useValue: new StubMatchState() },
        { provide: GbaToastService, useValue: new StubToasts() },
      ],
    });
    fixture = TestBed.createComponent(MatchBoard);
    fixture.detectChanges();
  }

  function el(testId: string): HTMLElement | null {
    return fixture.nativeElement.querySelector(`[data-testid="${testId}"]`);
  }

  it('cuando youNeedsReplacement$ es true, los bench slots ocupados son validos', () => {
    const bench = [makePokemonSlot(), null, makePokemonSlot(), null, null] as (PokemonSlotView | null)[];
    setup({
      youNeedsReplacement$: of(true),
      opponentNeedsReplacement$: of(false),
      myBench$: of(bench),
    });

    const slot0 = fixture.nativeElement.querySelector('[data-slot="player-bench-0"]') as HTMLElement;
    const slot1 = fixture.nativeElement.querySelector('[data-slot="player-bench-1"]') as HTMLElement;
    const slot2 = fixture.nativeElement.querySelector('[data-slot="player-bench-2"]') as HTMLElement;

    expect(slot0.dataset['targetState']).toBe('valid');
    expect(slot1.dataset['targetState']).toBe('invalid');
    expect(slot2.dataset['targetState']).toBe('valid');
  });

  it('cuando youNeedsReplacement$ es true, tap en bench slot ocupado despacha PromoteCommand', () => {
    const bench = [makePokemonSlot(), null, null, null, null] as (PokemonSlotView | null)[];
    setup({
      youNeedsReplacement$: of(true),
      opponentNeedsReplacement$: of(false),
      myBench$: of(bench),
    });

    const slot0 = fixture.nativeElement.querySelector('[data-slot="player-bench-0"]') as HTMLElement;
    slot0.click();
    fixture.detectChanges();

    expect(actions.dispatch).toHaveBeenCalledTimes(1);
    const command = actions.dispatch.calls.mostRecent().args[0] as PlayerActionCommand;
    expect(command).toBeInstanceOf(PromoteCommand);
    expect(command.action).toEqual({ type: 'PROMOTE', benchIndex: 0 });
  });

  it('cuando youNeedsReplacement$ es true, handDisabled es true', () => {
    setup({
      youNeedsReplacement$: of(true),
      opponentNeedsReplacement$: of(false),
    });

    expect(fixture.componentInstance['handDisabled']()).toBeTrue();
  });

  it('cuando opponentNeedsReplacement$ pasa a true dispara un toast info y no queda <p> en el grid', () => {
    const subject = new BehaviorSubject<boolean>(false);
    setup({
      youNeedsReplacement$: of(false),
      opponentNeedsReplacement$: subject,
    });

    const toastsStub = TestBed.inject(GbaToastService) as unknown as StubToasts;
    expect(toastsStub.show).not.toHaveBeenCalled();

    subject.next(true);
    fixture.detectChanges();

    expect(toastsStub.show).toHaveBeenCalledTimes(1);
    const [message, kind] = toastsStub.show.calls.mostRecent().args;
    expect(message).toContain('rival');
    expect(kind).toBe('info');
    expect(el('match-board-opponent-replacing')).toBeNull();
  });

  it('cuando opponentNeedsReplacement$ se mantiene en true no dispara el toast otra vez', () => {
    const subject = new BehaviorSubject<boolean>(false);
    setup({
      youNeedsReplacement$: of(false),
      opponentNeedsReplacement$: subject,
    });

    const toastsStub = TestBed.inject(GbaToastService) as unknown as StubToasts;

    subject.next(true);
    fixture.detectChanges();
    subject.next(true);
    fixture.detectChanges();

    expect(toastsStub.show).toHaveBeenCalledTimes(1);
  });

  it('cuando opponentNeedsReplacement$ es true, handDisabled es true', () => {
    setup({
      youNeedsReplacement$: of(false),
      opponentNeedsReplacement$: of(true),
    });

    expect(fixture.componentInstance['handDisabled']()).toBeTrue();
  });
});

describe('buildSetupCommand', () => {
  function basicCard(id = 'b1'): CardView {
    return makeCard({ id, kind: 'POKEMON_BASICO' });
  }

  it('POKEMON_BASICO → player-active produce PlaceActiveSetupCommand', () => {
    const cmd = buildSetupCommand(basicCard('a1'), 'player-active') as PlaceActiveSetupCommand;
    expect(cmd).toBeInstanceOf(PlaceActiveSetupCommand);
    expect(cmd.action).toEqual({ type: 'PLACE_ACTIVE_SETUP', cardId: 'a1' });
  });

  it('POKEMON_BASICO → player-bench-0 produce PlaceBenchSetupCommand con benchIndex 0', () => {
    const cmd = buildSetupCommand(basicCard('b0'), 'player-bench-0') as PlaceBenchSetupCommand;
    expect(cmd).toBeInstanceOf(PlaceBenchSetupCommand);
    expect(cmd.action).toEqual({ type: 'PLACE_BENCH_SETUP', cardId: 'b0', benchIndex: 0 });
  });

  it('POKEMON_EX → player-active produce PlaceActiveSetupCommand', () => {
    const cmd = buildSetupCommand(
      makeCard({ id: 'ex-0', kind: 'POKEMON_EX' }),
      'player-active',
    ) as PlaceActiveSetupCommand;
    expect(cmd).toBeInstanceOf(PlaceActiveSetupCommand);
    expect(cmd.action).toEqual({ type: 'PLACE_ACTIVE_SETUP', cardId: 'ex-0' });
  });

  it('POKEMON_BASICO → player-bench-4 produce PlaceBenchSetupCommand con benchIndex 4', () => {
    const cmd = buildSetupCommand(basicCard('b4'), 'player-bench-4') as PlaceBenchSetupCommand;
    expect(cmd).toBeInstanceOf(PlaceBenchSetupCommand);
    expect(cmd.action).toEqual({ type: 'PLACE_BENCH_SETUP', cardId: 'b4', benchIndex: 4 });
  });

  it('POKEMON_BASICO → player-tool retorna null (no válido en setup)', () => {
    expect(buildSetupCommand(basicCard(), 'player-tool')).toBeNull();
  });

  it('POKEMON_BASICO → shared-stadium retorna null', () => {
    expect(buildSetupCommand(basicCard(), 'shared-stadium')).toBeNull();
  });

  it('POKEMON_BASICO → opponent-active retorna null (no se puede colocar en activo rival)', () => {
    expect(buildSetupCommand(basicCard(), 'opponent-active')).toBeNull();
  });

  it('ENERGIA_BASICA → player-active retorna null (no energías en setup)', () => {
    const energy = makeCard({ kind: 'ENERGIA_BASICA' });
    expect(buildSetupCommand(energy, 'player-active')).toBeNull();
  });

  it('ENTRENADOR_OBJETO → player-tool retorna null (no trainers en setup)', () => {
    const trainer = makeCard({ kind: 'ENTRENADOR_OBJETO' });
    expect(buildSetupCommand(trainer, 'player-tool')).toBeNull();
  });
});

describe('MatchBoard — bench replacement (AWAIT_REPLACEMENT / #407)', () => {
  let fixture: ComponentFixture<MatchBoard>;
  let actions: StubPlayerActions;

  function setupWith(overrides: Partial<MatchBoardFacadeService> = {}): void {
    actions = new StubPlayerActions();
    TestBed.configureTestingModule({
      imports: [MatchBoard],
      providers: [
        { provide: MatchBoardFacadeService, useValue: { ...NULL_FACADE, ...overrides } },
        { provide: PlayerActionService, useValue: actions },
        { provide: PointerCoarseDetector, useValue: new FakeCoarseDetector() },
        { provide: MatchService, useValue: new StubMatchService() },
        { provide: MatchStateService, useValue: new StubMatchState() },
        { provide: GbaToastService, useValue: new StubToasts() },
      ],
    });
    fixture = TestBed.createComponent(MatchBoard);
    fixture.detectChanges();
  }

  function el(testId: string): HTMLElement | null {
    return fixture.nativeElement.querySelector(`[data-testid="${testId}"]`);
  }

  it('cuando youNeedsReplacement$ es true, los bench slots ocupados son válidos', () => {
    const bench = [makePokemonSlot(), null, makePokemonSlot(), null, null] as (PokemonSlotView | null)[];
    setupWith({
      youNeedsReplacement$: of(true),
      opponentNeedsReplacement$: of(false),
      myBench$: of(bench),
    });

    const slot0 = fixture.nativeElement.querySelector('[data-slot="player-bench-0"]') as HTMLElement;
    const slot1 = fixture.nativeElement.querySelector('[data-slot="player-bench-1"]') as HTMLElement;
    const slot2 = fixture.nativeElement.querySelector('[data-slot="player-bench-2"]') as HTMLElement;

    expect(slot0.dataset['targetState']).toBe('valid');
    expect(slot1.dataset['targetState']).toBe('invalid');
    expect(slot2.dataset['targetState']).toBe('valid');
  });

  it('cuando youNeedsReplacement$ es true, tap en bench slot ocupado despacha PromoteCommand', () => {
    const bench = [makePokemonSlot(), null, null, null, null] as (PokemonSlotView | null)[];
    setupWith({
      youNeedsReplacement$: of(true),
      opponentNeedsReplacement$: of(false),
      myBench$: of(bench),
    });

    const slot0 = fixture.nativeElement.querySelector('[data-slot="player-bench-0"]') as HTMLElement;
    slot0.click();
    fixture.detectChanges();

    expect(actions.dispatch).toHaveBeenCalledTimes(1);
    const command = actions.dispatch.calls.mostRecent().args[0] as PlayerActionCommand;
    expect(command).toBeInstanceOf(PromoteCommand);
    expect(command.action).toEqual({ type: 'PROMOTE', benchIndex: 0 });
  });

  it('cuando youNeedsReplacement$ es true, handDisabled es true', () => {
    setupWith({
      youNeedsReplacement$: of(true),
      opponentNeedsReplacement$: of(false),
    });

    expect(fixture.componentInstance['handDisabled']()).toBeTrue();
  });

  it('cuando opponentNeedsReplacement$ pasa a true dispara un toast info y no queda <p> en el grid', () => {
    const subject = new BehaviorSubject<boolean>(false);
    setupWith({
      youNeedsReplacement$: of(false),
      opponentNeedsReplacement$: subject,
    });

    const toastsStub = TestBed.inject(GbaToastService) as unknown as StubToasts;
    expect(toastsStub.show).not.toHaveBeenCalled();

    subject.next(true);
    fixture.detectChanges();

    expect(toastsStub.show).toHaveBeenCalledTimes(1);
    const [message, kind] = toastsStub.show.calls.mostRecent().args;
    expect(message).toContain('rival');
    expect(kind).toBe('info');
    expect(el('match-board-opponent-replacing')).toBeNull();
  });

  it('cuando opponentNeedsReplacement$ se mantiene en true no dispara el toast otra vez', () => {
    const subject = new BehaviorSubject<boolean>(false);
    setupWith({
      youNeedsReplacement$: of(false),
      opponentNeedsReplacement$: subject,
    });

    const toastsStub = TestBed.inject(GbaToastService) as unknown as StubToasts;

    subject.next(true);
    fixture.detectChanges();
    subject.next(true);
    fixture.detectChanges();

    expect(toastsStub.show).toHaveBeenCalledTimes(1);
  });

  it('cuando opponentNeedsReplacement$ es true, handDisabled es true', () => {
    setupWith({
      youNeedsReplacement$: of(false),
      opponentNeedsReplacement$: of(true),
    });

    expect(fixture.componentInstance['handDisabled']()).toBeTrue();
  });
});

// ---------------------------------------------------------------------------
// validEvolutionSlots — testeable sin componente.
// ---------------------------------------------------------------------------

describe('validEvolutionSlots', () => {
  function evoCard(evolvesFrom: string | null): CardView {
    return makeCard({ kind: 'POKEMON_FASE_1', evolvesFrom });
  }

  it('devuelve player-active cuando el activo coincide con evolvesFrom y no entró este turno', () => {
    const active = makePokemonSlot({ card: makeCard({ name: 'Weedle' }), enteredPlayThisTurn: false });
    const slots = validEvolutionSlots(evoCard('Weedle'), active, []);
    expect(slots).toContain('player-active');
  });

  it('devuelve player-bench-N cuando ese slot de banca coincide y está asentado', () => {
    const bench2 = makePokemonSlot({ card: makeCard({ name: 'Caterpie' }), enteredPlayThisTurn: false });
    const bench = [null, null, bench2, null, null];
    const slots = validEvolutionSlots(evoCard('Caterpie'), null, bench);
    expect(slots).toContain('player-bench-2');
    expect(slots).not.toContain('player-active');
  });

  it('excluye un slot cuyo Pokémon entró en juego este turno', () => {
    const active = makePokemonSlot({ card: makeCard({ name: 'Weedle' }), enteredPlayThisTurn: true });
    const slots = validEvolutionSlots(evoCard('Weedle'), active, []);
    expect(slots).not.toContain('player-active');
  });

  it('excluye slots cuyo Pokémon no coincide con evolvesFrom', () => {
    const active = makePokemonSlot({ card: makeCard({ name: 'Bulbasaur' }), enteredPlayThisTurn: false });
    const slots = validEvolutionSlots(evoCard('Weedle'), active, []);
    expect(slots).not.toContain('player-active');
  });

  it('devuelve array vacío cuando evolvesFrom es null', () => {
    const active = makePokemonSlot({ card: makeCard({ name: 'Weedle' }), enteredPlayThisTurn: false });
    const slots = validEvolutionSlots(evoCard(null), active, []);
    expect(slots).toEqual([]);
  });

  it('compara evolvesFrom case-insensitively (WEEDLE vs weedle)', () => {
    const active = makePokemonSlot({ card: makeCard({ name: 'weedle' }), enteredPlayThisTurn: false });
    const slots = validEvolutionSlots(evoCard('WEEDLE'), active, []);
    expect(slots).toContain('player-active');
  });

  it('devuelve múltiples slots cuando hay varios Pokémon compatibles en banca', () => {
    const weedle = makePokemonSlot({ card: makeCard({ name: 'Weedle' }), enteredPlayThisTurn: false });
    const bench = [weedle, null, weedle, null, null];
    const slots = validEvolutionSlots(evoCard('Weedle'), null, bench);
    expect(slots).toContain('player-bench-0');
    expect(slots).toContain('player-bench-2');
    expect(slots).not.toContain('player-bench-1');
  });

  it('no incluye slots del rival en ningún caso', () => {
    const active = makePokemonSlot({ card: makeCard({ name: 'Weedle' }), enteredPlayThisTurn: false });
    const slots = validEvolutionSlots(evoCard('Weedle'), active, []);
    expect(slots.every((s) => s.startsWith('player-'))).toBeTrue();
  });
});

describe('MatchBoard — botón de sonido (#515)', () => {
  let fixture: ComponentFixture<MatchBoard>;
  let soundStub: StubSoundService;

  beforeEach(() => {
    soundStub = new StubSoundService();

    TestBed.configureTestingModule({
      imports: [MatchBoard],
      providers: [
        { provide: MatchBoardFacadeService, useValue: { ...NULL_FACADE } },
        { provide: PlayerActionService, useValue: { pending: signal(false), dispatch: jasmine.createSpy() } },
        { provide: PointerCoarseDetector, useValue: { isCoarse: signal(false) } },
        { provide: MatchService, useValue: { surrender: jasmine.createSpy().and.returnValue(of({})) } },
        { provide: MatchStateService, useValue: { activeMatchId: signal(null), isConnected: computed(() => false), errors$: new Subject() } },
        { provide: GbaToastService, useValue: { show: jasmine.createSpy(), toasts: signal([]), dismiss: jasmine.createSpy() } },
        { provide: SoundService, useValue: soundStub },
      ],
    });

    fixture = TestBed.createComponent(MatchBoard);
    fixture.detectChanges();
  });

  function btn(): HTMLButtonElement | null {
    return fixture.nativeElement.querySelector('[data-testid="match-board-sound-toggle"]');
  }

  it('muestra el botón de sonido en el tablero', () => {
    expect(btn()).not.toBeNull();
  });

  it('el botón tiene aria-label "Silenciar música" cuando el sonido está activo', () => {
    expect(btn()?.getAttribute('aria-label')).toBe('Silenciar música');
  });

  it('llama a sound.toggle() al hacer click', () => {
    btn()!.click();
    expect(soundStub.toggle).toHaveBeenCalledTimes(1);
  });

  it('aplica la clase --muted cuando el sonido está desactivado', () => {
    soundStub.toggle();
    fixture.detectChanges();
    expect(btn()?.classList).toContain('match-board__sound-btn--muted');
  });

  it('cambia aria-label a "Activar música" cuando el sonido está desactivado', () => {
    soundStub.toggle();
    fixture.detectChanges();
    expect(btn()?.getAttribute('aria-label')).toBe('Activar música');
  });
});
