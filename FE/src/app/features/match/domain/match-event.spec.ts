import {
  isMatchEventType,
  EffectDamageEvent,
  EnergyAttachedEvent,
  MatchEvent,
  SuddenDeathRoundStartEvent,
} from './match-event';

describe('match-event — SUDDEN_DEATH_ROUND_START', () => {
  it('isMatchEventType reconoce SUDDEN_DEATH_ROUND_START', () => {
    expect(isMatchEventType('SUDDEN_DEATH_ROUND_START')).toBeTrue();
  });


  it('isMatchEventType reconoce eventos de energia y dano por efecto', () => {
    expect(isMatchEventType('ENERGY_ATTACHED')).toBeTrue();
    expect(isMatchEventType('EFFECT_DAMAGE')).toBeTrue();
  });

  it('EnergyAttachedEvent y EffectDamageEvent narrow correctamente', () => {
    const attached: MatchEvent = {
      type: 'ENERGY_ATTACHED',
      player: 'ONE',
      cardId: 'xy1-rainbow',
      cardName: 'Rainbow Energy',
      targetCardName: 'Pikachu',
    };
    const damage: MatchEvent = {
      type: 'EFFECT_DAMAGE',
      player: 'ONE',
      damagedCardName: 'Pikachu',
      damage: 10,
      damageSourceName: 'Rainbow Energy',
    };

    if (attached.type === 'ENERGY_ATTACHED') {
      const narrowed: EnergyAttachedEvent = attached;
      expect(narrowed.cardName).toBe('Rainbow Energy');
    }
    if (damage.type === 'EFFECT_DAMAGE') {
      const narrowed: EffectDamageEvent = damage;
      expect(narrowed.damage).toBe(10);
    }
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
