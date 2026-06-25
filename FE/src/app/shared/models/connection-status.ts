/**
 * WebSocket connection lifecycle (#220). Consumed by the reconnection UI
 * (MB-12) and by `MatchStateService` (#217) to gate rendering while down.
 *
 * Modelled as an `as const` union (same style as `match.model.ts`) rather than
 * a TS enum, so the values serialize/compare as plain strings.
 */
export const CONNECTION_STATUSES = ['CONNECTING', 'CONNECTED', 'RECONNECTING', 'DISCONNECTED'] as const;

export type ConnectionStatus = (typeof CONNECTION_STATUSES)[number];
