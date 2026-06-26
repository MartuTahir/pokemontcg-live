/**
 * Mirror del `ActionRejectedMessage` que el BE empuja a
 * `/user/queue/errors` cuando una `PlayerActionMessage` no pasa los gates
 * del `MatchActionService` (#216).
 *
 * El `errorCode` es el handle estable para reaccionar en UI (ej:
 * `NOT_PARTICIPANT` → bounce al lobby); el `reason` es texto en español ya
 * sanitizado para mostrar al jugador.
 */

export const ERROR_CODES = [
  'NOT_PARTICIPANT',
  'MATCH_NOT_ACTIVE',
  'MATCH_NOT_FOUND',
  'RULE_VIOLATION',
  'MALFORMED_PAYLOAD',
  'CHAT_EMPTY_MESSAGE',
  'CHAT_MESSAGE_TOO_LONG',
] as const;

export type ErrorCode = (typeof ERROR_CODES)[number];

export interface ActionRejected {
  readonly matchId: number;
  /** `null` cuando el payload no pudo deserializarse a una acción conocida. */
  readonly actionType: string | null;
  readonly errorCode: ErrorCode;
  readonly reason: string;
}

export function isErrorCode(value: unknown): value is ErrorCode {
  return typeof value === 'string' && (ERROR_CODES as readonly string[]).includes(value);
}

export function isChatErrorCode(value: ErrorCode): boolean {
  return value === 'CHAT_EMPTY_MESSAGE' || value === 'CHAT_MESSAGE_TOO_LONG';
}
