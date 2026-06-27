import {
  AttackAction,
  BoardPosition,
  EndTurnAction,
  MulliganBonusAction,
  PLAYER_ACTION_TYPES,
  PlaceBasicAction,
  PlayerActionMessage,
  PlayerActionType,
  TargetRef,
  isPlayerActionType,
} from './player-action';

/**
 * Tests de shape — replican samples canónicos del wire BE y dependen de que
 * el compilador rechace cualquier divergencia. Si el BE cambia el contrato y
 * acá no se actualiza, estos asserts dejan de compilar.
 */
describe('player-action — shape tests', () => {
  it('acepta los 8 tipos del enum BE en el orden del sealed', () => {
    expect(PLAYER_ACTION_TYPES).toEqual([
      // Setup actions (RF-01a, #349)
      'CHOOSE_SIDE',
      'CHOOSE_STARTER',
      'PLACE_ACTIVE_SETUP',
      'PLACE_BENCH_SETUP',
      'CONFIRM_PLACEMENT',
      'MULLIGAN_BONUS',
      // In-game actions
      'PLACE_BASIC',
      'EVOLVE',
      'ATTACH_ENERGY',
      'PLAY_TRAINER',
      'USE_ABILITY',
      'RETREAT',
      'ATTACK',
      'END_TURN',
      'PROMOTE',
      // #409 — selección de carta de premio.
      'TAKE_PRIZE',
      // #464 Cat. B — resultado de búsqueda de mazo (Trainer search).
      'DECK_SEARCH_RESULT',
    ]);

    const types: PlayerActionType[] = [...PLAYER_ACTION_TYPES];
    expect(types.every(isPlayerActionType)).toBeTrue();
    // SURRENDER llega con #321 — todavía no es un type válido.
    expect(isPlayerActionType('SURRENDER')).toBeFalse();
    expect(isPlayerActionType(42)).toBeFalse();
  });

  it('PlayerActionMessage narrows por `type` para variantes con y sin payload', () => {
    const placeBasic: PlayerActionMessage = { type: 'PLACE_BASIC', cardId: 'xy1-1', benchIndex: 0 };
    if (placeBasic.type === 'PLACE_BASIC') {
      const narrowed: PlaceBasicAction = placeBasic;
      expect(narrowed.cardId).toBe('xy1-1');
    }

    const attack: PlayerActionMessage = {
      type: 'ATTACK',
      attackName: 'fire-spin',
      selectedTargets: [{ ownerSlot: 2, position: { slot: 'ACTIVE', benchIndex: 0 } }],
    };
    if (attack.type === 'ATTACK') {
      const narrowed: AttackAction = attack;
      expect(narrowed.selectedTargets.length).toBe(1);
      expect(narrowed.selectedTargets[0].ownerSlot).toEqual(2);
    }

    const mulliganBonus: PlayerActionMessage = { type: 'MULLIGAN_BONUS', cardsToDraw: 2 };
    if (mulliganBonus.type === 'MULLIGAN_BONUS') {
      const narrowed: MulliganBonusAction = mulliganBonus;
      expect(narrowed.cardsToDraw).toBe(2);
    }

    // END_TURN es el único sin payload (record EndTurn() del BE).
    const endTurn: PlayerActionMessage = { type: 'END_TURN' };
    if (endTurn.type === 'END_TURN') {
      const narrowed: EndTurnAction = endTurn;
      expect(narrowed.type).toBe('END_TURN');
    }
  });

  it('BoardPosition admite ACTIVE y BENCH; benchIndex siempre presente', () => {
    const active: BoardPosition = { slot: 'ACTIVE', benchIndex: 0 };
    const bench: BoardPosition = { slot: 'BENCH', benchIndex: 3 };
    expect(active.slot).toBe('ACTIVE');
    expect(bench.benchIndex).toBe(3);
  });

  it('TargetRef.ownerSlot acepta OwnerSlot (1 | 2 — mirror del int del BE)', () => {
    const t1: TargetRef = { ownerSlot: 1, position: { slot: 'ACTIVE', benchIndex: 0 } };
    const t2: TargetRef = { ownerSlot: 2, position: { slot: 'BENCH', benchIndex: 2 } };
    expect(t1.ownerSlot).toEqual(1);
    expect(t2.ownerSlot).toEqual(2);
  });
});
