import { Injectable, inject } from '@angular/core';
import { takeUntilDestroyed, toObservable } from '@angular/core/rxjs-interop';
import { Observable } from 'rxjs';
import { distinctUntilChanged, map } from 'rxjs/operators';

import { MatchStateService } from '../../../core/services/match-state.service';
import { GbaToastService } from '../../../shared/ui-gba/gba-toast/gba-toast.service';
import type {
  MatchCard,
  MatchCardInPlay,
  MatchLogEntry,
  MatchState,
} from '../domain/match-state';
import type { ActionLogEntry, CardView, MatchStatus, PokemonSlotView } from './board.models';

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

  readonly myHand$: Observable<CardView[]> = this.select(
    (s) => s.you.hand.map(toCardView),
    [],
  );
  readonly myActivePokemon$: Observable<PokemonSlotView | null> = this.select(
    (s) => toSlotView(s.you.active),
    null,
  );
  readonly myBench$: Observable<PokemonSlotView[]> = this.select(
    (s) => s.you.bench.map(toSlotViewNonNull),
    [],
  );
  readonly myPrizeCount$: Observable<number> = this.select((s) => s.you.prizes.remaining, 0);

  readonly opponentActivePokemon$: Observable<PokemonSlotView | null> = this.select(
    (s) => toSlotView(s.opponent.active),
    null,
  );
  readonly opponentBench$: Observable<PokemonSlotView[]> = this.select(
    (s) => s.opponent.bench.map(toSlotViewNonNull),
    [],
  );
  readonly opponentHandCount$: Observable<number> = this.select((s) => s.opponent.handCount, 0);

  readonly isMyTurn$: Observable<boolean> = this.select(
    (s) => s.currentTurn.player === s.youSlot,
    false,
  );
  readonly matchStatus$: Observable<MatchStatus> = this.select<MatchStatus>((s) => s.state, 'WAITING');

  readonly actionLog$: Observable<ActionLogEntry[]> = this.select((s) => s.log.map(toLogEntry), []);

  constructor() {
    // Entregable 2: cada rechazo del backend dispara un toast de error.
    this.matchState.errors$
      .pipe(takeUntilDestroyed())
      .subscribe((rejection) => this.toasts.show(rejection.reason, 'error'));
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
    elementType: card.elementType,
    hp: card.hp,
    weaknessType: card.weaknessType,
    resistanceType: card.resistanceType,
    retreatCost: card.retreatCost,
    evolvesFrom: card.evolvesFrom,
  };
}

export function toSlotView(inPlay: MatchCardInPlay | null): PokemonSlotView | null {
  return inPlay ? toSlotViewNonNull(inPlay) : null;
}

function toSlotViewNonNull(inPlay: MatchCardInPlay): PokemonSlotView {
  const maxHp = inPlay.card.hp;
  const currentHp = maxHp === null ? null : Math.max(0, maxHp - inPlay.damageCounters);
  return {
    card: toCardView(inPlay.card),
    maxHp,
    currentHp,
    damage: inPlay.damageCounters,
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

/** Igualdad estructural barata para `distinctUntilChanged` (frames pequeños). */
function equalByValue<T>(a: T, b: T): boolean {
  return JSON.stringify(a) === JSON.stringify(b);
}
