import type { ActionLogEntry } from '../board.models';
import { narrate, type NarratorContext, type NarratedLogEntry } from './log-entry-narrator';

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

function flatten(result: NarratedLogEntry): string {
  return result.segments.map((s) => s.text).join('');
}

describe('LogEntryNarrator', () => {
  describe('actor resolution', () => {
    it('"Vos" cuando player matchea youSlot (ONE → youSlot=1)', () => {
      const r = narrate(
        entry({ type: 'PRIZE_TAKEN', player: 'ONE', prizesRemaining: 4 }),
        CTX_YOU_ONE,
      );
      expect(flatten(r)).toBe('Tomaste un premio (quedan 4)');
    });

    it('username del rival cuando player NO matchea youSlot', () => {
      const r = narrate(
        entry({ type: 'PRIZE_TAKEN', player: 'TWO', prizesRemaining: 5 }),
        CTX_YOU_ONE,
      );
      expect(flatten(r)).toBe('Jero tomó un premio (quedan 5)');
    });

    it('se invierte cuando youSlot=2', () => {
      const r = narrate(
        entry({ type: 'PRIZE_TAKEN', player: 'TWO', prizesRemaining: 5 }),
        CTX_YOU_TWO,
      );
      expect(flatten(r)).toBe('Tomaste un premio (quedan 5)');
    });
  });

  describe('narration per event type', () => {
    it('TURN_STARTED usa el turnNumber del entry', () => {
      const r = narrate(entry({ type: 'TURN_STARTED' }, 'TURN_STARTED', 7), CTX_YOU_ONE);
      expect(flatten(r)).toBe('Empieza el turno 7');
    });

    it('ATTACK_RESOLVED sin self damage', () => {
      const r = narrate(
        entry({
          type: 'ATTACK_RESOLVED',
          player: 'ONE',
          defenderDamage: 30,
          attackerSelfDamage: 0,
        }),
        CTX_YOU_ONE,
      );
      expect(flatten(r)).toBe('Vos atacaste — 30 de daño al rival');
    });

    it('ATTACK_RESOLVED con self damage suma el sufijo', () => {
      const r = narrate(
        entry({
          type: 'ATTACK_RESOLVED',
          player: 'TWO',
          defenderDamage: 40,
          attackerSelfDamage: 10,
        }),
        CTX_YOU_ONE,
      );
      expect(flatten(r)).toBe('Jero atacó — 40 de daño al rival (+10 a sí mismo)');
    });

    it('CONDITION_APPLIED texto fijo', () => {
      const r = narrate(entry({ type: 'CONDITION_APPLIED' }), CTX_YOU_ONE);
      expect(flatten(r)).toBe('Se aplicó una condición especial');
    });

    it('KNOCKOUT propio con knockedOutCardName', () => {
      const r = narrate(
        entry({
          type: 'KNOCKOUT',
          player: 'ONE',
          knockedOutCardName: 'Charmander',
          fromActive: true,
          awaitingReplacement: true,
        }),
        CTX_YOU_ONE,
      );
      expect(flatten(r)).toBe('Tu Charmander fue debilitado');
    });

    it('KNOCKOUT del rival con knockedOutCardName', () => {
      const r = narrate(
        entry({
          type: 'KNOCKOUT',
          player: 'TWO',
          knockedOutCardName: 'Bulbasaur',
          fromActive: true,
          awaitingReplacement: false,
        }),
        CTX_YOU_ONE,
      );
      expect(flatten(r)).toBe('El Bulbasaur del rival fue debilitado');
    });

    it('KNOCKOUT sin knockedOutCardName cae al genérico con actor', () => {
      const r = narrate(
        entry({
          type: 'KNOCKOUT',
          player: 'TWO',
          knockedOutCardName: null,
          fromActive: true,
          awaitingReplacement: false,
        }),
        CTX_YOU_ONE,
      );
      expect(flatten(r)).toBe('Un Pokémon de Jero fue debilitado');
    });

    it('PRIZE_TAKEN del rival', () => {
      const r = narrate(
        entry({ type: 'PRIZE_TAKEN', player: 'TWO', prizesRemaining: 2 }),
        CTX_YOU_ONE,
      );
      expect(flatten(r)).toBe('Jero tomó un premio (quedan 2)');
    });

    it('MATCH_FINISHED texto fijo', () => {
      const r = narrate(entry({ type: 'MATCH_FINISHED' }), CTX_YOU_ONE);
      expect(flatten(r)).toBe('Fin de la partida');
    });

    it('COIN_FLIP_QUESTION en segunda persona cuando es mi turno de elegir', () => {
      const r = narrate(entry({ type: 'COIN_FLIP_QUESTION', player: 'ONE' }), CTX_YOU_ONE);
      expect(flatten(r)).toBe('Vos elegís cara o cruz');
    });

    it('COIN_FLIP_QUESTION del rival', () => {
      const r = narrate(entry({ type: 'COIN_FLIP_QUESTION', player: 'TWO' }), CTX_YOU_ONE);
      expect(flatten(r)).toBe('Jero elige cara o cruz');
    });

    it('COIN_FLIP_RESOLVED texto fijo', () => {
      const r = narrate(entry({ type: 'COIN_FLIP_RESOLVED' }), CTX_YOU_ONE);
      expect(flatten(r)).toBe('Sorteo resuelto');
    });

    it('CHOOSE_STARTER_QUESTION en segunda persona', () => {
      const r = narrate(entry({ type: 'CHOOSE_STARTER_QUESTION', player: 'ONE' }), CTX_YOU_ONE);
      expect(flatten(r)).toBe('Vos decidís quién empieza');
    });

    it('SETUP_PLACEMENT_START texto fijo', () => {
      const r = narrate(entry({ type: 'SETUP_PLACEMENT_START' }), CTX_YOU_ONE);
      expect(flatten(r)).toBe('Empieza la colocación de básicos');
    });

    it('MULLIGAN_DECLARED con actor', () => {
      const r = narrate(entry({ type: 'MULLIGAN_DECLARED', player: 'TWO' }), CTX_YOU_ONE);
      expect(flatten(r)).toBe('Jero declaró mulligan');
    });

    it('MULLIGAN_BONUS_DRAWN con cantidad', () => {
      const r = narrate(
        entry({ type: 'MULLIGAN_BONUS_DRAWN', player: 'ONE', cardsDrawn: 2 }),
        CTX_YOU_ONE,
      );
      expect(flatten(r)).toBe('Vos robaste 2 cartas bonus por mulligan');
    });

    it('MATCH_SETUP_COMPLETED texto fijo', () => {
      const r = narrate(entry({ type: 'MATCH_SETUP_COMPLETED' }), CTX_YOU_ONE);
      expect(flatten(r)).toBe('Preparación lista');
    });


    it('ENERGY_ATTACHED narra la energia y el Pokemon objetivo', () => {
      const r = narrate(
        entry({
          type: 'ENERGY_ATTACHED',
          player: 'ONE',
          cardId: 'xy1-rainbow',
          cardName: 'Rainbow Energy',
          targetCardName: 'Pikachu',
        }),
        CTX_YOU_ONE,
      );
      expect(flatten(r)).toBe('Vos adjuntaste Rainbow Energy a Pikachu');
    });

    it('EFFECT_DAMAGE narra el dano causado por Rainbow Energy', () => {
      const r = narrate(
        entry({
          type: 'EFFECT_DAMAGE',
          player: 'ONE',
          damagedCardName: 'Pikachu',
          damage: 10,
          damageSourceName: 'Rainbow Energy',
        }),
        CTX_YOU_ONE,
      );
      expect(flatten(r)).toBe('Pikachu recibió 10 PS de daño por Rainbow Energy');
    });    it('SURRENDER: si me rendí yo', () => {
      const r = narrate(entry({ type: 'SURRENDER', surrenderedBy: 1 }), CTX_YOU_ONE);
      expect(flatten(r)).toBe('Vos te rendiste');
    });

    it('SURRENDER: si se rindió el rival', () => {
      const r = narrate(entry({ type: 'SURRENDER', surrenderedBy: 2 }), CTX_YOU_ONE);
      expect(flatten(r)).toBe('Jero se rindió');
    });

    it('SURRENDER: sin surrenderedBy cae al genérico', () => {
      const r = narrate(entry({ type: 'SURRENDER' }), CTX_YOU_ONE);
      expect(flatten(r)).toBe('Un jugador se rindió');
    });
  });

  describe('segment kinds (resaltado visual)', () => {
    it('ATTACK_RESOLVED marca el actor como player y el daño como damage', () => {
      const r = narrate(
        entry({
          type: 'ATTACK_RESOLVED',
          player: 'ONE',
          defenderDamage: 30,
          attackerSelfDamage: 0,
        }),
        CTX_YOU_ONE,
      );
      expect(r.segments[0]).toEqual({ kind: 'player', text: 'Vos' });
      expect(r.segments[2]).toEqual({ kind: 'damage', text: '30 de daño' });
    });

    it('KNOCKOUT marca el nombre del Pokémon como pokemon', () => {
      const r = narrate(
        entry({
          type: 'KNOCKOUT',
          player: 'TWO',
          knockedOutCardName: 'Bulbasaur',
          fromActive: true,
          awaitingReplacement: false,
        }),
        CTX_YOU_ONE,
      );
      const pokemon = r.segments.find((s) => s.kind === 'pokemon');
      expect(pokemon).toEqual({ kind: 'pokemon', text: 'Bulbasaur' });
    });

    it('PRIZE_TAKEN marca el restante como number', () => {
      const r = narrate(
        entry({ type: 'PRIZE_TAKEN', player: 'ONE', prizesRemaining: 4 }),
        CTX_YOU_ONE,
      );
      const num = r.segments.find((s) => s.kind === 'number');
      expect(num).toEqual({ kind: 'number', text: '4' });
    });
  });


    it('EFFECT_DAMAGE marca Pokemon y dano con segmentos visuales', () => {
      const r = narrate(
        entry({
          type: 'EFFECT_DAMAGE',
          player: 'ONE',
          damagedCardName: 'Pikachu',
          damage: 10,
          damageSourceName: 'Rainbow Energy',
        }),
        CTX_YOU_ONE,
      );
      expect(r.segments[0]).toEqual({ kind: 'pokemon', text: 'Pikachu' });
      expect(r.segments[2]).toEqual({ kind: 'damage', text: '10 PS de daño' });
    });
  describe('fallbacks', () => {
    it('payload no parseable cae al label genérico cuando el eventType es conocido', () => {
      const r = narrate(entry('no-es-json', 'ATTACK_RESOLVED'), CTX_YOU_ONE);
      expect(flatten(r)).toBe('Ataque');
    });

    it('payload con type desconocido cae al label del eventType conocido del entry', () => {
      const r = narrate(
        entry({ type: 'FUTURE_EVENT_TYPE_FROM_BE' }, 'KNOCKOUT'),
        CTX_YOU_ONE,
      );
      expect(flatten(r)).toBe('Pokémon debilitado');
    });

    it('payload + eventType ambos desconocidos devuelve el eventType crudo', () => {
      const r = narrate(entry('not-json', 'BRAND_NEW_BE_EVENT'), CTX_YOU_ONE);
      expect(flatten(r)).toBe('BRAND_NEW_BE_EVENT');
    });

    it('payload sin player donde lo necesita cae al label genérico', () => {
      const r = narrate(
        entry({ type: 'ATTACK_RESOLVED', defenderDamage: 30, attackerSelfDamage: 0 }),
        CTX_YOU_ONE,
      );
      expect(flatten(r)).toBe('Ataque');
    });
  });

  describe('output shape', () => {
    it('preserva seq, turnNumber y eventType del entry de entrada', () => {
      const r = narrate(entry({ type: 'TURN_STARTED' }, 'TURN_STARTED', 12), CTX_YOU_ONE);
      expect(r.seq).toBe(1);
      expect(r.turnNumber).toBe(12);
      expect(r.eventType).toBe('TURN_STARTED');
    });
  });
});
