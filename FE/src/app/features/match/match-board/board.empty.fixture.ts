import type { MatchState } from '../domain/match-state';

/**
 * Fixture "vacío" del tablero — todas las zonas sin contenido para forzar
 * el render de placeholders en cada slot. NO representa un estado real
 * del engine (en `ACTIVE` siempre hay un Pokémon activo); solo sirve para
 * validar el skeleton del layout y para el spec de "render con fixture
 * vacío muestra todos los placeholders" (DoD de MB-01).
 *
 * Cuando MB-02 enchufe el stream real, el caso "esperando primer frame"
 * lo va a representar `state = null` (ver TODO(MB-02) en MatchBoard).
 */
export const BOARD_EMPTY_FIXTURE: MatchState = {
  matchId: 0,
  state: 'SETUP',
  youSlot: 1,
  yourUsername: 'Jugador',
  opponentUsername: 'Rival',
  currentTurn: {
    player: 1,
    phase: 'DRAW',
    turnNumber: 0,
  },
  you: {
    active: null,
    bench: [],
    hand: [],
    deckCount: 0,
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
    handCount: 0,
    deckCount: 0,
    discardPile: [],
    prizes: { taken: 0, remaining: 6 },
    needsActiveReplacement: false,
    needsPrizeSelection: false,
    needsForcedSwitch: false,
  },
  setupPhase: null,
  coinFlipChooserSlot: null,
  coinFlipWinnerSlot: null,
  mulliganBonusAvailable: null,
  yourSetupConfirmed: false,
  sharedStadium: null,
  pendingDeckSearch: null,
  log: [],
  winner: null,
  endReason: null,
};
