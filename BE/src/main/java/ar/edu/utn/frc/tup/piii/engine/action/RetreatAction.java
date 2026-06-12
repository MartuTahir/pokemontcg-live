package ar.edu.utn.frc.tup.piii.engine.action;

import ar.edu.utn.frc.tup.piii.engine.model.card.Card;
import ar.edu.utn.frc.tup.piii.engine.model.state.Player;
import java.util.List;

/**
 * Retreat the Active Pokémon swapping it with a benched one (RF-01b, MAIN
 * phase, 1 per turn). The player must pay the Active's retreat cost by
 * discarding attached Energies.
 *
 * <p>Validator vs executor split: the validator only checks <em>feasibility</em>
 * — that the chosen energies are attached and their count covers the cost.
 * Choosing the energies and actually moving cards is the executor's job
 * (a future engine issue); this keeps the validator pure (no mutation).</p>
 *
 * @param actor              the player retreating
 * @param replacement        bench position of the Pokémon coming in as Active
 * @param energiesToDiscard  Energy cards the player chooses to discard to
 *                           cover the retreat cost
 */
public record RetreatAction(Player actor, BoardPosition replacement, List<Card> energiesToDiscard)
        implements PlayerAction {
    @Override public Type type() { return Type.RETREAT; }
}
