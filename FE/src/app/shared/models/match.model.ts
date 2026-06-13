// FE view model for an in-flight match. Mirrors the backend match-state DTO
// (BE/.../dtos/matches/MatchStateDto, served by GET /api/v1/matches/{id}).
//
// The waiting room (#128) only reacts to the match id and its lifecycle status
// while polling until the second player joins. The full board view (active,
// bench, hand, prizes…) belongs to the gameplay screen and is intentionally
// NOT modelled here — WAITING/SETUP have no board to show yet.

/**
 * Match lifecycle status. Mirrors the backend `MatchStatus` enum
 * (WAITING -> SETUP -> IN_PROGRESS -> FINISHED).
 */
export const MATCH_STATUSES = [
  'WAITING',
  'SETUP',
  'IN_PROGRESS',
  'FINISHED',
] as const;

export type MatchStatus = (typeof MATCH_STATUSES)[number];

/** Minimal match state the waiting room reacts to. */
export interface MatchState {
  id: number;
  status: MatchStatus;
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
