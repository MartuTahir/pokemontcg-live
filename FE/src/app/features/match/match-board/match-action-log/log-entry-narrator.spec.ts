import type { ActionLogEntry } from '../board.models';
import { narrate, type NarratorContext } from './log-entry-narrator';

const CTX_YOU_ONE: NarratorContext = {
  myUsername: 'Martina',
  opponentUsername: 'Jero',
  youSlot: 1,
};

const CTX_YOU_TWO: NarratorContext = {
  myUsername: 'Martina',
  opponentUsername: 'Jero',
  youSlot: 2,
};

function entry(payload: object | string, eventType = inferType(payload), turnNumber = 3): ActionLogEntry {
  return {
    seq: 1,
    turnNumber,
    eventType,
    payload: typeof payload === 'string' ? payload : JSON.stringify(payload),
    createdAt: '2026-06-26T12:00:00Z',
  };
}

function inferType(payload: object | string): string {
  if (typeof payload === 'string') return 'UNKNOWN';
  const t = (payload as { type?: unknown }).type;
  return typeof t === 'string' ? t : 'UNKNOWN';
}

describe('LogEntryNarrator', () => {
  describe('actor resolution', () => {
    it('"Vos" cuando player matchea youSlot (ONE → youSlot=1)', () => {
      const result = narrate(
        entry({ type: 'PRIZE_TAKEN', player: 'ONE', prizesRemaining: 4 }),
        CTX_YOU_ONE,
      );
      expect(result.text).toBe('Tomaste un premio (quedan 4)');
    });

    it('username del rival cuando player NO matchea youSlot', () => {
      const result = narrate(
        entry({ type: 'PRIZE_TAKEN', player: 'TWO', prizesRemaining: 5 }),
        CTX_YOU_ONE,
      );
      expect(result.text).toBe('Jero tomó un premio (quedan 5)');
    });

    it('se invierte cuando youSlot=2', () => {
      const result = narrate(
        entry({ type: 'PRIZE_TAKEN', player: 'TWO', prizesRemaining: 5 }),
        CTX_YOU_TWO,
      );
      expect(result.text).toBe('Tomaste un premio (quedan 5)');
    });
  });

  describe('narration per event type', () => {
    it('TURN_STARTED usa el turnNumber del entry', () => {
      const result = narrate(entry({ type: 'TURN_STARTED' }, 'TURN_STARTED', 7), CTX_YOU_ONE);
      expect(result.text).toBe('Empieza el turno 7');
      expect(result.icon).toBe('▸');
    });

    it('ATTACK_RESOLVED sin self damage', () => {
      const result = narrate(
        entry({
          type: 'ATTACK_RESOLVED',
          player: 'ONE',
          defenderDamage: 30,
          attackerSelfDamage: 0,
        }),
        CTX_YOU_ONE,
      );
      expect(result.text).toBe('Vos atacaste — 30 de daño al rival');
      expect(result.icon).toBe('⚔');
    });

    it('ATTACK_RESOLVED con self damage suma el sufijo', () => {
      const result = narrate(
        entry({
          type: 'ATTACK_RESOLVED',
          player: 'TWO',
          defenderDamage: 40,
          attackerSelfDamage: 10,
        }),
        CTX_YOU_ONE,
      );
      expect(result.text).toBe('Jero atacó — 40 de daño al rival (+10 a sí mismo)');
    });

    it('CONDITION_APPLIED texto fijo', () => {
      const result = narrate(entry({ type: 'CONDITION_APPLIED' }), CTX_YOU_ONE);
      expect(result.text).toBe('Se aplicó una condición especial');
    });

    it('KNOCKOUT propio con knockedOutCardName', () => {
      const result = narrate(
        entry({
          type: 'KNOCKOUT',
          player: 'ONE',
          knockedOutCardName: 'Charmander',
          fromActive: true,
          awaitingReplacement: true,
        }),
        CTX_YOU_ONE,
      );
      expect(result.text).toBe('Tu Charmander fue debilitado');
      expect(result.icon).toBe('✖');
    });

    it('KNOCKOUT del rival con knockedOutCardName', () => {
      const result = narrate(
        entry({
          type: 'KNOCKOUT',
          player: 'TWO',
          knockedOutCardName: 'Bulbasaur',
          fromActive: true,
          awaitingReplacement: false,
        }),
        CTX_YOU_ONE,
      );
      expect(result.text).toBe('El Bulbasaur del rival fue debilitado');
    });

    it('KNOCKOUT sin knockedOutCardName cae al genérico con actor', () => {
      const result = narrate(
        entry({
          type: 'KNOCKOUT',
          player: 'TWO',
          knockedOutCardName: null,
          fromActive: true,
          awaitingReplacement: false,
        }),
        CTX_YOU_ONE,
      );
      expect(result.text).toBe('Un Pokémon de Jero fue debilitado');
    });

    it('PRIZE_TAKEN del rival', () => {
      const result = narrate(
        entry({ type: 'PRIZE_TAKEN', player: 'TWO', prizesRemaining: 2 }),
        CTX_YOU_ONE,
      );
      expect(result.text).toBe('Jero tomó un premio (quedan 2)');
    });

    it('MATCH_FINISHED texto fijo', () => {
      const result = narrate(entry({ type: 'MATCH_FINISHED' }), CTX_YOU_ONE);
      expect(result.text).toBe('Fin de la partida');
      expect(result.icon).toBe('🏁');
    });

    it('COIN_FLIP_QUESTION en segunda persona cuando es mi turno de elegir', () => {
      const result = narrate(
        entry({ type: 'COIN_FLIP_QUESTION', player: 'ONE' }),
        CTX_YOU_ONE,
      );
      expect(result.text).toBe('Vos elegís cara o cruz');
    });

    it('COIN_FLIP_QUESTION del rival', () => {
      const result = narrate(
        entry({ type: 'COIN_FLIP_QUESTION', player: 'TWO' }),
        CTX_YOU_ONE,
      );
      expect(result.text).toBe('Jero elige cara o cruz');
    });

    it('COIN_FLIP_RESOLVED texto fijo', () => {
      const result = narrate(entry({ type: 'COIN_FLIP_RESOLVED' }), CTX_YOU_ONE);
      expect(result.text).toBe('Sorteo resuelto');
    });

    it('CHOOSE_STARTER_QUESTION en segunda persona', () => {
      const result = narrate(
        entry({ type: 'CHOOSE_STARTER_QUESTION', player: 'ONE' }),
        CTX_YOU_ONE,
      );
      expect(result.text).toBe('Vos decidís quién empieza');
    });

    it('SETUP_PLACEMENT_START texto fijo', () => {
      const result = narrate(entry({ type: 'SETUP_PLACEMENT_START' }), CTX_YOU_ONE);
      expect(result.text).toBe('Empieza la colocación de básicos');
    });

    it('MULLIGAN_DECLARED con actor', () => {
      const result = narrate(
        entry({ type: 'MULLIGAN_DECLARED', player: 'TWO' }),
        CTX_YOU_ONE,
      );
      expect(result.text).toBe('Jero declaró mulligan');
    });

    it('MATCH_SETUP_COMPLETED texto fijo', () => {
      const result = narrate(entry({ type: 'MATCH_SETUP_COMPLETED' }), CTX_YOU_ONE);
      expect(result.text).toBe('Preparación lista');
    });
  });

  describe('fallbacks', () => {
    it('payload no parseable cae al label genérico cuando el eventType es conocido', () => {
      const result = narrate(entry('no-es-json', 'ATTACK_RESOLVED'), CTX_YOU_ONE);
      expect(result.text).toBe('Ataque');
      expect(result.icon).toBe('⚔');
    });

    it('payload con type desconocido cae al label del eventType conocido del entry', () => {
      const result = narrate(
        entry({ type: 'FUTURE_EVENT_TYPE_FROM_BE' }, 'KNOCKOUT'),
        CTX_YOU_ONE,
      );
      expect(result.text).toBe('Pokémon debilitado');
      expect(result.icon).toBe('✖');
    });

    it('payload parseable + eventType desconocido devuelve el eventType crudo', () => {
      const result = narrate(
        entry('not-json', 'BRAND_NEW_BE_EVENT'),
        CTX_YOU_ONE,
      );
      expect(result.text).toBe('BRAND_NEW_BE_EVENT');
      expect(result.icon).toBe('•');
    });

    it('payload sin player donde lo necesita cae al label genérico', () => {
      const result = narrate(
        entry({ type: 'ATTACK_RESOLVED', defenderDamage: 30, attackerSelfDamage: 0 }),
        CTX_YOU_ONE,
      );
      expect(result.text).toBe('Ataque');
    });
  });

  describe('output shape', () => {
    it('preserva seq, turnNumber y eventType del entry de entrada', () => {
      const result = narrate(
        entry({ type: 'TURN_STARTED' }, 'TURN_STARTED', 12),
        CTX_YOU_ONE,
      );
      expect(result.seq).toBe(1);
      expect(result.turnNumber).toBe(12);
      expect(result.eventType).toBe('TURN_STARTED');
    });
  });
});
