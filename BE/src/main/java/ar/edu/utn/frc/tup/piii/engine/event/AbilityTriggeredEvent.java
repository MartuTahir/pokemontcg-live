package ar.edu.utn.frc.tup.piii.engine.event;

/**
 * Emitted whenever a passive ability fires with an observable effect (#506, RF-06).
 *
 * @param ownerCardName    name of the Pokémon whose passive triggered (e.g. "Chesnaught")
 * @param abilityName      English ability name as printed on the card (e.g. "Spiky Shield")
 * @param effectDescription short description of what the ability did (e.g. "3 damage counters to attacker")
 */
public record AbilityTriggeredEvent(
        String ownerCardName,
        String abilityName,
        String effectDescription) implements MatchEvent {

    @Override
    public MatchEventType type() {
        return MatchEventType.ABILITY_TRIGGERED;
    }
}
