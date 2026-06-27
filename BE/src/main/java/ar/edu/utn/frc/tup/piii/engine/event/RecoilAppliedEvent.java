package ar.edu.utn.frc.tup.piii.engine.event;

import ar.edu.utn.frc.tup.piii.engine.model.card.Card;
import ar.edu.utn.frc.tup.piii.engine.model.state.Player;

/**
 * Public engine event emitted when an attack effect makes the attacker hurt
 * itself (recoil, #463 — e.g. Wood Hammer "this Pokémon does 10 damage to
 * itself"). The recoil HP travels through {@code additionalAttackerDamage} so
 * the {@code DefaultAttackProcessor} applies it; the event mirrors the same
 * value so the log can narrate it as a separate line.
 *
 * @param attacker who suffered the recoil (always the active Pokémon's owner)
 * @param attackerCard the immutable definition of the recoiling Pokémon
 * @param amount HP self-dealt (multiple of 10)
 */
public record RecoilAppliedEvent(Player attacker, Card attackerCard, int amount) implements MatchEvent {

    @Override
    public MatchEventType type() {
        return MatchEventType.RECOIL_APPLIED;
    }
}
