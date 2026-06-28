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

    it('CARD_DRAWN propio en plural', () => {
      const r = narrate(
        entry({ type: 'CARD_DRAWN', player: 'ONE', cardsDrawn: 3 }),
        CTX_YOU_ONE,
      );
      expect(flatten(r)).toBe('Vos robaste 3 cartas');
    });

    it('CARD_DRAWN del rival en singular', () => {
      const r = narrate(
        entry({ type: 'CARD_DRAWN', player: 'TWO', cardsDrawn: 1 }),
        CTX_YOU_ONE,
      );
      expect(flatten(r)).toBe('Jero robó 1 carta');
    });

    it('HEALED propio con nombre del Pokémon', () => {
      const r = narrate(
        entry({
          type: 'HEALED',
          player: 'ONE',
          healedCardName: 'Skitty',
          healed: 20,
        }),
        CTX_YOU_ONE,
      );
      expect(flatten(r)).toBe('Tu Skitty se curó (+20 PS)');
    });

    it('HEALED del rival con nombre del Pokémon', () => {
      const r = narrate(
        entry({
          type: 'HEALED',
          player: 'TWO',
          healedCardName: 'Vivillon',
          healed: 30,
        }),
        CTX_YOU_ONE,
      );
      expect(flatten(r)).toBe('El Vivillon del rival se curó (+30 PS)');
    });

    it('HEALED sin nombre cae al genérico con actor', () => {
      const r = narrate(
        entry({
          type: 'HEALED',
          player: 'ONE',
          healedCardName: null,
          healed: 10,
        }),
        CTX_YOU_ONE,
      );
      expect(flatten(r)).toBe('Vos curaste un Pokémon (+10 PS)');
    });

    it('ENERGY_DISCARDED propio con tipo', () => {
      const r = narrate(
        entry({ type: 'ENERGY_DISCARDED', player: 'ONE', energyType: 'FIRE' }),
        CTX_YOU_ONE,
      );
      expect(flatten(r)).toBe('Tu Pokémon perdió una energía (Fuego)');
    });

    it('ENERGY_DISCARDED del rival sin tipo', () => {
      const r = narrate(
        entry({ type: 'ENERGY_DISCARDED', player: 'TWO', energyType: null }),
        CTX_YOU_ONE,
      );
      expect(flatten(r)).toBe('Jero perdió una energía de su Pokémon');
    });

    it('BENCH_DAMAGED propio con targetCardName', () => {
      const r = narrate(
        entry({ type: 'BENCH_DAMAGED', player: 'ONE', targetCardName: 'Bulbasaur', amount: 30 }),
        CTX_YOU_ONE,
      );
      expect(flatten(r)).toBe('Vos golpeaste a Bulbasaur (banca rival) — 30 de daño');
    });

    it('BENCH_DAMAGED del rival sin nombre', () => {
      const r = narrate(
        entry({ type: 'BENCH_DAMAGED', player: 'TWO', targetCardName: null, amount: 20 }),
        CTX_YOU_ONE,
      );
      expect(flatten(r)).toBe('Jero golpeó a un Pokémon de la banca rival — 20 de daño');
    });

    it('RECOIL_APPLIED propio con nombre del atacante', () => {
      const r = narrate(
        entry({ type: 'RECOIL_APPLIED', player: 'ONE', targetCardName: 'Pikachu', amount: 10 }),
        CTX_YOU_ONE,
      );
      expect(flatten(r)).toBe('Tu Pikachu se hizo daño a sí mismo (+10)');
    });

    it('RECOIL_APPLIED del rival con nombre', () => {
      const r = narrate(
        entry({ type: 'RECOIL_APPLIED', player: 'TWO', targetCardName: 'Charizard', amount: 30 }),
        CTX_YOU_ONE,
      );
      expect(flatten(r)).toBe('El Charizard del rival se hizo daño a sí mismo (+30)');
    });

    it('DAMAGE_COUNTERS_MOVED con from y to', () => {
      const r = narrate(
        entry({
          type: 'DAMAGE_COUNTERS_MOVED',
          player: 'ONE',
          fromCardName: 'Gengar',
          toCardName: 'Aegislash',
          count: 2,
        }),
        CTX_YOU_ONE,
      );
      expect(flatten(r)).toBe('Vos moviste 2 contadores de daño de Gengar a Aegislash');
    });

    it('DAMAGE_COUNTERS_MOVED en singular', () => {
      const r = narrate(
        entry({
          type: 'DAMAGE_COUNTERS_MOVED',
          player: 'TWO',
          fromCardName: 'Bulbasaur',
          toCardName: 'Charmander',
          count: 1,
        }),
        CTX_YOU_ONE,
      );
      expect(flatten(r)).toBe('Jero movió 1 contador de daño de Bulbasaur a Charmander');
    });

    it('ENERGY_ATTACHED_BY_EFFECT narra target, tipo y fuente', () => {
      const r = narrate(
        entry({
          type: 'ENERGY_ATTACHED_BY_EFFECT',
          player: 'ONE',
          targetCardName: 'Pikachu',
          energyType: 'WATER',
          source: 'DISCARD',
          destination: 'SELECTED',
        }),
        CTX_YOU_ONE,
      );
      expect(flatten(r)).toBe('Vos adjuntaste una energía a Pikachu (Agua)');
    });

    it('ENERGY_MOVED narra origen, destino y tipo', () => {
      const r = narrate(
        entry({
          type: 'ENERGY_MOVED',
          player: 'TWO',
          fromCardName: 'Pidgeotto',
          toCardName: 'Pidgeot',
          energyType: 'FIRE',
        }),
        CTX_YOU_ONE,
      );
      expect(flatten(r)).toBe('Jero movió una energía (Fuego) de Pidgeotto a Pidgeot');
    });

    it('TOOL_DISCARDED narra la herramienta y el target', () => {
      const r = narrate(
        entry({
          type: 'TOOL_DISCARDED',
          player: 'ONE',
          targetCardName: 'Bulbasaur',
          cardName: 'Muscle Band',
        }),
        CTX_YOU_ONE,
      );
      expect(flatten(r)).toBe('Vos descartaste Muscle Band de Bulbasaur');
    });

    it('CARDS_DISCARDED_FROM_DECK narra la cantidad', () => {
      const r = narrate(
        entry({
          type: 'CARDS_DISCARDED_FROM_DECK',
          player: 'TWO',
          count: 3,
        }),
        CTX_YOU_ONE,
      );
      expect(flatten(r)).toBe('Jero descartó 3 cartas del mazo');
    });

    it('CONDITIONS_REMOVED narra target y condiciones', () => {
      const r = narrate(
        entry({
          type: 'CONDITIONS_REMOVED',
          player: 'ONE',
          targetCardName: 'Skitty',
          removedConditions: ['QUEMADO', 'ENVENENADO'],
        }),
        CTX_YOU_ONE,
      );
      expect(flatten(r)).toBe('Vos curaste Skitty (QUEMADO, ENVENENADO)');
    });

    it('HAND_SHUFFLED_INTO_DECK narra cuántas cartas afectó', () => {
      const r = narrate(
        entry({
          type: 'HAND_SHUFFLED_INTO_DECK',
          player: 'TWO',
          cardsAffected: 5,
        }),
        CTX_YOU_ONE,
      );
      expect(flatten(r)).toBe('Jero barajó la mano y robó 5 cartas');
    });

    it('MODIFIER_INSTALLED narra tipo de modifier, target y turnos', () => {
      const r = narrate(
        entry({
          type: 'MODIFIER_INSTALLED',
          player: 'ONE',
          modifierTargetCardName: 'Pikachu',
          modifierType: 'DamageReductionModifier',
          turnsRemaining: 1,
          modifierAmount: 20,
          attackName: null,
        }),
        CTX_YOU_ONE,
      );
      expect(flatten(r)).toBe('Vos aplicaste reducción de daño sobre Pikachu por 1 turno');
    });

    it('MODIFIER_EXPIRED narra tipo y target', () => {
      const r = narrate(
        entry({
          type: 'MODIFIER_EXPIRED',
          player: 'ONE',
          modifierTargetCardName: 'Pikachu',
          modifierType: 'ReuseLockModifier',
        }),
        CTX_YOU_ONE,
      );
      expect(flatten(r)).toBe('Expiró bloqueo de reutilización de Pikachu');
    });

    it('WEAKNESS_RESISTANCE_CANCELLED narra el ataque que canceló y el defensor', () => {
      const r = narrate(
        entry({
          type: 'WEAKNESS_RESISTANCE_CANCELLED',
          player: 'ONE',
          attackName: 'Wing Attack',
          modifierTargetCardName: 'Charizard',
          weaknessCancelled: true,
          resistanceCancelled: false,
          allDefenderEffectsCancelled: false,
        }),
        CTX_YOU_ONE,
      );
      expect(flatten(r)).toBe('Vos cancelaste con Wing Attack la debilidad de Charizard');
    });

    it('COIN_FLIP_FOR_EFFECT narra la cantidad de monedas y resultados', () => {
      const r = narrate(
        entry({
          type: 'COIN_FLIP_FOR_EFFECT',
          player: 'ONE',
          attackName: 'Coin Toss',
          flipResults: ['HEADS', 'TAILS', 'HEADS'],
          tally: 2,
        }),
        CTX_YOU_ONE,
      );
      expect(flatten(r)).toBe('Vos lanzaste 3 monedas para Coin Toss: cara, cruz, cara (2 a favor)');
    });

    it('FORCED_SWITCH_RESOLVED narra el nuevo activo', () => {
      const r = narrate(
        entry({
          type: 'FORCED_SWITCH_RESOLVED',
          player: 'TWO',
          defendingPlayer: 'ONE',
          newActiveCardName: 'Snorlax',
        }),
        CTX_YOU_ONE,
      );
      expect(flatten(r)).toBe('Jero cambió su activo por Snorlax');
    });

    it('DECK_SEARCH_RESOLVED narra ataque, cartas elegidas y destino', () => {
      const r = narrate(
        entry({
          type: 'DECK_SEARCH_RESOLVED',
          player: 'ONE',
          attackName: 'Magical Ribbon',
          pickedCardNames: ['Fairy Energy', 'Sylveon'],
          deckSearchDestination: 'HAND',
        }),
        CTX_YOU_ONE,
      );
      expect(flatten(r)).toBe(
        'Vos buscaste en tu mazo con Magical Ribbon y elegiste Fairy Energy, Sylveon (a la mano)',
      );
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
    });
    it('SURRENDER: si me rendí yo', () => {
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
      expect(r.segments.find((s) => s.kind === 'pokemon')).toEqual({
        kind: 'pokemon',
        text: 'Pikachu',
      });
      expect(r.segments.find((s) => s.kind === 'damage')).toEqual({
        kind: 'damage',
        text: '10 PS',
      });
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
