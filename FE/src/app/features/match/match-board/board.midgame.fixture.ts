import type {
  MatchActiveModifier,
  MatchCard,
  MatchCardInPlay,
  MatchState,
} from '../domain/match-state';

/**
 * Fixture mid-game del tablero (la issue #245 lo pide explícito como dato
 * mock típico para validar layout). Estado representativo:
 *  - Ambos jugadores con activo + 2 Pokémon en banca.
 *  - Charmander del jugador con 1 energía Fuego adherida y 20 HP de daño.
 *  - Squirtle del rival sano (sin energías todavía).
 *  - Algunas cartas en mano + descartes con cartas + premios parcialmente
 *    tomados + estadio en juego.
 *
 * Cuando MB-02 enchufe el stream real, este fixture pasa a la suite de
 * tests del adapter para validar transformaciones sin depender del BE.
 */

function card(
  id: string,
  name: string,
  type: string,
  elementType: string,
  hp: number | null = null,
): MatchCard {
  return {
    id,
    name,
    type,
    elementType,
    hp,
    weaknessType: null,
    resistanceType: null,
    retreatCost: null,
    evolvesFrom: null,
    imageUrl: `https://images.pokemontcg.io/xy1/${id}_hires.png`,
    attacks: [],
  };
}

function inPlay(
  card: MatchCard,
  damageCounters = 0,
  attachedEnergies: MatchCard[] = [],
  activeModifiers: MatchActiveModifier[] = [],
): MatchCardInPlay {
  return {
    card,
    damageCounters,
    attachedEnergies,
    attachedTool: null,
    conditions: [],
    enteredPlayThisTurn: false,
    activeModifiers,
  };
}

const FIRE_ENERGY = card('e-fire', 'Energía Fuego', 'energy', 'fire');
const CHARMANDER = card('p-charmander', 'Charmander', 'pokemon', 'fire', 70);
const BULBASAUR = card('p-bulbasaur', 'Bulbasaur', 'pokemon', 'grass', 70);
const PIKACHU = card('p-pikachu', 'Pikachu', 'pokemon', 'lightning', 70);
const SQUIRTLE = card('p-squirtle', 'Squirtle', 'pokemon', 'water', 70);
const EEVEE = card('p-eevee', 'Eevee', 'pokemon', 'colorless', 60);
const ENERGY_SEARCH = card('t-energy-search', 'Búsqueda de Energía', 'trainer', 'colorless');
const POTION = card('t-potion', 'Poción', 'trainer', 'colorless');
const CENTRO_POKEMON = card('s-centro', 'Centro Pokémon', 'stadium', 'colorless');

export const BOARD_MIDGAME_FIXTURE: MatchState = {
  matchId: 1,
  state: 'ACTIVE',
  youSlot: 1,
  yourUsername: 'Ash',
  opponentUsername: 'Gary',
  currentTurn: {
    player: 1,
    phase: 'MAIN',
    turnNumber: 5,
  },
  you: {
    active: inPlay(CHARMANDER, 2, [FIRE_ENERGY], [
      { type: 'PREVENT_DAMAGE', owner: 'ONE', turnsRemaining: 1 },
    ]),
    bench: [inPlay(BULBASAUR), inPlay(PIKACHU)],
    hand: [FIRE_ENERGY, FIRE_ENERGY, ENERGY_SEARCH, POTION, BULBASAUR],
    deckCount: 40,
    discardPile: [POTION, FIRE_ENERGY],
    prizes: { taken: 2, remaining: 4 },
    needsActiveReplacement: false,
    needsPrizeSelection: false,
    needsForcedSwitch: false,
    retreatedThisTurn: false,
  },
  opponent: {
    active: inPlay(SQUIRTLE, 0, [], [
      { type: 'DISABLE_RETREAT', owner: 'TWO', turnsRemaining: 1 },
      { type: 'DAMAGE_REDUCTION', owner: 'TWO', turnsRemaining: 2, amount: 20 },
    ]),
    bench: [inPlay(EEVEE)],
    handCount: 4,
    deckCount: 42,
    discardPile: [POTION],
    prizes: { taken: 1, remaining: 5 },
    needsActiveReplacement: false,
    needsPrizeSelection: false,
    needsForcedSwitch: false,
  },
  setupPhase: null,
  coinFlipChooserSlot: null,
  coinFlipWinnerSlot: null,
  mulliganBonusAvailable: null,
  yourSetupConfirmed: false,
  sharedStadium: inPlay(CENTRO_POKEMON),
  pendingDeckSearch: null,
  log: [
    {
      seq: 1,
      turnNumber: 5,
      eventType: 'ATTACH_ENERGY',
      payload: '{"target":"player-active","energy":"fire"}',
      createdAt: '2026-06-17T22:30:00Z',
    },
  ],
  winner: null,
  endReason: null,
};
