package ar.edu.utn.frc.tup.piii.engine.effect.ability;

import ar.edu.utn.frc.tup.piii.engine.effect.AbilityEffectStrategy;
import ar.edu.utn.frc.tup.piii.engine.effect.EffectContext;
import ar.edu.utn.frc.tup.piii.engine.event.CardDrawnEvent;
import ar.edu.utn.frc.tup.piii.engine.event.MatchEventPublisher;
import ar.edu.utn.frc.tup.piii.engine.model.card.Card;
import ar.edu.utn.frc.tup.piii.engine.model.state.GameState;
import ar.edu.utn.frc.tup.piii.engine.model.state.Player;
import ar.edu.utn.frc.tup.piii.engine.model.state.PlayerState;

/**
 * Draws cards from the current player's deck until their hand reaches a target size.
 */
public final class DrawUntilHandSizeEffect implements AbilityEffectStrategy {

    private final MatchEventPublisher events;
    private final int targetSize;

    public DrawUntilHandSizeEffect(MatchEventPublisher events, int targetSize) {
        this.events = events;
        this.targetSize = targetSize;
    }

    @Override
    public void apply(GameState state, EffectContext ctx) {
        Player actor = state.getCurrentPlayer();
        PlayerState board = state.getPlayers().get(actor);
        int drawn = 0;
        while (board.getHand().size() < targetSize && !board.getDeckPile().isEmpty()) {
            Card card = board.getDeckPile().removeFirst();
            board.getHand().add(card);
            drawn++;
        }
        if (drawn > 0) {
            events.publish(new CardDrawnEvent(actor, drawn));
        }
    }
}