/**
 * Detección de "robo desde mazo hacia mano" (#516).
 *
 * Capa puramente funcional sin dependencias de Angular ni del DOM, para que
 * pueda testearse con snapshots consecutivos del match state.
 *
 * Regla genérica de detección por jugador:
 *   - el mazo baja (deckDelta = prev - curr > 0)
 *   - la mano sube (handDelta = curr - prev > 0)
 *   - cantidad animada = min(deckDelta, handDelta)
 *
 * Cualquier otro patrón (mano sube pero mazo no baja, mazo baja pero mano no
 * sube, primer snapshot) NO emite cue. Esto descarta automáticamente los
 * casos prohibidos por la issue: descarte→mano, premio→mano, mano→tablero,
 * o snapshots de reconnect cuando no se puede comparar contra un estado
 * previo.
 */
export type DrawSide = 'player' | 'opponent';

export interface DrawCue {
  readonly side: DrawSide;
  readonly count: number;
}

export interface DrawSnapshot {
  readonly playerDeck: number;
  readonly playerHand: number;
  readonly opponentDeck: number;
  readonly opponentHand: number;
}

const SIDES: readonly DrawSide[] = ['player', 'opponent'];

export function detectDrawCues(
  prev: DrawSnapshot | null,
  curr: DrawSnapshot,
): DrawCue[] {
  if (prev === null) return [];

  const cues: DrawCue[] = [];
  for (const side of SIDES) {
    const deckDelta =
      side === 'player'
        ? prev.playerDeck - curr.playerDeck
        : prev.opponentDeck - curr.opponentDeck;
    const handDelta =
      side === 'player'
        ? curr.playerHand - prev.playerHand
        : curr.opponentHand - prev.opponentHand;

    if (deckDelta > 0 && handDelta > 0) {
      cues.push({ side, count: Math.min(deckDelta, handDelta) });
    }
  }
  return cues;
}
