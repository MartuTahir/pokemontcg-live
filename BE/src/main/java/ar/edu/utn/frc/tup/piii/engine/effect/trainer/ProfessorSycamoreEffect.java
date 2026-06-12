package ar.edu.utn.frc.tup.piii.engine.effect.trainer;

import ar.edu.utn.frc.tup.piii.engine.effect.EffectContext;
import ar.edu.utn.frc.tup.piii.engine.effect.TrainerEffectStrategy;
import ar.edu.utn.frc.tup.piii.engine.model.card.Card;
import ar.edu.utn.frc.tup.piii.engine.model.state.GameState;
import ar.edu.utn.frc.tup.piii.engine.model.state.PlayerState;

/**
 * Professor Sycamore (xy1-122, Partidario): discard your hand, then draw 7 cards.
 *
 * <p>Reads the actor from the {@link GameState} (Interface Segregation): it acts
 * on the current player only. If the deck runs out mid-draw it stops; the
 * deck-out loss condition is owned by the VictoryConditionChecker, not here.</p>
 *
 * <p>The Sycamore card itself is moved hand → discard by the play-action handler
 * (it is not in hand when this effect runs), so this effect only discards the
 * <em>rest</em> of the hand and draws.</p>
 */
public final class ProfessorSycamoreEffect implements TrainerEffectStrategy {

    private static final String CARD_ID = "xy1-122";
    private static final int CARDS_TO_DRAW = 7;

    @Override
    public String cardId() {
        return CARD_ID;
    }

    @Override
    public void apply(GameState state, EffectContext context) {
        // Sycamore asks for no selection: the context is intentionally unused (#101).
        PlayerState player = state.getPlayers().get(state.getCurrentPlayer());
        player.getDiscardPile().addAll(player.getHand());
        player.getHand().clear();
        for (int i = 0; i < CARDS_TO_DRAW; i++) {
            Card drawn = player.getDeckPile().pollFirst();
            if (drawn == null) {
                break;
            }
            player.getHand().add(drawn);
        }
    }
}
