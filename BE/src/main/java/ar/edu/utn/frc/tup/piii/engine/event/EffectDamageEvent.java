package ar.edu.utn.frc.tup.piii.engine.event;

import ar.edu.utn.frc.tup.piii.engine.model.card.Card;
import ar.edu.utn.frc.tup.piii.engine.model.state.Player;

/**
 * A card effect dealt damage outside the normal attack-resolution event (#529).
 *
 * @param owner      owner of the damaged Pokemon
 * @param pokemon    damaged Pokemon
 * @param hpDamage   damage in HP, always a multiple of 10
 * @param sourceName human-readable name of the card effect source
 */
public record EffectDamageEvent(Player owner, Card pokemon, int hpDamage, String sourceName)
        implements MatchEvent {

    @Override
    public MatchEventType type() {
        return MatchEventType.EFFECT_DAMAGE;
    }
}