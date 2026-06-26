package ar.edu.utn.frc.tup.piii.engine.action;

import ar.edu.utn.frc.tup.piii.engine.model.state.Player;

/**
 * The attacker chooses which Prize card to take after causing a KO (RF-01f, #409).
 *
 * <p>Dispatched during {@link ar.edu.utn.frc.tup.piii.engine.model.state.TurnPhase#AWAIT_PRIZE_SELECTION}
 * by the {@code currentPlayer} (the attacker — the one who earned the prize, NOT
 * the player whose Pokémon was Knocked Out). The {@code prizeIndex} is the
 * position the player tapped in their face-down prize pile; the engine never
 * reveals the card content until the player selects.</p>
 *
 * <p>When multiple KOs land in the same attack (e.g. an active + bench KO from
 * splash damage), the engine populates {@code GameState.pendingPrizeSelections}
 * with the count and asks the attacker to dispatch one {@code TakePrizeAction}
 * per pending prize before the flow resumes.</p>
 *
 * @param actor       the attacker who causes the KO and earns the prize
 * @param prizeIndex  the index of the chosen Prize slot in the actor's pile
 */
public record TakePrizeAction(Player actor, int prizeIndex) implements PlayerAction {

    @Override public Type type() { return Type.TAKE_PRIZE; }
}
