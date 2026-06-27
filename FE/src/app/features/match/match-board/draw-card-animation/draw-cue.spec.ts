import { detectDrawCues, type DrawSnapshot } from './draw-cue';

function snap(overrides: Partial<DrawSnapshot> = {}): DrawSnapshot {
  return {
    playerDeck: 47,
    playerHand: 7,
    opponentDeck: 47,
    opponentHand: 7,
    ...overrides,
  };
}

describe('detectDrawCues', () => {
  it('no emite cues si no hay snapshot previo', () => {
    expect(detectDrawCues(null, snap())).toEqual([]);
  });

  it('no emite cues si solo cambia el turno (snapshots idénticos en mazo/mano)', () => {
    expect(detectDrawCues(snap(), snap())).toEqual([]);
  });

  it('emite cue de jugador cuando baja mazo propio y sube mano propia', () => {
    const prev = snap({ playerDeck: 47, playerHand: 7 });
    const curr = snap({ playerDeck: 46, playerHand: 8 });
    expect(detectDrawCues(prev, curr)).toEqual([{ side: 'player', count: 1 }]);
  });

  it('emite cue de rival cuando baja mazo rival y sube contador de mano rival', () => {
    const prev = snap({ opponentDeck: 47, opponentHand: 7 });
    const curr = snap({ opponentDeck: 44, opponentHand: 10 });
    expect(detectDrawCues(prev, curr)).toEqual([{ side: 'opponent', count: 3 }]);
  });

  it('cuenta el robo con min(deckDelta, handDelta) cuando los deltas no coinciden', () => {
    // mano sube 5 pero el mazo solo bajó 2 → cuenta acotada por el mazo (búsqueda
    // u otro efecto agregó cartas no provenientes del mazo).
    const prev = snap({ playerDeck: 47, playerHand: 7 });
    const curr = snap({ playerDeck: 45, playerHand: 12 });
    expect(detectDrawCues(prev, curr)).toEqual([{ side: 'player', count: 2 }]);
  });

  it('no emite cue si sube la mano pero no baja el mazo', () => {
    // Caso típico: descarte→mano, premio→mano o búsqueda no-robo.
    const prev = snap({ playerDeck: 47, playerHand: 5 });
    const curr = snap({ playerDeck: 47, playerHand: 6 });
    expect(detectDrawCues(prev, curr)).toEqual([]);
  });

  it('no emite cue si baja el mazo pero no sube la mano', () => {
    // El mazo se descartó por efecto (mill) — no es un robo a mano.
    const prev = snap({ playerDeck: 47, playerHand: 7 });
    const curr = snap({ playerDeck: 45, playerHand: 7 });
    expect(detectDrawCues(prev, curr)).toEqual([]);
  });

  it('emite cues simultáneos para ambos jugadores si ambos roban en el mismo frame', () => {
    const prev = snap({ playerDeck: 47, playerHand: 7, opponentDeck: 47, opponentHand: 7 });
    const curr = snap({ playerDeck: 46, playerHand: 8, opponentDeck: 45, opponentHand: 9 });
    expect(detectDrawCues(prev, curr)).toEqual([
      { side: 'player', count: 1 },
      { side: 'opponent', count: 2 },
    ]);
  });

  it('ignora deltas negativos cruzados (mano baja, mazo sube) — no es robo', () => {
    const prev = snap({ playerDeck: 45, playerHand: 8 });
    const curr = snap({ playerDeck: 47, playerHand: 6 });
    expect(detectDrawCues(prev, curr)).toEqual([]);
  });
});
