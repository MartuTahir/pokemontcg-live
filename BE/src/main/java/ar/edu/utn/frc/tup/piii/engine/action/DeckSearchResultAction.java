package ar.edu.utn.frc.tup.piii.engine.action;

import ar.edu.utn.frc.tup.piii.engine.model.state.Player;
import java.util.List;

/**
 * The attacking player submits their deck-search selections after an attack
 * effect pauses the turn for a deck search (#464 Cat. B, e.g. Frogadier Water
 * Duplicates, Sylveon Magical Ribbon).
 *
 * <p>Dispatched during
 * {@link ar.edu.utn.frc.tup.piii.engine.model.state.TurnPhase#AWAIT_DECK_SEARCH}
 * by the {@code currentPlayer} (the attacker who triggered the search). The
 * engine validates that every selected card ID exists in the actor's deck and
 * satisfies the {@code DeckSearchSpec.filter()}; then it removes those cards from
 * the deck, places them at the correct destination, and shuffles the remainder.</p>
 *
 * @param actor           the attacking player performing the search
 * @param selectedCardIds IDs of the cards chosen from the deck; may be fewer
 *                        than {@code DeckSearchSpec.maxCount()} (the player may
 *                        always find fewer than the maximum)
 * @param attachTargets   1-to-1 pairings of selected card → target Pokémon slot,
 *                        used only when the spec's destination is
 *                        {@link ar.edu.utn.frc.tup.piii.engine.effect.SearchDestination#ATTACH_TO_ANY}
 *                        (Xerneas Geomancy); empty list for all other destinations
 */
public record DeckSearchResultAction(
        Player actor,
        List<String> selectedCardIds,
        List<TargetRef> attachTargets) implements PlayerAction {

    @Override
    public Type type() {
        return Type.DECK_SEARCH_RESULT;
    }
}
