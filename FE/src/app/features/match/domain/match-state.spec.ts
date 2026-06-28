import { ActionRejected, ErrorCode, isErrorCode } from './action-rejected';
import {
  AttackResolvedEvent,
  KnockoutEvent,
  MatchEvent,
  MatchEventType,
  isMatchEventType,
} from './match-event';
import { MatchActiveModifier, MatchState } from './match-state';

/**
 * Tests de shape — replican samples canónicos del wire BE y dependen de que
 * el compilador rechace cualquier divergencia. Si el BE cambia el contrato y
 * acá no se actualiza, estos asserts dejan de compilar.
 */
describe('match domain — shape tests', () => {
  it('MatchState acepta un sample completo con perspectiva propia y vacíos del oponente', () => {
    const sample: MatchState = {
      matchId: 42,
      state: 'ACTIVE',
      youSlot: 1,
      yourUsername: 'Ash',
      opponentUsername: 'Gary',
      currentTurn: { player: 1, phase: 'MAIN', turnNumber: 3 },
      you: {
        active: {
          card: {
            id: 'xy1-1',
            name: 'Venusaur',
            type: 'POKEMON',
            elementType: 'GRASS',
            hp: 150,
            weaknessType: 'FIRE',
            resistanceType: null,
            retreatCost: 4,
            evolvesFrom: 'Ivysaur',
            imageUrl: 'https://images.pokemontcg.io/xy1/1_hires.png',
            attacks: [
              {
                name: 'Poison Powder',
                baseDamage: 60,
                energyCost: ['GRASS', 'COLORLESS'],
                effectText: 'The Defending Pokemon is now Poisoned.',
              },
            ],
          },
          damageCounters: 30,
          attachedEnergies: [],
          attachedTool: null,
          conditions: ['POISONED'],
          enteredPlayThisTurn: false,
          activeModifiers: [
            { type: 'PREVENT_DAMAGE', owner: 'ONE', turnsRemaining: 1 },
          ],
        },
        bench: [],
        hand: [],
        deckCount: 40,
        discardPile: [],
        prizes: { taken: 0, remaining: 6 },
        needsActiveReplacement: false,
        needsPrizeSelection: false,
        needsForcedSwitch: false,
        retreatedThisTurn: false,
      },
      opponent: {
        active: null,
        bench: [],
        handCount: 7,
        deckCount: 40,
        discardPile: [],
        prizes: { taken: 0, remaining: 6 },
        needsActiveReplacement: false,
        needsPrizeSelection: false,
        needsForcedSwitch: false,
      },
      sharedStadium: null,
      pendingDeckSearch: null,
      log: [],
      winner: null,
      endReason: null,
      setupPhase: null,
      coinFlipChooserSlot: null,
      coinFlipWinnerSlot: null,
      mulliganBonusAvailable: null,
      yourSetupConfirmed: false,
    };

    expect(sample.matchId).toBe(42);
    // RF-01b: youSlot identifica al viewer (1|2) → habilita `isMyTurn`.
    expect(sample.youSlot).toBe(1);
    expect(sample.currentTurn.player).toBe(sample.youSlot);
    expect(sample.you.prizes.remaining).toBe(6);
    // RF-01b: solo una retirada por turno — el flag viaja en cada frame.
    expect(sample.you.retreatedThisTurn).toBeFalse();
    // RF-05: el oponente no expone `hand`, solo el count.
    expect((sample.opponent as { hand?: unknown }).hand).toBeUndefined();
    // #470/#500: los modifiers turn-spanning viajan en cada CardInPlay.
    expect(sample.you.active?.activeModifiers[0].type).toBe('PREVENT_DAMAGE');
  });

  it('MatchActiveModifier acepta los 7 tipos del wire con sus payloads opcionales', () => {
    const modifiers: MatchActiveModifier[] = [
      { type: 'PREVENT_DAMAGE', owner: 'ONE', turnsRemaining: 1 },
      { type: 'DAMAGE_REDUCTION', owner: 'ONE', turnsRemaining: 2, amount: 20 },
      { type: 'DISABLE_ATTACK', owner: 'TWO', turnsRemaining: 1 },
      { type: 'DISABLE_RETREAT', owner: 'TWO', turnsRemaining: 1 },
      { type: 'DISABLE_ABILITY', owner: 'TWO', turnsRemaining: 1 },
      { type: 'REUSE_LOCK', owner: 'ONE', turnsRemaining: 1, attackName: 'Lanzallamas' },
      { type: 'PARRY_ON_ATTACK', owner: 'TWO', turnsRemaining: 1 },
    ];

    expect(modifiers).toHaveSize(7);
    // `amount` solo en DAMAGE_REDUCTION; `attackName` solo en REUSE_LOCK.
    expect(modifiers[1].amount).toBe(20);
    expect(modifiers[5].attackName).toBe('Lanzallamas');
  });

  it('MatchState.winner soporta 1 | 2 | "TIE" | null', () => {
    const winners: MatchState['winner'][] = [1, 2, 'TIE', null];
    expect(winners.length).toBe(4);
  });

  it('MatchEvent narrows correctamente por `type`', () => {
    const attack: MatchEvent = {
      type: 'ATTACK_RESOLVED',
      player: 'ONE',
      defenderDamage: 30,
      attackerSelfDamage: 0,
    };
    if (attack.type === 'ATTACK_RESOLVED') {
      const narrowed: AttackResolvedEvent = attack;
      expect(narrowed.defenderDamage).toBe(30);
    }

    const ko: MatchEvent = {
      type: 'KNOCKOUT',
      player: 'TWO',
      knockedOutCardId: 'xy1-2',
      knockedOutCardName: 'Charizard',
      fromActive: true,
      awaitingReplacement: true,
    };
    if (ko.type === 'KNOCKOUT') {
      const narrowed: KnockoutEvent = ko;
      expect(narrowed.awaitingReplacement).toBeTrue();
    }
  });

  it('MatchEvent acepta los tipos del enum BE usados por el tablero', () => {
    const types: MatchEventType[] = [
      'TURN_STARTED',
      'ATTACK_RESOLVED',
      'CONDITION_APPLIED',
      'KNOCKOUT',
      'PRIZE_TAKEN',
      'MATCH_FINISHED',
      'COIN_FLIP_QUESTION',
      'COIN_FLIP_RESOLVED',
      'CHOOSE_STARTER_QUESTION',
      'SETUP_PLACEMENT_START',
      'MULLIGAN_DECLARED',
      'MULLIGAN_BONUS_DRAWN',
      'MATCH_SETUP_COMPLETED',
      'PLAY_CARD',
      'CARD_DRAWN',
      'HEALED',
      'ENERGY_DISCARDED',
      'ENERGY_ATTACHED_BY_EFFECT',
      'ENERGY_MOVED',
      'TOOL_DISCARDED',
      'CARDS_DISCARDED_FROM_DECK',
      'CONDITIONS_REMOVED',
      'HAND_SHUFFLED_INTO_DECK',
      'BENCH_DAMAGED',
      'RECOIL_APPLIED',
      'DAMAGE_COUNTERS_MOVED',
      'SURRENDER',
    ];
    expect(types.every(isMatchEventType)).toBeTrue();
    expect(isMatchEventType('UNKNOWN')).toBeFalse();
    expect(isMatchEventType(42)).toBeFalse();
  });

  it('ActionRejected acepta los cinco ErrorCode del enum BE', () => {
    const codes: ErrorCode[] = [
      'NOT_PARTICIPANT',
      'MATCH_NOT_ACTIVE',
      'MATCH_NOT_FOUND',
      'RULE_VIOLATION',
      'MALFORMED_PAYLOAD',
    ];
    expect(codes.every(isErrorCode)).toBeTrue();
    expect(isErrorCode('SOMETHING_ELSE')).toBeFalse();

    const rejection: ActionRejected = {
      matchId: 42,
      actionType: 'PLAY_TRAINER',
      errorCode: 'RULE_VIOLATION',
      reason: 'No podés adjuntar dos Tools al mismo Pokémon.',
    };
    expect(rejection.errorCode).toBe('RULE_VIOLATION');

    // `actionType` puede ser null si el payload no se pudo deserializar.
    const malformed: ActionRejected = {
      matchId: 42,
      actionType: null,
      errorCode: 'MALFORMED_PAYLOAD',
      reason: 'Payload no reconocido.',
    };
    expect(malformed.actionType).toBeNull();
  });
});
