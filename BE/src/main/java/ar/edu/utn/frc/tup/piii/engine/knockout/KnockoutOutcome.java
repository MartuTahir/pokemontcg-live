package ar.edu.utn.frc.tup.piii.engine.knockout;

import ar.edu.utn.frc.tup.piii.engine.model.state.Player;
import java.util.List;
import java.util.Set;

/**
 * Result of resolving every Knock Out present on a board (RF-01d/RF-01f).
 *
 * <p>The engine is pure and deterministic, so it cannot prompt a player. When an
 * Active Pokémon is Knocked Out and its owner still has Bench Pokémon, choosing
 * the new Active is a player decision: the resolver clears the Active spot and
 * reports that player in {@link #awaitingActiveReplacement}, leaving the prompt
 * to the match-flow/UI layer (RF-06).</p>
 *
 * @param knockouts                 every KO resolved, in board order
 * @param awaitingActiveReplacement players whose Active was Knocked Out and who
 *                                  still have a Bench to promote from — they owe
 *                                  a new-Active choice before play continues
 */
public record KnockoutOutcome(List<KnockoutEvent> knockouts, Set<Player> awaitingActiveReplacement) {

    /** Whether any Pokémon was Knocked Out at all. */
    public boolean hasKnockouts() {
        return !knockouts.isEmpty();
    }

    /** Whether a given player must choose a new Active before play continues. */
    public boolean isAwaitingReplacement(Player player) {
        return awaitingActiveReplacement.contains(player);
    }
}
