// FE view model for an in-flight match. Mirrors the backend match-state DTO
// (BE/.../dtos/matches/MatchStateDto, served by GET /api/v1/matches/{id}).
//
// The waiting room (#128) only reacts to the match id and its lifecycle status
// while polling until the second player joins. The full board view (active,
// bench, hand, prizes…) belongs to the gameplay screen and is intentionally
// NOT modelled here — WAITING/SETUP have no board to show yet.

/**
 * Match lifecycle status. Mirrors the backend `MatchStatus` enum
 * (WAITING -> SETUP -> ACTIVE -> FINISHED). El setup se auto-ejecuta en el join
 * (#319), así que en la práctica el match salta de WAITING directo a ACTIVE.
 */
export const MATCH_STATUSES = [
  'WAITING',
  'SETUP',
  'ACTIVE',
  'FINISHED',
] as const;

export type MatchStatus = (typeof MATCH_STATUSES)[number];

/** Minimal match state the waiting room reacts to. */
export interface MatchState {
  id: number;
  status: MatchStatus;
}

/**
 * An open match listed in the lobby (GET /api/v1/matches/open). Mirrors the
 * backend `OpenMatchResponseDto`: a match still in WAITING that another player
 * can join. The lobby renders these and lets the user join one.
 */
export interface OpenMatch {
  /** Match id (backend `matchId`). */
  id: number;
  /** Username of the player who created the match. */
  creatorUsername: string;
  /** Id of the deck the creator brought. */
  deckId: number;
  /** Display name of the creator's deck. */
  deckName: string;
  /** ISO-8601 timestamp of when the match was opened. */
  createdAt: string;
}

/** Outcome of surrendering a match (POST /matches/{id}/surrender). */
export interface SurrenderOutcome {
  id: number;
  status: MatchStatus;
  /** Player number (1 or 2) awarded the win by the surrender. */
  winner: number;
  endReason: string;
}

/**
 * Thrown by {@link MatchService} get/surrender when the backend reports the
 * match no longer exists (HTTP 404). The waiting room treats it as "the match
 * was cancelled" and returns the user to the lobby with a notice.
 */
export class MatchNotFoundError extends Error {
  constructor(message?: string) {
    super(message ?? 'La partida no existe o fue cancelada.');
    this.name = 'MatchNotFoundError';
  }
}

/**
 * Thrown by {@link MatchService} join when the backend reports the match can no
 * longer be joined because it is already full (HTTP 409, backend
 * `MatchFullException`). The lobby surfaces it as an actionable error (RNF-06)
 * and keeps the user on the screen so they can pick another match.
 */
export class MatchFullError extends Error {
  constructor(message?: string) {
    super(message ?? 'La partida ya está completa. Probá con otra.');
    this.name = 'MatchFullError';
  }
}
