import {
  isMatchEventType,
  MatchEvent,
  SuddenDeathRoundStartEvent,
} from './match-event';

describe('match-event — SUDDEN_DEATH_ROUND_START', () => {
  it('isMatchEventType reconoce SUDDEN_DEATH_ROUND_START', () => {
    expect(isMatchEventType('SUDDEN_DEATH_ROUND_START')).toBeTrue();
  });

  it('isMatchEventType rechaza strings desconocidos', () => {
    expect(isMatchEventType('UNKNOWN_EVENT')).toBeFalse();
    expect(isMatchEventType('')).toBeFalse();
  });

  it('SuddenDeathRoundStartEvent puede asignarse a MatchEvent y narrows correctamente', () => {
    const evt: MatchEvent = {
      type: 'SUDDEN_DEATH_ROUND_START',
      roundNumber: 2,
    };
    if (evt.type === 'SUDDEN_DEATH_ROUND_START') {
      const narrowed: SuddenDeathRoundStartEvent = evt;
      expect(narrowed.roundNumber).toBe(2);
    }
  });
});
