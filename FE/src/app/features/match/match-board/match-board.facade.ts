import { Injectable, effect, inject } from '@angular/core';
import { takeUntilDestroyed, toObservable, toSignal } from '@angular/core/rxjs-interop';
import { Observable, combineLatest, from } from 'rxjs';
import {
  distinctUntilChanged,
  filter,
  map,
  mergeMap,
  pairwise,
  scan,
  startWith,
  switchMap,
} from 'rxjs/operators';

import { type ElementType, normalizeElementType } from '../../../shared/models/card.model';

import { MatchStateService } from '../../../core/services/match-state.service';
import { GbaToastService } from '../../../shared/ui-gba/gba-toast/gba-toast.service';
import { isChatErrorCode } from '../domain/action-rejected';
import type {
  AttackResolvedEvent,
  CoinFlipForEffectEvent,
  CoinFlipResolvedEvent,
  ConditionAppliedEvent,
  MatchEvent,
  MulliganDeclaredEvent,
  PlayCardEvent,
  StatusConditionName,
  SuddenDeathRoundStartEvent,
} from '../domain/match-event';
import type {
  MatchCard,
  MatchCardInPlay,
  MatchEndReason,
  MatchLogEntry,
  MatchState,
  PendingDeckSearch,
  PlayerSlot,
  SetupPhase,
  TurnPhaseName,
  MatchWinner,
} from '../domain/match-state';
import type {
  AttackView,
  ActionLogEntry,
  CardView,
  MatchOutcome,
  MatchStatus,
  PokemonSlotView,
} from './board.models';

export interface StatusEffectCue {
  readonly condition: StatusConditionName;
  readonly target: 'player' | 'opponent';
}

/**
 * #502 — Feedback de daño puntual: cuántos puntos recibió un activo y de qué
 * lado. Un `ATTACK_RESOLVED` puede emitir hasta dos cues: el daño al defensor
 * y el daño de retroceso (recoil) al atacante. `amount` es siempre positivo.
 */
export interface DamageFeedbackCue {
  readonly target: 'player' | 'opponent';
  readonly amount: number;
}

/**
 * #435 — Señal puntual de impacto de ataque: el tipo de elemento del atacante y
 * sobre qué activo (propio/rival) se reproduce. El overlay siempre se muestra
 * sobre el **defensor**, así que `target` es el lado opuesto al atacante.
 */
export interface AttackEffectCue {
  readonly elementType: ElementType;
  readonly target: 'player' | 'opponent';
}

/**
 * MB-07 — Facade del tablero. Capa de abstracción (GoF Facade) entre el
 * `MatchStateService` (signals del WebSocket, ya filtrado por perspectiva) y el
 * tablero: expone observables tipados y ya mapeados a view-models, de modo que
 * MB-02..MB-12 no toquen `MatchState` crudo.
 *
 * <p>El turno propio se resuelve con `currentTurn.player === youSlot` — el
 * backend manda `youSlot` (1|2) en cada frame, así no hay que recordar el slot
 * entre reloads.</p>
 *
 * <p>Además, los `ACTION_REJECTED` del WS se reenvían como toast de error
 * (Entregable 2): el facade es el único consumidor del stream de errores del
 * tablero, así que la traducción rechazo → toast vive acá y no se duplica.</p>
 */
@Injectable({ providedIn: 'root' })
export class MatchBoardFacadeService {
  private readonly matchState = inject(MatchStateService);
  private readonly toasts = inject(GbaToastService);

  /** Último `MatchState` recibido como stream (`null` antes del primer frame). */
  private readonly state$: Observable<MatchState | null> = toObservable(this.matchState.state);

  /** Log acumulado de eventos públicos del Observer (#218) como stream. */
  private readonly events$: Observable<MatchEvent[]> = toObservable(this.matchState.events);

  /**
   * Stream de eventos `PLAY_CARD` (#402) en orden de llegada, uno por carta jugada.
   * Se calcula como el diff append-only entre snapshots consecutivos del log,
   * filtrando por tipo — así los suscriptores reciben el evento puntual y no la
   * lista entera.
   */
  readonly playCardEvent$: Observable<PlayCardEvent> = this.events$.pipe(
    startWith([] as MatchEvent[]),
    pairwise(),
    mergeMap(([previous, current]) => current.slice(previous.length)),
    filter((event): event is PlayCardEvent => event.type === 'PLAY_CARD'),
  );

  readonly suddenDeathRound$: Observable<number> = this.events$.pipe(
    startWith([] as MatchEvent[]),
    pairwise(),
    mergeMap(([prev, curr]) => curr.slice(prev.length)),
    filter((e): e is SuddenDeathRoundStartEvent => e.type === 'SUDDEN_DEATH_ROUND_START'),
    map((e) => e.roundNumber),
  );

  readonly coinFlipForEffect$: Observable<CoinFlipForEffectEvent> = this.events$.pipe(
    startWith([] as MatchEvent[]),
    pairwise(),
    mergeMap(([prev, curr]) => curr.slice(prev.length)),
    filter((e): e is CoinFlipForEffectEvent => e.type === 'COIN_FLIP_FOR_EFFECT'),
  );

  readonly coinFlipSetup$: Observable<CoinFlipResolvedEvent> = this.events$.pipe(
    startWith([] as MatchEvent[]),
    pairwise(),
    mergeMap(([prev, curr]) => curr.slice(prev.length)),
    filter((e): e is CoinFlipResolvedEvent => e.type === 'COIN_FLIP_RESOLVED'),
  );

  readonly myHand$: Observable<CardView[]> = this.select(
    (s) => s.you.hand.map(toCardView),
    [],
  );
  readonly myDiscardTop$: Observable<CardView | null> = this.select(
    (s) => toDiscardTop(s.you.discardPile),
    null,
  );
  readonly myActivePokemon$: Observable<PokemonSlotView | null> = this.select(
    (s) => toSlotView(s.you.active),
    null,
  );
  readonly myBench$: Observable<(PokemonSlotView | null)[]> = this.select(
    (s) => s.you.bench.map(toSlotView),
    [],
  );
  readonly myPrizeCount$: Observable<number> = this.select((s) => s.you.prizes.remaining, 0);
  readonly opponentPrizeCount$: Observable<number> = this.select(
    (s) => s.opponent.prizes.remaining,
    0,
  );
  readonly myDeckCount$: Observable<number> = this.select((s) => s.you.deckCount, 0);
  readonly opponentDeckCount$: Observable<number> = this.select((s) => s.opponent.deckCount, 0);

  readonly opponentActivePokemon$: Observable<PokemonSlotView | null> = this.select(
    (s) => toSlotView(s.opponent.active),
    null,
  );
  readonly opponentBench$: Observable<(PokemonSlotView | null)[]> = this.select(
    (s) => s.opponent.bench.map(toSlotView),
    [],
  );
  readonly opponentHandCount$: Observable<number> = this.select((s) => s.opponent.handCount, 0);
  readonly opponentDiscardTop$: Observable<CardView | null> = this.select(
    (s) => toDiscardTop(s.opponent.discardPile),
    null,
  );

  readonly myDiscardPile$: Observable<CardView[]> = this.select(
    (s) => s.you.discardPile.map(toCardView),
    [],
  );
  readonly opponentDiscardPile$: Observable<CardView[]> = this.select(
    (s) => s.opponent.discardPile.map(toCardView),
    [],
  );

  readonly isMyTurn$: Observable<boolean> = this.select(
    (s) => s.currentTurn.player === s.youSlot && s.currentTurn.phase !== 'AWAIT_REPLACEMENT',
    false,
  );
  readonly matchStatus$: Observable<MatchStatus> = this.select<MatchStatus>((s) => s.state, 'WAITING');

  /** Slot propio (1|2) del jugador autenticado — estable durante toda la partida. */
  readonly youSlot$: Observable<1 | 2> = this.select((s) => s.youSlot, 1 as 1 | 2);

  /** `true` una vez que la partida cerró (`FINISHED`) con ganador definitivo. MB-11 gatea el overlay con esto. */
  readonly isMatchFinished$: Observable<boolean> = this.select(
    (s) => s.state === 'FINISHED' && s.winner !== null,
    false,
  );

  /**
   * Resultado desde la perspectiva del jugador autenticado (`WIN`/`LOSE`/`TIE`),
   * o `null` mientras no haya ganador. Resuelve `winner` contra `youSlot` acá para
   * que el overlay de fin (MB-11) no toque `MatchState` crudo.
   */
  readonly matchOutcome$: Observable<MatchOutcome | null> = this.select(
    (s) => resolveOutcome(s.winner, s.youSlot),
    null,
  );

  /** Razón de cierre (`PRIZES`/`KNOCKOUT`/`DECK_OUT`/`SURRENDER`) o `null` si sigue en juego. */
  readonly matchEndReason$: Observable<MatchEndReason> = this.select((s) => s.endReason, null);

  /** Fase del setup interactivo (RF-01a, #349). `null` cuando no está en SETUP. */
  readonly setupPhase$: Observable<SetupPhase | null> = this.select(
    (s) => s.setupPhase ?? null,
    null,
  );

  /** Slot (1|2) del jugador que elige cara/sello. `null` fuera de COIN_FLIP_PENDING. */
  readonly coinFlipChooserSlot$: Observable<1 | 2 | null> = this.select(
    (s) => s.coinFlipChooserSlot ?? null,
    null,
  );

  /** Slot (1|2) del ganador del flip. `null` hasta que se resuelva. */
  readonly coinFlipWinnerSlot$: Observable<1 | 2 | null> = this.select(
    (s) => s.coinFlipWinnerSlot ?? null,
    null,
  );

  /**
   * `true` cuando el jugador ya confirmó su listo en PLACEMENT_PENDING pero el
   * rival aún no lo hizo. Permite al tablero mostrar "Esperando al rival...".
   */
  readonly setupConfirmed$: Observable<boolean> = this.select(
    (s) => s.yourSetupConfirmed ?? false,
    false,
  );

  readonly mulliganBonusAvailable$: Observable<number | null> = this.select(
    (s) => s.mulliganBonusAvailable ?? null,
    null,
  );

  /**
   * Mulligans declarados que afectan al viewer (#395): los eventos
   * `MULLIGAN_DECLARED` cuyo `player` coincide con el slot propio. El overlay
   * los muestra de a uno (con la mano revelada que volvió al mazo).
   */
  readonly myMulligansDeclared$: Observable<MulliganDeclaredEvent[]> = combineLatest([
    this.events$,
    this.youSlot$,
  ]).pipe(
    map(([events, youSlot]) =>
      events.filter(
        (event): event is MulliganDeclaredEvent =>
          event.type === 'MULLIGAN_DECLARED' && playerToSlot(event.player) === youSlot,
      ),
    ),
    distinctUntilChanged(equalByValue),
  );

  readonly statusEffect$: Observable<StatusEffectCue> = combineLatest([
    this.events$,
    this.youSlot$,
  ]).pipe(
    scan(
      (acc, [events, youSlot]) => {
        const conditionEvents = events.filter(
          (event): event is ConditionAppliedEvent => event.type === 'CONDITION_APPLIED',
        );
        const newEvents = conditionEvents.slice(acc.seenCount);
        return { seenCount: conditionEvents.length, newEvents, youSlot };
      },
      {
        seenCount: 0,
        newEvents: [] as ConditionAppliedEvent[],
        youSlot: 1 as 1 | 2,
      },
    ),
    filter(({ newEvents }) => newEvents.length > 0),
    switchMap(({ newEvents, youSlot }) =>
      from(newEvents).pipe(
        map((event) => ({
          condition: event.condition,
          target: playerToSlot(event.player) === youSlot ? 'player' as const : 'opponent' as const,
        })),
      ),
    ),
  );

  /**
   * #502 — Feedback de daño por cada `ATTACK_RESOLVED` nuevo. Mismo patrón
   * append-only que `statusEffect$`. Los montos viajan en el propio evento
   * (no hace falta leer el estado): el daño al defensor va sobre el lado
   * opuesto al atacante, y el recoil (`attackerSelfDamage`) sobre el atacante.
   * Sólo emite cues con monto > 0, así que un ataque sin daño no anima nada.
   */
  readonly damageFeedback$: Observable<DamageFeedbackCue> = combineLatest([
    this.events$,
    this.youSlot$,
  ]).pipe(
    scan(
      (acc, [events, youSlot]) => {
        const attackEvents = events.filter(
          (event): event is AttackResolvedEvent => event.type === 'ATTACK_RESOLVED',
        );
        const newEvents = attackEvents.slice(acc.seenCount);
        return { seenCount: attackEvents.length, newEvents, youSlot };
      },
      {
        seenCount: 0,
        newEvents: [] as AttackResolvedEvent[],
        youSlot: 1 as 1 | 2,
      },
    ),
    filter(({ newEvents }) => newEvents.length > 0),
    switchMap(({ newEvents, youSlot }) =>
      from(newEvents).pipe(
        mergeMap((event) => {
          const attackerIsMe = playerToSlot(event.player) === youSlot;
          const cues: DamageFeedbackCue[] = [];
          if (event.defenderDamage > 0) {
            cues.push({ target: attackerIsMe ? 'opponent' : 'player', amount: event.defenderDamage });
          }
          if (event.attackerSelfDamage > 0) {
            cues.push({ target: attackerIsMe ? 'player' : 'opponent', amount: event.attackerSelfDamage });
          }
          return from(cues);
        }),
      ),
    ),
  );

  /**
   * #435 — Emite un `AttackEffectCue` por cada `ATTACK_RESOLVED` nuevo. Mismo
   * patrón append-only que `statusEffect$`: el `scan` cuenta los ataques ya
   * vistos y emite sólo los nuevos. El tipo de elemento no viaja en el evento,
   * así que se lee del activo del atacante en el frame actual (`withLatestFrom`).
   */
  readonly attackEffect$: Observable<AttackEffectCue> = combineLatest([
    this.events$,
    this.youSlot$,
    this.state$,
  ]).pipe(
    scan(
      (acc, [events, youSlot, state]) => {
        const attackEvents = events.filter(
          (event): event is AttackResolvedEvent => event.type === 'ATTACK_RESOLVED',
        );
        const newEvents = attackEvents.slice(acc.seenCount);
        return { seenCount: attackEvents.length, newEvents, youSlot, state };
      },
      {
        seenCount: 0,
        newEvents: [] as AttackResolvedEvent[],
        youSlot: 1 as 1 | 2,
        state: null as MatchState | null,
      },
    ),
    filter(({ newEvents }) => newEvents.length > 0),
    switchMap(({ newEvents, youSlot, state }) =>
      from(newEvents).pipe(
        map((event): AttackEffectCue | null => {
          if (!state) return null;
          const attackerIsMe = playerToSlot(event.player) === youSlot;
          const attackerActive = attackerIsMe ? state.you.active : state.opponent.active;
          const rawType = toSlotView(attackerActive)?.card.elementType ?? '';
          return {
            elementType: normalizeElementType(rawType),
            // El overlay se reproduce sobre el defensor (lado opuesto al atacante).
            target: attackerIsMe ? 'opponent' : 'player',
          };
        }),
        filter((cue): cue is AttackEffectCue => cue !== null),
      ),
    ),
  );

  readonly actionLog$: Observable<ActionLogEntry[]> = this.select((s) => s.log.map(toLogEntry), []);

  /**
   * Whether the authenticated player has already retreated their Active this
   * turn (RF-01b: 1 retreat per turn). Drives the disabled state of the
   * Retreat button in `ActivePokemonCard` without a backend roundtrip.
   */
  readonly myRetreatedThisTurn$: Observable<boolean> = this.select(
    (s) => s.you.retreatedThisTurn,
    false,
  );

  /** Estadio compartido en juego, o `null` si no hay ninguno. MB-04b (#335). */
  readonly sharedStadium$: Observable<PokemonSlotView | null> = this.select(
    (s) => toSlotView(s.sharedStadium),
    null,
  );

  /** Username del jugador autenticado, resuelto por el BE desde el roster (#328). */
  readonly myUsername$: Observable<string> = this.select((s) => s.yourUsername, 'Tú');

  /** Username del oponente, resuelto por el BE desde el roster (#328). */
  readonly opponentUsername$: Observable<string> = this.select((s) => s.opponentUsername, 'Rival');

  /** Premios tomados por el jugador (de 0 a 6). MB-02 alimenta `PlayerProfile`. */
  readonly myPrizesTaken$: Observable<number> = this.select((s) => s.you.prizes.taken, 0);

  /** Premios tomados por el rival (de 0 a 6). MB-02 alimenta `PlayerProfile`. */
  readonly opponentPrizesTaken$: Observable<number> = this.select((s) => s.opponent.prizes.taken, 0);

  /**
   * Turno actual con número y fase. `null` antes del primer frame del WS.
   * MB-02 lo usa para armar el chip "Turno N · FASE" del side panel.
   */
  readonly currentTurn$: Observable<{ turnNumber: number; phase: TurnPhaseName } | null> = this.select(
    (s) => ({ turnNumber: s.currentTurn.turnNumber, phase: s.currentTurn.phase }),
    null,
  );

  readonly youNeedsReplacement$: Observable<boolean> = this.select(
    (s) => s.you.needsActiveReplacement,
    false,
  );

  readonly opponentNeedsReplacement$: Observable<boolean> = this.select(
    (s) => s.opponent.needsActiveReplacement,
    false,
  );

  /** #409 — `true` cuando es a vos a quien le toca elegir la carta de premio. */
  readonly youNeedsPrizeSelection$: Observable<boolean> = this.select(
    (s) => s.you.needsPrizeSelection,
    false,
  );

  /** #409 — `true` cuando el rival está eligiendo su carta de premio. */
  readonly opponentNeedsPrizeSelection$: Observable<boolean> = this.select(
    (s) => s.opponent.needsPrizeSelection,
    false,
  );

  /** #464 — `true` cuando este jugador debe elegir un bench para el forced switch. */
  readonly youNeedsForcedSwitch$: Observable<boolean> = this.select(
    (s) => s.you.needsForcedSwitch,
    false,
  );

  /** #464 — `true` cuando el rival debe elegir un bench para el forced switch. */
  readonly opponentNeedsForcedSwitch$: Observable<boolean> = this.select(
    (s) => s.opponent.needsForcedSwitch,
    false,
  );

  /**
   * #464 Cat. B — spec de búsqueda de mazo, solo presente para el atacante
   * durante `AWAIT_DECK_SEARCH`. `null` para el defensor o fuera de esa fase.
   */
  readonly pendingDeckSearch$: Observable<PendingDeckSearch | null> = this.select(
    (s) => s.pendingDeckSearch ?? null,
    null,
  );

  private _prevYouNeedsReplacement = false;
  private _prevYouNeedsPrizeSelection = false;
  private _prevYouNeedsForcedSwitch = false;

  constructor() {
    // Entregable 2: cada rechazo del backend dispara un toast de error.
    this.matchState.errors$
      .pipe(takeUntilDestroyed())
      .subscribe((rejection) => {
        if (isChatErrorCode(rejection.errorCode)) {
          return;
        }
        this.toasts.show(rejection.reason, 'error');
      });

    const youNeedsReplacement = toSignal(this.youNeedsReplacement$, { initialValue: false });
    effect(() => {
      const current = youNeedsReplacement();
      if (current && !this._prevYouNeedsReplacement) {
        this.toasts.show('Tu Pokémon fue derrotado. Elegí uno de tu banca para continuar.', 'warning');
      }
      this._prevYouNeedsReplacement = current;
    });

    // #409 — disparamos un toast info cuando le toca a este jugador elegir su
    // carta de premio. Solo en la transición a `true` para no spamear el toast
    // mientras la pausa dura.
    const youNeedsPrize = toSignal(this.youNeedsPrizeSelection$, { initialValue: false });
    effect(() => {
      const current = youNeedsPrize();
      if (current && !this._prevYouNeedsPrizeSelection) {
        this.toasts.show('¡KO! Elegí una carta de premio.', 'info');
      }
      this._prevYouNeedsPrizeSelection = current;
    });

    const youNeedsForcedSwitch = toSignal(this.youNeedsForcedSwitch$, { initialValue: false });
    effect(() => {
      const current = youNeedsForcedSwitch();
      if (current && !this._prevYouNeedsForcedSwitch) {
        this.toasts.show('¡Tu rival te forzó a cambiar! Elegí un Pokémon de tu banca.', 'warning');
      }
      this._prevYouNeedsForcedSwitch = current;
    });
  }

  /**
   * Cierra la partida activa: corta las suscripciones del WebSocket y resetea el
   * estado del tablero. Lo usa MB-11 al "Volver al overworld"; la navegación
   * queda en el componente (es responsabilidad de routing, no del facade).
   */
  leaveMatch(): void {
    this.matchState.disconnect();
  }

  /**
   * Deriva un observable tipado del último `MatchState`: aplica `project`
   * cuando hay frame, `fallback` mientras `state` es `null`, y deduplica por
   * valor para no re-emitir frames idénticos.
   */
  private select<T>(project: (state: MatchState) => T, fallback: T): Observable<T> {
    return this.state$.pipe(
      map((state) => (state ? project(state) : fallback)),
      distinctUntilChanged(equalByValue),
    );
  }
}

// --- Mapeo wire → view-model (funciones puras, testeables sin Angular) -------

export function toCardView(card: MatchCard): CardView {
  return {
    id: card.id,
    name: card.name,
    kind: card.type,
    elementType: card.elementType ?? '',
    hp: card.hp,
    weaknessType: card.weaknessType,
    resistanceType: card.resistanceType,
    retreatCost: card.retreatCost,
    evolvesFrom: card.evolvesFrom,
    imageUrl: card.imageUrl || cardImageUrl(card.id),
    imageUrlEs: card.imageUrlEs,
    attacks: card.attacks?.map(toAttackView) ?? [],
  };
}

function toDiscardTop(discardPile: readonly MatchCard[]): CardView | null {
  const top = discardPile.at(-1);
  return top ? toCardView(top) : null;
}

/**
 * Deriva la URL del arte XY1 (pokemontcg.io) desde el id de carta
 * (`{set}-{number}` → `https://images.pokemontcg.io/{set}/{number}.png`).
 * Pura y exportada para reusarse donde solo se tiene el id (p. ej. la mano
 * revelada del mulligan, #395), no el `CardView` completo.
 */
export function cardImageUrl(id: string): string {
  const dashIndex = id.lastIndexOf('-');
  if (dashIndex === -1) return '';
  const set = id.slice(0, dashIndex);
  const number = id.slice(dashIndex + 1);
  return `https://images.pokemontcg.io/${set}/${number}.png`;
}

const BENCH_TARGET_ATTACK_NAMES = new Set([
  'Mach Punch',    // Ledian (xy1-7)
  'Wild Barking',  // Stoutland (xy1-110)
  'Break Through', // Xerneas-EX (xy1-97/146)
]);

function toAttackView(attack: MatchCard['attacks'][number]): AttackView {
  return {
    name: attack.name,
    nameEs: attack.nameEs,
    baseDamage: attack.baseDamage,
    energyCost: [...attack.energyCost],
    effectText: attack.effectText,
    ...(BENCH_TARGET_ATTACK_NAMES.has(attack.name) && { requiresBenchTarget: true }),
  };
}

/**
 * Converts backend damage counters to HP points.
 * The backend places one counter per 10 HP of damage dealt (RF-01c/RF-01d),
 * so the view layer must multiply before displaying or computing remaining HP.
 */
export function countersToHp(counters: number): number {
  return counters * 10;
}

export function toSlotView(inPlay: MatchCardInPlay | null): PokemonSlotView | null {
  return inPlay ? toSlotViewNonNull(inPlay) : null;
}

function toSlotViewNonNull(inPlay: MatchCardInPlay): PokemonSlotView {
  const maxHp = inPlay.card.hp;
  const currentHp = maxHp === null ? null : Math.max(0, maxHp - countersToHp(inPlay.damageCounters));
  return {
    card: toCardView(inPlay.card),
    maxHp,
    currentHp,
    damage: countersToHp(inPlay.damageCounters),
    attachedEnergies: inPlay.attachedEnergies.map(toCardView),
    energyCount: inPlay.attachedEnergies.length,
    attachedTool: inPlay.attachedTool ? toCardView(inPlay.attachedTool) : null,
    conditions: inPlay.conditions,
    enteredPlayThisTurn: inPlay.enteredPlayThisTurn,
  };
}

export function toLogEntry(entry: MatchLogEntry): ActionLogEntry {
  return {
    seq: entry.seq,
    turnNumber: entry.turnNumber,
    eventType: entry.eventType,
    payload: entry.payload,
    createdAt: entry.createdAt,
  };
}

/**
 * Resuelve el resultado del match desde la perspectiva del viewer (`youSlot`):
 * `null` si todavía no hay ganador, `TIE` en empate, y `WIN`/`LOSE` comparando
 * el slot ganador contra el propio. Pura y testeable sin Angular.
 */
export function resolveOutcome(winner: MatchWinner, youSlot: 1 | 2): MatchOutcome | null {
  if (winner === null) {
    return null;
  }
  if (winner === 'TIE') {
    return 'TIE';
  }
  return winner === youSlot ? 'WIN' : 'LOSE';
}

/** Convierte el `PlayerSlot` del wire (`'ONE'`/`'TWO'`) al slot numérico (`1`/`2`). */
function playerToSlot(player: PlayerSlot): 1 | 2 {
  return player === 'ONE' ? 1 : 2;
}

/** Igualdad estructural barata para `distinctUntilChanged` (frames pequeños). */
function equalByValue<T>(a: T, b: T): boolean {
  return JSON.stringify(a) === JSON.stringify(b);
}
