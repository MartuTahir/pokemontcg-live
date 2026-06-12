package ar.edu.utn.frc.tup.piii.engine.knockout;

import ar.edu.utn.frc.tup.piii.engine.model.state.GameState;

/**
 * Resolves every Knocked Out Pokémon on the board after damage is applied
 * (RF-01d/RF-01f): discards the KO'd Pokémon (with its Energies and Tool), makes
 * the opponent take a prize, and clears the Active spot when the Active is KO'd.
 *
 * <p>Single home for the KO aftermath so the two damage sources — between-turns
 * conditions ({@code TurnManager}) and attacks ({@code AttackPipeline}) — share
 * one implementation instead of duplicating it. It does not decide the new Active
 * (a player choice): that is reported back in the {@link KnockoutOutcome}.</p>
 *
 * <p>Core engine component, coverage target ≥ 90% (architecture.md).</p>
 */
@FunctionalInterface
public interface KnockoutResolver {

    /**
     * Resolves all Knock Outs currently on the board, mutating the state in place.
     *
     * @param state current match state, mutated in place
     * @return the KOs resolved and the players who still owe a new-Active choice
     */
    KnockoutOutcome resolve(GameState state);
}
