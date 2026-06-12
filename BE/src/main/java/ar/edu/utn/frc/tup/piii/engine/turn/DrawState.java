package ar.edu.utn.frc.tup.piii.engine.turn;

import ar.edu.utn.frc.tup.piii.engine.model.card.Card;
import ar.edu.utn.frc.tup.piii.engine.model.state.GameState;
import ar.edu.utn.frc.tup.piii.engine.model.state.MatchState;
import ar.edu.utn.frc.tup.piii.engine.model.state.PlayerState;
import ar.edu.utn.frc.tup.piii.engine.model.state.TurnPhase;

/**
 * DRAW phase (RF-01b fase 1): the current player draws 1 card from the top of
 * their deck. The starting player skips this draw on turn 1. An empty deck on a
 * mandatory draw is an immediate loss (RF-01f DECK_OUT), delegated to the
 * {@link ar.edu.utn.frc.tup.piii.engine.victory.VictoryConditionChecker}.
 */
final class DrawState implements TurnState {

    static final DrawState INSTANCE = new DrawState();

    private DrawState() {
    }

    @Override
    public TurnPhase phase() {
        return TurnPhase.DRAW;
    }

    @Override
    public void onEnter(GameState state, TurnContext context) {
        if (!mustDraw(state)) {
            return;
        }
        PlayerState player = state.getPlayers().get(state.getCurrentPlayer());
        Card drawn = player.getDeckPile().pollFirst();
        if (drawn == null) {
            // Empty deck on a mandatory draw → the opponent wins by DECK_OUT. The
            // checker reads phase=DRAW + empty deck, so it is already true here.
            context.victoryConditionChecker().check(state)
                    .ifPresent(result -> state.setMatchState(MatchState.FINISHED));
            return;
        }
        player.getHand().add(drawn);
    }

    @Override
    public TurnState next() {
        return MainState.INSTANCE;
    }

    /** The starting player does not draw on turn 1 (RF-01b); everyone else does. */
    private boolean mustDraw(GameState state) {
        boolean starterFirstTurn = state.getTurnNumber() == 1
                && state.getCurrentPlayer() == state.getStartingPlayer();
        return !starterFirstTurn;
    }
}
