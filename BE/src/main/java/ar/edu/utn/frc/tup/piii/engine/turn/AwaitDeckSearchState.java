package ar.edu.utn.frc.tup.piii.engine.turn;

import ar.edu.utn.frc.tup.piii.engine.model.state.GameState;
import ar.edu.utn.frc.tup.piii.engine.model.state.TurnPhase;

/**
 * AWAIT_DECK_SEARCH phase (#464 Cat. B): a pause inserted after an attack whose
 * post-damage effect requires the attacking player to search their deck for
 * specific cards (Frogadier Water Duplicates, Sylveon Magical Ribbon, Xerneas
 * Geomancy, Diancie Sparkling Wish). The player must submit a
 * {@code DeckSearchResultAction} before the turn can end.
 *
 * <p>Like {@link AwaitReplacementState}, this phase has no automatic effect —
 * it only gates every action except the {@code DeckSearchResultAction} from
 * {@code currentPlayer}. The turn flow resumes once
 * {@code DefaultGameEngine.resolveDeckSearch} clears the pending search.</p>
 */
final class AwaitDeckSearchState implements TurnState {

    static final AwaitDeckSearchState INSTANCE = new AwaitDeckSearchState();

    private AwaitDeckSearchState() {
    }

    @Override
    public TurnPhase phase() {
        return TurnPhase.AWAIT_DECK_SEARCH;
    }

    @Override
    public void onEnter(GameState state, TurnContext context) {
        // No automatic effect: gates all actions until the attacker submits DeckSearchResultAction.
    }

    @Override
    public TurnState next() {
        throw new IllegalStateException(
                "AWAIT_DECK_SEARCH resumes via DeckSearchResultAction; it has no advancePhase transition");
    }
}
