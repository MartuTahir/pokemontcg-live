package ar.edu.utn.frc.tup.piii.engine.event;

import ar.edu.utn.frc.tup.piii.engine.model.card.Card;
import ar.edu.utn.frc.tup.piii.engine.model.state.Player;

/**
 * Public engine event emitted when an attack effect deals direct damage to a
 * Benched Pokémon (#463 splash, #464 Jungle Hammer). Bench damage never triggers
 * Weakness/Resistance (XY rulebook §3); the event carries the raw amount applied
 * so the FE log can show it as-is.
 *
 * <p>One event per Pokémon actually hit — an empty bench slot or an attack with
 * no selected target produces no event.</p>
 *
 * @param attacker who performed the attack
 * @param targetCard the immutable definition of the hit Pokémon, for narration
 * @param amount HP dealt (multiple of 10, RF-01c)
 */
public record BenchDamagedEvent(Player attacker, Card targetCard, int amount) implements MatchEvent {

    @Override
    public MatchEventType type() {
        return MatchEventType.BENCH_DAMAGED;
    }
}
