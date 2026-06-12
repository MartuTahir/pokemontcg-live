package ar.edu.utn.frc.tup.piii.engine.event;

import ar.edu.utn.frc.tup.piii.engine.model.state.Player;

/**
 * An attack finished resolving (RF-01c): damage has been applied to the defender
 * and, when the attacker took self-damage (Confused tails, RF-01c step 2), to the
 * attacker too. Published by the game-engine facade (#103) so the transport layer
 * (RF-06) can narrate the attack without reading the engine's internal state.
 *
 * @param attacker           the attacking player
 * @param defenderDamage     HP dealt to the opposing Active (multiple of 10)
 * @param attackerSelfDamage HP the attacker dealt to itself ({@code 0} when none)
 */
public record AttackResolvedEvent(Player attacker, int defenderDamage, int attackerSelfDamage)
        implements MatchEvent {

    @Override
    public MatchEventType type() {
        return MatchEventType.ATTACK_RESOLVED;
    }
}
