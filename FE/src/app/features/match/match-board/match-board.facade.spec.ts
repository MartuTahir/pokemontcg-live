import { ApplicationRef, signal, type WritableSignal } from '@angular/core';
import { TestBed } from '@angular/core/testing';
import { Observable, Subject } from 'rxjs';

import { MatchStateService } from '../../../core/services/match-state.service';
import { GbaToastService } from '../../../shared/ui-gba/gba-toast/gba-toast.service';
import type { ActionRejected } from '../domain/action-rejected';
import type { MatchEvent } from '../domain/match-event';
import type { MatchCardInPlay, MatchState } from '../domain/match-state';
import { BOARD_MIDGAME_FIXTURE } from './board.midgame.fixture';
import {
  MatchBoardFacadeService,
  countersToHp,
  resolveOutcome,
  toCardView,
  toLogEntry,
  toSlotView,
} from './match-board.facade';

describe('MatchBoardFacadeService (MB-07)', () => {
  let stateSig: WritableSignal<MatchState | null>;
  let eventsSig: WritableSignal<MatchEvent[]>;
  let errors$: Subject<ActionRejected>;
  let toastSpy: jasmine.SpyObj<GbaToastService>;
  let disconnectSpy: jasmine.Spy;
  let facade: MatchBoardFacadeService;
  let appRef: ApplicationRef;

  beforeEach(() => {
    stateSig = signal<MatchState | null>(null);
    eventsSig = signal<MatchEvent[]>([]);
    errors$ = new Subject<ActionRejected>();
    toastSpy = jasmine.createSpyObj<GbaToastService>('GbaToastService', ['show']);
    disconnectSpy = jasmine.createSpy('disconnect');

    TestBed.configureTestingModule({
      providers: [
        MatchBoardFacadeService,
        {
          provide: MatchStateService,
          useValue: {
            state: stateSig,
            events: eventsSig,
            errors$: errors$.asObservable(),
            disconnect: disconnectSpy,
          },
        },
        { provide: GbaToastService, useValue: toastSpy },
      ],
    });

    facade = TestBed.inject(MatchBoardFacadeService);
    appRef = TestBed.inject(ApplicationRef);
  });

  it('statusEffect$ traduce CONDITION_APPLIED propio a target player', () => {
    stateSig.set({ ...BOARD_MIDGAME_FIXTURE, youSlot: 1 });
    eventsSig.set([{ type: 'CONDITION_APPLIED', player: 'ONE', condition: 'DORMIDO' }]);

    expect(latest(facade.statusEffect$)).toEqual({
      condition: 'DORMIDO',
      target: 'player',
    });
  });

  it('statusEffect$ traduce CONDITION_APPLIED rival a target opponent', () => {
    stateSig.set({ ...BOARD_MIDGAME_FIXTURE, youSlot: 1 });
    eventsSig.set([{ type: 'CONDITION_APPLIED', player: 'TWO', condition: 'ENVENENADO' }]);

    expect(latest(facade.statusEffect$)).toEqual({
      condition: 'ENVENENADO',
      target: 'opponent',
    });
  });

  /** Se suscribe, corre el efecto de `toObservable` y devuelve el último valor. */
  function latest<T>(obs: Observable<T>): T {
    let value!: T;
    let received = false;
    const sub = obs.subscribe((emitted) => {
      value = emitted;
      received = true;
    });
    appRef.tick();
    sub.unsubscribe();
    expect(received).withContext('el observable no emitió ningún valor').toBeTrue();
    return value;
  }

  it('emite fallbacks mientras no hay frame (state === null)', () => {
    expect(latest(facade.myHand$)).toEqual([]);
    expect(latest(facade.myDiscardTop$)).toBeNull();
    expect(latest(facade.myActivePokemon$)).toBeNull();
    expect(latest(facade.myBench$)).toEqual([]);
    expect(latest(facade.myPrizeCount$)).toBe(0);
    expect(latest(facade.opponentActivePokemon$)).toBeNull();
    expect(latest(facade.opponentBench$)).toEqual([]);
    expect(latest(facade.opponentHandCount$)).toBe(0);
    expect(latest(facade.opponentDiscardTop$)).toBeNull();
    expect(latest(facade.isMyTurn$)).toBeFalse();
    expect(latest(facade.matchStatus$)).toBe('WAITING');
    expect(latest(facade.actionLog$)).toEqual([]);
    expect(latest(facade.myPrizesTaken$)).toBe(0);
    expect(latest(facade.opponentPrizesTaken$)).toBe(0);
    expect(latest(facade.opponentPrizeCount$)).toBe(0);
    expect(latest(facade.currentTurn$)).toBeNull();
    expect(latest(facade.myUsername$)).toBe('Tú');
    expect(latest(facade.opponentUsername$)).toBe('Rival');
    expect(latest(facade.sharedStadium$)).toBeNull();
    expect(latest(facade.youNeedsReplacement$)).toBeFalse();
    expect(latest(facade.opponentNeedsReplacement$)).toBeFalse();
    expect(latest(facade.myRetreatedThisTurn$)).toBeFalse();
  });

  it('mapea el frame midgame a los view-models del tablero', () => {
    stateSig.set(BOARD_MIDGAME_FIXTURE);

    const hand = latest(facade.myHand$);
    expect(hand.length).toBe(BOARD_MIDGAME_FIXTURE.you.hand.length);
    expect(hand[0]).toEqual(toCardView(BOARD_MIDGAME_FIXTURE.you.hand[0]));
    expect(latest(facade.myDiscardTop$)).toEqual(
      toCardView(BOARD_MIDGAME_FIXTURE.you.discardPile.at(-1)!),
    );

    const active = latest(facade.myActivePokemon$);
    expect(active).not.toBeNull();
    expect(active!.card.name).toBe('Charmander');
    expect(active!.maxHp).toBe(70);
    expect(active!.currentHp).toBe(50); // 70 HP - 2 counters * 10 = 20 HP damage
    expect(active!.damage).toBe(20); // 2 counters * 10
    expect(active!.energyCount).toBe(1);

    expect(latest(facade.myBench$).length).toBe(2);
    expect(latest(facade.myPrizeCount$)).toBe(4);
    expect(latest(facade.opponentPrizeCount$)).toBe(5);
    expect(latest(facade.opponentActivePokemon$)!.card.name).toBe('Squirtle');
    expect(latest(facade.opponentBench$).length).toBe(1);
    expect(latest(facade.opponentHandCount$)).toBe(4);
    expect(latest(facade.opponentDiscardTop$)).toEqual(
      toCardView(BOARD_MIDGAME_FIXTURE.opponent.discardPile.at(-1)!),
    );
    expect(latest(facade.matchStatus$)).toBe('ACTIVE');
    expect(latest(facade.actionLog$).length).toBe(1);
    expect(latest(facade.myPrizesTaken$)).toBe(BOARD_MIDGAME_FIXTURE.you.prizes.taken);
    expect(latest(facade.opponentPrizesTaken$)).toBe(BOARD_MIDGAME_FIXTURE.opponent.prizes.taken);
    expect(latest(facade.currentTurn$)).toEqual({
      turnNumber: BOARD_MIDGAME_FIXTURE.currentTurn.turnNumber,
      phase: BOARD_MIDGAME_FIXTURE.currentTurn.phase,
    });
    expect(latest(facade.myUsername$)).toBe(BOARD_MIDGAME_FIXTURE.yourUsername);
    expect(latest(facade.opponentUsername$)).toBe(BOARD_MIDGAME_FIXTURE.opponentUsername);
    expect(latest(facade.sharedStadium$)!.card.name).toBe('Centro Pokémon');
    expect(latest(facade.youNeedsReplacement$)).toBeFalse();
    expect(latest(facade.opponentNeedsReplacement$)).toBeFalse();
  });

  it('isMyTurn$ compara currentTurn.player con youSlot', () => {
    stateSig.set({ ...BOARD_MIDGAME_FIXTURE, youSlot: 2 });
    expect(latest(facade.isMyTurn$)).toBeFalse();

    stateSig.set({ ...BOARD_MIDGAME_FIXTURE, youSlot: 1 });
    expect(latest(facade.isMyTurn$)).toBeTrue();
  });

  it('isMyTurn$ es false durante AWAIT_REPLACEMENT aunque el currentTurn.player coincida', () => {
    stateSig.set({
      ...BOARD_MIDGAME_FIXTURE,
      youSlot: 1,
      currentTurn: { player: 1, phase: 'AWAIT_REPLACEMENT', turnNumber: 5 },
    });
    expect(latest(facade.isMyTurn$)).toBeFalse();
  });

  it('youNeedsReplacement$ refleja pendingPromotions del you', () => {
    stateSig.set({
      ...BOARD_MIDGAME_FIXTURE,
      you: { ...BOARD_MIDGAME_FIXTURE.you, needsActiveReplacement: true },
    });
    expect(latest(facade.youNeedsReplacement$)).toBeTrue();

    stateSig.set({
      ...BOARD_MIDGAME_FIXTURE,
      you: { ...BOARD_MIDGAME_FIXTURE.you, needsActiveReplacement: false },
    });
    expect(latest(facade.youNeedsReplacement$)).toBeFalse();
  });

  it('opponentNeedsReplacement$ refleja pendingPromotions del opponent', () => {
    stateSig.set({
      ...BOARD_MIDGAME_FIXTURE,
      opponent: { ...BOARD_MIDGAME_FIXTURE.opponent, needsActiveReplacement: true },
    });
    expect(latest(facade.opponentNeedsReplacement$)).toBeTrue();
  });

  it('reenvía cada ACTION_REJECTED del WS como toast de error', () => {
    errors$.next({
      matchId: 1,
      actionType: 'PLAY_TRAINER',
      errorCode: 'RULE_VIOLATION',
      reason: 'No podés jugar ese entrenador ahora.',
    });

    expect(toastSpy.show).toHaveBeenCalledWith(
      'No podés jugar ese entrenador ahora.',
      'error',
    );
  });

  describe('mapeo wire → view-model (funciones puras)', () => {
    it('toSlotView devuelve null para un slot vacío', () => {
      expect(toSlotView(null)).toBeNull();
    });

    it('toCardView expone los campos públicos de la carta', () => {
      const card = BOARD_MIDGAME_FIXTURE.you.hand[0];
      expect(toCardView(card)).toEqual(
        jasmine.objectContaining({ id: card.id, name: card.name, kind: card.type }),
      );
    });

    it('currentHp se clampa a 0 cuando el daño supera los PS', () => {
      const inPlay: MatchCardInPlay = {
        ...BOARD_MIDGAME_FIXTURE.you.active!,
        damageCounters: 999,
      };
      expect(toSlotView(inPlay)!.currentHp).toBe(0);
    });

    it('toCardView conserva los ataques (incluido nameEs) para el panel de acciones', () => {
      const card = {
        ...BOARD_MIDGAME_FIXTURE.you.active!.card,
        attacks: [
          {
            name: 'Ember',
            nameEs: 'Ascuas',
            baseDamage: 30,
            energyCost: ['FIRE', 'COLORLESS'],
            effectText: 'Discard an Energy attached to this Pokemon.',
          },
          {
            name: 'Tackle',
            baseDamage: 10,
            energyCost: ['COLORLESS'],
            effectText: null,
          },
        ],
      };

      expect(toCardView(card).attacks).toEqual([
        {
          name: 'Ember',
          nameEs: 'Ascuas',
          baseDamage: 30,
          energyCost: ['FIRE', 'COLORLESS'],
          effectText: 'Discard an Energy attached to this Pokemon.',
        },
        {
          name: 'Tackle',
          nameEs: undefined,
          baseDamage: 10,
          energyCost: ['COLORLESS'],
          effectText: null,
        },
      ]);
    });

    it('currentHp es null si la carta no declara PS', () => {
      const energy = BOARD_MIDGAME_FIXTURE.you.hand.find((c) => c.hp === null)!;
      const inPlay: MatchCardInPlay = {
        card: energy,
        damageCounters: 0,
        attachedEnergies: [],
        attachedTool: null,
        conditions: [],
        enteredPlayThisTurn: false,
        activeModifiers: [],
      };
      expect(toSlotView(inPlay)!.currentHp).toBeNull();
    });

    it('toLogEntry copia la entrada del registro', () => {
      const entry = BOARD_MIDGAME_FIXTURE.log[0];
      expect(toLogEntry(entry)).toEqual(
        jasmine.objectContaining({ seq: entry.seq, eventType: entry.eventType }),
      );
    });
  });

  describe('suddenDeathRound$ (#489)', () => {
    it('emite roundNumber cuando llega un nuevo SUDDEN_DEATH_ROUND_START', () => {
      eventsSig.set([{ type: 'SUDDEN_DEATH_ROUND_START', roundNumber: 1 }]);
      expect(latest(facade.suddenDeathRound$)).toBe(1);
    });

    it('no emite para eventos de otro tipo', () => {
      eventsSig.set([{ type: 'TURN_STARTED' }]);
      const values: number[] = [];
      const sub = facade.suddenDeathRound$.subscribe((v) => values.push(v));
      appRef.tick();
      sub.unsubscribe();
      expect(values).toEqual([]);
    });
  });

  describe('coinFlipForEffect$ (#509)', () => {
    it('emite el evento cuando llega un COIN_FLIP_FOR_EFFECT', () => {
      const event = {
        type: 'COIN_FLIP_FOR_EFFECT' as const,
        player: 'ONE' as const,
        attackName: 'Giant Wave',
        flipResults: ['TAILS'],
        tally: 0,
      };
      eventsSig.set([event]);
      expect(latest(facade.coinFlipForEffect$)).toEqual(event);
    });

    it('no emite para eventos de otro tipo', () => {
      eventsSig.set([{ type: 'TURN_STARTED' }]);
      const values: unknown[] = [];
      const sub = facade.coinFlipForEffect$.subscribe((v) => values.push(v));
      appRef.tick();
      sub.unsubscribe();
      expect(values).toEqual([]);
    });
  });

  describe('coinFlipSetup$ (#509)', () => {
    it('emite el evento cuando llega un COIN_FLIP_RESOLVED', () => {
      const event = {
        type: 'COIN_FLIP_RESOLVED' as const,
        player: 'ONE' as const,
        flipResults: ['HEADS'],
      };
      eventsSig.set([event]);
      expect(latest(facade.coinFlipSetup$)).toEqual(event);
    });

    it('no emite para eventos de otro tipo', () => {
      eventsSig.set([{ type: 'TURN_STARTED' }]);
      const values: unknown[] = [];
      const sub = facade.coinFlipSetup$.subscribe((v) => values.push(v));
      appRef.tick();
      sub.unsubscribe();
      expect(values).toEqual([]);
    });
  });

  describe('myRetreatedThisTurn$ (RF-01b)', () => {
    it('defaults to false when state is null', () => {
      expect(latest(facade.myRetreatedThisTurn$)).toBeFalse();
    });

    it('reflects false from the midgame fixture', () => {
      stateSig.set(BOARD_MIDGAME_FIXTURE);
      expect(latest(facade.myRetreatedThisTurn$)).toBeFalse();
    });

    it('reflects true when the player has already retreated this turn', () => {
      stateSig.set({
        ...BOARD_MIDGAME_FIXTURE,
        you: { ...BOARD_MIDGAME_FIXTURE.you, retreatedThisTurn: true },
      });
      expect(latest(facade.myRetreatedThisTurn$)).toBeTrue();
    });
  });

  describe('countersToHp (pure helper)', () => {
    it('converts 0 counters to 0 HP', () => {
      expect(countersToHp(0)).toBe(0);
    });

    it('converts 1 counter to 10 HP', () => {
      expect(countersToHp(1)).toBe(10);
    });

    it('converts 3 counters to 30 HP (standard attack damage)', () => {
      expect(countersToHp(3)).toBe(30);
    });

    it('converts 7 counters to 70 HP (full Charmander HP)', () => {
      expect(countersToHp(7)).toBe(70);
    });

    it('converts large counter values correctly', () => {
      expect(countersToHp(999)).toBe(9990);
    });
  });

  describe('fin de partida (MB-11)', () => {
    it('isMatchFinished$ es true solo en estado FINISHED', () => {
      expect(latest(facade.isMatchFinished$)).toBeFalse(); // state null → fallback
      stateSig.set({ ...BOARD_MIDGAME_FIXTURE, state: 'ACTIVE' });
      expect(latest(facade.isMatchFinished$)).toBeFalse();
      stateSig.set({ ...BOARD_MIDGAME_FIXTURE, state: 'FINISHED', winner: 1, youSlot: 1 });
      expect(latest(facade.isMatchFinished$)).toBeTrue();
    });

    it('isMatchFinished$ es false cuando state=FINISHED pero winner=null (#489)', () => {
      stateSig.set({ ...BOARD_MIDGAME_FIXTURE, state: 'FINISHED', winner: null });
      expect(latest(facade.isMatchFinished$)).toBeFalse();
    });

    it('isMatchFinished$ es true cuando state=FINISHED y winner=1 (#489)', () => {
      stateSig.set({ ...BOARD_MIDGAME_FIXTURE, state: 'FINISHED', winner: 1, youSlot: 1 });
      expect(latest(facade.isMatchFinished$)).toBeTrue();
    });

    it('matchOutcome$ resuelve el resultado desde la perspectiva (youSlot)', () => {
      stateSig.set({ ...BOARD_MIDGAME_FIXTURE, state: 'FINISHED', winner: 1, youSlot: 1 });
      expect(latest(facade.matchOutcome$)).toBe('WIN');

      stateSig.set({ ...BOARD_MIDGAME_FIXTURE, state: 'FINISHED', winner: 1, youSlot: 2 });
      expect(latest(facade.matchOutcome$)).toBe('LOSE');

      stateSig.set({ ...BOARD_MIDGAME_FIXTURE, state: 'FINISHED', winner: 'TIE', youSlot: 1 });
      expect(latest(facade.matchOutcome$)).toBe('TIE');
    });

    it('matchOutcome$ es null mientras no haya ganador', () => {
      stateSig.set({ ...BOARD_MIDGAME_FIXTURE, winner: null });
      expect(latest(facade.matchOutcome$)).toBeNull();
    });

    it('matchEndReason$ expone la razón de cierre del frame', () => {
      expect(latest(facade.matchEndReason$)).toBeNull(); // state null → fallback
      stateSig.set({
        ...BOARD_MIDGAME_FIXTURE,
        state: 'FINISHED',
        winner: 2,
        youSlot: 1,
        endReason: 'KNOCKOUT',
      });
      expect(latest(facade.matchEndReason$)).toBe('KNOCKOUT');
    });

    it('leaveMatch() delega en MatchStateService.disconnect()', () => {
      facade.leaveMatch();
      expect(disconnectSpy).toHaveBeenCalledTimes(1);
    });

    describe('resolveOutcome (función pura, perspectiva del viewer)', () => {
      it('null mientras no hay ganador', () => {
        expect(resolveOutcome(null, 1)).toBeNull();
      });

      it('TIE devuelve TIE independientemente del slot', () => {
        expect(resolveOutcome('TIE', 1)).toBe('TIE');
        expect(resolveOutcome('TIE', 2)).toBe('TIE');
      });

      it('WIN cuando el ganador coincide con youSlot; LOSE si no', () => {
        expect(resolveOutcome(1, 1)).toBe('WIN');
        expect(resolveOutcome(2, 2)).toBe('WIN');
        expect(resolveOutcome(1, 2)).toBe('LOSE');
        expect(resolveOutcome(2, 1)).toBe('LOSE');
      });
    });
  });
});
